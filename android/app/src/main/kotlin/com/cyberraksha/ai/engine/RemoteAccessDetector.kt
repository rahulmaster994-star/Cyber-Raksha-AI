package com.cyberraksha.ai.engine

import android.content.Context
import android.content.pm.PackageManager

/**
 * Detects installed remote-access / screen-sharing apps commonly abused in KYC,
 * electricity-bill, and digital-arrest scams (AnyDesk, TeamViewer, QuickSupport, RustDesk, AirDroid).
 */
object RemoteAccessDetector {

    val KNOWN_REMOTE_ACCESS_PACKAGES = mapOf(
        "com.anydesk.anydeskandroid" to "AnyDesk",
        "com.teamviewer.quicksupport.market" to "TeamViewer QuickSupport",
        "com.teamviewer.teamviewer.market.mobile" to "TeamViewer Remote",
        "com.carriez.flutter_hbb" to "RustDesk",
        "com.sand.airdroid" to "AirDroid",
        "com.logmein.rescuemobile" to "LogMeIn Rescue",
        "com.realvnc.viewer.android" to "VNC Viewer",
        "com.zoho.assist.customer" to "Zoho Assist"
    )

    fun detectInstalled(context: Context): List<String> {
        val pm = context.packageManager
        val found = mutableListOf<String>()
        for ((pkg, label) in KNOWN_REMOTE_ACCESS_PACKAGES) {
            val installed = runCatching {
                pm.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
            if (installed) found.add("$label ($pkg)")
        }
        return found
    }

    fun isRemoteAccessPackage(packageName: String): Boolean =
        KNOWN_REMOTE_ACCESS_PACKAGES.containsKey(packageName.lowercase().trim())
}
