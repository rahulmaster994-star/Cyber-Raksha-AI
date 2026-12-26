package com.cyberraksha.ai.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.cyberraksha.ai.MainActivity
import android.R as AndroidR

object NotificationHelper {

    private const val TAG = "NotificationHelper"
    const val CHANNEL_CRITICAL = "cyber_raksha_critical"
    const val CHANNEL_HIGH     = "cyber_raksha_high"
    const val CHANNEL_GENERAL  = "cyber_raksha_general"

    fun createChannels(context: Context) {
        com.cyberraksha.ai.core.CurrentStrings.restore(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val criticalChannel = NotificationChannel(
            CHANNEL_CRITICAL,
            com.cyberraksha.ai.core.CurrentStrings.trf("f_critical_security_threats_f7cc5f"),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = com.cyberraksha.ai.core.CurrentStrings.trf("f_high_priority_critical_alerts_for_financial_frau_6d8cdf")
            enableVibration(true)
            setShowBadge(true)
        }

        val highChannel = NotificationChannel(
            CHANNEL_HIGH,
            com.cyberraksha.ai.core.CurrentStrings.trf("f_high_priority_alerts_7289fc"),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = com.cyberraksha.ai.core.CurrentStrings.trf("f_important_security_warnings_and_suspicious_activ_db09f5")
            enableVibration(true)
            setShowBadge(true)
        }

        val generalChannel = NotificationChannel(
            CHANNEL_GENERAL,
            com.cyberraksha.ai.core.CurrentStrings.trf("f_security_status_diagnostics_071113"),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = com.cyberraksha.ai.core.CurrentStrings.trf("f_general_security_updates_and_status_sync_notific_02027a")
        }

        manager.createNotificationChannels(listOf(criticalChannel, highChannel, generalChannel))
    }

    fun showNotification(
        context: Context,
        title: String,
        message: String,
        severity: String,
        notificationId: Int
    ): Boolean {
        // Ensure channels are created even if invoked before MainActivity launches
        createChannels(context)

        // Android 13+: check POST_NOTIFICATIONS permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ActivityCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                Log.w(TAG, "POST_NOTIFICATIONS permission NOT granted. Notification cannot be displayed.")
                return false
            }
        }

        val channel = when (severity.uppercase()) {
            "CRITICAL" -> CHANNEL_CRITICAL
            "HIGH"     -> CHANNEL_HIGH
            else       -> CHANNEL_GENERAL
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(AndroidR.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(
                when (severity.uppercase()) {
                    "CRITICAL" -> NotificationCompat.PRIORITY_MAX
                    "HIGH"     -> NotificationCompat.PRIORITY_HIGH
                    else       -> NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            Log.i(TAG, "Notification successfully posted: id=$notificationId, title='$title'")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post notification id=$notificationId", e)
            false
        }
    }

    /**
     * Posts an explainable security alert with direct action buttons:
     * - Call 1930 (National Cyber Crime Helpline)
     * - Optional Call Guardian (if configured)
     * - Report / Open App
     */
    fun showExplainableAlert(
        context: Context,
        title: String,
        whyFlagged: String,
        doNotAction: String,
        severity: String,
        notificationId: Int,
        guardianPhone: String? = null
    ): Boolean {
        createChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ActivityCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) return false
        }

        val channel = when (severity.uppercase()) {
            "CRITICAL" -> CHANNEL_CRITICAL
            "HIGH"     -> CHANNEL_HIGH
            else       -> CHANNEL_GENERAL
        }

        val openIntent = PendingIntent.getActivity(
            context, notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dial1930Intent = PendingIntent.getActivity(
            context, notificationId + 1,
            Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:1930")),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = com.cyberraksha.ai.core.CurrentStrings.trf("f_why_flagged_0_ndo_not_1_c11bd8", whyFlagged, doNotAction)
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(AndroidR.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(whyFlagged)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                when (severity.uppercase()) {
                    "CRITICAL" -> NotificationCompat.PRIORITY_MAX
                    "HIGH"     -> NotificationCompat.PRIORITY_HIGH
                    else       -> NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(openIntent)
            .addAction(AndroidR.drawable.ic_menu_call, com.cyberraksha.ai.core.CurrentStrings.trf("call1930"), dial1930Intent)
            .addAction(AndroidR.drawable.ic_menu_report_image, com.cyberraksha.ai.core.CurrentStrings.trf("f_report_4b1b4d"), openIntent)
            .setAutoCancel(true)

        if (!guardianPhone.isNullOrBlank()) {
            val dialGuardian = PendingIntent.getActivity(
                context, notificationId + 2,
                Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:${guardianPhone.trim()}")),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(AndroidR.drawable.ic_menu_call, com.cyberraksha.ai.core.CurrentStrings.trf("callGuardian"), dialGuardian)
        }

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post explainable alert id=$notificationId", e)
            false
        }
    }
}
