package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiEngineMode
import com.example.data.ai.GroundingSource
import com.example.data.model.ContentRubric
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioAmber
import com.example.ui.viewmodel.AiUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStudioScreen(
    selectedMode: AiEngineMode,
    aiState: AiUiState,
    experimentCount: Int,
    onSelectMode: (AiEngineMode) -> Unit,
    onSubmitQuery: (prompt: String, includeKpi: Boolean) -> Unit,
    onSaveToStudio: (title: String, body: String, rubric: ContentRubric) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var promptText by rememberSaveable { mutableStateOf("") }
    var includeLiveKpi by rememberSaveable { mutableStateOf(true) }

    val searchQuickPrompts = listOf(
        "Актуальные музыкальные тренды и виральные дискуссии в Threads сейчас",
        "Популярные артисты и музыкальные фестивали в Казахстане в ближайшие месяцы",
        "Новые возможности Spotify Blend и идеи виральных музыкальных челленджей",
        "Идеи B2B-коллабораций Music Match с кофейнями и брендами одежды в Алматы и Астане"
    )

    val thinkingQuickPrompts = listOf(
        "Сделай глубокий разбор моих KPI экспериментов и предложи, какой формат удвоить на следующей неделе",
        "Разработай контент-план для Threads на 30 дней по формуле 40/30/20/10 и напиши 4 сильных поста-хука",
        "Построй финансовую модель Music Match на 6 месяцев в ₸ (Premium Match + Music Match Night + B2B)",
        "Спроектируй собственный алгоритм Music Compatibility и воронку так, чтобы не зависеть от Spotify Blend",
        "Составь практический чеклист по персональным данным и безопасному запуску стартапа в Казахстане"
    )

    val quickPrompts = if (selectedMode == AiEngineMode.SEARCH_GROUNDING) {
        searchQuickPrompts
    } else {
        thinkingQuickPrompts
    }

    val accent = if (selectedMode == AiEngineMode.SEARCH_GROUNDING) AcidEmerald else ElectricCoral

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AI ШТАБ · GEMINI STUDIO",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
                Text(
                    text = "Тренды из Google и глубокая стратегия",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Dual Engine Mode Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EngineModeCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_mode_search_grounding"),
                    selected = selectedMode == AiEngineMode.SEARCH_GROUNDING,
                    accent = AcidEmerald,
                    icon = Icons.Filled.TravelExplore,
                    title = "Google Поиск",
                    subtitle = "gemini-4-hydrogen · свежие факты и тренды",
                    onClick = { onSelectMode(AiEngineMode.SEARCH_GROUNDING) }
                )
                EngineModeCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_mode_high_thinking"),
                    selected = selectedMode == AiEngineMode.HIGH_THINKING,
                    accent = ElectricCoral,
                    icon = Icons.Filled.Psychology,
                    title = "High Thinking",
                    subtitle = "gemini-4-carbon · глубокая аналитика",
                    onClick = { onSelectMode(AiEngineMode.HIGH_THINKING) }
                )
            }

            // Live Firestore KPI Context Toggle
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Прикрепить мои KPI из Firestore",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (experimentCount > 0) "Будут учтены $experimentCount экспериментов и конверсия воронки"
                            else "Передаст текущий контекст стартапа (День 1–3, бюджет 0 ₸)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = includeLiveKpi,
                        onCheckedChange = { includeLiveKpi = it },
                        modifier = Modifier.testTag("include_kpi_switch")
                    )
                }
            }

            // Quick founder prompts
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (selectedMode == AiEngineMode.SEARCH_GROUNDING) {
                        "Быстрый поиск трендов в Google"
                    } else {
                        "Сложные стратегические задачи (Thinking HIGH)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { preset ->
                        AssistChip(
                            onClick = {
                                promptText = preset
                                onSubmitQuery(preset, includeLiveKpi)
                            },
                            label = {
                                Text(
                                    text = preset.take(54) + if (preset.length > 54) "…" else "",
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            // Query Input + Run Button
            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                label = {
                    Text(
                        if (selectedMode == AiEngineMode.SEARCH_GROUNDING) {
                            "Спросите про тренды, артистов, Threads или события..."
                        } else {
                            "Поставьте сложную задачу стратегу-аналитику..."
                        }
                    )
                },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_prompt_input")
            )

            Button(
                onClick = { onSubmitQuery(promptText, includeLiveKpi) },
                enabled = promptText.isNotBlank() && aiState !is AiUiState.Loading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("ai_submit_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Запустить AI",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedMode == AiEngineMode.SEARCH_GROUNDING) {
                        "Найти с Google Search"
                    } else {
                        "Запустить глубокий анализ"
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            // Output Panel
            when (aiState) {
                is AiUiState.Idle -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Выберите режим и запустите запрос",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "• Режим «Google Поиск» подключает gemini-4-hydrogen с инструментом Google Search для свежих музыкальных и медиа-данных.\n• Режим «High Thinking» использует gemini-4-carbon с высоким уровнем рассуждения для KPI-разборов, контент-планов и финмоделей.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is AiUiState.Loading -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = accent,
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 3.dp
                            )
                            Column {
                                Text(
                                    text = if (aiState.mode == AiEngineMode.SEARCH_GROUNDING) {
                                        "Поиск актуальных данных в Google..."
                                    } else {
                                        "Глубокий стратегический анализ (High Thinking)..."
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = aiState.mode.badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is AiUiState.Streaming -> {
                    AiResponseCard(
                        mode = aiState.mode,
                        text = aiState.text,
                        sources = aiState.sources,
                        isStreaming = true,
                        onCopy = {
                            copyTextToClipboard(context, "Music Match AI", aiState.text)
                            onShowMessage("Ответ скопирован")
                        },
                        onSaveDraft = null,
                        onOpenSource = { url -> openExternalUrl(context, url) }
                    )
                }

                is AiUiState.Success -> {
                    AiResponseCard(
                        mode = aiState.mode,
                        text = aiState.text,
                        sources = aiState.sources,
                        isStreaming = false,
                        onCopy = {
                            copyTextToClipboard(context, "Music Match AI", aiState.text)
                            onShowMessage("Ответ скопирован")
                        },
                        onSaveDraft = {
                            onSaveToStudio(
                                aiState.prompt.take(100),
                                aiState.text,
                                ContentRubric.EXPERIMENT
                            )
                        },
                        onOpenSource = { url -> openExternalUrl(context, url) }
                    )
                }

                is AiUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Ошибка AI (${aiState.mode.labelRu})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EngineModeCard(
    modifier: Modifier,
    selected: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiResponseCard(
    mode: AiEngineMode,
    text: String,
    sources: List<GroundingSource>,
    isStreaming: Boolean,
    onCopy: () -> Unit,
    onSaveDraft: (() -> Unit)?,
    onOpenSource: (String) -> Unit
) {
    val badgeColor = if (mode == AiEngineMode.SEARCH_GROUNDING) AcidEmerald else ElectricCoral

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_response_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = mode.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (isStreaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = badgeColor,
                        strokeWidth = 2.dp
                    )
                }
            }

            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (sources.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Источники Google Search:",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioAmber
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sources.take(6).forEach { source ->
                            AssistChip(
                                onClick = { onOpenSource(source.uri) },
                                label = { Text(source.title.take(36), maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.OpenInNew,
                                        contentDescription = "Открыть источник",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            if (!isStreaming) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Копировать ответ", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Копировать")
                    }
                    if (onSaveDraft != null) {
                        Button(
                            onClick = onSaveDraft,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("save_ai_to_studio_button")
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = "Сохранить в студию", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("В студию")
                        }
                    }
                }
            }
        }
    }
}

private fun openExternalUrl(context: android.content.Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (_: Exception) {
        // Ignore invalid or unresolvable URIs safely
    }
}
