package com.agentsdeck.soascanner.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.agentsdeck.soascanner.data.SessionEntity
import com.agentsdeck.soascanner.ui.home.HomeScreen
import com.agentsdeck.soascanner.ui.importflow.ImportScreen
import com.agentsdeck.soascanner.ui.rekap.RekapScreen
import com.agentsdeck.soascanner.ui.scan.ScanScreen
import com.agentsdeck.soascanner.ui.settings.SettingsScreen

@Composable
fun AppNav() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "splash") {
        composable("splash") {
            SplashScreen(
                onDone = {
                    nav.navigate("home") {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }
        composable("home") {
            HomeScreen(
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
        composable("settings") {
            SettingsScreen(onBack = { nav.popBackStack() })
        }
    }
}
