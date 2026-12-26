package com.cyberraksha.ai.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    onBack: () -> Unit,
    onLogout: () -> Unit = {},
    onNavigateToOnboarding: () -> Unit = {},
    viewModel: SettingsViewModel = remember { SettingsViewModel(prefs) }
) {
    val state by viewModel.uiState.collectAsState()
    var severityMenuExpanded by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val userName by prefs.userName.collectAsState(initial = null)
    val userEmail by prefs.userEmail.collectAsState(initial = null)
    val userMobile by prefs.userMobile.collectAsState(initial = null)
    val isMobileVerified by prefs.isMobileVerified.collectAsState(initial = false)
    val userToken by prefs.userToken.collectAsState(initial = null)
    var otpState by remember { mutableStateOf(com.cyberraksha.ai.ui.auth.OtpUiState()) }
    var otpMobileInput by remember(userMobile) { mutableStateOf(userMobile ?: "") }
    var otpActionError by remember { mutableStateOf<String?>(null) }
    val whatsappEnabled by prefs.whatsappProtectionEnabled.collectAsState(initial = true)
    val telegramEnabled by prefs.telegramProtectionEnabled.collectAsState(initial = true)
    val gmailEnabled by prefs.gmailProtectionEnabled.collectAsState(initial = false)
    val outlookEnabled by prefs.outlookProtectionEnabled.collectAsState(initial = false)
    val instagramEnabled by prefs.instagramProtectionEnabled.collectAsState(initial = false)
    val callBlockingEnabled by prefs.callBlockingEnabled.collectAsState(initial = true)

    val appStrings = com.cyberraksha.ai.core.LocalAppStrings.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(appStrings.settingsTitle, fontWeight = FontWeight.Bold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = appStrings.tr("backDesc"),
                            tint = CyberCyan
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkMidnight)
            )
        },
        containerColor = DarkBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status Message (if any)
            state.statusMessage?.let { msg ->
                val color = if (state.isSuccess) SeverityLow else SeverityCritical
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = if (state.isSuccess) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = msg, style = MaterialTheme.typography.bodyMedium, color = color)
                }
            }

            // Backend Connectivity Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Backend Node Configuration",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.backendUrl,
                        onValueChange = viewModel::onBackendUrlChanged,
                        label = { Text("Backend URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = DarkOutline
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.saveBackendUrl() },
                        enabled = !state.isTesting,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isTesting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = DarkBackground,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Test & Save Connectivity", color = DarkBackground, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Notifications Configuration Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Notification Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Push Alerts", fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Deliver instant security notifications", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = state.notificationsEnabled,
                            onCheckedChange = viewModel::onNotificationsToggled,
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Minimum Severity Filter
                    ExposedDropdownMenuBox(
                        expanded = severityMenuExpanded,
                        onExpandedChange = { severityMenuExpanded = !severityMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = "Min Severity: ${state.minSeverity}",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = severityMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = DarkOutline
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = severityMenuExpanded,
                            onDismissRequest = { severityMenuExpanded = false }
                        ) {
                            listOf("LOW", "MEDIUM", "HIGH", "CRITICAL").forEach { sev ->
                                DropdownMenuItem(
                                    text = { Text(sev) },
                                    onClick = {
                                        viewModel.onMinSeverityChanged(sev)
                                        severityMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Device Identification Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Device Registration",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    InfoRow("Device Name", state.deviceName)
                    InfoRow("Device UUID", if (state.deviceId.isNotEmpty()) state.deviceId else "Not assigned")
                    InfoRow("App Version", state.appVersion)

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedButton(
                        onClick = { viewModel.reregisterDevice() },
                        enabled = !state.isTesting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Re-register Device with Backend", color = CyberCyan)
                    }
                }
            }

            // Autonomous Defense Vectors & Permissions Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Protection Vectors & Permissions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // WhatsApp Protection Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WhatsApp Message Shield", fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Inspect incoming previews for fraud & phishing", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = whatsappEnabled,
                            onCheckedChange = { coroutineScope.launch { prefs.setWhatsappProtectionEnabled(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Telegram Protection Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Telegram Message Shield", fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Inspect incoming previews for crypto & job scams", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = telegramEnabled,
                            onCheckedChange = { coroutineScope.launch { prefs.setTelegramProtectionEnabled(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Gmail Protection Toggle (opt-in)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gmail Message Shield (opt-in)", fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Inspect incoming email previews for phishing links", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = gmailEnabled,
                            onCheckedChange = { coroutineScope.launch { prefs.setGmailProtectionEnabled(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Outlook Protection Toggle (opt-in)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Outlook Message Shield (opt-in)", fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Inspect incoming email previews for spoofing alerts", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = outlookEnabled,
                            onCheckedChange = { coroutineScope.launch { prefs.setOutlookProtectionEnabled(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Instagram Protection Toggle (opt-in)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Instagram DM Shield (opt-in)", fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Inspect incoming DM previews for scam links", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = instagramEnabled,
                            onCheckedChange = { coroutineScope.launch { prefs.setInstagramProtectionEnabled(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Call Blocking Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-block Critical Extortion Calls", fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(if (callBlockingEnabled) "Rejects digital arrest callers before ring" else "Permits ring; displays warning banner", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = callBlockingEnabled,
                            onCheckedChange = { coroutineScope.launch { prefs.setCallBlockingEnabled(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val lightThemeOn by prefs.lightThemeEnabled.collectAsState(initial = false)
                    val reducedMotionOn by prefs.reducedMotionEnabled.collectAsState(initial = false)
                    val elderlyModeOn by prefs.elderlyModeEnabled.collectAsState(initial = false)
                    val soundsOn by prefs.interactionSoundsEnabled.collectAsState(initial = false)

                    HorizontalDivider(color = DarkOutline)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Cinematic UI & Accessibility", fontWeight = FontWeight.SemiBold, color = CyberCyan)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(appStrings.lightThemeLabel, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Default is Dark Cinema; enable for bright daylight", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(checked = lightThemeOn, onCheckedChange = { coroutineScope.launch { prefs.setLightThemeEnabled(it) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(appStrings.reducedMotionLabel, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Pauses 3D tilt, float, and shield pulse animations", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(checked = reducedMotionOn, onCheckedChange = { coroutineScope.launch { prefs.setReducedMotionEnabled(it) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(appStrings.elderlyModeLabel, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Larger fonts, Hindi nav labels, always-visible Guardian/1930 bar", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(checked = elderlyModeOn, onCheckedChange = { coroutineScope.launch { prefs.setElderlyModeEnabled(it) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(appStrings.soundsLabel, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Optional tap feedback (OFF by default; no background music)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(checked = soundsOn, onCheckedChange = { coroutineScope.launch { prefs.setInteractionSoundsEnabled(it) } })
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val currentLangCode by prefs.appLanguageCode.collectAsState(initial = "en")
                    val currentLang = com.cyberraksha.ai.core.AppLanguage.fromCode(currentLangCode)
                    var showLanguagePicker by remember { mutableStateOf(false) }

                    OutlinedButton(
                        onClick = { showLanguagePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${appStrings.languageTitle}: ${currentLang.nativeName} (${currentLang.englishName})${if (currentLang.isRtl) " • RTL" else ""}",
                            color = CyberCyan
                        )
                    }
                    Text(
                        text = appStrings.fallbackNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )

                    if (showLanguagePicker) {
                        var query by remember { mutableStateOf("") }
                        val filtered = com.cyberraksha.ai.core.AppLanguage.entries.filter {
                            query.isBlank() ||
                                it.englishName.contains(query, ignoreCase = true) ||
                                it.nativeName.contains(query, ignoreCase = true) ||
                                it.code.contains(query, ignoreCase = true)
                        }
                        AlertDialog(
                            onDismissRequest = { showLanguagePicker = false },
                            title = { Text("${appStrings.languageTitle} (24)", color = TextPrimary) },
                            text = {
                                Column {
                                    OutlinedTextField(
                                        value = query,
                                        onValueChange = { query = it },
                                        label = { Text(appStrings.searchLanguage) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Column(
                                        modifier = Modifier
                                            .heightIn(max = 320.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        filtered.forEach { lang ->
                                            TextButton(
                                                onClick = {
                                                    coroutineScope.launch { prefs.saveAppLanguageCode(lang.code) }
                                                    showLanguagePicker = false
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "${lang.nativeName} — ${lang.englishName}${if (lang.isRtl) " (RTL)" else ""}",
                                                    color = if (lang == currentLang) CyberCyan else TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showLanguagePicker = false }) {
                                    Text(appStrings.closeBtn, color = CyberCyan)
                                }
                            },
                            containerColor = DarkSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onNavigateToOnboarding,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Permission & Battery Dashboard", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Citizen Account & Data Governance Card (DPDP Act Compliance)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Citizen Account & Data Governance",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    InfoRow("Account Name", userName ?: "Citizen")
                    InfoRow("Email", userEmail ?: "Not configured")
                    InfoRow("Mobile (+91)", userMobile ?: "Not linked")
                    InfoRow("Mobile Status", if (isMobileVerified) "Verified (Protected)" else "Pending OTP Verification")

                    if (!isMobileVerified && !userToken.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (userMobile.isNullOrBlank()) {
                            OutlinedTextField(
                                value = otpMobileInput,
                                onValueChange = { otpMobileInput = it; otpActionError = null },
                                label = { Text("Enter Indian Mobile (+91)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        otpActionError?.let { err ->
                            Text(err, color = SeverityCritical, style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                val target = (if (userMobile.isNullOrBlank()) otpMobileInput else userMobile).orEmpty().trim()
                                if (!com.cyberraksha.ai.ui.auth.OtpFlowLogic.isValidIndianMobile(target)) {
                                    otpActionError = "Enter a valid 10-digit Indian mobile number."
                                    return@OutlinedButton
                                }
                                otpActionError = null
                                coroutineScope.launch {
                                    val api = com.cyberraksha.ai.data.remote.NetworkModule.getApiService(state.backendUrl)
                                    val resp = runCatching {
                                        api.sendMobileOtp(
                                            bearerToken = "Bearer $userToken",
                                            request = com.cyberraksha.ai.data.remote.MobileOtpRequestDto(target)
                                        )
                                    }.getOrNull()
                                    if (resp?.isSuccessful == true) {
                                        val bodyMap = resp.body()
                                        val delivered = bodyMap?.get("telecom_delivered") as? Boolean ?: false
                                        otpState = com.cyberraksha.ai.ui.auth.OtpFlowLogic.onSendResult(
                                            success = true,
                                            telecomDelivered = delivered,
                                            maskedMobile = bodyMap?.get("masked_mobile")?.toString(),
                                            expiryMinutes = (bodyMap?.get("expiry_minutes") as? Number)?.toInt() ?: 10,
                                            resendCooldownSeconds = (bodyMap?.get("resend_cooldown_seconds") as? Number)?.toInt() ?: 30
                                        )
                                    } else {
                                        otpActionError = com.cyberraksha.ai.ui.auth.OtpFlowLogic.parseFastApiDetail(
                                            resp?.errorBody()?.string(),
                                            "SMS verification is coming soon. Please try again later."
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(appStrings.tr("verifyMobileBtn"), color = CyberCyan, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    prefs.clearUserSession()
                                    onLogout()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(appStrings.tr("signOutBtn"), color = TextPrimary)
                        }

                        Button(
                            onClick = { showDeleteDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SeverityCritical.copy(alpha = 0.2f), contentColor = SeverityCritical),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(appStrings.tr("deleteAccountBtn"))
                        }
                    }
                }
            }
        }
    }

    com.cyberraksha.ai.ui.auth.MobileOtpDialog(
        state = otpState,
        onVerifyCode = { code ->
            otpState = otpState.copy(isBusy = true, errorText = null)
            coroutineScope.launch {
                try {
                    val api = com.cyberraksha.ai.data.remote.NetworkModule.getApiService(state.backendUrl)
                    val resp = api.verifyMobileOtp(
                        bearerToken = "Bearer ${userToken ?: ""}",
                        request = com.cyberraksha.ai.data.remote.MobileOtpVerifyRequestDto(code)
                    )
                    if (resp.isSuccessful) {
                        val targetMob = if (userMobile.isNullOrBlank()) otpMobileInput.trim() else userMobile
                        prefs.saveUserProfile(
                            name = userName ?: "Citizen",
                            email = userEmail ?: "",
                            mobile = targetMob,
                            isMobileVerified = true
                        )
                        otpState = com.cyberraksha.ai.ui.auth.OtpFlowLogic.onVerifySuccess(otpState)
                    } else {
                        val detail = com.cyberraksha.ai.ui.auth.OtpFlowLogic.parseFastApiDetail(
                            resp.errorBody()?.string(),
                            "Invalid or expired OTP. Please try again."
                        )
                        otpState = com.cyberraksha.ai.ui.auth.OtpFlowLogic.onVerifyFailure(otpState, detail)
                    }
                } catch (_: Exception) {
                    otpState = com.cyberraksha.ai.ui.auth.OtpFlowLogic.onVerifyFailure(
                        otpState,
                        "Network error while verifying OTP. Please retry."
                    )
                }
            }
        },
        onResend = {
            val target = (if (userMobile.isNullOrBlank()) otpMobileInput else userMobile).orEmpty().trim()
            if (target.isBlank()) return@MobileOtpDialog
            otpState = otpState.copy(isBusy = true, errorText = null)
            coroutineScope.launch {
                val api = com.cyberraksha.ai.data.remote.NetworkModule.getApiService(state.backendUrl)
                val resp = runCatching {
                    api.sendMobileOtp(
                        bearerToken = "Bearer ${userToken ?: ""}",
                        request = com.cyberraksha.ai.data.remote.MobileOtpRequestDto(target)
                    )
                }.getOrNull()
                if (resp?.isSuccessful == true) {
                    val bodyMap = resp.body()
                    otpState = com.cyberraksha.ai.ui.auth.OtpFlowLogic.onSendResult(
                        success = true,
                        telecomDelivered = bodyMap?.get("telecom_delivered") as? Boolean ?: false,
                        maskedMobile = bodyMap?.get("masked_mobile")?.toString(),
                        expiryMinutes = (bodyMap?.get("expiry_minutes") as? Number)?.toInt() ?: 10,
                        resendCooldownSeconds = (bodyMap?.get("resend_cooldown_seconds") as? Number)?.toInt() ?: 30
                    )
                } else {
                    val detail = com.cyberraksha.ai.ui.auth.OtpFlowLogic.parseFastApiDetail(
                        resp?.errorBody()?.string(),
                        "Could not resend OTP right now."
                    )
                    otpState = com.cyberraksha.ai.ui.auth.OtpFlowLogic.onVerifyFailure(otpState, detail)
                }
            }
        },
        onContinueUnverified = {
            otpState = com.cyberraksha.ai.ui.auth.OtpUiState()
        }
    )

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account & Data", color = SeverityCritical) },
            text = {
                Text(
                    "Are you sure you want to permanently delete your Cyber Raksha account and all associated threat records? This action cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        coroutineScope.launch {
                            try {
                                val api = com.cyberraksha.ai.data.remote.NetworkModule.getApiService(state.backendUrl)
                                userToken?.let { api.deleteAccount("Bearer $it") }
                            } catch (_: Exception) {}
                            prefs.clearUserSession()
                            onLogout()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeverityCritical, contentColor = androidx.compose.ui.graphics.Color.White)
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(appStrings.tr("cancelBtn"), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
    }
}

