package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.data.PracticeMode
import com.example.ui.GateViewModel
import com.example.ui.screens.*
import com.example.ui.theme.GateEceTheme
import com.example.ui.theme.LocalGateColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.auto(Color.Transparent.toArgb(), Color.Transparent.toArgb())
        )
        setContent {
            GateEceApp()
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GateEceApp(vm: GateViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val isDark = state.storage.theme == "dark"
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        vm.clearToast()
    }

    // Back handler returns secondary tabs to Dashboard
    BackHandler(enabled = state.activeTab != AppTab.DASHBOARD) {
        vm.navigateToTab(AppTab.DASHBOARD)
    }

    GateEceTheme(darkTheme = isDark) {
        val sem = LocalGateColors.current
        if (state.isLoading) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.loading_bank_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.loading_bank_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.mutedText
                    )
                }
            }
            return@GateEceTheme
        }

        if (state.loadError != null) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = sem.danger, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Unable to load question bank", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(state.loadError.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = sem.mutedText)
                }
            }
            return@GateEceTheme
        }

        val allNavItems = remember {
            listOf(
                NavItem(AppTab.DASHBOARD, "Dashboard", Icons.Default.Dashboard),
                NavItem(AppTab.PRACTICE, "Practice", Icons.AutoMirrored.Filled.MenuBook),
                NavItem(AppTab.LEARNING, "Learn", Icons.Default.Explore),
                NavItem(AppTab.FORMULAS, "Formulas", Icons.Default.Functions),
                NavItem(AppTab.REVISION, "Revision", Icons.Default.Refresh),
                NavItem(AppTab.ANALYTICS, "Analytics", Icons.Default.BarChart),
                NavItem(AppTab.PLANNER, "Planner", Icons.Default.CalendarToday)
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                actions = {
                                    IconButton(
                                        onClick = { vm.toggleTheme() },
                                        modifier = Modifier.testTag("theme_toggle_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                            contentDescription = stringResource(R.string.cd_toggle_theme),
                                            tint = if (isDark) sem.warning else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (state.activeTab != AppTab.PRACTICE) {
                                        Button(
                                            onClick = { vm.startMode(PracticeMode.NORMAL) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .padding(end = 8.dp)
                                                .heightIn(min = 48.dp)
                                                .testTag("header_start_practice_button")
                                        ) {
                                            Text(
                                                text = "Practice",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            )

                            // Compact scrollable top tab strip on phones with direct access to all 7 sections
                            if (!useRail) {
                                HorizontalDivider(color = sem.subtleBorder)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("top_nav_strip"),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    allNavItems.forEach { item ->
                                        val selected = state.activeTab == item.tab
                                        Surface(
                                            onClick = { vm.navigateToTab(item.tab) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primary else sem.surfaceMuted,
                                            border = if (selected) null else BorderStroke(1.dp, sem.subtleBorder),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("nav_${item.tab.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = null,
                                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = item.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = sem.subtleBorder)
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            allNavItems.forEach { item ->
                                NavigationRailItem(
                                    selected = state.activeTab == item.tab,
                                    onClick = { vm.navigateToTab(item.tab) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1) },
                                    modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}")
                                )
                            }
                        }
                        VerticalDivider(color = sem.subtleBorder)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 960.dp)
                                .align(Alignment.TopCenter)
                        ) {
                            when (state.activeTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    state = state,
                                    questionsById = vm.questionsById,
                                    onStartMode = { mode, domain, topic -> vm.startMode(mode, domain, topic) },
                                    onJumpToQuestion = vm::jumpToQuestion,
                                    onNavigateTab = vm::navigateToTab
                                )
                                AppTab.PRACTICE -> PracticeScreen(
                                    state = state,
                                    onSelectMode = { vm.startMode(it) },
                                    onUpdateFilters = vm::updateFilters,
                                    onResetFilters = vm::resetFilters,
                                    onShuffle = vm::shuffleFiltered,
                                    onResetAllProgress = vm::resetAllProgress,
                                    onSetIndex = vm::setCurrentIndex,
                                    onNext = vm::nextQuestion,
                                    onPrev = vm::prevQuestion,
                                    onAnswer = vm::answerQuestion,
                                    onReveal = vm::revealAnswer,
                                    onClearSingle = vm::clearSingleQuestion,
                                    onToggleBookmark = vm::toggleBookmark,
                                    onSaveNote = vm::saveNote,
                                    onSubmitReport = vm::submitReport,
                                    onToggleInList = vm::toggleQuestionInList,
                                    onUpdateExamSetup = vm::updateExamSetup,
                                    onStartExam = vm::startExam,
                                    onSelectExamOption = vm::selectExamOption,
                                    onToggleExamMark = vm::toggleExamMarkReview,
                                    onSetExamIndex = vm::setExamIndex,
                                    onSetExamStatus = vm::setExamStatus,
                                    onFinishExam = vm::finishExam
                                )
                                AppTab.LEARNING -> LearningCentreScreen(
                                    analytics = state.analytics,
                                    onStartTopicPractice = { topic, domain ->
                                        vm.startMode(PracticeMode.TOPIC, domain, topic)
                                    },
                                    onOpenFormulasForTopic = vm::openFormulasForTopic
                                )
                                AppTab.FORMULAS -> FormulaLibraryScreen(
                                    formulas = state.formulas,
                                    savedFormulaIds = state.storage.savedFormulas,
                                    initialTopicFilter = state.formulaInitialTopic,
                                    onConsumeInitialTopic = vm::clearFormulaInitialTopic,
                                    onToggleSaveFormula = vm::toggleSaveFormula,
                                    onPracticeTopic = { topic -> vm.startMode(PracticeMode.TOPIC, null, topic) },
                                    onJumpToQuestion = vm::jumpToQuestion
                                )
                                AppTab.REVISION -> RevisionCentreScreen(
                                    allQuestions = vm.allQuestions,
                                    questionsById = vm.questionsById,
                                    storage = state.storage,
                                    onJumpToQuestion = vm::jumpToQuestion,
                                    onLaunchRevisionFilter = vm::launchRevisionFilter,
                                    onCreateList = vm::createCustomList,
                                    onDeleteList = vm::deleteCustomList,
                                    onIncrementRevisionSession = vm::incrementRevisionSession
                                )
                                AppTab.ANALYTICS -> AnalyticsScreen(
                                    analytics = state.analytics,
                                    storage = state.storage,
                                    questionsById = vm.questionsById,
                                    onStartMode = { mode, domain, topic -> vm.startMode(mode, domain, topic) },
                                    onJumpToQuestion = vm::jumpToQuestion
                                )
                                AppTab.PLANNER -> StudyPlannerScreen(
                                    studyPlan = state.storage.studyPlan,
                                    audit = state.audit,
                                    reports = state.storage.reports,
                                    todayAnsweredCount = state.todayAnsweredCount,
                                    onUpdateStudyPlan = vm::updateStudyPlan,
                                    onExportJson = vm::exportBackupJson,
                                    onImportJson = vm::importBackupJson,
                                    onJumpToQuestion = vm::jumpToQuestion,
                                    onStartTopicPractice = { topic -> vm.startMode(PracticeMode.TOPIC, null, topic) },
                                    onShowToast = vm::showToast
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
