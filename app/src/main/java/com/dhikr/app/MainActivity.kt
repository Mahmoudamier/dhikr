package com.dhikr.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.ThemeMode
import com.dhikr.app.reminder.ReminderScheduler
import com.dhikr.app.ui.DhikrViewModel
import com.dhikr.app.ui.components.AppIcons
import com.dhikr.app.ui.components.UpdateDialog
import com.dhikr.app.ui.components.shouldShowDialog
import com.dhikr.app.ui.screens.AdhkarScreen
import com.dhikr.app.ui.screens.HistoryScreen
import com.dhikr.app.ui.screens.HomeScreen
import com.dhikr.app.ui.screens.SessionDetailScreen
import com.dhikr.app.ui.screens.SettingsScreen
import com.dhikr.app.ui.screens.ThemesScreen
import com.dhikr.app.ui.theme.Amiri
import com.dhikr.app.ui.theme.DhikrTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: DhikrViewModel by viewModels { DhikrViewModel.factory(application) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        consumeLaunchIntent(intent)

        setContent {
            DhikrRoot(viewModel)
        }
    }

    public override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeLaunchIntent(intent)
    }

    /**
     * Opens the screen a widget or a reminder notification asked for: a specific wird (morning or
     * evening adhkar) or a bottom-bar tab (history, adhkar, home).
     */
    private fun consumeLaunchIntent(intent: Intent?) {
        val periodKey = intent?.getStringExtra(EXTRA_OPEN_PERIOD)
        if (periodKey != null) {
            intent.removeExtra(EXTRA_OPEN_PERIOD)
            AdhkarPeriod.fromKeyOrNull(periodKey)?.let { viewModel.requestPeriod(it) }
        }
        val tab = intent?.getStringExtra(EXTRA_OPEN_TAB)
        if (tab != null) {
            intent.removeExtra(EXTRA_OPEN_TAB)
            if (tab == TAB_HISTORY || tab == TAB_ADHKAR || tab == TAB_HOME) {
                viewModel.requestRoute(tab)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_PERIOD = "com.dhikr.app.extra.OPEN_PERIOD"
        const val EXTRA_OPEN_TAB = "com.dhikr.app.extra.OPEN_TAB"
        const val TAB_HOME = "home"
        const val TAB_ADHKAR = "adhkar"
        const val TAB_HISTORY = "history"
    }
}

private enum class DhikrRoute(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "المسبحة", AppIcons.Tasbeeh),
    ADHKAR("adhkar", "الأذكار", Icons.AutoMirrored.Rounded.MenuBook),
    HISTORY("history", "السجل", Icons.Rounded.History),
    SETTINGS("settings", "الإعدادات", Icons.Rounded.Settings)
}

/** Sub-page opened from Settings; hidden from the bottom bar and has its own back arrow. */
private const val ROUTE_THEMES = "themes"
private const val ROUTE_SESSION_DETAIL = "session/{sessionId}"

@Composable
private fun DhikrRoot(viewModel: DhikrViewModel) {
    val settingsState by viewModel.settings.collectAsStateWithLifecycle()
    val settings = settingsState
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val isDark = when (settings?.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM, null -> systemDark
    }

    // Reminder alarms are re-armed once per process start from the saved settings. This heals any
    // alarm the system may have dropped (force-stop, restored backup, fresh install of an update).
    LaunchedEffect(settingsState != null) {
        val loaded = settingsState ?: return@LaunchedEffect
        ReminderScheduler.syncAll(context.applicationContext, loaded)
    }

    DhikrTheme(darkTheme = isDark) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            if (settings == null) {
                // First few milliseconds while DataStore loads: branded wordmark instead of a blank
                // screen, so a cold start never looks frozen.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ذِكْر",
                        fontFamily = Amiri,
                        fontWeight = FontWeight.Bold,
                        fontSize = 46.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                DhikrNavHost(viewModel = viewModel, isDark = isDark)
            }
        }
    }
}

@Composable
private fun DhikrNavHost(viewModel: DhikrViewModel, isDark: Boolean) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != ROUTE_SESSION_DETAIL && currentRoute != ROUTE_THEMES

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = remember(snackbarHostState, scope) {
        { message ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    // Update flow: a throttled check whenever the app comes to the foreground, and one dialog that
    // handles "new version available -> download -> install". Nothing is downloaded without a tap.
    val updateManager = viewModel.graph.updateManager
    val updateState by updateManager.state.collectAsStateWithLifecycle()
    // On a cold start ON_RESUME has already fired by the time this screen composes (settings load
    // first), so run the first foreground check explicitly; the lifecycle effect covers later resumes.
    LaunchedEffect(Unit) {
        updateManager.onForeground()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        updateManager.onForeground()
    }

    // A reminder notification asks for a specific wird: switch to the adhkar tab; the adhkar page
    // then selects the requested period and clears the request. The effect waits for the NavHost to
    // attach its graph (the first back-stack entry) so a cold start from a notification never
    // navigates before the graph exists.
    val requestedPeriod by viewModel.requestedPeriod.collectAsStateWithLifecycle()
    LaunchedEffect(requestedPeriod) {
        if (requestedPeriod != null) {
            navController.currentBackStackEntryFlow.first()
            navController.navigateTab(DhikrRoute.ADHKAR.route)
        }
    }

    // A home-screen shortcut widget can ask for a specific tab (history, adhkar, home).
    val requestedRoute by viewModel.requestedRoute.collectAsStateWithLifecycle()
    LaunchedEffect(requestedRoute) {
        val route = requestedRoute ?: return@LaunchedEffect
        navController.currentBackStackEntryFlow.first()
        viewModel.consumeRequestedRoute()
        navController.navigateTab(route)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
        ),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                DhikrBottomBar(
                    currentRoute = currentRoute,
                    onSelect = { route ->
                        navController.navigateTab(route)
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DhikrRoute.HOME.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(DhikrRoute.HOME.route) {
                HomeScreen(
                    viewModel = viewModel,
                    isDark = isDark,
                    onMessage = showMessage
                )
            }
            composable(DhikrRoute.ADHKAR.route) {
                AdhkarScreen(
                    viewModel = viewModel,
                    onOpenHome = { navController.navigateTab(DhikrRoute.HOME.route) },
                    onMessage = showMessage
                )
            }
            composable(DhikrRoute.HISTORY.route) {
                HistoryScreen(
                    viewModel = viewModel,
                    onOpenSession = { id -> navController.navigate("session/$id") },
                    onGoHome = { navController.navigateTab(DhikrRoute.HOME.route) },
                    onMessage = showMessage
                )
            }
            composable(ROUTE_THEMES) {
                ThemesScreen(
                    viewModel = viewModel,
                    isDark = isDark,
                    onBack = { navController.popBackStack() },
                    onMessage = showMessage
                )
            }
            composable(DhikrRoute.SETTINGS.route) {
                SettingsScreen(
                    viewModel = viewModel,
                    isDark = isDark,
                    onOpenThemes = { navController.navigate(ROUTE_THEMES) },
                    onMessage = showMessage
                )
            }
            composable(
                route = ROUTE_SESSION_DETAIL,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { entry ->
                val sessionId = entry.arguments?.getLong("sessionId") ?: -1L
                SessionDetailScreen(
                    sessionId = sessionId,
                    viewModel = viewModel,
                    isDark = isDark,
                    onBack = {
                        if (!navController.popBackStack()) {
                            navController.navigateTab(DhikrRoute.HISTORY.route)
                        }
                    },
                    onGoHome = {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        navController.navigateTab(DhikrRoute.HOME.route)
                    },
                    onMessage = showMessage
                )
            }
        }
    }

    if (updateState.shouldShowDialog()) {
        UpdateDialog(
            state = updateState,
            currentVersion = updateManager.currentVersion,
            onDismiss = { updateManager.dismiss() },
            onDownload = { updateManager.downloadUpdate() },
            onCancelDownload = { updateManager.cancelDownload() },
            onInstall = { updateManager.install() },
            onRetry = { updateManager.downloadUpdate() },
            onOpenRelease = { updateManager.openReleasePage() }
        )
    }
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun DhikrBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit
) {
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp
        ) {
            DhikrRoute.entries.forEach { item ->
                val selected = currentRoute == item.route
                NavigationBarItem(
                    modifier = Modifier.testTag("nav_${item.route}"),
                    selected = selected,
                    onClick = { onSelect(item.route) },
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}
