package com.cyberraksha.ai.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cyberraksha.ai.ui.call_protection.CallScreeningHelper
import com.cyberraksha.ai.ui.call_protection.CallScreeningStatus
import com.cyberraksha.ai.vpn.CyberRakshaDnsVpnService

data class RealProtectionStatus(
    val smsPermissionGranted: Boolean = false,
    val callScreeningRoleHeld: Boolean = false,
    val notificationListenerEnabled: Boolean = false,
    val postNotificationsGranted: Boolean = true,
    val vpnConsentGranted: Boolean = false,
    val vpnServiceRunning: Boolean = false
) {
    fun computePosture(
        autonomousEnabled: Boolean,
        smsPref: Boolean,
        callPref: Boolean,
        webPref: Boolean
    ): String {
        if (!autonomousEnabled) return "PAUSED"
        val activeCount = listOf(
            smsPref && smsPermissionGranted,
            callPref && callScreeningRoleHeld,
            webPref && vpnServiceRunning,
            notificationListenerEnabled
        ).count { it }
        return when {
            activeCount >= 3 -> "PROTECTED"
            activeCount >= 1 -> "PARTIAL"
            else -> "ACTION_REQUIRED"
        }
    }
}

object ProtectionStatusHelper {
    fun inspect(context: Context): RealProtectionStatus {
        val smsGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED

        val callActive = CallScreeningHelper.getScreeningStatus(context) == CallScreeningStatus.ACTIVE

        val notifListenerActive = NotificationManagerCompat
            .getEnabledListenerPackages(context)
            .contains(context.packageName)

        val postNotifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val vpnConsent = runCatching { VpnService.prepare(context) == null }.getOrDefault(false)
        val vpnRunning = CyberRakshaDnsVpnService.isRunning

        return RealProtectionStatus(
            smsPermissionGranted = smsGranted,
            callScreeningRoleHeld = callActive,
            notificationListenerEnabled = notifListenerActive,
            postNotificationsGranted = postNotifGranted,
            vpnConsentGranted = vpnConsent,
            vpnServiceRunning = vpnRunning
        )
    }
}
