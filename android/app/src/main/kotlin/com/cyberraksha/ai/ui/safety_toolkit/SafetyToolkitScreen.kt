package com.cyberraksha.ai.ui.safety_toolkit

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.engine.*
import com.cyberraksha.ai.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Minimal functional screen exposing all Phase C + Addendum real-time on-device tools:
 * UPI/QR (paste + gallery + camera), Screenshot OCR, Clipboard UPI, APK + installed app scan,
 * Remote-access detector, Email checker, Opt-in Notification apps, DNS strict mode,
 * Family code word + guardian Call/SMS fallback, and SIM-Swap guidance.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafetyToolkitScreen(
    prefs: AppPreferences,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = com.cyberraksha.ai.core.LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        strings.tabUpiQr,
        strings.tabOcr,
        strings.tabAppsApk,
        strings.tabEmail,
        strings.tabSettings,
        strings.tabSimSwap
    )

    // UPI state
    var upiInput by remember { mutableStateOf("") }
    var upiResult by remember { mutableStateOf<UpiScanResult?>(null) }
    var upiStatus by remember { mutableStateOf<String?>(null) }

    // OCR state
    var ocrText by remember { mutableStateOf("") }
    var ocrEval by remember { mutableStateOf<RiskAssessment?>(null) }
    var ocrStatus by remember { mutableStateOf<String?>(null) }

    // APK & remote-access state
    var apkPackage by remember { mutableStateOf("") }
    var apkResult by remember { mutableStateOf<ApkRiskResult?>(null) }
    var apkError by remember { mutableStateOf<String?>(null) }
    var riskyInstalled by remember { mutableStateOf<List<ApkRiskResult>>(emptyList()) }
    var remoteApps by remember { mutableStateOf<List<String>>(emptyList()) }

    // Email state
    var emailFrom by remember { mutableStateOf("") }
    var emailReplyTo by remember { mutableStateOf("") }
    var emailSubject by remember { mutableStateOf("") }
    var emailBody by remember { mutableStateOf("") }
    var emailResult by remember { mutableStateOf<EmailRiskResult?>(null) }

    // Settings / Opt-in toggles / Family code word
    val waOn by prefs.whatsappProtectionEnabled.collectAsState(initial = true)
    val tgOn by prefs.telegramProtectionEnabled.collectAsState(initial = true)
    val gmailOn by prefs.gmailProtectionEnabled.collectAsState(initial = false)
    val outlookOn by prefs.outlookProtectionEnabled.collectAsState(initial = false)
    val igOn by prefs.instagramProtectionEnabled.collectAsState(initial = false)
    val dnsStrictOn by prefs.dnsStrictBlockEnabled.collectAsState(initial = false)
    val lightThemeOn by prefs.lightThemeEnabled.collectAsState(initial = false)
    val reducedMotionOn by prefs.reducedMotionEnabled.collectAsState(initial = false)
    val savedGuardian by prefs.guardianPhone.collectAsState(initial = "")
    val savedCodeWord by prefs.familyCodeWord.collectAsState(initial = "")
    var guardianInput by remember(savedGuardian) { mutableStateOf(savedGuardian ?: "") }
    var codeWordInput by remember(savedCodeWord) { mutableStateOf(savedCodeWord ?: "") }
    var codeWordVerifyInput by remember { mutableStateOf("") }
    var codeWordVerifyResult by remember { mutableStateOf<String?>(null) }

    val activeTheme = when (selectedTab) {
        0 -> FeatureTheme.PAYMENTS
        1 -> FeatureTheme.WEB
        2 -> FeatureTheme.CHATS
        3 -> FeatureTheme.CHATS
        4 -> FeatureTheme.FAMILY
        else -> FeatureTheme.ALERTS
    }

    // Launchers: Gallery QR, Camera QR, Gallery OCR
    val qrGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            upiStatus = "Scanning QR image..."
            MediaScannerHelper.scanImageForQr(
                context = context,
                imageUri = uri,
                onResult = { decoded ->
                    if (decoded.isNullOrBlank()) {
                        upiStatus = "No QR code found in the selected image."
                    } else {
                        upiInput = decoded
                        upiResult = UpiQrChecker.analyze(decoded)
                        upiStatus = "QR decoded successfully."
                    }
                },
                onError = { err -> upiStatus = err }
            )
        }
    }

    val qrCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            upiStatus = "Scanning camera frame..."
            MediaScannerHelper.scanBitmapForQr(
                bitmap = bitmap,
                onResult = { decoded ->
                    if (decoded.isNullOrBlank()) {
                        upiStatus = "No QR code detected. Try holding steadier with good light."
                    } else {
                        upiInput = decoded
                        upiResult = UpiQrChecker.analyze(decoded)
                        upiStatus = "QR decoded from camera."
                    }
                },
                onError = { err -> upiStatus = err }
            )
        }
    }

    val ocrGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            ocrStatus = "Running on-device OCR..."
            MediaScannerHelper.scanImageForText(
                context = context,
                imageUri = uri,
                onResult = { text ->
                    ocrText = text
                    if (text.isBlank()) {
                        ocrStatus = "No readable text found in screenshot."
                        ocrEval = null
                    } else {
                        ocrEval = UnifiedRiskEngine.evaluate(text)
                        ocrStatus = "OCR complete (${text.length} chars analyzed)."
                    }
                },
                onError = { err -> ocrStatus = err }
            )
        }
    }

    val apkFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val res = ApkRiskChecker.inspectApkFile(context, uri)
            if (res == null) {
                apkError = "Could not parse selected APK file. Ensure it is a valid Android .apk archive."
                apkResult = null
            } else {
                apkResult = res
                apkError = null
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.safetyToolkitTitle, color = TextPrimary, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.tr("backDesc"), tint = CyberCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkMidnight)
            )
        },
        containerColor = DarkBackground
    ) { padding ->
        com.cyberraksha.ai.ui.components.CinematicMeshBackground(
            featureTheme = activeTheme,
            lightTheme = lightThemeOn,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
        Column(Modifier.fillMaxSize()) {
            ScrollableTabRow(selectedTabIndex = selectedTab, containerColor = DarkSurface) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, color = if (selectedTab == idx) CyberCyan else TextSecondary) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        Text("UPI / QR Checker (ML Kit)", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { qrGalleryLauncher.launch("image/*") }, modifier = Modifier.weight(1f)) {
                                Text("Gallery QR")
                            }
                            Button(onClick = { qrCameraLauncher.launch(null) }, modifier = Modifier.weight(1f)) {
                                Text("Camera QR")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val found = ClipboardUpiHelper.inspectClipboard(context)
                                if (found == null) {
                                    upiStatus = "No UPI link or VPA found in clipboard."
                                } else {
                                    upiInput = found.candidate
                                    upiStatus = if (found.isUpiUri) "Found UPI link in clipboard." else "Found UPI ID '${found.candidate}' in clipboard."
                                    if (found.isUpiUri) upiResult = UpiQrChecker.analyze(found.candidate)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Check Clipboard for UPI ID") }
                        OutlinedTextField(
                            value = upiInput,
                            onValueChange = { upiInput = it },
                            label = { Text("upi://pay or upi://collect payload") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = { upiResult = UpiQrChecker.analyze(upiInput) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Analyze UPI Request")
                        }
                        upiStatus?.let { status ->
                            com.cyberraksha.ai.ui.components.BlueprintScanOverlay(
                                isScanning = status.startsWith("Scanning"),
                                accentColor = com.cyberraksha.ai.ui.theme.FeatureTheme.PAYMENTS.primary,
                                label = status,
                                reducedMotion = reducedMotionOn
                            )
                            if (!status.startsWith("Scanning")) {
                                Text(status, color = CyberCyan, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        upiResult?.let { res ->
                            Card(colors = CardDefaults.cardColors(containerColor = DarkSurface)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${res.riskLevel} (${res.riskScore.toInt()}/100) • ${if (res.isCollectRequest) "COLLECT (DEBIT)" else "PAY"}",
                                        color = if (res.riskLevel in listOf("CRITICAL", "HIGH")) SeverityCritical else CyberCyan,
                                        fontWeight = FontWeight.Bold)
                                    res.reasons.forEach { Text("• $it", color = TextPrimary) }
                                    Text("DO NOT: ${res.doNotAction}", color = SeverityHigh, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    1 -> {
                        Text("Screenshot OCR Scam Scanner (ML Kit)", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Button(onClick = { ocrGalleryLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                            Text("Pick Screenshot for OCR Scan")
                        }
                        ocrStatus?.let { status ->
                            com.cyberraksha.ai.ui.components.BlueprintScanOverlay(
                                isScanning = status.startsWith("Running"),
                                accentColor = com.cyberraksha.ai.ui.theme.FeatureTheme.WEB.primary,
                                label = status,
                                reducedMotion = reducedMotionOn
                            )
                            if (!status.startsWith("Running")) {
                                Text(status, color = CyberCyan, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (ocrText.isNotBlank()) {
                            OutlinedTextField(
                                value = ocrText,
                                onValueChange = { ocrText = it },
                                label = { Text("Extracted Text") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3
                            )
                            Button(onClick = { ocrEval = UnifiedRiskEngine.evaluate(ocrText) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Re-Scan Extracted Text")
                            }
                        }
                        ocrEval?.let { ev ->
                            Card(colors = CardDefaults.cardColors(containerColor = DarkSurface)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${ev.severity} (${ev.riskScore.toInt()}/100) • ${ev.category}",
                                        color = if (ev.severity in listOf("CRITICAL", "HIGH")) SeverityCritical else CyberCyan,
                                        fontWeight = FontWeight.Bold)
                                    ev.reasons.forEach { Text("• $it", color = TextPrimary) }
                                    Text("Action: ${ev.recommendedAction}", color = SeverityHigh)
                                }
                            }
                        }
                    }
                    2 -> {
                        Text("APK, Fake-Bank & Remote-Access Scan", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = {
                                riskyInstalled = ApkRiskChecker.scanInstalledRiskyApps(context)
                                remoteApps = RemoteAccessDetector.detectInstalled(context)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Scan Installed Apps Now") }
                        OutlinedButton(
                            onClick = {
                                apkFileLauncher.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Pick Downloaded .apk File to Scan") }
                        if (remoteApps.isNotEmpty()) {
                            Card(colors = CardDefaults.cardColors(containerColor = SeverityCritical.copy(alpha = 0.15f))) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("Remote-Access Apps Detected", color = SeverityCritical, fontWeight = FontWeight.Bold)
                                    remoteApps.forEach { Text("• $it", color = TextPrimary) }
                                }
                            }
                        }
                        riskyInstalled.take(10).forEach { r ->
                            Card(colors = CardDefaults.cardColors(containerColor = DarkSurface)) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("${r.appLabel} • ${r.riskLevel} (${r.riskScore.toInt()}/100)", color = SeverityHigh, fontWeight = FontWeight.Bold)
                                    r.reasons.forEach { Text("• $it", color = TextPrimary, style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = apkPackage,
                            onValueChange = { apkPackage = it; apkError = null },
                            label = { Text("Check specific package name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val res = ApkRiskChecker.inspectInstalledPackage(context, apkPackage)
                                if (res == null) {
                                    apkError = "Package not found or inaccessible."
                                    apkResult = null
                                } else {
                                    apkResult = res; apkError = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Inspect Package") }
                        apkError?.let { Text(it, color = SeverityCritical) }
                        apkResult?.let { res ->
                            Card(colors = CardDefaults.cardColors(containerColor = DarkSurface)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${res.appLabel} • ${res.riskLevel} (${res.riskScore.toInt()}/100)", color = CyberCyan, fontWeight = FontWeight.Bold)
                                    res.reasons.forEach { Text("• $it", color = TextPrimary) }
                                    res.uninstallGuidance.forEach { Text("→ $it", color = TextSecondary) }
                                }
                            }
                        }
                    }
                    3 -> {
                        Text("Email Spoofing & Phishing Checker", color = TextPrimary, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = emailFrom, onValueChange = { emailFrom = it }, label = { Text("From address") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = emailReplyTo, onValueChange = { emailReplyTo = it }, label = { Text("Reply-To (optional)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = emailSubject, onValueChange = { emailSubject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = emailBody, onValueChange = { emailBody = it }, label = { Text("Email body") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                        Button(onClick = { emailResult = EmailSecurityChecker.analyze(emailFrom, emailReplyTo, emailSubject, emailBody) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Analyze Email")
                        }
                        emailResult?.let { res ->
                            Card(colors = CardDefaults.cardColors(containerColor = DarkSurface)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${res.riskLevel} (${res.riskScore.toInt()}/100) • ${res.category}",
                                        color = if (res.riskLevel in listOf("CRITICAL", "HIGH")) SeverityCritical else CyberCyan,
                                        fontWeight = FontWeight.Bold)
                                    res.reasons.forEach { Text("• $it", color = TextPrimary) }
                                    Text("DO NOT: ${res.doNotAction}", color = SeverityHigh, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    4 -> {
                        Text("Protection Toggles & Family Code Word", color = TextPrimary, fontWeight = FontWeight.Bold)
                        ToggleRow("DNS Strict Block Mode (block heuristic risky domains)", dnsStrictOn) {
                            scope.launch { prefs.setDnsStrictBlockEnabled(it) }
                        }
                        ToggleRow("WhatsApp / Business", waOn) { scope.launch { prefs.setWhatsappProtectionEnabled(it) } }
                        ToggleRow("Telegram", tgOn) { scope.launch { prefs.setTelegramProtectionEnabled(it) } }
                        ToggleRow("Gmail (opt-in)", gmailOn) { scope.launch { prefs.setGmailProtectionEnabled(it) } }
                        ToggleRow("Outlook (opt-in)", outlookOn) { scope.launch { prefs.setOutlookProtectionEnabled(it) } }
                        ToggleRow("Instagram (opt-in)", igOn) { scope.launch { prefs.setInstagramProtectionEnabled(it) } }
                        HorizontalDivider(color = DarkOutline)
                        OutlinedTextField(
                            value = codeWordInput,
                            onValueChange = { codeWordInput = it },
                            label = { Text("Family Secret Code Word (voice-clone defense)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = { scope.launch { prefs.saveFamilyCodeWord(codeWordInput) } }, modifier = Modifier.fillMaxWidth()) {
                            Text("Save Family Code Word")
                        }
                        OutlinedTextField(
                            value = codeWordVerifyInput,
                            onValueChange = { codeWordVerifyInput = it; codeWordVerifyResult = null },
                            label = { Text("Verify caller's spoken code word") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                val saved = savedCodeWord?.trim().orEmpty()
                                val entered = codeWordVerifyInput.trim()
                                codeWordVerifyResult = when {
                                    saved.isBlank() -> "NO_SAVED: Save a family code word first before verifying."
                                    entered.isBlank() -> "MISMATCH: Enter the spoken code word to verify."
                                    saved.equals(entered, ignoreCase = true) -> "VERIFIED: Code word matches your saved family secret."
                                    else -> "MISMATCH: Code word does NOT match! Hang up immediately and call your family member back on their saved number."
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Verify Code Word") }
                        codeWordVerifyResult?.let { vr ->
                            val isMatch = vr.startsWith("VERIFIED:")
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isMatch) SeverityLow.copy(alpha = 0.15f) else SeverityCritical.copy(alpha = 0.15f)
                                )
                            ) {
                                Text(
                                    text = vr.substringAfter(": "),
                                    color = if (isMatch) SeverityLow else SeverityCritical,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        Text(
                            "Callback verification: If someone claims an emergency or cloned voice, hang up, call back on the known saved number, and ask for your Family Code Word.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = guardianInput,
                            onValueChange = { guardianInput = it },
                            label = { Text("Guardian Phone (local Call/SMS fallback)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = { scope.launch { prefs.saveGuardianPhone(guardianInput) } }, modifier = Modifier.fillMaxWidth()) {
                            Text("Save Guardian Number")
                        }
                        Text(
                            "Note: Remote FCM push to a second guardian device is not configured; alerts are local on this device with one-tap Call/SMS fallback below.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (guardianInput.isNotBlank()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$guardianInput"))) },
                                    modifier = Modifier.weight(1f)
                                ) { Text(com.cyberraksha.ai.core.LocalAppStrings.current.callGuardian) }
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(
                                            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$guardianInput"))
                                                .putExtra("sms_body", "Cyber Raksha Alert: I received a suspicious call/message and need verification.")
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("SMS Guardian") }
                            }
                        }
                    }
                    5 -> {
                        Text("SIM-Swap Warning Signs", color = TextPrimary, fontWeight = FontWeight.Bold)
                        SimSwapGuidance.WARNING_SIGNS.forEach { Text("• $it", color = TextPrimary) }
                        Spacer(Modifier.height(8.dp))
                        Text("Emergency Action Checklist", color = TextPrimary, fontWeight = FontWeight.Bold)
                        SimSwapGuidance.EMERGENCY_STEPS.forEach { Text(it, color = TextSecondary) }
                        Button(
                            onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930"))) },
                            colors = ButtonDefaults.buttonColors(containerColor = SeverityCritical),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(com.cyberraksha.ai.core.LocalAppStrings.current.call1930, color = TextPrimary, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
