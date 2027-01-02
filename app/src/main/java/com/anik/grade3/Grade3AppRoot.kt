package com.anik.grade3

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.anik.grade3.core.ui.components.AnexronBackdrop
import com.anik.grade3.feature.more.MoreScreen
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.anik.grade3.feature.attendance.AttendanceScreen
import com.anik.grade3.feature.dashboard.DashboardScreen
import com.anik.grade3.feature.history.HistoryScreen
import com.anik.grade3.feature.identity.IdentityScreen
import com.anik.grade3.feature.payslip.PaySlipScreen
import com.anik.grade3.feature.settings.SettingsScreen
import com.anik.grade3.feature.summary.SummaryScreen

enum class AppRoute(
    val route: String,
    val labelRes: Int,
    val titleRes: Int,
    val icon: ImageVector,
    val showInBottomBar: Boolean = false
) {
    Dashboard("dashboard", R.string.nav_dashboard, R.string.dashboard_title, Icons.Outlined.Dashboard, true),
    Attendance("attendance", R.string.nav_attendance, R.string.attendance_title, Icons.Outlined.CalendarMonth, true),
    Summary("summary", R.string.nav_summary, R.string.summary_title, Icons.Outlined.Summarize, true),
    PaySlip("payslip", R.string.nav_payslip, R.string.payslip_title, Icons.Outlined.Description, true),
    Identity("identity", R.string.nav_identity, R.string.identity_title, Icons.Outlined.Badge, false),
    More("more", R.string.nav_more, R.string.nav_more, Icons.Outlined.GridView, true),
    History("history", R.string.nav_history, R.string.history_title, Icons.Outlined.History, false),
    Settings("settings", R.string.nav_settings, R.string.settings_title, Icons.Outlined.Settings, false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Grade3AppRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = AppRoute.entries.firstOrNull { route ->
        currentDestination?.hierarchy?.any { it.route?.substringBefore("?") == route.route } == true
    } ?: AppRoute.Dashboard

    val bottomItems = AppRoute.entries.filter { it.showInBottomBar }

    AnexronBackdrop {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.mipmap.ic_launcher_foreground), null, Modifier.size(44.dp))
                    Text(
                        text = if (currentRoute == AppRoute.Dashboard) "ANEXRON" else stringResource(currentRoute.titleRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    IconButton(onClick = {
                        navController.navigate(AppRoute.History.route) {
                            launchSingleTop = true
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(R.string.nav_history)
                        )
                    }
                    IconButton(onClick = {
                        navController.navigate(AppRoute.Settings.route) {
                            launchSingleTop = true
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.nav_settings)
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xF20B1527)) {
                bottomItems.forEach { item ->
                    val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                        label = {
                            Text(
                                text = stringResource(item.labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.Dashboard.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            composable(AppRoute.Dashboard.route) {
                DashboardScreen(
                    onOpenAttendance = {
                        navController.navigate(AppRoute.Attendance.route) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSummary = {
                        navController.navigate(AppRoute.Summary.route) {
                            launchSingleTop = true
                        }
                    },
                    onOpenPunchLog = {
                        navController.navigate("${AppRoute.History.route}?tab=1") {
                            launchSingleTop = true
                        }
                    },
                    onOpenIdentity = {
                        navController.navigate(AppRoute.Identity.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(AppRoute.Attendance.route) { AttendanceScreen() }
            composable(AppRoute.Summary.route) { SummaryScreen() }
            composable(AppRoute.PaySlip.route) { PaySlipScreen() }
            composable(AppRoute.Identity.route) { IdentityScreen() }
            composable(AppRoute.History.route) { HistoryScreen(initialTab = 0) }
            composable("${AppRoute.History.route}?tab=1") { HistoryScreen(initialTab = 1) }
            composable(AppRoute.Settings.route) { SettingsScreen() }
            composable(AppRoute.More.route) {
                val go: (AppRoute) -> Unit = { navController.navigate(it.route) { launchSingleTop = true } }
                MoreScreen(
                    onOpenIdentity = { go(AppRoute.Identity) },
                    onOpenPaySlip = { go(AppRoute.PaySlip) },
                    onOpenAttendance = { go(AppRoute.Attendance) },
                    onOpenSummary = { go(AppRoute.Summary) },
                    onOpenHistory = { go(AppRoute.History) },
                    onOpenSettings = { go(AppRoute.Settings) }
                )
            }
        }
    }
    }
}
