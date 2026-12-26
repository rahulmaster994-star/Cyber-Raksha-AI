package com.cyberraksha.ai.sync

import android.content.Context
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.data.local.AppDatabase
import com.cyberraksha.ai.data.remote.NetworkModule
import com.cyberraksha.ai.data.remote.SecurityEventApiRequest
import com.cyberraksha.ai.data.repository.NotificationRepository
import com.cyberraksha.ai.domain.usecase.SyncNotificationsUseCase
import com.cyberraksha.ai.vpn.CyberRakshaDnsVpnService
import kotlinx.coroutines.flow.firstOrNull

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val prefs   = AppPreferences(applicationContext)
            val baseUrl = prefs.backendUrl.firstOrNull() ?: AppPreferences.DEFAULT_BACKEND_URL
            val deviceId = prefs.deviceId.firstOrNull() ?: "DEVICE-${android.os.Build.MODEL}"
            NetworkModule.setDeviceToken(prefs.deviceToken.firstOrNull())
            val api     = NetworkModule.createApiService(baseUrl)
            val db      = Room.databaseBuilder(
                applicationContext,
                AppDatabase::class.java,
                "cyber_raksha_db"
            ).fallbackToDestructiveMigration().build()

            // 1. Sync notifications from backend
            val syncUseCase = SyncNotificationsUseCase(
                notificationRepository = NotificationRepository(api, db.notificationDao()),
                prefs = prefs
            )
            val notifSuccess = try { syncUseCase() } catch (_: Exception) { false }

            // 2. Sync local unsynced threat incidents to backend security events
            try {
                val unsyncedIncidents = db.threatIncidentDao().getUnsyncedIncidents()
                val syncedIds = mutableListOf<Long>()
                for (incident in unsyncedIncidents) {
                    val event = SecurityEventApiRequest(
                        eventType = incident.incidentType,
                        severity = incident.severity,
                        sourceComponent = "ANDROID_${incident.incidentType}",
                        deviceId = deviceId,
                        threatIndicator = incident.indicator,
                        riskScore = incident.riskScore / 100f,
                        detectionReason = incident.category,
                        description = "Autonomous detection on Android device: ${incident.incidentType} - ${incident.description}",
                        rawPayload = incident.indicator
                    )
                    val response = api.reportSecurityEvent(event)
                    if (response.isSuccessful) {
                        syncedIds.add(incident.id)
                    }
                }
                if (syncedIds.isNotEmpty()) {
                    db.threatIncidentDao().markAsSynced(syncedIds)
                }
            } catch (_: Exception) {
                // Non-fatal incident sync error; continue
            }

            // 3. Pull threat intelligence indicators into local DNS protection cache
            try {
                val indicatorsRes = api.getThreatIndicators()
                if (indicatorsRes.isSuccessful) {
                    val indicators = indicatorsRes.body().orEmpty()
                    val domains = indicators
                        .filter { it.indicatorType.equals("DOMAIN", ignoreCase = true) || it.indicatorType.equals("URL", ignoreCase = true) }
                        .map { it.indicatorValue.replace("https://", "").replace("http://", "").split("/").first().trim().lowercase() }
                        .filter { it.isNotEmpty() && it.contains(".") }
                    if (domains.isNotEmpty()) {
                        CyberRakshaDnsVpnService.addBlockedDomains(domains)
                        com.cyberraksha.ai.core.ThreatListStore.saveDomains(applicationContext, domains)
                    }
                }
            } catch (_: Exception) {
                // Non-fatal threat intel pull error; continue
            }

            // 4. Pull spam-call numbers (replace-with-expiry + tombstones).
            // FTC-sourced numbers are HIGH warn-only; authority CRITICAL may block.
            try {
                val nowMs = System.currentTimeMillis()
                val entries = mutableListOf<com.cyberraksha.ai.core.SyncedSpamNumber>()
                var tombstones = emptyList<String>()
                var skip = 0
                var total = Int.MAX_VALUE
                var firstPageOk = false
                while (skip < total && skip < 5000) {
                    val res = api.getSpamNumbers(deviceId = deviceId, skip = skip, limit = 1000)
                    if (!res.isSuccessful) break
                    val body = res.body() ?: break
                    firstPageOk = true
                    total = body.total
                    if (skip == 0) tombstones = body.tombstones.map { it.phoneNumber }
                    entries += body.numbers.map { dto ->
                        com.cyberraksha.ai.core.SyncedSpamNumber(
                            number = dto.phoneNumber,
                            riskLevel = dto.riskLevel,
                            expiresAtMs = com.cyberraksha.ai.core.SpamNumberListLogic
                                .parseExpiryMs(dto.expiresAt, nowMs),
                            source = dto.source
                        )
                    }
                    if (body.count == 0) break
                    skip += body.count
                }
                if (firstPageOk) {
                    com.cyberraksha.ai.core.ThreatListStore.replaceScamNumbers(
                        applicationContext, entries, tombstones
                    )
                }
            } catch (_: Exception) {
                // Non-fatal spam-number sync error; cached list keeps its expiry
            }

            db.close()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}


