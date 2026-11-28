package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.unit.dp
import com.example.data.model.ContentPost
import com.example.data.model.ContentRubric
import com.example.data.model.GrowthPlan
import com.example.data.model.PostStatus
import com.example.data.model.SocialPlatform
import com.example.data.model.StartupPlaybookData
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.MusicMatchViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentStudioScreen(
    postsState: DataUiState<List<ContentPost>>,
    plansState: DataUiState<List<GrowthPlan>>,
    onSavePost: (ContentPost, () -> Unit) -> Unit,
    onUpdatePostStatus: (ContentPost, PostStatus) -> Unit,
    onDeletePost: (String) -> Unit,
    onToggleComplianceTask: (String) -> Unit,
    onUpdateRevenueGoal: (Int, Long) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var activeSection by remember { mutableIntStateOf(0) } // 0 = Посты и рубрики, 1 = Монетизация и РК
    var editingPost by remember { mutableStateOf<ContentPost?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deletingPost by remember { mutableStateOf<ContentPost?>(null) }

    val posts = (postsState as? DataUiState.Success)?.data.orEmpty()
    val plans = (plansState as? DataUiState.Success)?.data.orEmpty()
    val roadmapPlan = plans.firstOrNull { it.id == MusicMatchViewModel.ROADMAP_PLAN_ID }
    val completedCompliance = roadmapPlan?.completedKeys.orEmpty().toSet()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "КОНТЕНТ-СТУДИЯ · БИЗНЕС",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Рубрики 40/30/20/10 и выручка",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            TabRow(
                selectedTabIndex = activeSection,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = activeSection == 0,
                    onClick = { activeSection = 0 },
                    text = { Text("Контент (${posts.size})") },
                    modifier = Modifier.testTag("content_tab_posts")
                )
                Tab(
                    selected = activeSection == 1,
                    onClick = { activeSection = 1 },
                    text = { Text("Монетизация и РК") },
                    modifier = Modifier.testTag("content_tab_monetization")
                )
            }

            if (activeSection == 0) {
                PostsSection(
                    postsState = postsState,
                    posts = posts,
                    onEdit = {
                        editingPost = it
                        showEditor = true
                    },
                    onDelete = { deletingPost = it },
                    onCycleStatus = { post ->
                        val next = when (post.statusEnum) {
                            PostStatus.IDEA -> PostStatus.DRAFT
                            PostStatus.DRAFT -> PostStatus.PUBLISHED
                            PostStatus.PUBLISHED -> PostStatus.IDEA
                        }
                        onUpdatePostStatus(post, next)
                    },
                    onCopy = { post ->
                        copyTextToClipboard(context, post.title, "${post.title}\n\n${post.body}")
                        onShowMessage("Текст поста скопирован")
                    },
                    onShare = { post ->
                        shareTextExternally(context, post.title, "${post.title}\n\n${post.body}")
                    },
                    onCreateNew = { rubric ->
                        editingPost = ContentPost(rubric = rubric.name)
                        showEditor = true
                    }
                )
            } else {
                MonetizationAndLegalSection(
                    activeStage = roadmapPlan?.activeStage ?: 1,
                    savedRevenueKzt = roadmapPlan?.targetRevenueKzt ?: 300_000L,
                    completedCompliance = completedCompliance,
                    onToggleCompliance = onToggleComplianceTask,
                    onSaveRevenueGoal = onUpdateRevenueGoal
                )
            }
        }

        if (activeSection == 0) {
            FloatingActionButton(
                onClick = {
                    editingPost = ContentPost()
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("add_post_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Создать пост")
            }
        }
    }

    if (showEditor && editingPost != null) {
        PostEditorSheet(
            initial = editingPost!!,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                onSavePost(updated) { showEditor = false }
            }
        )
    }

    if (deletingPost != null) {
        val target = deletingPost!!
        AlertDialog(
            onDismissRequest = { deletingPost = null },
            title = { Text("Удалить материал?") },
            text = { Text("«${target.title}» будет удален из вашей Контент-студии.") },
            confirmButton = {
                Button(onClick = {
                    onDeletePost(target.id)
                    deletingPost = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { deletingPost = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun PostsSection(
    postsState: DataUiState<List<ContentPost>>,
    posts: List<ContentPost>,
    onEdit: (ContentPost) -> Unit,
    onDelete: (ContentPost) -> Unit,
    onCycleStatus: (ContentPost) -> Unit,
    onCopy: (ContentPost) -> Unit,
    onShare: (ContentPost) -> Unit,
    onCreateNew: (ContentRubric) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 40/30/20/10 Balance Card
        item {
            RubricMixCard(posts = posts, onPickRubric = onCreateNew)
        }

        when (postsState) {
            is DataUiState.Loading -> {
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
            }

            is DataUiState.Error -> {
                item {
                    Text(
                        text = postsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is DataUiState.Success -> {
                if (posts.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Черновиков пока нет",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Нажмите на любую рубрику выше, кнопку «+» или сгенерируйте серию постов в «AI Штабе» и сохраните их сюда в 1 клик.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(posts, key = { it.id }) { post ->
                        ContentPostCard(
                            post = post,
                            onEdit = { onEdit(post) },
                            onDelete = { onDelete(post) },
                            onCycleStatus = { onCycleStatus(post) },
                            onCopy = { onCopy(post) },
                            onShare = { onShare(post) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RubricMixCard(
    posts: List<ContentPost>,
    onPickRubric: (ContentRubric) -> Unit
) {
    val total = posts.size.coerceAtLeast(1)
    val rubricColors = mapOf(
        ContentRubric.EXPERIMENT to AcidEmerald,
        ContentRubric.GUESS_PERSON to StudioAmber,
        ContentRubric.CONFLICT to ElectricCoral,
        ContentRubric.TWIN_PROJECT to Color(0xFF60A5FA)
    )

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
            Text(
                text = "Баланс рубрик (цель 40 / 30 / 20 / 10)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Segmented target vs actual bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ContentRubric.entries.forEach { rubric ->
                    val count = posts.count { it.rubricEnum == rubric }
                    val weight = if (posts.isEmpty()) rubric.targetSharePercent.toFloat() else count.coerceAtLeast(1).toFloat()
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxSize()
                            .background(rubricColors[rubric] ?: AcidEmerald)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ContentRubric.entries.forEach { rubric ->
                    val count = posts.count { it.rubricEnum == rubric }
                    val actualPct = if (posts.isEmpty()) 0 else ((count * 100f) / total).roundToInt()
                    val color = rubricColors[rubric] ?: AcidEmerald
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPickRubric(rubric) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(color)
                            )
                            Column {
                                Text(
                                    text = rubric.titleRu,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = rubric.hintRu,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = "$actualPct% / ${rubric.targetSharePercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = color
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContentPostCard(
    post: ContentPost,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCycleStatus: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val statusColor = when (post.statusEnum) {
        PostStatus.PUBLISHED -> AcidEmerald
        PostStatus.DRAFT -> StudioAmber
        PostStatus.IDEA -> Color(0xFF60A5FA)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${post.rubricEnum.shortLabelRu} · ${post.platformEnum.labelRu}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCycleStatus)
                ) {
                    Text(
                        text = post.statusEnum.labelRu,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = post.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 5
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onCopy,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Копировать пост", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Копировать")
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Share, contentDescription = "Поделиться постом", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Редактировать пост", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "Удалить пост", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MonetizationAndLegalSection(
    activeStage: Int,
    savedRevenueKzt: Long,
    completedCompliance: Set<String>,
    onToggleCompliance: (String) -> Unit,
    onSaveRevenueGoal: (Int, Long) -> Unit
) {
    var premiumMembers by remember { mutableIntStateOf(20) }
    var eventTickets by remember { mutableIntStateOf(25) }
    var b2bClients by remember { mutableIntStateOf(1) }

    val premiumRevenue = premiumMembers * 5_000L
    val eventRevenue = eventTickets * 8_000L
    val b2bRevenue = b2bClients * 120_000L
    val totalProjectedKzt = premiumRevenue + eventRevenue + b2bRevenue

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.MonetizationOn, contentDescription = "Калькулятор выручки", tint = StudioAmber)
                        Text(
                            text = "Калькулятор монетизации (₸/мес)",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Text(
                        text = "${"%,d".format(totalProjectedKzt)} ₸",
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = StudioAmber
                    )
                    Text(
                        text = "Сохраненная цель этапа: ${"%,d".format(savedRevenueKzt)} ₸/мес",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    RevenueSliderRow(
                        title = "1. Premium Match (5 000 ₸ / подбор)",
                        countLabel = "$premiumMembers клиентов · ${"%,d".format(premiumRevenue)} ₸",
                        value = premiumMembers.toFloat(),
                        range = 0f..150f
                    ) { premiumMembers = it.roundToInt() }

                    RevenueSliderRow(
                        title = "2. Music Match Night (8 000 ₸ / билет)",
                        countLabel = "$eventTickets билетов · ${"%,d".format(eventRevenue)} ₸",
                        value = eventTickets.toFloat(),
                        range = 0f..200f
                    ) { eventTickets = it.roundToInt() }

                    RevenueSliderRow(
                        title = "3. B2B: кафе, бренды, фестивали (120 000 ₸)",
                        countLabel = "$b2bClients контрактов · ${"%,d".format(b2bRevenue)} ₸",
                        value = b2bClients.toFloat(),
                        range = 0f..10f
                    ) { b2bClients = it.roundToInt() }

                    Button(
                        onClick = { onSaveRevenueGoal(activeStage, totalProjectedKzt) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_revenue_goal_button")
                    ) {
                        Text("Зафиксировать цель в плане роста")
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = "Чеклист запуска", tint = AcidEmerald)
                Text(
                    text = "Lean-запуск и требования РК",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        items(StartupPlaybookData.launchComplianceTasks, key = { it.key }) { task ->
            val checked = completedCompliance.contains(task.key)
            Surface(
                color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onToggleCompliance(task.key) }
                    .testTag("compliance_task_${task.key}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = task.badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = AcidEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium)
                        Text(task.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(
                        imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (checked) "Выполнено" else "Не выполнено",
                        tint = if (checked) AcidEmerald else MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RevenueSliderRow(
    title: String,
    countLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostEditorSheet(
    initial: ContentPost,
    onDismiss: () -> Unit,
    onSave: (ContentPost) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initial.title) }
    var body by remember { mutableStateOf(initial.body) }
    var rubric by remember { mutableStateOf(initial.rubricEnum) }
    var platform by remember {
        mutableStateOf(
            if (initial.platformEnum == SocialPlatform.OFFLINE) SocialPlatform.THREADS else initial.platformEnum
        )
    }
    var status by remember { mutableStateOf(initial.statusEnum) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial.id.isBlank()) "Новый пост в студию" else "Редактировать пост",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(140) },
                label = { Text("Хук / заголовок") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_title_input")
            )

            OutlinedTextField(
                value = body,
                onValueChange = { body = it.take(4000) },
                label = { Text("Текст поста (без личных данных участников)") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_body_input")
            )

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

            Text("Платформа", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    SocialPlatform.THREADS,
                    SocialPlatform.INSTAGRAM,
                    SocialPlatform.TIKTOK,
                    SocialPlatform.TELEGRAM
                ).forEach { item ->
                    FilterChip(
                        selected = platform == item,
                        onClick = { platform = item },
                        label = { Text(item.labelRu) }
                    )
                }
            }

            Text("Статус", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PostStatus.entries.forEach { item ->
                    FilterChip(
                        selected = status == item,
                        onClick = { status = item },
                        label = { Text(item.labelRu) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            body = body.trim(),
                            rubric = rubric.name,
                            platform = platform.name,
                            status = status.name
                        )
                    )
                },
                enabled = title.trim().isNotEmpty() && body.trim().isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_post_button")
            ) {
                Text("Сохранить материал", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
