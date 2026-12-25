package com.cyberraksha.ai.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cyberraksha.ai.ui.components.CinematicBottomNavBar
import androidx.room.Room
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.data.local.AppDatabase
import com.cyberraksha.ai.data.remote.NetworkModule
import com.cyberraksha.ai.data.repository.MobileProtectionRepository
import com.cyberraksha.ai.domain.usecase.AnalyzeMessageUseCase
import com.cyberraksha.ai.domain.usecase.CheckNumberUseCase
import com.cyberraksha.ai.domain.usecase.ReportThreatUseCase
import com.cyberraksha.ai.ui.alerts.AlertsScreen
import com.cyberraksha.ai.ui.auth.AuthScreen
import com.cyberraksha.ai.ui.complaints.ComplaintAssistantScreen
import com.cyberraksha.ai.ui.call_protection.CallProtectionScreen
import com.cyberraksha.ai.ui.call_protection.CallProtectionViewModel
import com.cyberraksha.ai.ui.dashboard.DashboardScreen
import com.cyberraksha.ai.ui.onboarding.OnboardingScreen
import com.cyberraksha.ai.ui.settings.SettingsScreen
import com.cyberraksha.ai.ui.sms_protection.SmsProtectionScreen
import com.cyberraksha.ai.ui.sms_protection.SmsProtectionViewModel
import com.cyberraksha.ai.data.repository.KeypadProtectionRepository
import com.cyberraksha.ai.ui.keypad.KeypadProtectionScreen
import com.cyberraksha.ai.ui.keypad.KeypadProtectionViewModel
import com.cyberraksha.ai.ui.safety_toolkit.SafetyToolkitScreen
import com.cyberraksha.ai.ui.threat_history.ThreatHistoryScreen
import com.cyberraksha.ai.ui.threat_history.ThreatHistoryViewModel
import com.cyberraksha.ai.ui.web_protection.WebProtectionScreen
import com.cyberraksha.ai.ui.web_protection.WebProtectionViewModel

object Routes {
    const val SPLASH            = "splash"
    const val AUTH              = "auth"
    const val ONBOARDING        = "onboarding"
    const val DASHBOARD         = "dashboard"
    const val ALERTS            = "alerts"
    const val SETTINGS          = "settings"
    const val SMS_PROTECTION    = "sms_protection"
    const val CALL_PROTECTION   = "call_protection"
    const val SAFETY_TOOLKIT    = "safety_toolkit"
    const val WEB_PROTECTION    = "web_protection"
    const val THREAT_HISTORY    = "threat_history"
    const val COMPLAINTS        = "complaints"
    const val KEYPAD_PROTECTION = "keypad_protection"
}

@Composable
fun CyberRakshaNavHost(prefs: AppPreferences) {
    val navController           = rememberNavController()
    val onboardingComplete by prefs.onboardingComplete.collectAsState(initial = false)
    val userToken by prefs.userToken.collectAsState(initial = null)
    val context                 = LocalContext.current

    val db = remember {
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "cyber_raksha_db"
        ).fallbackToDestructiveMigration().build()
    }

    val backendUrl by prefs.backendUrl.collectAsState(initial = AppPreferences.DEFAULT_BACKEND_URL)

    val mobileRepository = remember(backendUrl) {
        MobileProtectionRepository(
            api = NetworkModule.getApiService(backendUrl),
            smsDao = db.smsAnalysisDao(),
            prefs = prefs
        )
    }

    val keypadRepository = remember(backendUrl) {
        KeypadProtectionRepository(
            api = NetworkModule.getApiService(backendUrl),
            prefs = prefs
        )
    }

    val analyzeMessageUseCase = remember(mobileRepository) { AnalyzeMessageUseCase(mobileRepository) }
    val checkNumberUseCase    = remember(mobileRepository) { CheckNumberUseCase(mobileRepository) }
    val reportThreatUseCase   = remember(mobileRepository) { ReportThreatUseCase(mobileRepository) }

    val targetAfterSplash = when {
        userToken.isNullOrBlank() -> Routes.AUTH
        !onboardingComplete -> Routes.ONBOARDING
        else -> Routes.DASHBOARD
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val elderlyMode by prefs.elderlyModeEnabled.collectAsState(initial = false)
    val soundEnabled by prefs.interactionSoundsEnabled.collectAsState(initial = false)
    val guardianPhone by prefs.guardianPhone.collectAsState(initial = null)
    val showBottomBar = currentRoute in setOf(
        Routes.DASHBOARD,
        Routes.WEB_PROTECTION,
        Routes.SAFETY_TOOLKIT,
        Routes.ALERTS,
        Routes.KEYPAD_PROTECTION
    )

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                CinematicBottomNavBar(
                    currentRoute = currentRoute,
                    elderlyMode = elderlyMode,
                    soundEnabled = soundEnabled,
                    guardianPhone = guardianPhone,
                    onNavigate = { route ->
                        if (route != currentRoute) {
                            navController.navigate(route) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onCallGuardian = {
                        val target = if (!guardianPhone.isNullOrBlank()) guardianPhone else "1930"
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$target")))
                    },
                    onCall1930 = {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930")))
                    }
                )
            }
        }
    ) { innerPadding ->
    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        modifier = Modifier.padding(innerPadding)
    ) {
        composable(Routes.SPLASH) {
            CyberSplashScreen(
                onFinished = {
                    navController.navigate(targetAfterSplash) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.AUTH) {
            AuthScreen(
                prefs = prefs,
                onAuthSuccess = {
                    val next = if (onboardingComplete) Routes.DASHBOARD else Routes.ONBOARDING
                    navController.navigate(next) {
                        popUpTo(Routes.AUTH) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                prefs = prefs,
                onComplete = {
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                prefs = prefs,
                onNavigateToAlerts         = { navController.navigate(Routes.ALERTS) },
                onNavigateToSettings       = { navController.navigate(Routes.SETTINGS) },
                onNavigateToSmsProtection  = { navController.navigate(Routes.SMS_PROTECTION) },
                onNavigateToCallProtection = { navController.navigate(Routes.CALL_PROTECTION) },
                onNavigateToWebProtection  = { navController.navigate(Routes.WEB_PROTECTION) },
                onNavigateToThreatHistory  = { navController.navigate(Routes.THREAT_HISTORY) },
                onNavigateToComplaints     = { navController.navigate(Routes.COMPLAINTS) },
                onNavigateToKeypadProtection = { navController.navigate(Routes.KEYPAD_PROTECTION) },
                onNavigateToSafetyToolkit  = { navController.navigate(Routes.SAFETY_TOOLKIT) },
                onNavigateToOnboarding     = { navController.navigate(Routes.ONBOARDING) }
            )
        }
        composable(Routes.COMPLAINTS) {
            ComplaintAssistantScreen(
                prefs = prefs,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.ALERTS) {
            AlertsScreen(
                prefs = prefs,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                prefs = prefs,
                onBack = { navController.popBackStack() },
                onLogout = {
                    navController.navigate(Routes.AUTH) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToOnboarding = { navController.navigate(Routes.ONBOARDING) }
            )
        }
        composable(Routes.SMS_PROTECTION) {
            val viewModel = remember {
                SmsProtectionViewModel(
                    repository = mobileRepository,
                    analyzeMessageUseCase = analyzeMessageUseCase
                )
            }
            SmsProtectionScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.CALL_PROTECTION) {
            val viewModel = remember {
                CallProtectionViewModel(
                    checkNumberUseCase = checkNumberUseCase,
                    reportThreatUseCase = reportThreatUseCase
                )
            }
            CallProtectionScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.WEB_PROTECTION) {
            val viewModel = remember(backendUrl) {
                WebProtectionViewModel(
                    api = NetworkModule.getApiService(backendUrl),
                    prefs = prefs,
                    urlScanDao = db.urlScanDao(),
                    threatIncidentDao = db.threatIncidentDao()
                )
            }
            WebProtectionScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.THREAT_HISTORY) {
            val viewModel = remember {
                ThreatHistoryViewModel(repository = mobileRepository)
            }
            ThreatHistoryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SAFETY_TOOLKIT) {
            SafetyToolkitScreen(
                prefs = prefs,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.KEYPAD_PROTECTION) {
            val viewModel = remember {
                KeypadProtectionViewModel(
                    repository = keypadRepository,
                    onGuardianAlert = { title, message, severity ->
                        com.cyberraksha.ai.notifications.NotificationHelper.showNotification(
                            context = context,
                            title = title,
                            message = message,
                            severity = severity,
                            notificationId = (title + message).hashCode()
                        )
                    }
                )
            }
            KeypadProtectionScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
    }
}
