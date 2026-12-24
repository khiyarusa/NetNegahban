package com.netnegahban.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.netnegahban.app.R
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.data.SettingsRepository
import com.netnegahban.app.ui.home.HomeActions
import com.netnegahban.app.ui.home.HomeScreen
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.screens.PlaceholderScreen
import com.netnegahban.app.ui.settings.SettingsScreen
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.systemAnimationsEnabled
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val SPEED = "speed"
    const val USAGE = "usage"
    const val DIAGNOSIS = "diagnosis"
    const val HISTORY = "history"
    const val WIFI = "wifi"
    const val SIGNAL = "signal"
    const val DNS = "dns"
    const val SETTINGS = "settings"
}

@Composable
fun NetNegahbanRoot(onLanguageChanged: () -> Unit = {}) {
    val context = LocalContext.current
    val repository = remember(context.applicationContext) { SettingsRepository(context.applicationContext) }
    val settings by repository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val scope = rememberCoroutineScope()
    val motion = systemAnimationsEnabled()
    NetNegahbanTheme(motionEnabled = motion) {
        CompositionLocalProvider(LocalAppSettings provides settings) {
            NetNegahbanApp(
                settings = settings,
                onLanguageChange = { language: AppLanguage ->
                    scope.launch {
                        repository.setLanguage(language)
                        onLanguageChanged()
                    }
                },
                onNumeralsChange = { style: NumeralStyle ->
                    scope.launch { repository.setNumerals(style) }
                },
            )
        }
    }
}

@Composable
fun NetNegahbanApp(
    navController: NavHostController = rememberNavController(),
    settings: AppSettings = AppSettings(),
    onLanguageChange: (AppLanguage) -> Unit = {},
    onNumeralsChange: (NumeralStyle) -> Unit = {},
) {
    val motion = LocalMotionEnabled.current
    val transitionMs = if (motion) NnMotion.TRANSITION_MS else 0
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.safeDrawingPadding(),
            enterTransition = { fadeIn(tween(transitionMs)) },
            exitTransition = { fadeOut(tween(transitionMs)) },
            popEnterTransition = { fadeIn(tween(transitionMs)) },
            popExitTransition = { fadeOut(tween(transitionMs)) },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    actions = HomeActions(
                        onSpeed = { navController.navigate(Routes.SPEED) },
                        onUsage = { navController.navigate(Routes.USAGE) },
                        onDiagnosis = { navController.navigate(Routes.DIAGNOSIS) },
                        onHistory = { navController.navigate(Routes.HISTORY) },
                        onWifi = { navController.navigate(Routes.WIFI) },
                        onSignal = { navController.navigate(Routes.SIGNAL) },
                        onDns = { navController.navigate(Routes.DNS) },
                        onSettings = { navController.navigate(Routes.SETTINGS) },
                    ),
                )
            }
            composable(Routes.SPEED) {
                PlaceholderScreen(
                    title = stringResource(R.string.home_speed_title),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.USAGE) {
                PlaceholderScreen(
                    title = stringResource(R.string.home_usage_title),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.DIAGNOSIS) {
                PlaceholderScreen(
                    title = stringResource(R.string.home_diagnose_title),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.HISTORY) {
                PlaceholderScreen(
                    title = stringResource(R.string.home_history),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.WIFI) {
                PlaceholderScreen(
                    title = stringResource(R.string.home_wifi),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.SIGNAL) {
                PlaceholderScreen(
                    title = stringResource(R.string.home_signal),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.DNS) {
                PlaceholderScreen(
                    title = stringResource(R.string.home_dns),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onLanguageChange = onLanguageChange,
                    onNumeralsChange = onNumeralsChange,
                )
            }
        }
    }
}
