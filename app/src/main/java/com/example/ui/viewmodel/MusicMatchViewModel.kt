package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiEngineMode
import com.example.data.ai.GroundingSource
import com.example.data.ai.MusicMatchAiRepository
import com.example.data.model.ContentPost
import com.example.data.model.ContentRubric
import com.example.data.model.Experiment
import com.example.data.model.FunnelKpiSummary
import com.example.data.model.GrowthPlan
import com.example.data.model.PlanType
import com.example.data.model.PostStatus
import com.example.data.model.SocialPlatform
import com.example.data.repository.MusicMatchRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.Locale

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data class Loading(val mode: AiEngineMode) : AiUiState
    data class Streaming(
        val mode: AiEngineMode,
        val text: String,
        val sources: List<GroundingSource>
    ) : AiUiState
    data class Success(
        val mode: AiEngineMode,
        val prompt: String,
        val text: String,
        val sources: List<GroundingSource>
    ) : AiUiState
    data class Error(val mode: AiEngineMode, val message: String) : AiUiState
}

class MusicMatchViewModel(
    private val repository: MusicMatchRepository,
    private val aiRepository: MusicMatchAiRepository,
    private val currentUserId: String
) : ViewModel() {

    val experimentsState: StateFlow<DataUiState<List<Experiment>>> =
        repository.observeExperiments(currentUserId)
            .map<List<Experiment>, DataUiState<List<Experiment>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing experiments", rootError)
                emit(DataUiState.Error(rootError.localizedMessage ?: "Не удалось загрузить эксперименты"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    val postsState: StateFlow<DataUiState<List<ContentPost>>> =
        repository.observePosts(currentUserId)
            .map<List<ContentPost>, DataUiState<List<ContentPost>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing posts", rootError)
                emit(DataUiState.Error(rootError.localizedMessage ?: "Не удалось загрузить контент-план"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    val plansState: StateFlow<DataUiState<List<GrowthPlan>>> =
        repository.observePlans(currentUserId)
            .map<List<GrowthPlan>, DataUiState<List<GrowthPlan>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing plans", rootError)
                emit(DataUiState.Error(rootError.localizedMessage ?: "Не удалось загрузить план роста"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    val kpiSummary: StateFlow<FunnelKpiSummary> = experimentsState
        .map { state ->
            when (state) {
                is DataUiState.Success -> FunnelKpiSummary.fromExperiments(state.data)
                else -> FunnelKpiSummary()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = FunnelKpiSummary()
        )

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _selectedAiMode = MutableStateFlow(AiEngineMode.SEARCH_GROUNDING)
    val selectedAiMode: StateFlow<AiEngineMode> = _selectedAiMode.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private var activeAiJob: Job? = null

    fun selectAiMode(mode: AiEngineMode) {
        _selectedAiMode.value = mode
    }

    fun saveExperiment(experiment: Experiment, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.saveExperiment(experiment)
            result.onSuccess {
                _snackbarMessages.tryEmit("Эксперимент ${experiment.code} сохранен")
                onSaved()
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Ошибка сохранения эксперимента")
            }
        }
    }

    fun deleteExperiment(experimentId: String) {
        viewModelScope.launch {
            val result = repository.deleteExperiment(experimentId)
            result.onSuccess {
                _snackbarMessages.tryEmit("Эксперимент удален")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Ошибка удаления")
            }
        }
    }

    fun savePost(post: ContentPost, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.savePost(post)
            result.onSuccess {
                _snackbarMessages.tryEmit("Материал сохранен в Контент-студии")
                onSaved()
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Ошибка сохранения поста")
            }
        }
    }

    fun updatePostStatus(post: ContentPost, newStatus: PostStatus) {
        savePost(post.copy(status = newStatus.name))
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val result = repository.deletePost(postId)
            result.onSuccess {
                _snackbarMessages.tryEmit("Материал удален")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Ошибка удаления")
            }
        }
    }

    fun toggleChecklistTask(planId: String, planType: PlanType, taskKey: String) {
        viewModelScope.launch {
            val plans = (plansState.value as? DataUiState.Success)?.data.orEmpty()
            val existing = plans.firstOrNull { it.id == planId }
            val currentKeys = existing?.completedKeys.orEmpty().toMutableList()
            if (currentKeys.contains(taskKey)) {
                currentKeys.remove(taskKey)
            } else {
                currentKeys.add(taskKey)
            }
            val result = repository.saveGrowthPlan(
                planId = planId,
                planType = planType,
                completedKeys = currentKeys,
                targetRevenueKzt = existing?.targetRevenueKzt ?: 300_000L,
                activeStage = existing?.activeStage ?: 1,
                alreadyExists = existing != null
            )
            result.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Не удалось обновить чеклист")
            }
        }
    }

    fun resetWeeklyChecklist() {
        viewModelScope.launch {
            val plans = (plansState.value as? DataUiState.Success)?.data.orEmpty()
            val existing = plans.firstOrNull { it.id == WEEKLY_PLAN_ID }
            val result = repository.saveGrowthPlan(
                planId = WEEKLY_PLAN_ID,
                planType = PlanType.WEEKLY,
                completedKeys = emptyList(),
                targetRevenueKzt = existing?.targetRevenueKzt ?: 300_000L,
                activeStage = existing?.activeStage ?: 1,
                alreadyExists = existing != null
            )
            result.onSuccess {
                _snackbarMessages.tryEmit("Недельный спринт сброшен")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Ошибка сброса спринта")
            }
        }
    }

    fun updateStageAndRevenue(activeStage: Int, targetRevenueKzt: Long) {
        viewModelScope.launch {
            val plans = (plansState.value as? DataUiState.Success)?.data.orEmpty()
            val existing = plans.firstOrNull { it.id == ROADMAP_PLAN_ID }
            val result = repository.saveGrowthPlan(
                planId = ROADMAP_PLAN_ID,
                planType = PlanType.ROADMAP,
                completedKeys = existing?.completedKeys.orEmpty(),
                targetRevenueKzt = targetRevenueKzt,
                activeStage = activeStage,
                alreadyExists = existing != null
            )
            result.onSuccess {
                _snackbarMessages.tryEmit("Цель этапа обновлена")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Ошибка обновления цели")
            }
        }
    }

    fun runAiQuery(userPrompt: String, includeLiveKpiContext: Boolean) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) return

        val mode = _selectedAiMode.value
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _aiState.value = AiUiState.Loading(mode)

            val fullPrompt = if (includeLiveKpiContext) {
                buildPromptWithKpiContext(trimmed)
            } else {
                trimmed
            }

            val accumulatedText = StringBuilder()
            val sourcesMap = LinkedHashMap<String, GroundingSource>()
            val timeoutMs = if (mode == AiEngineMode.HIGH_THINKING) 120_000L else 60_000L

            try {
                withTimeout(timeoutMs) {
                    val stream = when (mode) {
                        AiEngineMode.SEARCH_GROUNDING -> aiRepository.streamSearchGrounded(fullPrompt)
                        AiEngineMode.HIGH_THINKING -> aiRepository.streamHighThinking(fullPrompt)
                    }
                    stream.collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            accumulatedText.append(chunkText)
                        }
                        aiRepository.extractGroundingSources(chunk).forEach { source ->
                            sourcesMap[source.uri] = source
                        }
                        if (accumulatedText.isNotEmpty()) {
                            _aiState.value = AiUiState.Streaming(
                                mode = mode,
                                text = accumulatedText.toString(),
                                sources = sourcesMap.values.toList()
                            )
                        }
                    }
                }
                if (accumulatedText.isNotBlank()) {
                    _aiState.value = AiUiState.Success(
                        mode = mode,
                        prompt = trimmed,
                        text = accumulatedText.toString(),
                        sources = sourcesMap.values.toList()
                    )
                } else {
                    _aiState.value = AiUiState.Error(mode, "Модель вернула пустой ответ. Попробуйте уточнить запрос.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out for $mode", e)
                _aiState.value = AiUiState.Error(
                    mode,
                    "Превышено время ожидания ответа (${timeoutMs / 1000} сек). Повторите запрос."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed for $mode", e)
                _aiState.value = AiUiState.Error(
                    mode,
                    e.localizedMessage ?: "Ошибка генерации ответа AI."
                )
            }
        }
    }

    fun saveAiResultToContentStudio(title: String, body: String, rubric: ContentRubric) {
        val post = ContentPost(
            title = title.trim().take(140).ifBlank { "Идея из AI Штаба" },
            body = body.trim().take(4000),
            rubric = rubric.name,
            platform = SocialPlatform.THREADS.name,
            status = PostStatus.DRAFT.name
        )
        savePost(post)
    }

    private fun buildPromptWithKpiContext(userPrompt: String): String {
        val kpi = kpiSummary.value
        val experiments = (experimentsState.value as? DataUiState.Success)?.data.orEmpty().take(6)
        val contextBlock = if (kpi.experimentCount == 0) {
            "Текущие данные проекта в базе: экспериментов пока 0 (стадия дня 1–3, запуск с 0 ₸ рекламного бюджета)."
        } else {
            val recentLines = experiments.joinToString("\n") { exp ->
                "- ${exp.code} (${exp.rubricEnum.shortLabelRu}, ${exp.platformEnum.labelRu}): Match ${exp.computedMatchScore}%, Просмотры ${exp.views}, Участники ${exp.participants}, Завершенных Blend ${exp.blendsCompleted}, Подписчики +${exp.newFollowers}"
            }
            String.format(
                Locale.US,
                """
                Текущие реальные KPI проекта из Firestore:
                - Экспериментов: %d
                - Всего просмотров: %d
                - Участников: %d (Завершено Blend: %d, Blend Completion: %.1f%%)
                - Участников на 1000 просмотров (главный KPI): %.1f
                - Participation Rate: %.2f%% | Follower Conversion: %.2f%% | Share Rate: %.2f%%
                - Средний Music Match Score: %d%%
                - Лучшая рубрика по вовлечению: %s
                Последние эксперименты:
                %s
                """.trimIndent(),
                kpi.experimentCount,
                kpi.totalViews,
                kpi.totalParticipants,
                kpi.totalBlendsCompleted,
                kpi.blendCompletionPercent,
                kpi.participantsPerThousandViews,
                kpi.participationRatePercent,
                kpi.followerConversionPercent,
                kpi.shareRatePercent,
                kpi.avgMatchScore,
                kpi.bestRubric?.titleRu ?: "нет данных",
                recentLines
            )
        }
        return "$contextBlock\n\nЗапрос основателя:\n$userPrompt"
    }

    companion object {
        private const val TAG = "MusicMatchVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
        const val WEEKLY_PLAN_ID = "weekly"
        const val ROADMAP_PLAN_ID = "roadmap"
    }
}
