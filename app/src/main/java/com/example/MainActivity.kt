package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.AiEngineMode
import com.example.data.ai.MusicMatchAiRepository
import com.example.data.model.PlanType
import com.example.data.repository.MusicMatchRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutGoogle
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ContentStudioScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExperimentsScreen
import com.example.ui.theme.MusicMatchTheme
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.MusicMatchViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class StudioDestination(
    val labelRu: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("Обзор", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_dashboard"),
    EXPERIMENTS("Blend Lab", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_experiments"),
    CONTENT("Студия", Icons.Filled.EditNote, Icons.Outlined.EditNote, "nav_content"),
    AI_HQ("AI Штаб", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_hq")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            MusicMatchTheme(darkTheme = true) {
                AppNavigation()
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener drives navigation */ })
    } else {
        key(user.uid) {
            MusicMatchShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName
            )
        }
    }
}

@Composable
private fun MusicMatchShell(
    currentUserId: String,
    userDisplayName: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MusicMatchViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MusicMatchViewModel(
                    repository = MusicMatchRepository(db),
                    aiRepository = MusicMatchAiRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val experimentsState by viewModel.experimentsState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val plansState by viewModel.plansState.collectAsStateWithLifecycle()
    val kpiSummary by viewModel.kpiSummary.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val selectedAiMode by viewModel.selectedAiMode.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(StudioDestination.DASHBOARD) }
    var openExperimentEditorTrigger by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Return to Dashboard on system back press from secondary tabs
    BackHandler(enabled = currentTab != StudioDestination.DASHBOARD) {
        currentTab = StudioDestination.DASHBOARD
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        StudioDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelRu
                                    )
                                },
                                label = { Text(dest.labelRu, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        StudioDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelRu
                                    )
                                },
                                label = { Text(dest.labelRu, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        StudioDestination.DASHBOARD -> {
                            DashboardScreen(
                                userDisplayName = userDisplayName,
                                kpiSummary = kpiSummary,
                                plansState = plansState,
                                onToggleWeeklyTask = { taskKey ->
                                    viewModel.toggleChecklistTask(
                                        planId = MusicMatchViewModel.WEEKLY_PLAN_ID,
                                        planType = PlanType.WEEKLY,
                                        taskKey = taskKey
                                    )
                                },
                                onResetWeekly = { viewModel.resetWeeklyChecklist() },
                                onUpdateStage = { stage, revenue ->
                                    viewModel.updateStageAndRevenue(stage, revenue)
                                },
                                onOpenNewExperiment = {
                                    currentTab = StudioDestination.EXPERIMENTS
                                    openExperimentEditorTrigger++
                                },
                                onOpenAiStrategist = {
                                    viewModel.selectAiMode(AiEngineMode.HIGH_THINKING)
                                    currentTab = StudioDestination.AI_HQ
                                },
                                onSignOut = {
                                    signOutGoogle(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                }
                            )
                        }

                        StudioDestination.EXPERIMENTS -> {
                            ExperimentsScreen(
                                experimentsState = experimentsState,
                                openEditorTrigger = openExperimentEditorTrigger,
                                onSaveExperiment = { exp, onSaved ->
                                    viewModel.saveExperiment(exp, onSaved)
                                },
                                onDeleteExperiment = { id ->
                                    viewModel.deleteExperiment(id)
                                },
                                onShowMessage = { msg ->
                                    viewModel.savePostMessageFallback(snackbarHostState, scope, msg)
                                }
                            )
                        }

                        StudioDestination.CONTENT -> {
                            ContentStudioScreen(
                                postsState = postsState,
                                plansState = plansState,
                                onSavePost = { post, onSaved ->
                                    viewModel.savePost(post, onSaved)
                                },
                                onUpdatePostStatus = { post, status ->
                                    viewModel.updatePostStatus(post, status)
                                },
                                onDeletePost = { id ->
                                    viewModel.deletePost(id)
                                },
                                onToggleComplianceTask = { key ->
                                    viewModel.toggleChecklistTask(
                                        planId = MusicMatchViewModel.ROADMAP_PLAN_ID,
                                        planType = PlanType.ROADMAP,
                                        taskKey = key
                                    )
                                },
                                onUpdateRevenueGoal = { stage, revenue ->
                                    viewModel.updateStageAndRevenue(stage, revenue)
                                },
                                onShowMessage = { msg ->
                                    viewModel.savePostMessageFallback(snackbarHostState, scope, msg)
                                }
                            )
                        }

                        StudioDestination.AI_HQ -> {
                            val expCount = (experimentsState as? DataUiState.Success)?.data?.size ?: 0
                            AiStudioScreen(
                                selectedMode = selectedAiMode,
                                aiState = aiState,
                                experimentCount = expCount,
                                onSelectMode = { viewModel.selectAiMode(it) },
                                onSubmitQuery = { prompt, includeKpi ->
                                    viewModel.runAiQuery(prompt, includeKpi)
                                },
                                onSaveToStudio = { title, body, rubric ->
                                    viewModel.saveAiResultToContentStudio(title, body, rubric)
                                },
                                onShowMessage = { msg ->
                                    viewModel.savePostMessageFallback(snackbarHostState, scope, msg)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun MusicMatchViewModel.savePostMessageFallback(
    snackbarHostState: SnackbarHostState,
    scope: kotlinx.coroutines.CoroutineScope,
    message: String
) {
    scope.launch {
        snackbarHostState.showSnackbar(message)
    }
}
