package com.cyberraksha.ai.ui.call_protection

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telephony.PhoneNumberUtils
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.room.Room
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.data.local.AppDatabase
import com.cyberraksha.ai.data.local.ThreatIncidentEntity
import com.cyberraksha.ai.data.remote.NetworkModule
import com.cyberraksha.ai.data.remote.NumberCheckRequest
import com.cyberraksha.ai.data.remote.SecurityEventApiRequest
import com.cyberraksha.ai.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@RequiresApi(Build.VERSION_CODES.Q)
class CyberRakshaCallScreeningService : CallScreeningService() {

    companion object {
        private const val TAG = "CyberRakshaCallShield"
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        val rawHandle = callDetails.handle?.schemeSpecificPart ?: ""
        if (rawHandle.isBlank()) {
            allowCall(callDetails)
            return
        }

        // Safety 1: Never block emergency numbers under any circumstances
        try {
            if (PhoneNumberUtils.isEmergencyNumber(rawHandle)) {
                Log.i(TAG, "Emergency call identified ($rawHandle). Permitted immediately.")
                allowCall(callDetails)
                return
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error checking emergency number: ${e.message}")
        }

        // Safety 2: Check user's explicit "Not Spam" override first
        if (CallBlocklistStore.isNotSpam(applicationContext, rawHandle)) {
            Log.d(TAG, "Number explicitly marked Not Spam by user ($rawHandle). Permitted.")
            allowCall(callDetails)
            return
        }

        // Note: Network-provided callerDisplayName is intentionally NOT trusted (trivially spoofed).
        // Only saved address book contacts (contactDisplayName) are treated as recognized contacts.
        val contactName = callDetails.contactDisplayName?.toString()?.trim() ?: ""
        if (contactName.isNotBlank()) {
            Log.d(TAG, "Saved contact call ($rawHandle, '$contactName'). Permitted.")
            allowCall(callDetails)
            return
        }

        serviceScope.launch {
            val prefs = AppPreferences(applicationContext)
            val autoEnabled = prefs.autonomousProtectionEnabled.firstOrNull() ?: true
            val callEnabled = prefs.callProtectionEnabled.firstOrNull() ?: true
            val blockingEnabled = prefs.callBlockingEnabled.firstOrNull() ?: true

            if (!autoEnabled || !callEnabled) {
                Log.d(TAG, "Call protection is disabled in settings. Allowing call.")
                allowCall(callDetails)
                return@launch
            }

            // Fast offline check 1: user's own blocklist (allowlist already won above).
            // Synced spam numbers are handled separately below: HIGH = warn only
            // (e.g. unverified FTC complaints), CRITICAL authority = may block.
            val locallyBlocked = CallBlocklistStore.isBlocked(applicationContext, rawHandle)
            val syncedEntry = com.cyberraksha.ai.core.ThreatListStore
                .getSyncedEntry(applicationContext, rawHandle)
            val guardianPhone = prefs.guardianPhone.firstOrNull()
            val cached = CallBlocklistStore.getCachedReputation(applicationContext, rawHandle)
            val traiPrefix = CallBlocklistStore.classifyTraiPrefix(rawHandle)
            val isTraiService = traiPrefix == TraiPrefixType.SERVICE_1600_BFSI_GOVT ||
                traiPrefix == TraiPrefixType.SERVICE_1601_OTHER

            if (locallyBlocked) {
                if (blockingEnabled) {
                    val response = CallResponse.Builder()
                        .setDisallowCall(true)
                        .setRejectCall(true)
                        .setSkipCallLog(false)
                        .setSkipNotification(false)
                        .build()
                    respondToCall(callDetails, response)
                } else {
                    allowCall(callDetails)
                }
                NotificationHelper.showExplainableAlert(
                    context = applicationContext,
                    title = if (blockingEnabled) com.cyberraksha.ai.core.CurrentStrings.trf("f_blocked_scam_call_offline_list_3ab45f") else com.cyberraksha.ai.core.CurrentStrings.trf("f_scam_call_warning_offline_list_94ea47"),
                    whyFlagged = com.cyberraksha.ai.core.CurrentStrings.trf("f_caller_0_matched_your_local_blocklist_or_synced_d334d6", rawHandle),
                    doNotAction = com.cyberraksha.ai.core.CurrentStrings.trf("f_do_not_call_back_or_share_otp_pin_or_banking_det_324905"),
                    severity = "CRITICAL",
                    notificationId = rawHandle.hashCode(),
                    guardianPhone = guardianPhone
                )
                return@launch
            }

            // Fast offline check 2: TRAI series are neutral labels.
            // 140xx promotional: label only, never auto-block/tag spam on prefix
            // (the user's DND choice governs). 1600xx/1601xx service: info only,
            // never blocked/filtered on prefix.
            if (traiPrefix == TraiPrefixType.PROMOTIONAL_140) {
                NotificationHelper.showNotification(
                    context = applicationContext,
                    title = com.cyberraksha.ai.core.CurrentStrings.trf("f_telemarketing_call_140_series_cedc35"),
                    message = com.cyberraksha.ai.core.CurrentStrings.trf("f_caller_0_ntrai_registered_promotional_telemarket_fa2eae", rawHandle),
                    severity = "LOW",
                    notificationId = rawHandle.hashCode()
                )
            } else if (isTraiService) {
                NotificationHelper.showNotification(
                    context = applicationContext,
                    title = com.cyberraksha.ai.core.CurrentStrings.trf("f_service_call_trai_160_series_baf365"),
                    message = if (traiPrefix == TraiPrefixType.SERVICE_1600_BFSI_GOVT)
                        com.cyberraksha.ai.core.CurrentStrings.trf("f_caller_0_trai_160_series_is_allocated_for_author_5f97b6", rawHandle)
                    else rawHandle,
                    severity = "LOW",
                    notificationId = rawHandle.hashCode()
                )
                allowCall(callDetails)
                return@launch
            }

            // Fast offline check 2a: synced spam-number list (expiry already pruned).
            if (syncedEntry != null) {
                if (syncedEntry.riskLevel.equals("CRITICAL", ignoreCase = true)) {
                    if (blockingEnabled) {
                        respondToCall(callDetails, CallResponse.Builder()
                            .setDisallowCall(true).setRejectCall(true)
                            .setSkipCallLog(false).setSkipNotification(false).build())
                    } else {
                        allowCall(callDetails)
                    }
                    NotificationHelper.showExplainableAlert(
                        context = applicationContext,
                        title = if (blockingEnabled) com.cyberraksha.ai.core.CurrentStrings.trf("f_blocked_scam_call_offline_list_3ab45f") else com.cyberraksha.ai.core.CurrentStrings.trf("f_scam_call_warning_offline_list_94ea47"),
                        whyFlagged = com.cyberraksha.ai.core.CurrentStrings.trf("f_caller_0_matched_your_local_blocklist_or_synced_d334d6", rawHandle),
                        doNotAction = com.cyberraksha.ai.core.CurrentStrings.trf("f_do_not_call_back_or_share_otp_pin_or_banking_det_324905"),
                        severity = "CRITICAL",
                        notificationId = rawHandle.hashCode(),
                        guardianPhone = guardianPhone
                    )
                    return@launch
                } else {
                    // HIGH (incl. unverified FTC complaints): warn, let it ring.
                    allowCall(callDetails)
                    NotificationHelper.showNotification(
                        context = applicationContext,
                        title = com.cyberraksha.ai.core.CurrentStrings.trf("f_suspicious_caller_warning_2d60a1"),
                        message = com.cyberraksha.ai.core.CurrentStrings.trf("f_caller_0_nreason_1_nadvice_exercise_caution_do_n_9128cf", rawHandle, syncedEntry.source),
                        severity = "HIGH",
                        notificationId = rawHandle.hashCode()
                    )
                    return@launch
                }
            }

            // Fast offline check 2b: Remote-access apps installed while suspicious call arrives -> loud warning
            val installedRemoteTools = com.cyberraksha.ai.engine.RemoteAccessDetector.detectInstalled(applicationContext)
            if (installedRemoteTools.isNotEmpty() && (traiPrefix == TraiPrefixType.PROMOTIONAL_140 || cached != null)) {
                NotificationHelper.showExplainableAlert(
                    context = applicationContext,
                    title = com.cyberraksha.ai.core.CurrentStrings.trf("f_remote_access_app_warning_5b06e7"),
                    whyFlagged = com.cyberraksha.ai.core.CurrentStrings.trf("f_installed_remote_access_app_s_detected_during_ca_4ecaf6", installedRemoteTools.joinToString()),
                    doNotAction = com.cyberraksha.ai.core.CurrentStrings.trf("f_never_open_anydesk_teamviewer_rustdesk_or_read_a_2a36af"),
                    severity = "CRITICAL",
                    notificationId = ("remote_" + rawHandle).hashCode()
                )
            }

            // Fast offline check 3: Cached CRITICAL reputation (offline-safe immediate block)
            if (cached != null && cached.riskLevel.equals("CRITICAL", ignoreCase = true)) {
                if (blockingEnabled) {
                    val response = CallResponse.Builder()
                        .setDisallowCall(true)
                        .setRejectCall(true)
                        .setSkipCallLog(false)
                        .setSkipNotification(false)
                        .build()
                    respondToCall(callDetails, response)
                } else {
                    allowCall(callDetails)
                }
                NotificationHelper.showNotification(
                    context = applicationContext,
                    title = if (blockingEnabled) com.cyberraksha.ai.core.CurrentStrings.trf("f_scam_call_blocked_offline_cache_fce2a0") else com.cyberraksha.ai.core.CurrentStrings.trf("f_critical_threat_call_warning_642077"),
                    message = com.cyberraksha.ai.core.CurrentStrings.trf("f_caller_0_ncategory_1_445f35", cached.normalizedNumber, cached.category),
                    severity = "CRITICAL",
                    notificationId = rawHandle.hashCode()
                )
                return@launch
            }

            val registeredId = prefs.deviceId.firstOrNull() ?: "android-call-screener"
            val backendUrl = prefs.backendUrl.firstOrNull() ?: AppPreferences.DEFAULT_BACKEND_URL
            val api = NetworkModule.getApiService(backendUrl)

            // Backend enriches within strict 2.5s timeout; fail-open if offline
            val result = withTimeoutOrNull(2500L) {
                try {
                    val res = api.checkNumber(
                        NumberCheckRequest(
                            deviceId = registeredId,
                            phoneNumber = rawHandle
                        )
                    )
                    if (res.isSuccessful) res.body() else null
                } catch (e: Exception) {
                    Log.w(TAG, "Call reputation check failed or offline: ${e.message}")
                    null
                }
            }

            // Cache fresh backend reputation for future offline decisions
            if (result != null) {
                val score = when (result.riskLevel.uppercase()) {
                    "CRITICAL" -> 95.0f
                    "HIGH" -> 75.0f
                    "MEDIUM" -> 50.0f
                    else -> 10.0f
                }
                CallBlocklistStore.cacheReputation(
                    applicationContext,
                    rawHandle,
                    result.riskLevel,
                    result.fraudCategory ?: "UNKNOWN",
                    score
                )
                if (result.riskLevel.equals("CRITICAL", ignoreCase = true)) {
                    CallBlocklistStore.blockNumber(applicationContext, rawHandle)
                }
            }

            val db = Room.databaseBuilder(
                applicationContext,
                AppDatabase::class.java,
                "cyber_raksha_db"
            ).fallbackToDestructiveMigration().build()

            val currentUserId = prefs.userEmail.firstOrNull() ?: prefs.userName.firstOrNull() ?: prefs.deviceId.firstOrNull()

            try {
                if (result != null && result.riskLevel.equals("CRITICAL", ignoreCase = true)) {
                    val category = result.fraudCategory ?: "EXTORTION_OR_DIGITAL_ARREST"

                    if (blockingEnabled) {
                        // High probability fraud / digital arrest attempt: reject call
                        val response = CallResponse.Builder()
                            .setDisallowCall(true)
                            .setRejectCall(true)
                            .setSkipCallLog(false)
                            .setSkipNotification(false)
                            .build()

                        respondToCall(callDetails, response)
                        Log.i(TAG, "BLOCKED CRITICAL fraud call from $rawHandle ($category)")
                    } else {
                        // User opted for warn-only
                        allowCall(callDetails)
                        Log.w(TAG, "CRITICAL fraud call detected but user configured warn-only: $rawHandle")
                    }

                    // 1. Record in local incident table with unified architecture
                    val incId = db.threatIncidentDao().insertIncident(
                        ThreatIncidentEntity(
                            incidentType = "CALL",
                            indicator = rawHandle,
                            category = category,
                            severity = "CRITICAL",
                            riskScore = 95.0f,
                            description = if (blockingEnabled) com.cyberraksha.ai.core.CurrentStrings.trf("f_blocked_extortion_fraud_call_from_0_1_e0b765", rawHandle, category) else com.cyberraksha.ai.core.CurrentStrings.trf("f_warned_of_critical_extortion_call_from_0_1_bf3775", rawHandle, category),
                            timestamp = System.currentTimeMillis(),
                            isSynced = false,
                            userId = currentUserId,
                            originalContent = com.cyberraksha.ai.core.CurrentStrings.trf("f_incoming_call_from_0_80623f", rawHandle),
                            detectionExplanation = com.cyberraksha.ai.core.CurrentStrings.trf("f_high_confidence_digital_arrest_telecom_impersona_18874a"),
                            recommendedAction = if (blockingEnabled) com.cyberraksha.ai.core.CurrentStrings.trf("f_call_was_screened_and_blocked_automatically_951353") else com.cyberraksha.ai.core.CurrentStrings.trf("f_do_not_engage_do_not_transfer_money_or_share_ide_6410b7")
                        )
                    )

                    // 2. High-priority notification
                    NotificationHelper.showNotification(
                        context = applicationContext,
                        title = if (blockingEnabled) com.cyberraksha.ai.core.CurrentStrings.trf("f_scam_call_blocked_d44270") else com.cyberraksha.ai.core.CurrentStrings.trf("f_critical_threat_call_warning_fa4bf7"),
                        message = "Caller: ${result.normalizedNumber}\nCategory: $category\nAction: ${if (blockingEnabled) "Automatically blocked" else "Warning issued - do not answer"}",
                        severity = "CRITICAL",
                        notificationId = rawHandle.hashCode()
                    )

                    // 3. Telemetry
                    try {
                        api.reportSecurityEvent(
                            SecurityEventApiRequest(
                                eventType = if (blockingEnabled) "CALL_FRAUD_INTERCEPTED" else "CALL_FRAUD_WARNED",
                                severity = "CRITICAL",
                                sourceComponent = "ANDROID_CALL_SCREENING",
                                deviceId = registeredId,
                                threatIndicator = rawHandle,
                                riskScore = 95.0f,
                                detectionReason = category,
                                description = com.cyberraksha.ai.core.CurrentStrings.trf("f_incoming_scam_call_from_0_1_0e5e3a", rawHandle, category)
                            )
                        )
                        db.threatIncidentDao().markAsSynced(listOf(incId))
                    } catch (_: Exception) {}

                } else if (result != null && result.riskLevel.equals("HIGH", ignoreCase = true)) {
                    // High risk: fail-open allow ring but display warning notification
                    allowCall(callDetails)
                    Log.w(TAG, "WARNING: Suspicious call permitted to ring from $rawHandle")

                    val category = result.fraudCategory ?: "SUSPICIOUS_CALL"

                    val incId = db.threatIncidentDao().insertIncident(
                        ThreatIncidentEntity(
                            incidentType = "CALL",
                            indicator = rawHandle,
                            category = category,
                            severity = "HIGH",
                            riskScore = 75.0f,
                            description = com.cyberraksha.ai.core.CurrentStrings.trf("f_suspicious_call_from_0_reported_for_1_7ac770", rawHandle, category),
                            timestamp = System.currentTimeMillis(),
                            isSynced = false,
                            userId = currentUserId,
                            originalContent = com.cyberraksha.ai.core.CurrentStrings.trf("f_incoming_call_from_0_80623f", rawHandle),
                            detectionExplanation = com.cyberraksha.ai.core.CurrentStrings.trf("f_number_has_multiple_fraud_complaints_or_untruste_053d0b"),
                            recommendedAction = com.cyberraksha.ai.core.CurrentStrings.trf("f_verify_caller_identity_independently_never_share_67b29d")
                        )
                    )

                    NotificationHelper.showNotification(
                        context = applicationContext,
                        title = com.cyberraksha.ai.core.CurrentStrings.trf("f_suspicious_caller_warning_2d60a1"),
                        message = com.cyberraksha.ai.core.CurrentStrings.trf("f_caller_0_nreason_1_nadvice_exercise_caution_do_n_9128cf", result.normalizedNumber, category),
                        severity = "HIGH",
                        notificationId = rawHandle.hashCode()
                    )

                    try {
                        api.reportSecurityEvent(
                            SecurityEventApiRequest(
                                eventType = "SUSPICIOUS_CALL_WARNED",
                                severity = "HIGH",
                                sourceComponent = "ANDROID_CALL_SCREENING",
                                deviceId = registeredId,
                                threatIndicator = rawHandle,
                                riskScore = 75.0f,
                                detectionReason = category,
                                description = com.cyberraksha.ai.core.CurrentStrings.trf("f_warned_user_of_incoming_suspicious_call_from_0_952494", rawHandle)
                            )
                        )
                        db.threatIncidentDao().markAsSynced(listOf(incId))
                    } catch (_: Exception) {}

                } else {
                    // Safe / Unflagged / Fail-Open
                    allowCall(callDetails)
                }
            } finally {
                db.close()
            }
        }
    }

    private fun allowCall(callDetails: Call.Details) {
        val response = CallResponse.Builder()
            .setDisallowCall(false)
            .build()
        respondToCall(callDetails, response)
    }
}
