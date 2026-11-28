package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FunnelKpiSummary
import com.example.data.model.GrowthPlan
import com.example.data.model.PlanType
import com.example.data.model.StartupPlaybookData
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.MusicMatchViewModel
import java.util.Locale

@Composable
fun DashboardScreen(
    userDisplayName: String?,
    kpiSummary: FunnelKpiSummary,
    plansState: DataUiState<List<GrowthPlan>>,
    onToggleWeeklyTask: (String) -> Unit,
    onResetWeekly: () -> Unit,
    onUpdateStage: (Int, Long) -> Unit,
    onOpenNewExperiment: () -> Unit,
    onOpenAiStrategist: () -> Unit,
    onSignOut: () -> Unit
) {
    val plans = (plansState as? DataUiState.Success)?.data.orEmpty()
    val weeklyPlan = plans.firstOrNull { it.id == MusicMatchViewModel.WEEKLY_PLAN_ID }
    val roadmapPlan = plans.firstOrNull { it.id == MusicMatchViewModel.ROADMAP_PLAN_ID }
    val completedWeeklyKeys = weeklyPlan?.completedKeys.orEmpty().toSet()
    val activeStage = roadmapPlan?.activeStage ?: when {
        kpiSummary.totalParticipants >= 100 -> 3
        kpiSummary.totalParticipants >= 30 -> 2
        else -> 1
    }
    val targetRevenueKzt = roadmapPlan?.targetRevenueKzt ?: 300_000L

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Studio Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MUSIC MATCH · HQ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (!userDisplayName.isNullOrBlank()) "Студия, $userDisplayName" else "Студия основателя",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Logout,
                            contentDescription = "Выйти из аккаунта",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Editorial Hero Banner with North-Star KPI
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_wave_hero_1795895516858),
                        contentDescription = "Музыкальные волны воронки Music Match",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEE0B0D12),
                                        Color(0xBB0B0D12),
                                        Color(0x660B0D12)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ГЛАВНЫЙ KPI · УСИЛИЯ НА 1 MATCH",
                            style = MaterialTheme.typography.labelSmall,
                            color = AcidEmerald
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", kpiSummary.participantsPerThousandViews),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "участников / 1 000 просм.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Text(
                            text = if (kpiSummary.experimentCount == 0) {
                                "Цель 0–30 дней: 30–50 реальных участников при 0 ₸ на рекламу."
                            } else {
                                "Проведено экспериментов: ${kpiSummary.experimentCount} · Всего участников: ${kpiSummary.totalParticipants} · Ср. Match: ${kpiSummary.avgMatchScore}%"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Button(
                                onClick = onOpenNewExperiment,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("dashboard_add_experiment_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Новый эксперимент",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Эксперимент")
                            }
                            OutlinedButton(
                                onClick = onOpenAiStrategist,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AcidEmerald.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AcidEmerald),
                                modifier = Modifier.testTag("dashboard_ai_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "AI разбор",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI разбор")
                            }
                        }
                    }
                }
            }

            // Funnel Metrics Grid (2x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Аналитика воронки",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTileCard(
                            modifier = Modifier.weight(1f),
                            label = "Participation Rate",
                            value = String.format(Locale.US, "%.2f%%", kpiSummary.participationRatePercent),
                            caption = "${kpiSummary.totalParticipants} из ${kpiSummary.totalViews} просм.",
                            accent = AcidEmerald
                        )
                        KpiTileCard(
                            modifier = Modifier.weight(1f),
                            label = "Blend Completion",
                            value = String.format(Locale.US, "%.0f%%", kpiSummary.blendCompletionPercent),
                            caption = "${kpiSummary.totalBlendsCompleted} завершено",
                            accent = StudioAmber
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTileCard(
                            modifier = Modifier.weight(1f),
                            label = "Share Rate",
                            value = String.format(Locale.US, "%.2f%%", kpiSummary.shareRatePercent),
                            caption = "${kpiSummary.totalShares} репостов",
                            accent = ElectricCoral
                        )
                        KpiTileCard(
                            modifier = Modifier.weight(1f),
                            label = "Conv. to Follower",
                            value = String.format(Locale.US, "%.2f%%", kpiSummary.followerConversionPercent),
                            caption = "+${kpiSummary.totalFollowers} подписчиков",
                            accent = Color(0xFF60A5FA)
                        )
                    }
                }
            }

            // 90-Day Startup Ladder
            item {
                Startup90DayLadderCard(
                    totalParticipants = kpiSummary.totalParticipants,
                    activeStage = activeStage,
                    targetRevenueKzt = targetRevenueKzt,
                    onSelectStage = { stage -> onUpdateStage(stage, targetRevenueKzt) }
                )
            }

            // Weekly Sprint Checklist Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Ритм недели (Пн–Вс)",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Выполнено ${completedWeeklyKeys.size} из ${StartupPlaybookData.weeklyTasks.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onResetWeekly,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reset_weekly_sprint_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Сбросить недельный спринт",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (plansState is DataUiState.Loading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else {
                items(StartupPlaybookData.weeklyTasks, key = { it.key }) { task ->
                    val checked = completedWeeklyKeys.contains(task.key)
                    Surface(
                        color = if (checked) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToggleWeeklyTask(task.key) }
                            .testTag("weekly_task_${task.key}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (checked) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = task.badge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (checked) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = task.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (checked) "Выполнено" else "Не выполнено",
                                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun KpiTileCard(
    modifier: Modifier,
    label: String,
    value: String,
    caption: String,
    accent: Color
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Startup90DayLadderCard(
    totalParticipants: Long,
    activeStage: Int,
    targetRevenueKzt: Long,
    onSelectStage: (Int) -> Unit
) {
    val stageGoalParticipants = when (activeStage) {
        1 -> 50L
        2 -> 300L
        else -> 500L
    }
    val progress = (totalParticipants.toFloat() / stageGoalParticipants.toFloat()).coerceIn(0f, 1f)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Лестница роста 90 дней",
                        tint = StudioAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Лестница запуска 90 дней",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Этап $activeStage/3",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioAmber
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StagePill(
                    modifier = Modifier.weight(1f),
                    title = "0–30 дн.",
                    subtitle = "30–50 уч.",
                    selected = activeStage == 1,
                    onClick = { onSelectStage(1) }
                )
                StagePill(
                    modifier = Modifier.weight(1f),
                    title = "31–60 дн.",
                    subtitle = "100–300 уч.",
                    selected = activeStage == 2,
                    onClick = { onSelectStage(2) }
                )
                StagePill(
                    modifier = Modifier.weight(1f),
                    title = "61–90 дн.",
                    subtitle = "Первые ₸",
                    selected = activeStage == 3,
                    onClick = { onSelectStage(3) }
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = AcidEmerald,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Text(
                text = when (activeStage) {
                    1 -> "Фокус: проверить спрос органически (0 ₸ на рекламу), собрать $totalParticipants/$stageGoalParticipants участников."
                    2 -> "Фокус: масштабировать лучший формат рубрик в Threads/Reels, цель $totalParticipants/$stageGoalParticipants участников."
                    else -> "Фокус: запустить первую платную механику (Premium Match / Music Match Night / B2B), ориентир ${"%,d".format(targetRevenueKzt)} ₸/мес."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StagePill(
    modifier: Modifier,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = if (selected) BorderStroke(1.dp, StudioAmber) else null
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) StudioAmber else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
