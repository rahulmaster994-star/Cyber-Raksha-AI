package com.cyberraksha.ai.engine

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build

data class ApkRiskResult(
    val packageName: String,
    val appLabel: String,
    val riskScore: Float,
    val riskLevel: String,
    val dangerousPermissions: List<String>,
    val reasons: List<String>,
    val isDebugSigned: Boolean,
    val uninstallGuidance: List<String>
)

/**
 * On-device APK & installed-package risk checker.
 * Evaluates dangerous permission combos, brand impersonation, and debug signing.
 */
object ApkRiskChecker {

    private val HIGH_RISK_PERMS = setOf(
        "android.permission.RECEIVE_SMS",
        "android.permission.READ_SMS",
        "android.permission.SEND_SMS",
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.READ_CALL_LOG",
        "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"
    )

    private val OFFICIAL_BRAND_PREFIXES = mapOf(
        "sbi" to listOf("com.sbi."),
        "hdfc" to listOf("com.snapwork.hdfc", "com.hdfc"),
        "icici" to listOf("com.csam.icici", "com.icici"),
        "paytm" to listOf("net.one97.paytm"),
        "phonepe" to listOf("com.phonepe."),
        "axis" to listOf("com.axis."),
        "yono" to listOf("com.sbi.")
    )

    fun assessMetadata(
        packageName: String,
        appLabel: String,
        requestedPermissions: List<String>,
        isDebugSigned: Boolean
    ): ApkRiskResult {
        val pkgLow = packageName.lowercase()
        val labelLow = appLabel.lowercase()
        val matchedDanger = requestedPermissions.filter { HIGH_RISK_PERMS.contains(it) }
        val reasons = mutableListOf<String>()
        var score = 0f

        if (isDebugSigned) {
            score += 35f
            reasons.add("APK is signed with a debug certificate — never used by official banking or government apps.")
        }

        if (matchedDanger.contains("android.permission.BIND_ACCESSIBILITY_SERVICE")) {
            score += 40f
            reasons.add("Requests Accessibility Service — commonly abused by banking trojans to read OTPs and auto-tap payments.")
        }

        val hasSms = matchedDanger.any { it.contains("SMS") }
        val hasOverlay = matchedDanger.contains("android.permission.SYSTEM_ALERT_WINDOW")
        val hasInstall = matchedDanger.contains("android.permission.REQUEST_INSTALL_PACKAGES")
        if (hasSms) {
            score += 25f
            reasons.add("Requests SMS read/receive/send permissions (OTP interception risk).")
        }
        if (hasOverlay) {
            score += 20f
            reasons.add("Requests screen overlay permission (fake login screen phishing risk).")
        }
        if (hasInstall) {
            score += 20f
            reasons.add("Requests permission to install additional unknown APKs (dropper risk).")
        }

        for ((brand, officialPrefixes) in OFFICIAL_BRAND_PREFIXES) {
            val claimsBrand = labelLow.contains(brand) || pkgLow.contains(brand)
            val isOfficial = officialPrefixes.any { pkgLow.startsWith(it) }
            if (claimsBrand && !isOfficial) {
                score += 40f
                reasons.add("Potential brand impersonation: references '$brand' but package '$packageName' is not an official prefix.")
                break
            }
        }

        score = score.coerceIn(0f, 100f)
        val level = when {
            score >= 80f -> "CRITICAL"
            score >= 55f -> "HIGH"
            score >= 25f -> "MEDIUM"
            else -> "LOW"
        }

        val guidance = if (level in listOf("CRITICAL", "HIGH")) {
            listOf(
                "DO NOT install or open this APK.",
                "If already installed: Settings -> Apps -> $appLabel -> Uninstall.",
                "If it had Accessibility/Device Admin enabled, disable that first.",
                "Run Google Play Protect scan and change your banking/UPI PINs immediately.",
                "Call 1930 if money was debited."
            )
        } else {
            listOf("Install banking and utility apps only from Google Play Store or official bank links.")
        }

        return ApkRiskResult(
            packageName = packageName,
            appLabel = appLabel,
            riskScore = score,
            riskLevel = level,
            dangerousPermissions = matchedDanger,
            reasons = reasons.ifEmpty { listOf("No high-risk permission combos or impersonation indicators detected.") },
            isDebugSigned = isDebugSigned,
            uninstallGuidance = guidance
        )
    }

    fun scanInstalledRiskyApps(context: Context): List<ApkRiskResult> {
        return runCatching {
            val pm = context.packageManager
            val flags = PackageManager.GET_PERMISSIONS or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES
                else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
            val packages = pm.getInstalledPackages(flags)
            packages.mapNotNull { info ->
                val isSystem = ((info.applicationInfo?.flags ?: 0) and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                if (isSystem || info.packageName == context.packageName) return@mapNotNull null
                val label = info.applicationInfo?.loadLabel(pm)?.toString() ?: info.packageName
                val perms = info.requestedPermissions?.toList() ?: emptyList()
                val res = assessMetadata(info.packageName, label, perms, isDebugCertificate(info))
                if (res.riskLevel in listOf("MEDIUM", "HIGH", "CRITICAL")) res else null
            }.sortedByDescending { it.riskScore }
        }.getOrDefault(emptyList())
    }

    fun inspectInstalledPackage(context: Context, packageName: String): ApkRiskResult? {
        return runCatching {
            val pm = context.packageManager
            val flags = PackageManager.GET_PERMISSIONS or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES
                else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
            val info: PackageInfo = pm.getPackageInfo(packageName.trim(), flags)
            val label = info.applicationInfo?.loadLabel(pm)?.toString() ?: packageName
            val perms = info.requestedPermissions?.toList() ?: emptyList()
            val debugSigned = isDebugCertificate(info)
            assessMetadata(info.packageName, label, perms, debugSigned)
        }.getOrNull()
    }

    /**
     * Inspects a downloaded .apk file selected via the Android document picker.
     * Copies the URI to a temporary file inside cacheDir, parses its manifest/signing info
     * using getPackageArchiveInfo, and deletes the temporary copy in a finally block.
     */
    fun inspectApkFile(context: Context, uri: android.net.Uri): ApkRiskResult? {
        val tempFile = java.io.File.createTempFile("cr_apk_scan_", ".apk", context.cacheDir)
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return null

            val pm = context.packageManager
            val flags = PackageManager.GET_PERMISSIONS or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES
                else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
            val info: PackageInfo = pm.getPackageArchiveInfo(tempFile.absolutePath, flags) ?: return null
            info.applicationInfo?.let { appInfo ->
                appInfo.sourceDir = tempFile.absolutePath
                appInfo.publicSourceDir = tempFile.absolutePath
            }
            val label = info.applicationInfo?.loadLabel(pm)?.toString() ?: info.packageName
            val perms = info.requestedPermissions?.toList() ?: emptyList()
            val debugSigned = isDebugCertificate(info)
            assessMetadata(info.packageName, label, perms, debugSigned)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun isDebugCertificate(info: PackageInfo): Boolean {
        val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return false
        return runCatching {
            val factory = java.security.cert.CertificateFactory.getInstance("X.509")
            val cert = factory.generateCertificate(sigBytes.inputStream()) as java.security.cert.X509Certificate
            cert.subjectX500Principal.name.contains("CN=Android Debug", ignoreCase = true)
        }.getOrDefault(false)
    }
}
