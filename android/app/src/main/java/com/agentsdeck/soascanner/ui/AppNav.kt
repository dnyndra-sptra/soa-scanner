package com.agentsdeck.soascanner.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.agentsdeck.soascanner.data.OutboundSessionEntity
import com.agentsdeck.soascanner.data.SessionEntity
import com.agentsdeck.soascanner.ui.home.HomeScreen
import com.agentsdeck.soascanner.ui.importflow.ImportScreen
import com.agentsdeck.soascanner.ui.outbound.OutboundHomeScreen
import com.agentsdeck.soascanner.ui.outbound.OutboundRekapScreen
import com.agentsdeck.soascanner.ui.outbound.OutboundScanScreen
import com.agentsdeck.soascanner.ui.rekap.RekapScreen
import com.agentsdeck.soascanner.ui.scan.ScanScreen
import com.agentsdeck.soascanner.ui.settings.SettingsScreen
import com.agentsdeck.soascanner.ui.start.StartScreen

@Composable
fun AppNav() {
    val nav = rememberNavController()
    NavHost(
        navController = nav,
        startDestination = "splash",
        enterTransition = { fadeIn(tween(260)) + scaleIn(initialScale = 0.98f, animationSpec = tween(260)) },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) + scaleIn(initialScale = 0.99f, animationSpec = tween(220)) },
        popExitTransition = { fadeOut(tween(160)) }
    ) {
        composable("splash") {
            SplashScreen(
                onDone = {
                    nav.navigate("start") {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }
        composable("start") {
            StartScreen(
                onRecek = { nav.navigate("home") },
                onOutbound = { nav.navigate("outbound") },
                onSettings = { nav.navigate("settings") }
            )
        }
        composable("home") {
            HomeScreen(
                onBack = { nav.popBackStack() },
                onImport = { nav.navigate("import") },
                onOpenSession = { summary ->
                    if (summary.session.status == SessionEntity.AKTIF) {
                        nav.navigate("scan/${summary.session.id}")
                    } else {
                        nav.navigate("rekap/${summary.session.id}")
                    }
                },
                onSettings = { nav.navigate("settings") }
            )
        }
        composable("import") {
            ImportScreen(
                onBack = { nav.popBackStack() },
                onImported = { id ->
                    nav.navigate("scan/$id") {
                        popUpTo("home")
                    }
                }
            )
        }
        composable(
            route = "scan/{sessionId}",
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("sessionId") ?: 0L
            ScanScreen(
                sessionId = id,
                onBack = { nav.popBackStack() },
                onOpenRekap = { nav.navigate("rekap/$id") }
            )
        }
        composable(
            route = "rekap/{sessionId}",
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("sessionId") ?: 0L
            RekapScreen(
                sessionId = id,
                onBack = { nav.popBackStack() },
                onFinished = { nav.popBackStack("home", inclusive = false) },
                onReopened = { reopenedId ->
                    nav.navigate("scan/$reopenedId") {
                        popUpTo("home")
                    }
                }
            )
        }

        // ---------- Modul Transfer Order ----------
        composable("outbound") {
            OutboundHomeScreen(
                onBack = { nav.popBackStack() },
                onOpenSession = { summary ->
                    if (summary.session.status == OutboundSessionEntity.AKTIF) {
                        nav.navigate("outbound_scan/${summary.session.id}")
                    } else {
                        nav.navigate("outbound_rekap/${summary.session.id}")
                    }
                },
                onCreatedSession = { id -> nav.navigate("outbound_scan/$id") }
            )
        }
        composable(
            route = "outbound_scan/{sessionId}",
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("sessionId") ?: 0L
            OutboundScanScreen(
                sessionId = id,
                onBack = { nav.popBackStack() },
                onOpenRekap = { nav.navigate("outbound_rekap/$id") }
            )
        }
        composable(
            route = "outbound_rekap/{sessionId}",
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("sessionId") ?: 0L
            OutboundRekapScreen(
                sessionId = id,
                onBack = { nav.popBackStack() },
                onFinished = { nav.popBackStack("outbound", inclusive = false) },
                onReopened = { reopenedId ->
                    nav.navigate("outbound_scan/$reopenedId") {
                        popUpTo("outbound")
                    }
                }
            )
        }
        composable("settings") {
            SettingsScreen(onBack = { nav.popBackStack() })
        }
    }
}
