package com.ttpcsystems.apphideandseek.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ttpcsystems.apphideandseek.ui.screens.AboutScreen
import com.ttpcsystems.apphideandseek.ui.screens.AppListScreen
import com.ttpcsystems.apphideandseek.ui.screens.HiddenLauncherScreen
import com.ttpcsystems.apphideandseek.ui.screens.PrivacyPolicyScreen
import com.ttpcsystems.apphideandseek.ui.screens.SettingsScreen

@Composable
fun Navigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "app_list") {
        composable("app_list") {
            AppListScreen(
                onNavigateToAbout = { navController.navigate("about") },
                onNavigateToPrivacy = { navController.navigate("privacy") },
                onNavigateToHiddenLauncher = { navController.navigate("hidden_launcher") },
                onNavigateToSettings = { navController.navigate("settings") }
            )
        }
        composable("hidden_launcher") {
            HiddenLauncherScreen(onBack = { navController.popBackStack() })
        }
        composable("settings") {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable("about") {
            AboutScreen(onBack = { navController.popBackStack() })
        }
        composable("privacy") {
            PrivacyPolicyScreen(onBack = { navController.popBackStack() })
        }
    }
}
