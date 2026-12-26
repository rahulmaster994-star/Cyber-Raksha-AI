package com.cyberraksha.ai.receiver

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.data.local.AppDatabase
import com.cyberraksha.ai.data.local.SmsAnalysisEntity
import com.cyberraksha.ai.data.local.ThreatIncidentEntity
import com.cyberraksha.ai.data.remote.NetworkModule
import com.cyberraksha.ai.data.remote.SecurityEventApiRequest
import com.cyberraksha.ai.engine.UnifiedRiskEngine
import com.cyberraksha.ai.notifications.NotificationHelper
import com.google.gson.Gson
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.firstOrNull
import java.util.concurrent.ConcurrentHashMap

class CyberRakshaSmsReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CyberRakshaSmsReceiver"
        // 5-second deduplication cache for multipart PDU reassembly
        private val recentAlertCache = ConcurrentHashMap<String, Long>()
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION && action != "android.provider.Telephony.SMS_RECEIVED") {
            return
        }

        val messages = try {
            Telephony.Sms.Intents.getMessagesFromIntent(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse SMS messages from broadcast intent", e)
            null
        }

        if (messages.isNullOrEmpty()) {
            Log.w(TAG, "SMS broadcast received but message list is empty or unparseable.")
            return
        }

        val sender = messages[0].displayOriginatingAddress
            ?: messages[0].originatingAddress
            ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_unknown_88183b")

        val fullBody = messages.joinToString("") {
            it.displayMessageBody ?: it.messageBody ?: ""
        }

        if (fullBody.isBlank()) {
            Log.w(TAG, "SMS broadcast received but message body is blank.")
            return
        }

        val maskedSender = SmsReceiverDiagnostics.maskSender(sender)
        Log.i(TAG, "SMS Broadcast intercepted: sender=$maskedSender, parts=${messages.size}, chars=${fullBody.length}")

        // Asynchronous processing using goAsync()
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                processIncomingSms(context, sender, fullBody, messages.size)
            } catch (e: Exception) {
                Log.e(TAG, "Unhandled exception processing incoming SMS", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun processIncomingSms(context: Context, sender: String, body: String, partsCount: Int) {
        val prefs = AppPreferences(context)

        val hasReceiveSms = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED

        val hasPostNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

        val autonomousEnabled = prefs.autonomousProtectionEnabled.firstOrNull() ?: true
        val smsProtectionEnabled = prefs.smsProtectionEnabled.firstOrNull() ?: true

        if (!autonomousEnabled || !smsProtectionEnabled) {
            Log.d(TAG, "SMS protection is toggled off in settings (autonomous=$autonomousEnabled, sms=$smsProtectionEnabled).")
            SmsReceiverDiagnostics.recordTrace(
                SmsReceiverDiagnostics.SmsTrace(
                    senderMasked = SmsReceiverDiagnostics.maskSender(sender),
                    partsCount = partsCount,
                    charLength = body.length,
                    category = "DISABLED",
                    riskScore = 0f,
                    severity = "LOW",
                    reasonsCount = 0,
                    notificationPosted = false,
                    incidentSaved = false,
                    permissionReceiveSms = hasReceiveSms,
                    permissionPostNotifications = hasPostNotif,
                    statusMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_protection_disabled_by_user_toggle_in_settings_bca117")
                )
            )
            return
        }

        // 1. Run Unified AI Risk Analysis
        val assessment = UnifiedRiskEngine.evaluate(body, sender)
        val maskedSender = SmsReceiverDiagnostics.maskSender(sender)
        Log.i(TAG, "SMS Evaluated: category=${assessment.category}, risk=${assessment.riskScore}, severity=${assessment.severity}")

        // 2. Multi-part Deduplication (5-second window)
        val deduplicationKey = "${sender}_${assessment.category}_${body.hashCode()}"
        val now = System.currentTimeMillis()
        val lastSeen = recentAlertCache[deduplicationKey]
        if (lastSeen != null && (now - lastSeen) < 5_000L) {
            Log.d(TAG, "Duplicate SMS threat suppressed within 5s deduplication window: $deduplicationKey")
            return
        }
        recentAlertCache[deduplicationKey] = now

        // 3. Database Persistence
        val db = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "cyber_raksha_db"
        ).fallbackToDestructiveMigration().build()

        var incidentSaved = false
        var notificationPosted = false
        var incidentId: Long = -1

        try {
            val gson = Gson()
            db.smsAnalysisDao().insertAnalysis(
                SmsAnalysisEntity(
                    messageHash = body.hashCode().toString(),
                    riskScore = assessment.riskScore,
                    riskLevel = assessment.severity,
                    fraudCategory = assessment.category,
                    detectionReasonsJson = gson.toJson(assessment.reasons),
                    recommendedAction = assessment.recommendedAction
                )
            )

            // 4. If Threat is Detected (HIGH or CRITICAL): Persist and Alert IMMEDIATELY
            if (assessment.severity == "HIGH" || assessment.severity == "CRITICAL") {
                val currentUserId = prefs.userEmail.firstOrNull() ?: prefs.userName.firstOrNull() ?: prefs.deviceId.firstOrNull()

                incidentId = db.threatIncidentDao().insertIncident(
                    ThreatIncidentEntity(
                        incidentType = "SMS",
                        indicator = sender,
                        category = assessment.category,
                        severity = assessment.severity,
                        riskScore = assessment.riskScore,
                        description = com.cyberraksha.ai.core.CurrentStrings.trf("f_automated_sms_threat_intercepted_from_0_1_6a1503", sender, assessment.reasons.firstOrNull() ?: assessment.category),
                        timestamp = System.currentTimeMillis(),
                        isSynced = false,
                        userId = currentUserId,
                        originalContent = body,
                        detectionExplanation = assessment.reasons.joinToString("; "),
                        recommendedAction = assessment.recommendedAction
                    )
                )
                incidentSaved = true

                // Truthful Alert Titles (SMS is warn-only — never claim "Blocked")
                val notificationTitle = when (assessment.category) {
                    "GOV_IMPERSONATION" -> com.cyberraksha.ai.core.CurrentStrings.trf("f_digital_arrest_police_scam_warning_867618")
                    "OTP_THEFT"          -> com.cyberraksha.ai.core.CurrentStrings.trf("f_critical_otp_theft_warning_b68142")
                    "UPI_FRAUD"          -> com.cyberraksha.ai.core.CurrentStrings.trf("f_upi_payment_fraud_sms_warning_8a422f")
                    "BANKING_FRAUD"      -> com.cyberraksha.ai.core.CurrentStrings.trf("f_fake_bank_kyc_suspension_warning_ab8060")
                    "DELIVERY_SCAM"      -> com.cyberraksha.ai.core.CurrentStrings.trf("f_delivery_phishing_sms_warning_f40d90")
                    "LOAN_SCAM", "LOAN_APP_SCAM" -> com.cyberraksha.ai.core.CurrentStrings.trf("f_unauthorized_loan_scam_warning_c5b4bd")
                    else                 -> com.cyberraksha.ai.core.CurrentStrings.trf("f_high_risk_fraud_sms_warning_e45fe8")
                }

                val guardianPhone = prefs.guardianPhone.firstOrNull()
                notificationPosted = NotificationHelper.showExplainableAlert(
                    context = context,
                    title = notificationTitle,
                    whyFlagged = com.cyberraksha.ai.core.CurrentStrings.trf("f_sender_0_1_17bb12", sender, assessment.reasons.firstOrNull() ?: assessment.category),
                    doNotAction = assessment.recommendedAction,
                    severity = assessment.severity,
                    notificationId = deduplicationKey.hashCode(),
                    guardianPhone = guardianPhone
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error persisting SMS incident to Room database", e)
        } finally {
            db.close()
        }

        // Record diagnostic trace
        SmsReceiverDiagnostics.recordTrace(
            SmsReceiverDiagnostics.SmsTrace(
                senderMasked = maskedSender,
                partsCount = partsCount,
                charLength = body.length,
                category = assessment.category,
                riskScore = assessment.riskScore,
                severity = assessment.severity,
                reasonsCount = assessment.reasons.size,
                notificationPosted = notificationPosted,
                incidentSaved = incidentSaved,
                permissionReceiveSms = hasReceiveSms,
                permissionPostNotifications = hasPostNotif,
                statusMessage = if (assessment.severity == "HIGH" || assessment.severity == "CRITICAL") {
                    com.cyberraksha.ai.core.CurrentStrings.trf("f_threat_intercepted_and_alert_issued_116afd")
                } else {
                    com.cyberraksha.ai.core.CurrentStrings.trf("f_message_analyzed_as_benign_2cfaf6")
                }
            )
        )

        // 5. Cloud Telemetry Sync (Bound by 3-second timeout so receiver finishes instantly)
        if (incidentSaved && incidentId > 0) {
            try {
                withTimeoutOrNull(3000L) {
                    val deviceId = prefs.deviceId.firstOrNull() ?: "android-device"
                    val backendUrl = prefs.backendUrl.firstOrNull() ?: AppPreferences.DEFAULT_BACKEND_URL
                    val api = NetworkModule.getApiService(backendUrl)

                    val response = api.reportSecurityEvent(
                        SecurityEventApiRequest(
                            eventType = "AUTOMATIC_SMS_THREAT_INTERCEPTED",
                            severity = assessment.severity,
                            sourceComponent = "ANDROID_SMS_RECEIVER",
                            deviceId = deviceId,
                            threatIndicator = assessment.extractedUrls.firstOrNull() ?: sender,
                            riskScore = assessment.riskScore,
                            detectionReason = assessment.reasons.firstOrNull() ?: assessment.category,
                            description = com.cyberraksha.ai.core.CurrentStrings.trf("f_autonomous_sms_fraud_detection_0_from_1_e8e6b4", assessment.category, sender),
                            rawPayload = "{\"sender\":\"$sender\",\"urls\":${Gson().toJson(assessment.extractedUrls)}}"
                        )
                    )

                    if (response.isSuccessful) {
                        val syncDb = Room.databaseBuilder(
                            context.applicationContext,
                            AppDatabase::class.java,
                            "cyber_raksha_db"
                        ).fallbackToDestructiveMigration().build()
                        syncDb.threatIncidentDao().markAsSynced(listOf(incidentId))
                        syncDb.close()
                        Log.i(TAG, "SMS threat telemetry synced to backend successfully.")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Offline/timeout syncing SMS telemetry; queued for WorkManager: ${e.message}")
            }
        }
    }
}
