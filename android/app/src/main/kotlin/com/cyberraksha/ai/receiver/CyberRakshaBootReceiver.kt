package com.cyberraksha.ai.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.util.Log
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.vpn.CyberRakshaDnsVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * Restores active protection services (such as the DNS Web Shield VPN) after device boot
 * or app update, only if the user enabled them and already granted OS VPN consent.
 */
class CyberRakshaBootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CyberRakshaBoot"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = AppPreferences(context.applicationContext)
                val autoEnabled = prefs.autonomousProtectionEnabled.firstOrNull() ?: true
                val webEnabled = prefs.webProtectionEnabled.firstOrNull() ?: true

                if (autoEnabled && webEnabled) {
                    val vpnIntent = VpnService.prepare(context.applicationContext)
                    if (vpnIntent == null) {
                        Log.i(TAG, "Restoring Cyber Raksha DNS Web Shield VPN after $action")
                        CyberRakshaDnsVpnService.start(context.applicationContext)
                    } else {
                        Log.i(TAG, "VPN consent not granted; skipping auto-restore after $action")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed restoring services after $action: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
