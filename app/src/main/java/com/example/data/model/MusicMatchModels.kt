package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

enum class ContentRubric(
    val titleRu: String,
    val shortLabelRu: String,
    val targetSharePercent: Int,
    val hintRu: String
) {
    EXPERIMENT(
        titleRu = "Музыкальный эксперимент",
        shortLabelRu = "Эксперимент",
        targetSharePercent = 40,
        hintRu = "Обезличенные результаты Blend, % совпадения и неожиданный трек"
    ),
    GUESS_PERSON(
        titleRu = "Угадай человека по музыке",
        shortLabelRu = "Угадай профиль",
        targetSharePercent = 30,
        hintRu = "5 любимых треков + жанры — аудитория угадывает личность в комментариях"
    ),
    CONFLICT(
        titleRu = "Музыкальный конфликт",
        shortLabelRu = "Конфликт",
        targetSharePercent = 20,
        hintRu = "Полярные вкусы (джаз vs рэп/EDM) — спор в Threads запускает алгоритм"
    ),
    TWIN_PROJECT(
        titleRu = "Музыкальный двойник и проект",
        shortLabelRu = "Двойник / Вопрос",
        targetSharePercent = 10,
        hintRu = "Вопросы комьюнити, истории участников и поиск музыкального двойника"
    );

    companion object {
        fun fromRaw(raw: String): ContentRubric =
            entries.firstOrNull { it.name == raw } ?: EXPERIMENT
    }
}

enum class SocialPlatform(val labelRu: String) {
    THREADS("Threads"),
    INSTAGRAM("Instagram"),
    TIKTOK("TikTok"),
    TELEGRAM("Telegram"),
    OFFLINE("Офлайн");

    companion object {
        fun fromRaw(raw: String): SocialPlatform =
            entries.firstOrNull { it.name == raw } ?: THREADS
    }
}

enum class PostStatus(val labelRu: String) {
    IDEA("Идея"),
    DRAFT("Черновик"),
    PUBLISHED("Опубликовано");

    companion object {
        fun fromRaw(raw: String): PostStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class PlanType {
    WEEKLY,
    ROADMAP;

    companion object {
        fun fromRaw(raw: String): PlanType =
            entries.firstOrNull { it.name == raw } ?: WEEKLY
    }
}

@Keep
@IgnoreExtraProperties
data class Experiment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "#001",
    val title: String = "",
    val rubric: String = ContentRubric.EXPERIMENT.name,
    val platform: String = SocialPlatform.THREADS.name,
    val spotifyTasteMatch: Int = 75,
    val genreSimilarity: Int = 75,
    val artistOverlap: Int = 70,
    val listeningMood: Int = 80,
    val newMusicAffinity: Int = 70,
    val eraPreference: Int = 75,
    val tempoPreference: Int = 75,
    val discoveryBehavior: Int = 70,
    val computedMatchScore: Int = 74,
    val sharedArtistsCount: Int = 0,
    val unexpectedMatch: String = "",
    val recommendedTrack: String = "",
    val notes: String = "",
    val views: Long = 0L,
    val likes: Long = 0L,
    val comments: Long = 0L,
    val participants: Long = 0L,
    val blendsCompleted: Long = 0L,
    val shares: Long = 0L,
    val newFollowers: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val rubricEnum: ContentRubric get() = ContentRubric.fromRaw(rubric)
    val platformEnum: SocialPlatform get() = SocialPlatform.fromRaw(platform)

    val participationRatePercent: Double
        get() = if (views > 0) (participants.toDouble() / views.toDouble()) * 100.0 else 0.0

    val followerConversionPercent: Double
        get() = if (views > 0) (newFollowers.toDouble() / views.toDouble()) * 100.0 else 0.0

    val shareRatePercent: Double
        get() = if (views > 0) (shares.toDouble() / views.toDouble()) * 100.0 else 0.0

    val blendCompletionPercent: Double
        get() = if (participants > 0) (blendsCompleted.toDouble() / participants.toDouble()) * 100.0 else 0.0

    val participantsPerThousandViews: Double
        get() = if (views > 0) (participants.toDouble() * 1000.0) / views.toDouble() else 0.0
}

@Keep
@IgnoreExtraProperties
data class ContentPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val rubric: String = ContentRubric.EXPERIMENT.name,
    val platform: String = SocialPlatform.THREADS.name,
    val status: String = PostStatus.DRAFT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val rubricEnum: ContentRubric get() = ContentRubric.fromRaw(rubric)
    val platformEnum: SocialPlatform get() = SocialPlatform.fromRaw(platform)
    val statusEnum: PostStatus get() = PostStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class GrowthPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planType: String = PlanType.WEEKLY.name,
    val completedKeys: List<String> = emptyList(),
    val targetRevenueKzt: Long = 300_000L,
    val activeStage: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object MusicCompatibilityCalculator {
    /**
     * Proprietary 7-factor Music Match Algorithm (0-100):
     * Genre similarity 20%, Artist overlap 20%, Listening mood 15%,
     * New music affinity 15%, Era preference 10%, Tempo/BPM 10%, Discovery behavior 10%.
     */
    fun calculateScore(
        genreSimilarity: Int,
        artistOverlap: Int,
        listeningMood: Int,
        newMusicAffinity: Int,
        eraPreference: Int,
        tempoPreference: Int,
        discoveryBehavior: Int
    ): Int {
        val raw = genreSimilarity * 0.20 +
            artistOverlap * 0.20 +
            listeningMood * 0.15 +
            newMusicAffinity * 0.15 +
            eraPreference * 0.10 +
            tempoPreference * 0.10 +
            discoveryBehavior * 0.10
        return raw.roundToInt().coerceIn(0, 100)
    }

    fun formatAnonymizedThreadsCard(exp: Experiment): String {
        val unexpectedLine = if (exp.unexpectedMatch.isNotBlank()) {
            "\n🔥 Неожиданное совпадение: ${exp.unexpectedMatch}"
        } else ""
        val trackLine = if (exp.recommendedTrack.isNotBlank()) {
            "\n⭐ Обменялись треком: ${exp.recommendedTrack}"
        } else ""

        return buildString {
            append("Эксперимент ${exp.code} — ${exp.title}\n\n")
            append("Два незнакомых человека объединили свои музыкальные вкусы (без имён и личных данных).\n\n")
            append("🎧 Music Match Score: ${exp.computedMatchScore}%\n")
            append("🟢 Spotify Taste Match: ${exp.spotifyTasteMatch}%\n")
            append("🎵 Общих исполнителей: ${exp.sharedArtistsCount}")
            append(unexpectedLine)
            append(trackLine)
            append("\n\nВопрос: смогли бы вы подружиться с человеком при таком совпадении? Напишите «Match», если хотите попасть в следующий эксперимент.")
        }
    }
}

data class FunnelKpiSummary(
    val experimentCount: Int = 0,
    val totalViews: Long = 0L,
    val totalParticipants: Long = 0L,
    val totalBlendsCompleted: Long = 0L,
    val totalShares: Long = 0L,
    val totalFollowers: Long = 0L,
    val avgMatchScore: Int = 0,
    val participationRatePercent: Double = 0.0,
    val followerConversionPercent: Double = 0.0,
    val shareRatePercent: Double = 0.0,
    val blendCompletionPercent: Double = 0.0,
    val participantsPerThousandViews: Double = 0.0,
    val bestRubric: ContentRubric? = null
) {
    companion object {
        fun fromExperiments(experiments: List<Experiment>): FunnelKpiSummary {
            if (experiments.isEmpty()) return FunnelKpiSummary()
            val views = experiments.sumOf { it.views }
            val participants = experiments.sumOf { it.participants }
            val blends = experiments.sumOf { it.blendsCompleted }
            val shares = experiments.sumOf { it.shares }
            val followers = experiments.sumOf { it.newFollowers }
            val avgScore = experiments.map { it.computedMatchScore }.average().roundToInt()

            val bestRubric = experiments
                .groupBy { it.rubricEnum }
                .maxByOrNull { (_, list) ->
                    val v = list.sumOf { it.views }
                    val p = list.sumOf { it.participants }
                    if (v > 0) (p.toDouble() * 1000.0) / v.toDouble() else p.toDouble()
                }?.key

            return FunnelKpiSummary(
                experimentCount = experiments.size,
                totalViews = views,
                totalParticipants = participants,
                totalBlendsCompleted = blends,
                totalShares = shares,
                totalFollowers = followers,
                avgMatchScore = avgScore,
                participationRatePercent = if (views > 0) (participants.toDouble() / views) * 100.0 else 0.0,
                followerConversionPercent = if (views > 0) (followers.toDouble() / views) * 100.0 else 0.0,
                shareRatePercent = if (views > 0) (shares.toDouble() / views) * 100.0 else 0.0,
                blendCompletionPercent = if (participants > 0) (blends.toDouble() / participants) * 100.0 else 0.0,
                participantsPerThousandViews = if (views > 0) (participants.toDouble() * 1000.0) / views else 0.0,
                bestRubric = bestRubric
            )
        }
    }
}

data class ChecklistTask(
    val key: String,
    val badge: String,
    val title: String,
    val subtitle: String
)

object StartupPlaybookData {
    val weeklyTasks = listOf(
        ChecklistTask("mon_research", "ПН", "Исследовать 10 музыкальных аккаунтов", "Разобрать хуки, форматы споров и реакции аудитории в Threads"),
        ChecklistTask("tue_ideas", "ВТ", "Создать 3 идеи постов по рубрикам", "Выдержать баланс 40% эксперимент / 30% угадай / 20% конфликт / 10% проект"),
        ChecklistTask("wed_publish", "СР", "Опубликовать эксперимент в Threads", "Продаём любопытство, а не прямое знакомство; CTA на участие"),
        ChecklistTask("thu_engage", "ЧТ", "Отвечать в ветках и собирать участников", "Перевести отклики из комментариев в DM / Blend-сессию"),
        ChecklistTask("fri_result", "ПТ", "Опубликовать обезличенный результат", "Карточка Music Match Score, общие артисты и неожиданный трек"),
        ChecklistTask("sat_video", "СБ", "Сделать короткое видео из результата", "Адаптировать кейс недели для Reels / TikTok как охватный канал"),
        ChecklistTask("sun_kpi", "ВС", "Подвести KPI недели и удвоить лучший формат", "Сравнить участников на 1000 просмотров и Blend Completion Rate")
    )

    val launchComplianceTasks = listOf(
        ChecklistTask("lean_problem", "MVP", "Гипотеза сформулирована в 1 предложении", "Платформа музыкальной совместимости, где Blend — лишь входной инструмент"),
        ChecklistTask("lean_manual", "0 ₸", "Первые 30–50 участников собраны органически", "Без бюджета на рекламу и лишней разработки до подтверждения спроса"),
        ChecklistTask("kz_privacy", "РК", "Обезличивание данных участников", "Не публиковать имена, профили и контакты без явного согласия (Закон РК о ПД)"),
        ChecklistTask("kz_legal", "РК", "Проверить оферту и налоговый режим РК", "Подготовить правила участия и прием оплат перед платным запуском на 61–90 день"),
        ChecklistTask("own_algo", "IP", "Вести собственную базу наблюдений и скоринг", "Снизить риск зависимости от изменений алгоритмов или правил Spotify Blend")
    )
}
