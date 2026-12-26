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
            upiStatus = com.cyberraksha.ai.core.CurrentStrings.trf("f_scanning_qr_image_f4aa2b")
            MediaScannerHelper.scanImageForQr(
                context = context,
                imageUri = uri,
                onResult = { decoded ->
                    if (decoded.isNullOrBlank()) {
                        upiStatus = com.cyberraksha.ai.core.CurrentStrings.trf("f_no_qr_code_found_in_the_selected_image_99e91a")
                    } else {
                        upiInput = decoded
                        upiResult = UpiQrChecker.analyze(decoded)
                        upiStatus = com.cyberraksha.ai.core.CurrentStrings.trf("f_qr_decoded_successfully_c31e74")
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
            upiStatus = com.cyberraksha.ai.core.CurrentStrings.trf("f_scanning_camera_frame_fa78f1")
            MediaScannerHelper.scanBitmapForQr(
                bitmap = bitmap,
                onResult = { decoded ->
                    if (decoded.isNullOrBlank()) {
                        upiStatus = com.cyberraksha.ai.core.CurrentStrings.trf("f_no_qr_code_detected_try_holding_steadier_with_go_a2853f")
                    } else {
                        upiInput = decoded
                        upiResult = UpiQrChecker.analyze(decoded)
                        upiStatus = com.cyberraksha.ai.core.CurrentStrings.trf("f_qr_decoded_from_camera_f86ef3")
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
            ocrStatus = com.cyberraksha.ai.core.CurrentStrings.trf("f_running_on_device_ocr_da75da")
            MediaScannerHelper.scanImageForText(
                context = context,
                imageUri = uri,
                onResult = { text ->
                    ocrText = text
                    if (text.isBlank()) {
                        ocrStatus = com.cyberraksha.ai.core.CurrentStrings.trf("f_no_readable_text_found_in_screenshot_3f00f4")
                        ocrEval = null
                    } else {
                        ocrEval = UnifiedRiskEngine.evaluate(text)
                        ocrStatus = com.cyberraksha.ai.core.CurrentStrings.trf("f_ocr_complete_0_chars_analyzed_fcadfa", text.length)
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
                apkError = com.cyberraksha.ai.core.CurrentStrings.trf("f_could_not_parse_selected_apk_file_ensure_it_is_a_618066")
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
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_upi_qr_checker_ml_kit_0c03c0"), color = TextPrimary, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { qrGalleryLauncher.launch("image/*") }, modifier = Modifier.weight(1f)) {
                                Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_gallery_qr_913142"))
                            }
                            Button(onClick = { qrCameraLauncher.launch(null) }, modifier = Modifier.weight(1f)) {
                                Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_camera_qr_5bc969"))
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val found = ClipboardUpiHelper.inspectClipboard(context)
                                if (found == null) {
                                    upiStatus = com.cyberraksha.ai.core.CurrentStrings.trf("f_no_upi_link_or_vpa_found_in_clipboard_c00e1f")
                                } else {
                                    upiInput = found.candidate
                                    upiStatus = if (found.isUpiUri) com.cyberraksha.ai.core.CurrentStrings.trf("f_found_upi_link_in_clipboard_796875") else com.cyberraksha.ai.core.CurrentStrings.trf("f_found_upi_id_0_in_clipboard_d1180f", found.candidate)
                                    if (found.isUpiUri) upiResult = UpiQrChecker.analyze(found.candidate)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_check_clipboard_for_upi_id_e7b5e9")) }
                        OutlinedTextField(
                            value = upiInput,
                            onValueChange = { upiInput = it },
                            label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_upi_pay_or_upi_collect_payload_409a0e")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = { upiResult = UpiQrChecker.analyze(upiInput) }, modifier = Modifier.fillMaxWidth()) {
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_analyze_upi_request_29984a"))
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
                                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_do_not_0_a1d9a5", res.doNotAction), color = SeverityHigh, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    1 -> {
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_screenshot_ocr_scam_scanner_ml_kit_c750b3"), color = TextPrimary, fontWeight = FontWeight.Bold)
                        Button(onClick = { ocrGalleryLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_pick_screenshot_for_ocr_scan_07fe01"))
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
                                label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_extracted_text_cc5691")) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3
                            )
                            Button(onClick = { ocrEval = UnifiedRiskEngine.evaluate(ocrText) }, modifier = Modifier.fillMaxWidth()) {
                                Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_re_scan_extracted_text_771df5"))
                            }
                        }
                        ocrEval?.let { ev ->
                            Card(colors = CardDefaults.cardColors(containerColor = DarkSurface)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${ev.severity} (${ev.riskScore.toInt()}/100) • ${ev.category}",
                                        color = if (ev.severity in listOf("CRITICAL", "HIGH")) SeverityCritical else CyberCyan,
                                        fontWeight = FontWeight.Bold)
                                    ev.reasons.forEach { Text("• $it", color = TextPrimary) }
                                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_action_0_773b9c", ev.recommendedAction), color = SeverityHigh)
                                }
                            }
                        }
                    }
                    2 -> {
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_apk_fake_bank_remote_access_scan_23e215"), color = TextPrimary, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = {
                                riskyInstalled = ApkRiskChecker.scanInstalledRiskyApps(context)
                                remoteApps = RemoteAccessDetector.detectInstalled(context)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_scan_installed_apps_now_fcc626")) }
                        OutlinedButton(
                            onClick = {
                                apkFileLauncher.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_pick_downloaded_apk_file_to_scan_04f9fd")) }
                        if (remoteApps.isNotEmpty()) {
                            Card(colors = CardDefaults.cardColors(containerColor = SeverityCritical.copy(alpha = 0.15f))) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_remote_access_apps_detected_530cc2"), color = SeverityCritical, fontWeight = FontWeight.Bold)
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
                            label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_check_specific_package_name_33d906")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val res = ApkRiskChecker.inspectInstalledPackage(context, apkPackage)
                                if (res == null) {
                                    apkError = com.cyberraksha.ai.core.CurrentStrings.trf("f_package_not_found_or_inaccessible_e3b218")
                                    apkResult = null
                                } else {
                                    apkResult = res; apkError = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_inspect_package_3f680d")) }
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
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_email_spoofing_phishing_checker_6a55f4"), color = TextPrimary, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = emailFrom, onValueChange = { emailFrom = it }, label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_from_address_86fe19")) }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = emailReplyTo, onValueChange = { emailReplyTo = it }, label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_reply_to_optional_84d6ca")) }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = emailSubject, onValueChange = { emailSubject = it }, label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_subject_c7892e")) }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = emailBody, onValueChange = { emailBody = it }, label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_email_body_30bca6")) }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                        Button(onClick = { emailResult = EmailSecurityChecker.analyze(emailFrom, emailReplyTo, emailSubject, emailBody) }, modifier = Modifier.fillMaxWidth()) {
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_analyze_email_3cb9bc"))
                        }
                        emailResult?.let { res ->
                            Card(colors = CardDefaults.cardColors(containerColor = DarkSurface)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${res.riskLevel} (${res.riskScore.toInt()}/100) • ${res.category}",
                                        color = if (res.riskLevel in listOf("CRITICAL", "HIGH")) SeverityCritical else CyberCyan,
                                        fontWeight = FontWeight.Bold)
                                    res.reasons.forEach { Text("• $it", color = TextPrimary) }
                                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_do_not_0_a1d9a5", res.doNotAction), color = SeverityHigh, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    4 -> {
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_protection_toggles_family_code_word_9b2262"), color = TextPrimary, fontWeight = FontWeight.Bold)
                        ToggleRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_dns_strict_block_mode_block_heuristic_risky_doma_862fb6"), dnsStrictOn) {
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
                            label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_family_secret_code_word_voice_clone_defense_b77699")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = { scope.launch { prefs.saveFamilyCodeWord(codeWordInput) } }, modifier = Modifier.fillMaxWidth()) {
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_save_family_code_word_6af7bc"))
                        }
                        OutlinedTextField(
                            value = codeWordVerifyInput,
                            onValueChange = { codeWordVerifyInput = it; codeWordVerifyResult = null },
                            label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_verify_caller_s_spoken_code_word_bca647")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                val saved = savedCodeWord?.trim().orEmpty()
                                val entered = codeWordVerifyInput.trim()
                                codeWordVerifyResult = when {
                                    saved.isBlank() -> com.cyberraksha.ai.core.CurrentStrings.trf("f_no_saved_save_a_family_code_word_first_before_ve_c3d129")
                                    entered.isBlank() -> com.cyberraksha.ai.core.CurrentStrings.trf("f_mismatch_enter_the_spoken_code_word_to_verify_a0f28b")
                                    saved.equals(entered, ignoreCase = true) -> com.cyberraksha.ai.core.CurrentStrings.trf("f_verified_code_word_matches_your_saved_family_sec_7bb9ff")
                                    else -> com.cyberraksha.ai.core.CurrentStrings.trf("f_mismatch_code_word_does_not_match_hang_up_immedi_a2341a")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_verify_code_word_294443")) }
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
                            com.cyberraksha.ai.core.CurrentStrings.trf("f_callback_verification_if_someone_claims_an_emerg_7b5af6"),
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = guardianInput,
                            onValueChange = { guardianInput = it },
                            label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_guardian_phone_local_call_sms_fallback_9c08fb")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = { scope.launch { prefs.saveGuardianPhone(guardianInput) } }, modifier = Modifier.fillMaxWidth()) {
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_save_guardian_number_f8f68a"))
                        }
                        Text(
                            com.cyberraksha.ai.core.CurrentStrings.trf("f_note_remote_fcm_push_to_a_second_guardian_device_92d9e1"),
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
                                                .putExtra("sms_body", com.cyberraksha.ai.core.CurrentStrings.trf("f_cyber_raksha_alert_i_received_a_suspicious_call_02bdf5"))
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_sms_guardian_3bc5a6")) }
                            }
                        }
                    }
                    5 -> {
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_sim_swap_warning_signs_b86113"), color = TextPrimary, fontWeight = FontWeight.Bold)
                        SimSwapGuidance.WARNING_SIGNS.forEach { Text("• $it", color = TextPrimary) }
                        Spacer(Modifier.height(8.dp))
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_emergency_action_checklist_868401"), color = TextPrimary, fontWeight = FontWeight.Bold)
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
