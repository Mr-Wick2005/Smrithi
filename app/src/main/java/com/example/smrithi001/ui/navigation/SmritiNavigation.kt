package com.example.smrithi001.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.smrithi001.ui.calendar.CalendarScreen
import com.example.smrithi001.ui.capture.CaptureKind
import com.example.smrithi001.ui.capture.CaptureScreen
import com.example.smrithi001.ui.assistant.AssistantScreen
import com.example.smrithi001.ui.home.HomeScreen
import com.example.smrithi001.ui.search.SearchScreen
import com.example.smrithi001.ui.settings.AppearanceScreen
import com.example.smrithi001.ui.settings.BackupSyncScreen
import com.example.smrithi001.ui.settings.PrivacySecurityScreen
import com.example.smrithi001.ui.settings.SettingsScreen
import com.example.smrithi001.ui.settings.StatesShowcaseScreen
import com.example.smrithi001.ui.tasks.TaskDetailScreen
import com.example.smrithi001.ui.tasks.TaskEditScreen
import com.example.smrithi001.ui.tasks.TasksScreen
import com.example.smrithi001.ui.theme.SmritiTheme

sealed class SmritiTab(val route: String, val title: String, val icon: ImageVector) {
    data object Home : SmritiTab("home", "Home", Icons.Filled.Home)
    data object Assistant : SmritiTab("assistant", "Assistant", Icons.AutoMirrored.Filled.Chat)
    data object Tasks : SmritiTab("tasks", "Tasks", Icons.AutoMirrored.Filled.List)
    data object Capture : SmritiTab("capture?kind={kind}", "Capture", Icons.Filled.AddCircleOutline) {
        fun createRoute(kind: CaptureKind = CaptureKind.VOICE) = "capture?kind=${kind.name}"
    }
    data object Calendar : SmritiTab("calendar", "Calendar", Icons.Filled.CalendarMonth)
    data object Settings : SmritiTab("settings", "Settings", Icons.Filled.Settings)
}

private val bottomNavTabs = listOf(
    SmritiTab.Home,
    SmritiTab.Tasks,
    SmritiTab.Capture,
    SmritiTab.Calendar,
    SmritiTab.Settings
)

@Composable
fun SmritiNavigation(initialTaskId: String? = null) {
    val navController = rememberNavController()
    val palette = SmritiTheme.palette
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(initialTaskId) {
        if (!initialTaskId.isNullOrBlank()) {
            navController.navigate("task_detail/$initialTaskId")
        }
    }

    val showBottomBar = currentRoute == SmritiTab.Home.route ||
        currentRoute == SmritiTab.Tasks.route ||
        currentRoute?.startsWith("capture") == true ||
        currentRoute == SmritiTab.Calendar.route ||
        currentRoute == SmritiTab.Settings.route

    Scaffold(
        containerColor = palette.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = palette.surface) {
                    val currentDestination = navBackStackEntry?.destination
                    bottomNavTabs.forEach { tab ->
                        val baseRoute = tab.route.substringBefore("?")
                        val selected = currentDestination?.hierarchy?.any {
                            it.route?.substringBefore("?") == baseRoute
                        } == true
                        NavigationBarItem(
                            icon = { Icon(tab.icon, contentDescription = tab.title) },
                            label = { Text(tab.title) },
                            selected = selected,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.primary,
                                selectedTextColor = palette.primary,
                                indicatorColor = palette.primary.copy(alpha = 0.14f),
                                unselectedIconColor = palette.mutedText,
                                unselectedTextColor = palette.mutedText
                            ),
                            onClick = {
                                val target = if (tab is SmritiTab.Capture) SmritiTab.Capture.createRoute() else tab.route
                                navController.navigate(target) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = false
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = SmritiTab.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(SmritiTab.Home.route) {
                HomeScreen(
                    onOpenTask = { id -> navController.navigate("task_detail/$id") },
                    onQuickCapture = { kind -> navController.navigate(SmritiTab.Capture.createRoute(kind)) },
                    onOpenSearch = { navController.navigate("search") },
                    onOpenTasks = { navController.navigate(SmritiTab.Tasks.route) },
                    onOpenAssistant = { navController.navigate(SmritiTab.Assistant.route) }
                )
            }
            composable(SmritiTab.Assistant.route) {
                AssistantScreen(
                    onOpenTask = { id -> navController.navigate("task_detail/$id") },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(SmritiTab.Tasks.route) {
                TasksScreen(
                    onOpenTask = { id -> navController.navigate("task_detail/$id") },
                    onOpenSearch = { navController.navigate("search") }
                )
            }
            composable(
                route = SmritiTab.Capture.route,
                arguments = listOf(navArgument("kind") {
                    type = NavType.StringType
                    defaultValue = CaptureKind.VOICE.name
                })
            ) { entry ->
                val kindName = entry.arguments?.getString("kind") ?: CaptureKind.VOICE.name
                val kind = runCatching { CaptureKind.valueOf(kindName) }.getOrDefault(CaptureKind.VOICE)
                CaptureScreen(
                    initialKind = kind,
                    onSaved = {
                        navController.navigate(SmritiTab.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(SmritiTab.Calendar.route) {
                CalendarScreen(onOpenTask = { id -> navController.navigate("task_detail/$id") })
            }
            composable(SmritiTab.Settings.route) {
                SettingsScreen(
                    onOpenPrivacy = { navController.navigate("settings/privacy") },
                    onOpenBackup = { navController.navigate("settings/backup") },
                    onOpenAppearance = { navController.navigate("settings/appearance") },
                    onOpenStates = { navController.navigate("settings/states") }
                )
            }
            composable("settings/privacy") {
                PrivacySecurityScreen(onBack = { navController.popBackStack() })
            }
            composable("settings/backup") {
                BackupSyncScreen(onBack = { navController.popBackStack() })
            }
            composable("settings/appearance") {
                AppearanceScreen(onBack = { navController.popBackStack() })
            }
            composable("settings/states") {
                StatesShowcaseScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToCapture = {
                        navController.navigate(SmritiTab.Capture.createRoute())
                    },
                    onNavigateToBackup = { navController.navigate("settings/backup") }
                )
            }
            composable("search") {
                SearchScreen(
                    onBack = { navController.popBackStack() },
                    onOpenTask = { id -> navController.navigate("task_detail/$id") }
                )
            }
            composable("task_detail/{taskId}") { entry ->
                val taskId = entry.arguments?.getString("taskId") ?: return@composable
                TaskDetailScreen(
                    taskId = taskId,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate("task_edit/$id") }
                )
            }
            composable("task_edit/{taskId}") { entry ->
                val taskId = entry.arguments?.getString("taskId")?.takeIf { it != "new" }
                TaskEditScreen(
                    taskId = taskId,
                    navigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
