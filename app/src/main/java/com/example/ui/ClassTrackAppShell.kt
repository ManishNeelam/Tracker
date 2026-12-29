package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NavDestination
import com.example.ui.components.ClassTrackLogoMark
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.screens.AssessmentsScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LabsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.LocalSemanticColors
import kotlinx.coroutines.launch

@Composable
fun ClassTrackRoot(
    uiState: ClassTrackUiState,
    viewModel: ClassTrackViewModel,
) {
    if (!uiState.isHydrated) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ClassTrackLogoMark(size = 56.dp)
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        return
    }

    // Protected route wrapper: gate all academic modules behind Auth OR Demo/Local Mode
    if (!uiState.isAuthenticated) {
        AuthScreen(
            uiState = uiState,
            onSwitchMode = viewModel::switchAuthMode,
            onSignIn = viewModel::signIn,
            onSignUp = viewModel::signUp,
            onResetPassword = viewModel::resetPassword,
            onEnterDemoMode = viewModel::enterDemoMode,
            onToggleTheme = viewModel::toggleDarkMode,
            onSaveSupabaseConfig = viewModel::saveCustomSupabaseConfig,
            onClearSupabaseConfig = viewModel::clearCustomSupabaseConfig,
        )
    } else {
        AuthenticatedAppShell(uiState = uiState, viewModel = viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppShell(
    uiState: ClassTrackUiState,
    viewModel: ClassTrackViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Handle Android back button: return secondary screens back to Dashboard
    BackHandler(enabled = uiState.currentDestination != NavDestination.DASHBOARD) {
        viewModel.navigateTo(NavDestination.DASHBOARD)
    }

    LaunchedEffect(uiState.statusToastMessage) {
        val msg = uiState.statusToastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusToast()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 720.dp

        if (isWideScreen) {
            val sidebarWidth by animateDpAsState(
                targetValue = if (uiState.isSidebarCollapsed) 82.dp else 258.dp,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
                label = "sidebar_width",
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                Surface(
                    modifier = Modifier
                        .width(sidebarWidth)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    SidebarContent(
                        uiState = uiState,
                        collapsed = uiState.isSidebarCollapsed,
                        onSelectDestination = { viewModel.navigateTo(it) },
                        onToggleCollapse = viewModel::toggleSidebarCollapsed,
                        onToggleTheme = viewModel::toggleDarkMode,
                        onSignOut = viewModel::signOut,
                    )
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        ClassTrackTopBar(
                            uiState = uiState,
                            showMenuButton = false,
                            onOpenMenu = {},
                            onToggleTheme = viewModel::toggleDarkMode,
                            onOpenSettings = { viewModel.navigateTo(NavDestination.SETTINGS) },
                        )
                    },
                ) { innerPadding ->
                    ScreenHost(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(292.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        SidebarContent(
                            uiState = uiState,
                            collapsed = false,
                            showCollapseToggle = false,
                            onSelectDestination = { dest ->
                                viewModel.navigateTo(dest)
                                scope.launch { drawerState.close() }
                            },
                            onToggleCollapse = {},
                            onToggleTheme = viewModel::toggleDarkMode,
                            onSignOut = {
                                scope.launch { drawerState.close() }
                                viewModel.signOut()
                            },
                        )
                    }
                },
            ) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        ClassTrackTopBar(
                            uiState = uiState,
                            showMenuButton = true,
                            onOpenMenu = { scope.launch { drawerState.open() } },
                            onToggleTheme = viewModel::toggleDarkMode,
                            onOpenSettings = { viewModel.navigateTo(NavDestination.SETTINGS) },
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            NavDestination.entries.filter { it.showInBottomBar }.forEach { dest ->
                                val selected = uiState.currentDestination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.shortLabelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    modifier = Modifier.testTag("bottom_${dest.testTag}"),
                                )
                            }
                            NavigationBarItem(
                                selected = !uiState.currentDestination.showInBottomBar,
                                onClick = { scope.launch { drawerState.open() } },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = stringResource(R.string.menu_open),
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_more), maxLines = 1) },
                                modifier = Modifier.testTag("bottom_nav_more"),
                            )
                        }
                    },
                ) { innerPadding ->
                    ScreenHost(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClassTrackTopBar(
    uiState: ClassTrackUiState,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        navigationIcon = {
            if (showMenuButton) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("open_drawer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = stringResource(R.string.menu_open),
                    )
                }
            }
        },
        title = {
            Column {
                Text(
                    text = stringResource(uiState.currentDestination.labelRes),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = uiState.profile.semesterLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        actions = {
            if (uiState.isDemoMode) {
                StatusPill(
                    text = "DEMO",
                    containerColor = semantic.warningContainer,
                    contentColor = semantic.onWarningContainer,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("topbar_theme_toggle"),
            ) {
                Icon(
                    imageVector = if (uiState.isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = if (uiState.isDarkMode) {
                        stringResource(R.string.theme_toggle_light)
                    } else {
                        stringResource(R.string.theme_toggle_dark)
                    },
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .testTag("topbar_profile_button"),
            ) {
                StudentAvatar(size = 32.dp)
            }
        },
    )
}

@Composable
private fun SidebarContent(
    uiState: ClassTrackUiState,
    collapsed: Boolean,
    showCollapseToggle: Boolean = true,
    onSelectDestination: (NavDestination) -> Unit,
    onToggleCollapse: () -> Unit,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
) {
    val semantic = LocalSemanticColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (collapsed) 10.dp else 14.dp, vertical = 14.dp),
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start,
        ) {
            ClassTrackLogoMark(size = 36.dp)
            if (!collapsed) {
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = "Academic Tracker",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }

        if (showCollapseToggle) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = if (collapsed) Alignment.Center else Alignment.CenterEnd,
            ) {
                IconButton(
                    onClick = onToggleCollapse,
                    modifier = Modifier.testTag("sidebar_collapse_toggle"),
                ) {
                    Icon(
                        imageVector = if (collapsed) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                        contentDescription = if (collapsed) {
                            stringResource(R.string.sidebar_expand)
                        } else {
                            stringResource(R.string.sidebar_collapse)
                        },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        // All 7 Menu Items
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            NavDestination.entries.forEach { dest ->
                val selected = uiState.currentDestination == dest
                val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .clickable { onSelectDestination(dest) }
                        .padding(horizontal = if (collapsed) 0.dp else 12.dp)
                        .testTag("sidebar_${dest.testTag}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start,
                ) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(dest.labelRes),
                        tint = fg,
                        modifier = Modifier.size(22.dp),
                    )
                    if (!collapsed) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(dest.labelRes),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (dest == NavDestination.ATTENDANCE && uiState.atRiskSubjectsCount > 0) {
                            StatusPill(
                                text = "${uiState.atRiskSubjectsCount}",
                                containerColor = semantic.dangerContainer,
                                contentColor = semantic.onDangerContainer,
                            )
                        } else if (dest == NavDestination.ASSESSMENTS && uiState.pendingAssignmentsCount > 0) {
                            StatusPill(
                                text = "${uiState.pendingAssignmentsCount}",
                                containerColor = semantic.warningContainer,
                                contentColor = semantic.onWarningContainer,
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        // Theme Mode quick row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onToggleTheme() }
                .padding(horizontal = if (collapsed) 0.dp else 12.dp)
                .testTag("sidebar_theme_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start,
        ) {
            Icon(
                imageVector = if (uiState.isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = if (uiState.isDarkMode) "Light mode" else "Dark mode",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            if (!collapsed) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (uiState.isDarkMode) "Light Mode" else "Dark Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Profile footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .padding(if (collapsed) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start,
        ) {
            StudentAvatar(size = 36.dp)
            if (!collapsed) {
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.profile.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (uiState.isDemoMode) "Local Demo Mode" else uiState.profile.email,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sidebar_signout_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.auth_sign_out),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenHost(
    uiState: ClassTrackUiState,
    viewModel: ClassTrackViewModel,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = uiState.currentDestination,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "screen_host",
        modifier = modifier,
    ) { destination ->
        when (destination) {
            NavDestination.DASHBOARD -> DashboardScreen(
                uiState = uiState,
                onNavigate = viewModel::navigateTo,
                onUpdateDailyAttendance = viewModel::updateDailyAttendance,
                onToggleDailyNotes = viewModel::toggleDailyNotes,
                onToggleDailyAssignment = viewModel::toggleDailyAssignment,
                onToggleDailyClasswork = viewModel::toggleDailyClasswork,
                onAddExtraProxy = viewModel::addExtraProxyClassForToday,
                onRemoveExtraProxy = viewModel::removeExtraProxyClass,
            )
            NavDestination.TIMETABLE -> TimetableScreen(
                uiState = uiState,
                onSelectDay = viewModel::selectDay,
                onMarkAttendance = { subjectId, present ->
                    viewModel.logSubjectAttendance(
                        subjectId,
                        if (present) com.example.data.DailyAttendanceStatus.ATTENDED else com.example.data.DailyAttendanceStatus.ABSENT,
                    )
                },
                onSaveSubject = viewModel::saveSubject,
                onDeleteSubject = viewModel::deleteSubject,
                onSavePeriod = viewModel::savePeriod,
                onDeletePeriod = viewModel::deletePeriod,
                onFileSelected = viewModel::onTimetableFileSelected,
                onClearFile = viewModel::clearUploadedFile,
                onAnalyzeUploaded = viewModel::analyzeUploadedTimetable,
                onUpdateDraft = viewModel::updateDraftPeriod,
                onRemoveDraft = viewModel::removeDraftPeriod,
                onAddBlankDraft = viewModel::addBlankDraftPeriod,
                onDuplicateDraft = viewModel::duplicateDraftPeriod,
                onImportGoogleServicesJson = viewModel::importGoogleServicesJson,
                onRequestApplyDrafts = viewModel::requestApplyExtractedDrafts,
                onGenerateShareCode = viewModel::generateBatchShareCode,
                onImportShareCode = viewModel::importTimetableByCode,
                onClearShareError = viewModel::clearShareError,
                onConfirmReplace = viewModel::confirmPendingReplace,
                onCancelReplace = viewModel::cancelPendingReplace,
                onShowMessage = { msg -> viewModel.copyToastMessage(msg) },
            )
            NavDestination.ATTENDANCE -> AttendanceScreen(
                uiState = uiState,
                onTargetChange = viewModel::setTargetAttendancePct,
                onLogSubjectAttendance = viewModel::logSubjectAttendance,
            )
            NavDestination.ASSESSMENTS -> AssessmentsScreen(
                uiState = uiState,
                onToggleAssignment = viewModel::toggleAssignmentCompleted,
                onSaveAssignment = viewModel::saveAssignment,
                onDeleteAssignment = viewModel::deleteAssignment,
                onSaveExam = viewModel::saveExam,
                onDeleteExam = viewModel::deleteExam,
            )
            NavDestination.LABS -> LabsScreen(
                uiState = uiState,
                onToggleStage = viewModel::toggleLabStage,
                onSaveExperiment = viewModel::saveLabExperiment,
                onDeleteExperiment = viewModel::deleteLabExperiment,
            )
            NavDestination.VAULT -> VaultScreen(
                uiState = uiState,
            )
            NavDestination.SETTINGS -> SettingsScreen(
                uiState = uiState,
                onToggleDarkMode = viewModel::toggleDarkMode,
                onUpdateNotificationPrefs = viewModel::updateNotificationPrefs,
                onResetDemoData = viewModel::resetDemoData,
                onSignOut = viewModel::signOut,
            )
        }
    }
}
