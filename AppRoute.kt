package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class AppRoute(val route: String) {
    data object Splash : AppRoute("splash")
    data object Onboarding : AppRoute("onboarding")
    data object Permissions : AppRoute("permissions")
    data object Dashboard : AppRoute("dashboard")
    data object DnsSetup : AppRoute("dns_setup")
    data object ProtectionStatus : AppRoute("protection_status")
    data object CustomBlocklist : AppRoute("custom_blocklist")
    data object SecurityCenter : AppRoute("security_center")
    data object PinSetup : AppRoute("pin_setup")
    data object TrustedAdult : AppRoute("trusted_adult")
    data object FocusMode : AppRoute("focus_mode")
    data object PersonalStreak : AppRoute("personal_streak")
    data object Statistics : AppRoute("statistics")
    data object Notifications : AppRoute("notifications")
    data object Settings : AppRoute("settings")
    data object AboutPrivacy : AppRoute("about_privacy")
    data object MotivaChat : AppRoute("motiva_chat")
    data object MotivaVoice : AppRoute("motiva_voice")
    data object MotivaSettings : AppRoute("motiva_settings")
}

data class TopLevelDestination(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val topLevelDestinations = listOf(
    TopLevelDestination(
        route = AppRoute.Dashboard,
        label = "Home",
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    TopLevelDestination(
        route = AppRoute.DnsSetup,
        label = "DNS",
        selectedIcon = Icons.Rounded.Dns,
        unselectedIcon = Icons.Outlined.Dns,
        testTag = "nav_dns"
    ),
    TopLevelDestination(
        route = AppRoute.FocusMode,
        label = "Focus",
        selectedIcon = Icons.Rounded.SelfImprovement,
        unselectedIcon = Icons.Outlined.SelfImprovement,
        testTag = "nav_focus"
    ),
    TopLevelDestination(
        route = AppRoute.Statistics,
        label = "Stats",
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_stats"
    ),
    TopLevelDestination(
        route = AppRoute.Settings,
        label = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)
