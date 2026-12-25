package com.netnegahban.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.netnegahban.app.R
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.data.GuardianRepository
import com.netnegahban.app.core.data.OnboardingPolicy
import com.netnegahban.app.core.data.WeakPhoneMode
import com.netnegahban.app.core.platform.WeakPhonePolicy
import com.netnegahban.app.core.data.SettingsRepository
import com.netnegahban.app.core.platform.PermissionPlatform
import com.netnegahban.app.core.platform.PermissionSnapshot
import com.netnegahban.app.crash.LocalCrashHandler
import com.netnegahban.app.ui.crash.CrashReportPrompt
import com.netnegahban.app.ui.crash.SafeModeScreen
import com.netnegahban.app.ui.home.HomeActions
import com.netnegahban.app.ui.home.HomeScreen
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.dns.DnsRoute
import com.netnegahban.app.ui.history.HistoryRoute
import com.netnegahban.app.ui.wifi.WifiRoute
import com.netnegahban.app.ui.signal.SignalRoute
import com.netnegahban.app.ui.outage.OutageRoute
import com.netnegahban.app.ui.diagnosis.DiagnosisRoute
import com.netnegahban.app.ui.onboarding.OnboardingScreen
import com.netnegahban.app.ui.ping.PingRoute
import com.netnegahban.app.ui.screens.PlaceholderScreen
import com.netnegahban.app.ui.export.ExportScreen
import com.netnegahban.app.ui.privacy.PrivacyRoute
import com.netnegahban.app.ui.export.ReportScreen
import com.netnegahban.app.ui.help.HelpRoute
import com.netnegahban.app.ui.about.AboutScreen
import com.netnegahban.app.ui.export.ShareCardsScreen
import com.netnegahban.app.ui.settings.SettingsScreen
import com.netnegahban.app.ui.usage.UsageRoute
import com.netnegahban.app.ui.plan.PlanRoute
import com.netnegahban.app.ui.speed.SpeedRoute
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.systemAnimationsEnabled
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val SPEED = "speed"
    const val USAGE = "usage"
    const val PLAN = "plan"
    const val DIAGNOSIS = "diagnosis"
    const val HISTORY = "history"
    const val WIFI = "wifi"
    const val SIGNAL = "signal"
    const val DNS = "dns"
    const val PING = "ping"
    const val SETTINGS = "settings"
    const val OUTAGE = "outage"
    const val EXPORT = "export"
    const val SHARE_CARDS = "share_cards"
    const val REPORT = "report"
    const val PRIVACY = "privacy"
    const val HELP = "help"
    const val ABOUT = "about"
}

@Composable
fun NetNegahbanRoot(onLanguageChanged: () -> Unit = {}, initialDestination: String? = null) {
    val context = LocalContext.current
    val repository = remember(context.applicationContext) { SettingsRepository(context.applicationContext) }
    val settingsState by repository.settings.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val systemMotion = systemAnimationsEnabled()
    val deviceTier = remember(context.applicationContext) { WeakPhonePolicy.detect(context.applicationContext) }
    val weakPhone = WeakPhonePolicy.shouldUseWeakMode(
        settingsState?.weakPhoneMode ?: WeakPhoneMode.AUTO,
        deviceTier,
    )
    var permissions by remember { mutableStateOf(PermissionPlatform.snapshot(context)) }
    var pendingCrash by remember { mutableStateOf(LocalCrashHandler.pendingCrash(context.applicationContext)) }
    var safeMode by remember { mutableStateOf(LocalCrashHandler.isSafeMode(context.applicationContext)) }
    val shareCrash: (String) -> Unit = { report ->
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.crash_share_subject))
                putExtra(Intent.EXTRA_TEXT, report)
            }
            context.startActivity(Intent.createChooser(send, null))
        }
        Unit
    }
    val refreshPermissions: () -> Unit = { permissions = PermissionPlatform.snapshot(context) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { refreshPermissions() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    NetNegahbanTheme(
        motionEnabled = systemMotion && settingsState?.reduceMotion != true,
        weakPhoneMode = weakPhone,
    ) {
        val settings = settingsState
        if (safeMode) {
            SafeModeScreen(
                report = pendingCrash,
                onShare = { pendingCrash?.let(shareCrash) },
                onDelete = {
                    LocalCrashHandler.deleteReports(context.applicationContext)
                    pendingCrash = null
                },
                onContinue = {
                    scope.launch {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching { GuardianRepository(context.applicationContext).setEnabled(false) }
                            LocalCrashHandler.clearSafeMode(context.applicationContext)
                        }
                        safeMode = false
                    }
                },
            )
        } else if (pendingCrash != null) {
            val report = pendingCrash ?: ""
            CrashReportPrompt(
                report = report,
                onShare = { shareCrash(report) },
                onDelete = {
                    LocalCrashHandler.deleteReports(context.applicationContext)
                    pendingCrash = null
                },
                onDismiss = {
                    LocalCrashHandler.dismissPending(context.applicationContext)
                    pendingCrash = null
                },
            )
        } else if (settings == null) {
            // Preferences load is a tiny local read; render theme background only to avoid a
            // wrong-language or onboarding flash during the first frames.
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        } else {
            CompositionLocalProvider(LocalAppSettings provides settings) {
                if (OnboardingPolicy.shouldShowOnboarding(settings.onboardingVersion)) {
                    OnboardingScreen(
                        settings = settings,
                        permissions = permissions,
                        initialStep = settings.onboardingStep,
                        onStepChange = { step -> scope.launch { repository.setOnboardingStep(step) } },
                        onLanguageChange = { language: AppLanguage ->
                            scope.launch {
                                repository.setLanguage(language)
                                onLanguageChanged()
                            }
                        },
                        onNumeralsChange = { style: NumeralStyle ->
                            scope.launch { repository.setNumerals(style) }
                        },
                        onRequestUsageAccess = { PermissionPlatform.openUsageAccessSettings(context) },
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                true
                            } else {
                                PermissionPlatform.openNotificationSettings(context)
                            }
                        },
                        onRequestLocation = { PermissionPlatform.openLocationSettings(context) },
                        onFinish = {
                            scope.launch {
                                repository.completeOnboarding()
                                refreshPermissions()
                            }
                        },
                    )
                } else {
                    NetNegahbanApp(
                        initialDestination = initialDestination,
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
                        showCoachMarks = !settings.coachMarksDismissed,
                        onDismissCoachMarks = {
                            scope.launch { repository.dismissCoachMarks() }
                        },
                        onReduceMotionChange = { enabled ->
                            scope.launch { repository.setReduceMotion(enabled) }
                        },
                        onWeakPhoneModeChange = { mode ->
                            scope.launch { repository.setWeakPhoneMode(mode) }
                        },
                        weakPhoneActive = weakPhone,
                    )
                }
            }
        }
    }
}

@Composable
fun NetNegahbanApp(
    initialDestination: String? = null,
    navController: NavHostController = rememberNavController(),
    settings: AppSettings = AppSettings(),
    onLanguageChange: (AppLanguage) -> Unit = {},
    onNumeralsChange: (NumeralStyle) -> Unit = {},
    showCoachMarks: Boolean = false,
    onDismissCoachMarks: () -> Unit = {},
    onReduceMotionChange: (Boolean) -> Unit = {},
    onWeakPhoneModeChange: (WeakPhoneMode) -> Unit = {},
    weakPhoneActive: Boolean = false,
) {
    val motion = LocalMotionEnabled.current
    val transitionMs = if (motion) NnMotion.TRANSITION_MS else 0
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        NavHost(
            navController = navController,
            startDestination = when (initialDestination) {
                Routes.SPEED, Routes.USAGE, Routes.PLAN, Routes.SETTINGS, Routes.HOME, Routes.EXPORT, Routes.SHARE_CARDS, Routes.REPORT, Routes.PRIVACY, Routes.HELP, Routes.ABOUT -> initialDestination
                else -> Routes.HOME
            },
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
                        onPing = { navController.navigate(Routes.PING) },
                        onHelp = { navController.navigate(Routes.HELP) },
                    ),
                    showCoachMarks = showCoachMarks,
                    onDismissCoachMarks = onDismissCoachMarks,
                )
            }
            composable(Routes.SPEED) {
                SpeedRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.USAGE) {
                UsageRoute(
                    onBack = { navController.popBackStack() },
                    onOpenPlan = { navController.navigate(Routes.PLAN) },
                )
            }
            composable(Routes.PLAN) {
                PlanRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.DIAGNOSIS) {
                DiagnosisRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.HISTORY) {
                HistoryRoute(
                    onBack = { navController.popBackStack() },
                    onGoSpeed = { navController.navigate(Routes.SPEED) },
                    onOpenOutage = { navController.navigate(Routes.OUTAGE) },
                    onOpenExport = { navController.navigate(Routes.EXPORT) },
                )
            }
            composable(Routes.WIFI) {
                WifiRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.SIGNAL) {
                SignalRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.DNS) {
                DnsRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.PING) {
                PingRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.OUTAGE) {
                OutageRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onLanguageChange = onLanguageChange,
                    onNumeralsChange = onNumeralsChange,
                    onOpenExport = { navController.navigate(Routes.EXPORT) },
                    onOpenShare = { navController.navigate(Routes.SHARE_CARDS) },
                    onOpenReport = { navController.navigate(Routes.REPORT) },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                    onOpenHelp = { navController.navigate(Routes.HELP) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onReduceMotionChange = onReduceMotionChange,
                    onWeakPhoneModeChange = onWeakPhoneModeChange,
                    weakPhoneActive = weakPhoneActive,
                )
            }
            composable(Routes.EXPORT) {
                ExportScreen(
                    onBack = { navController.popBackStack() },
                    onLanguageReopen = { onLanguageChange(settings.language) },
                )
            }
            composable(Routes.SHARE_CARDS) {
                ShareCardsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.REPORT) {
                ReportScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.PRIVACY) {
                PrivacyRoute(
                    onBack = { navController.popBackStack() },
                    onOpenExport = { navController.navigate(Routes.EXPORT) },
                )
            }
            composable(Routes.HELP) {
                HelpRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.ABOUT) {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                )
            }
        }
    }
}
