package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ContentRubric
import com.example.data.model.Experiment
import com.example.data.model.MusicCompatibilityCalculator
import com.example.data.model.SocialPlatform
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.viewmodel.DataUiState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperimentsScreen(
    experimentsState: DataUiState<List<Experiment>>,
    openEditorTrigger: Int,
    onSaveExperiment: (Experiment, () -> Unit) -> Unit,
    onDeleteExperiment: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedRubricFilter by remember { mutableStateOf<ContentRubric?>(null) }
    var editingExperiment by remember { mutableStateOf<Experiment?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var deletingExperiment by remember { mutableStateOf<Experiment?>(null) }
    var lastHandledTrigger by remember { mutableIntStateOf(openEditorTrigger) }

    val experiments = (experimentsState as? DataUiState.Success)?.data.orEmpty()

    if (openEditorTrigger != lastHandledTrigger) {
        lastHandledTrigger = openEditorTrigger
        val nextCode = "#%03d".format(experiments.size + 1)
        editingExperiment = Experiment(code = nextCode)
        showEditorSheet = true
    }

    val filtered = remember(experiments, selectedRubricFilter) {
        if (selectedRubricFilter == null) experiments
        else experiments.filter { it.rubricEnum == selectedRubricFilter }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Header + Rubric filter bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "BLEND LAB · ЭКСПЕРИМЕНТЫ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Трекинг совместимости и KPI",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedRubricFilter == null,
                        onClick = { selectedRubricFilter = null },
                        label = { Text("Все (${experiments.size})") }
                    )
                    ContentRubric.entries.forEach { rubric ->
                        FilterChip(
                            selected = selectedRubricFilter == rubric,
                            onClick = {
                                selectedRubricFilter = if (selectedRubricFilter == rubric) null else rubric
                            },
                            label = { Text(rubric.shortLabelRu) }
                        )
                    }
                }
            }

            when (experimentsState) {
                is DataUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                is DataUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = experimentsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                is DataUiState.Success -> {
                    if (filtered.isEmpty()) {
                        EmptyExperimentsState(
                            hasAny = experiments.isNotEmpty(),
                            onCreateFirst = {
                                val nextCode = "#%03d".format(experiments.size + 1)
                                editingExperiment = Experiment(code = nextCode)
                                showEditorSheet = true
                            }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 92.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filtered, key = { it.id }) { exp ->
                                ExperimentCard(
                                    experiment = exp,
                                    onEdit = {
                                        editingExperiment = exp
                                        showEditorSheet = true
                                    },
                                    onDelete = { deletingExperiment = exp },
                                    onCopyForThreads = {
                                        val formatted = MusicCompatibilityCalculator.formatAnonymizedThreadsCard(exp)
                                        copyTextToClipboard(context, "Music Match ${exp.code}", formatted)
                                        onShowMessage("Обезличенная карточка ${exp.code} скопирована для Threads")
                                    },
                                    onShare = {
                                        val formatted = MusicCompatibilityCalculator.formatAnonymizedThreadsCard(exp)
                                        shareTextExternally(context, "Эксперимент ${exp.code}", formatted)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                val nextCode = "#%03d".format(experiments.size + 1)
                editingExperiment = Experiment(code = nextCode)
                showEditorSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_experiment_fab")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Добавить эксперимент"
            )
        }
    }

    if (showEditorSheet && editingExperiment != null) {
        ExperimentEditorSheet(
            initial = editingExperiment!!,
            onDismiss = { showEditorSheet = false },
            onSave = { updated ->
                onSaveExperiment(updated) {
                    showEditorSheet = false
                }
            }
        )
    }

    if (deletingExperiment != null) {
        val target = deletingExperiment!!
        AlertDialog(
            onDismissRequest = { deletingExperiment = null },
            title = { Text("Удалить эксперимент ${target.code}?") },
            text = { Text("Метрики воронки и расчет совместимости будут удалены из вашей облачной базы.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExperiment(target.id)
                        deletingExperiment = null
                    }
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingExperiment = null }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun EmptyExperimentsState(
    hasAny: Boolean,
    onCreateFirst: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = "Нет экспериментов",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (hasAny) "В этой рубрике пока нет записей" else "Запустите Эксперимент #001",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Рассчитайте Music Match Score по 7 факторам, зафиксируйте просмотры и участников из Threads — и получите готовую обезличенную карточку для публикации.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onCreateFirst,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("empty_create_experiment_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Создать эксперимент")
        }
    }
}

@Composable
private fun ExperimentCard(
    experiment: Experiment,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopyForThreads: () -> Unit,
    onShare: () -> Unit
) {
    val scoreColor = when {
        experiment.computedMatchScore >= 80 -> AcidEmerald
        experiment.computedMatchScore >= 60 -> StudioAmber
        else -> ElectricCoral
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("experiment_card_${experiment.code}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = experiment.code,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "${experiment.rubricEnum.shortLabelRu} · ${experiment.platformEnum.labelRu}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = experiment.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Match Score Pill
                Surface(
                    color = scoreColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${experiment.computedMatchScore}%",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = scoreColor
                        )
                        Text(
                            text = "MATCH",
                            style = MaterialTheme.typography.labelSmall,
                            color = scoreColor
                        )
                    }
                }
            }

            // Music highlights
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatChip("Spotify Blend", "${experiment.spotifyTasteMatch}%", Modifier.weight(1f))
                MiniStatChip("Общих арт.", "${experiment.sharedArtistsCount}", Modifier.weight(1f))
                MiniStatChip(
                    "Уч. / 1K",
                    String.format(Locale.US, "%.1f", experiment.participantsPerThousandViews),
                    Modifier.weight(1f)
                )
            }

            if (experiment.unexpectedMatch.isNotBlank() || experiment.recommendedTrack.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (experiment.unexpectedMatch.isNotBlank()) {
                            Text(
                                text = "Неожиданное совпадение: ${experiment.unexpectedMatch}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (experiment.recommendedTrack.isNotBlank()) {
                            Text(
                                text = "Обмен треком: ${experiment.recommendedTrack}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Funnel bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FunnelMicroMetric("Просм.", "${experiment.views}")
                FunnelMicroMetric("Участн.", "${experiment.participants}")
                FunnelMicroMetric("Blend", "${experiment.blendsCompleted}")
                FunnelMicroMetric("Репосты", "${experiment.shares}")
                FunnelMicroMetric("+Подп.", "${experiment.newFollowers}")
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCopyForThreads,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Копировать для Threads", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("В Threads", style = MaterialTheme.typography.labelLarge)
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Поделиться карточкой эксперимента",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Редактировать эксперимент",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Удалить эксперимент",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatChip(label: String, value: String, modifier: Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FunnelMicroMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExperimentEditorSheet(
    initial: Experiment,
    onDismiss: () -> Unit,
    onSave: (Experiment) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var code by remember { mutableStateOf(initial.code) }
    var title by remember { mutableStateOf(initial.title) }
    var rubric by remember { mutableStateOf(initial.rubricEnum) }
    var platform by remember { mutableStateOf(initial.platformEnum) }

    var spotifyTasteMatch by remember { mutableIntStateOf(initial.spotifyTasteMatch) }
    var genreSimilarity by remember { mutableIntStateOf(initial.genreSimilarity) }
    var artistOverlap by remember { mutableIntStateOf(initial.artistOverlap) }
    var listeningMood by remember { mutableIntStateOf(initial.listeningMood) }
    var newMusicAffinity by remember { mutableIntStateOf(initial.newMusicAffinity) }
    var eraPreference by remember { mutableIntStateOf(initial.eraPreference) }
    var tempoPreference by remember { mutableIntStateOf(initial.tempoPreference) }
    var discoveryBehavior by remember { mutableIntStateOf(initial.discoveryBehavior) }

    var sharedArtistsText by remember { mutableStateOf(if (initial.sharedArtistsCount > 0) initial.sharedArtistsCount.toString() else "") }
    var unexpectedMatch by remember { mutableStateOf(initial.unexpectedMatch) }
    var recommendedTrack by remember { mutableStateOf(initial.recommendedTrack) }
    var notes by remember { mutableStateOf(initial.notes) }

    var viewsText by remember { mutableStateOf(if (initial.views > 0) initial.views.toString() else "") }
    var likesText by remember { mutableStateOf(if (initial.likes > 0) initial.likes.toString() else "") }
    var commentsText by remember { mutableStateOf(if (initial.comments > 0) initial.comments.toString() else "") }
    var participantsText by remember { mutableStateOf(if (initial.participants > 0) initial.participants.toString() else "") }
    var blendsText by remember { mutableStateOf(if (initial.blendsCompleted > 0) initial.blendsCompleted.toString() else "") }
    var sharesText by remember { mutableStateOf(if (initial.shares > 0) initial.shares.toString() else "") }
    var followersText by remember { mutableStateOf(if (initial.newFollowers > 0) initial.newFollowers.toString() else "") }

    val computedScore = MusicCompatibilityCalculator.calculateScore(
        genreSimilarity = genreSimilarity,
        artistOverlap = artistOverlap,
        listeningMood = listeningMood,
        newMusicAffinity = newMusicAffinity,
        eraPreference = eraPreference,
        tempoPreference = tempoPreference,
        discoveryBehavior = discoveryBehavior
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial.id.isBlank()) "Новый эксперимент" else "Редактировать ${initial.code}",
                    style = MaterialTheme.typography.headlineSmall
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Score: $computedScore%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(20) },
                    label = { Text("Код") },
                    singleLine = true,
                    modifier = Modifier.weight(0.35f)
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("Название (обезличенно)") },
                    placeholder = { Text("Напр. Джаз vs Инди-рок") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.65f)
                        .testTag("experiment_title_input")
                )
            }

            // Rubric selector
            Text("Рубрика", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ContentRubric.entries.forEach { item ->
                    FilterChip(
                        selected = rubric == item,
                        onClick = { rubric = item },
                        label = { Text(item.shortLabelRu) }
                    )
                }
            }

            // Platform selector
            Text("Канал публикации", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SocialPlatform.entries.forEach { item ->
                    FilterChip(
                        selected = platform == item,
                        onClick = { platform = item },
                        label = { Text(item.labelRu) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Text(
                text = "Алгоритм Music Match (7 факторов · 0–100)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            FactorSlider("Spotify Blend Taste Match", spotifyTasteMatch, AcidEmerald) { spotifyTasteMatch = it }
            FactorSlider("Сходство жанров (20%)", genreSimilarity, AcidEmerald) { genreSimilarity = it }
            FactorSlider("Общие исполнители (20%)", artistOverlap, AcidEmerald) { artistOverlap = it }
            FactorSlider("Настроение прослушивания (15%)", listeningMood, StudioAmber) { listeningMood = it }
            FactorSlider("Тяга к новой музыке (15%)", newMusicAffinity, StudioAmber) { newMusicAffinity = it }
            FactorSlider("Эпоха / десятилетие (10%)", eraPreference, ElectricCoral) { eraPreference = it }
            FactorSlider("Темп / BPM (10%)", tempoPreference, ElectricCoral) { tempoPreference = it }
            FactorSlider("Стиль поиска треков (10%)", discoveryBehavior, ElectricCoral) { discoveryBehavior = it }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericField("Общих артистов", sharedArtistsText, Modifier.weight(1f)) { sharedArtistsText = it }
                OutlinedTextField(
                    value = unexpectedMatch,
                    onValueChange = { unexpectedMatch = it.take(160) },
                    label = { Text("Неожиданное совпадение") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
            }

            OutlinedTextField(
                value = recommendedTrack,
                onValueChange = { recommendedTrack = it.take(160) },
                label = { Text("Рекомендованный трек") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Text(
                text = "Таблица аналитики воронки",
                style = MaterialTheme.typography.titleMedium,
                color = StudioAmber
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericField("Просмотры", viewsText, Modifier.weight(1f)) { viewsText = it }
                NumericField("Лайки", likesText, Modifier.weight(1f)) { likesText = it }
                NumericField("Комм.", commentsText, Modifier.weight(1f)) { commentsText = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericField("Участники", participantsText, Modifier.weight(1f)) { participantsText = it }
                NumericField("Blend зав.", blendsText, Modifier.weight(1f)) { blendsText = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericField("Репосты", sharesText, Modifier.weight(1f)) { sharesText = it }
                NumericField("+Подписч.", followersText, Modifier.weight(1f)) { followersText = it }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(1000) },
                label = { Text("Выводы и инсайты") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val result = initial.copy(
                        code = code.trim().ifBlank { "#001" },
                        title = title.trim().ifBlank { "Эксперимент ${code.ifBlank { "#001" }}" },
                        rubric = rubric.name,
                        platform = platform.name,
                        spotifyTasteMatch = spotifyTasteMatch,
                        genreSimilarity = genreSimilarity,
                        artistOverlap = artistOverlap,
                        listeningMood = listeningMood,
                        newMusicAffinity = newMusicAffinity,
                        eraPreference = eraPreference,
                        tempoPreference = tempoPreference,
                        discoveryBehavior = discoveryBehavior,
                        computedMatchScore = computedScore,
                        sharedArtistsCount = sharedArtistsText.toIntOrNull()?.coerceIn(0, 500) ?: 0,
                        unexpectedMatch = unexpectedMatch.trim(),
                        recommendedTrack = recommendedTrack.trim(),
                        notes = notes.trim(),
                        views = viewsText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                        likes = likesText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                        comments = commentsText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                        participants = participantsText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                        blendsCompleted = blendsText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                        shares = sharesText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                        newFollowers = followersText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    )
                    onSave(result)
                },
                enabled = title.trim().isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_experiment_button")
            ) {
                Text("Сохранить в облако", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FactorSlider(
    label: String,
    value: Int,
    accent: Color,
    onValueChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "$value%",
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(0, 100)) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent
            )
        )
    }
}

@Composable
private fun NumericField(
    label: String,
    value: String,
    modifier: Modifier,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }.take(9)) },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

internal fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

internal fun shareTextExternally(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Поделиться через"))
}
