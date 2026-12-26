package com.cyberraksha.ai

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import android.content.Intent
import android.widget.Toast
import androidx.room.Room
import com.cyberraksha.ai.data.local.AppDatabase
import com.cyberraksha.ai.data.local.ThreatIncidentEntity
import com.cyberraksha.ai.data.remote.SecurityEventApiRequest
import com.cyberraksha.ai.engine.UnifiedRiskEngine
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.data.remote.NetworkModule
import com.cyberraksha.ai.notifications.NotificationHelper
import com.cyberraksha.ai.sync.SyncScheduler
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import com.cyberraksha.ai.core.AppLanguage
import com.cyberraksha.ai.core.AppStrings
import com.cyberraksha.ai.core.LocalAppStrings
import com.cyberraksha.ai.ui.CyberRakshaNavHost
import com.cyberraksha.ai.ui.theme.CyberRakshaTheme
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val requestCorePermissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val smsGranted = results[Manifest.permission.RECEIVE_SMS] == true
            val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                results[Manifest.permission.POST_NOTIFICATIONS] == true
            } else true
            android.util.Log.i("MainActivity", "Core permissions updated -> RECEIVE_SMS=$smsGranted, POST_NOTIFICATIONS=$notifGranted")

            if (smsGranted) {
                lifecycleScope.launch {
                    val prefs = AppPreferences(applicationContext)
                    prefs.setAutonomousProtectionEnabled(true)
                    prefs.setSmsProtectionEnabled(true)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val prefs = AppPreferences(applicationContext)

        // Restore authenticated device token into NetworkModule
        lifecycleScope.launch {
            val token = prefs.deviceToken.firstOrNull()
            if (!token.isNullOrBlank()) {
                NetworkModule.setDeviceToken(token)
            }
        }

        // Initialize Android notification channels
        com.cyberraksha.ai.core.CurrentStrings.restore(applicationContext)
        NotificationHelper.createChannels(applicationContext)

        // Request Core Security Permissions (SMS Interception + Notifications)
        checkAndRequestCorePermissions()

        // Schedule periodic background WorkManager sync
        SyncScheduler.schedule(applicationContext)

        // Handle Cross-Application Share Intent (WhatsApp, Telegram, Browser URLs)
        handleIncomingShareIntent(intent)

        setContent {
            val lightTheme by prefs.lightThemeEnabled.collectAsState(initial = false)
            val elderlyMode by prefs.elderlyModeEnabled.collectAsState(initial = false)
            val langCode by prefs.appLanguageCode.collectAsState(initial = "en")
            val appLang = AppLanguage.fromCode(langCode)
            val appStrings = AppStrings.forLanguage(appLang)
            com.cyberraksha.ai.core.CurrentStrings.set(appLang)
            CompositionLocalProvider(
                LocalLayoutDirection provides appLang.layoutDirection,
                LocalAppStrings provides appStrings
            ) {
                CyberRakshaTheme(darkTheme = !lightTheme, elderlyMode = elderlyMode) {
                    CyberRakshaNavHost(prefs = prefs)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun checkAndRequestCorePermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.RECEIVE_SMS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestCorePermissionsLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val mime = intent.type ?: return

        if (mime == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim() ?: return
            if (sharedText.isBlank()) return
            analyzeAndRecordSharedText(sharedText, sourceLabel = "SHARED_SCAN")
            return
        }

        if (mime.startsWith("image/")) {
            val imageUri: android.net.Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            } ?: return

            Toast.makeText(applicationContext, com.cyberraksha.ai.core.CurrentStrings.trf("f_scanning_shared_image_for_qr_scam_text_efa661"), Toast.LENGTH_SHORT).show()
            com.cyberraksha.ai.engine.MediaScannerHelper.scanImageForQr(
                context = applicationContext,
                imageUri = imageUri,
                onResult = { qrPayload ->
                    if (!qrPayload.isNullOrBlank()) {
                        val upiResult = com.cyberraksha.ai.engine.UpiQrChecker.analyze(qrPayload)
                        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            val prefs = AppPreferences(applicationContext)
                            val guardian = prefs.guardianPhone.firstOrNull()
                            val db = Room.databaseBuilder(
                                applicationContext,
                                AppDatabase::class.java,
                                "cyber_raksha_db"
                            ).fallbackToDestructiveMigration().build()
                            db.threatIncidentDao().insertIncident(
                                ThreatIncidentEntity(
                                    incidentType = "SHARED_QR_SCAN",
                                    indicator = qrPayload.take(60),
                                    category = if (upiResult.isCollectRequest) "UPI_COLLECT_QR" else "UPI_QR",
                                    severity = upiResult.riskLevel,
                                    riskScore = upiResult.riskScore,
                                    description = upiResult.reasons.firstOrNull() ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_shared_qr_scanned_a1d6be")
                                )
                            )
                            db.close()
                            NotificationHelper.showExplainableAlert(
                                context = applicationContext,
                                title = com.cyberraksha.ai.core.CurrentStrings.trf("f_shared_qr_0_1_100_a5601a", upiResult.riskLevel, upiResult.riskScore.toInt()),
                                whyFlagged = upiResult.reasons.firstOrNull() ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_qr_code_analyzed_from_shared_image_79dea8"),
                                doNotAction = upiResult.doNotAction,
                                severity = upiResult.riskLevel,
                                notificationId = qrPayload.hashCode(),
                                guardianPhone = guardian
                            )
                        }
                    } else {
                        scanSharedImageViaOcr(imageUri)
                    }
                },
                onError = {
                    scanSharedImageViaOcr(imageUri)
                }
            )
        }
    }

    private fun scanSharedImageViaOcr(imageUri: android.net.Uri) {
        com.cyberraksha.ai.engine.MediaScannerHelper.scanImageForText(
            context = applicationContext,
            imageUri = imageUri,
            onResult = { text ->
                if (text.isNotBlank()) {
                    analyzeAndRecordSharedText(text.trim(), sourceLabel = "SHARED_OCR_SCAN")
                } else {
                    Toast.makeText(applicationContext, com.cyberraksha.ai.core.CurrentStrings.trf("f_no_qr_or_readable_text_found_in_shared_image_fbbcda"), Toast.LENGTH_SHORT).show()
                }
            },
            onError = { err ->
                Toast.makeText(applicationContext, com.cyberraksha.ai.core.CurrentStrings.trf("f_shared_image_scan_failed_0_9848ba", err), Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun analyzeAndRecordSharedText(sharedText: String, sourceLabel: String) {
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val assessment = UnifiedRiskEngine.evaluate(sharedText)
            val prefs = AppPreferences(applicationContext)
            val guardian = prefs.guardianPhone.firstOrNull()
            val db = Room.databaseBuilder(
                applicationContext,
                AppDatabase::class.java,
                "cyber_raksha_db"
            ).fallbackToDestructiveMigration().build()

            val incId = db.threatIncidentDao().insertIncident(
                ThreatIncidentEntity(
                    incidentType = sourceLabel,
                    indicator = assessment.extractedUrls.firstOrNull() ?: sharedText.take(40),
                    category = assessment.category,
                    severity = assessment.severity,
                    riskScore = assessment.riskScore,
                    description = com.cyberraksha.ai.core.CurrentStrings.trf("f_cross_app_scan_0_61fe42", assessment.reasons.firstOrNull() ?: assessment.category)
                )
            )

            if (assessment.severity == "CRITICAL" || assessment.severity == "HIGH") {
                NotificationHelper.showExplainableAlert(
                    context = applicationContext,
                    title = "Warning: ${assessment.category} (${assessment.riskScore.toInt()}/100)",
                    whyFlagged = assessment.reasons.firstOrNull() ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_suspicious_shared_content_detected_c1811f"),
                    doNotAction = assessment.recommendedAction,
                    severity = assessment.severity,
                    notificationId = sharedText.hashCode(),
                    guardianPhone = guardian
                )
            }

            try {
                val deviceId = prefs.deviceId.firstOrNull() ?: "android-device"
                val api = NetworkModule.getApiService()
                api.reportSecurityEvent(
                    SecurityEventApiRequest(
                        eventType = "SHARED_CONTENT_SCANNED",
                        severity = assessment.severity,
                        sourceComponent = "ANDROID_SHARE_TARGET",
                        deviceId = deviceId,
                        threatIndicator = assessment.extractedUrls.firstOrNull() ?: sharedText.take(50),
                        riskScore = assessment.riskScore,
                        detectionReason = assessment.category,
                        description = com.cyberraksha.ai.core.CurrentStrings.trf("f_scanned_shared_content_0_1_49d1b3", sourceLabel, assessment.category)
                    )
                )
                db.threatIncidentDao().markAsSynced(listOf(incId))
            } catch (_: Exception) {}

            db.close()
        }
    }
}

