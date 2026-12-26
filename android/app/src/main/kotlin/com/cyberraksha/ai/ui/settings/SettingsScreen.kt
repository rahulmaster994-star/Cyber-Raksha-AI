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
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_backend_node_configuration_ec9fce"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.backendUrl,
                        onValueChange = viewModel::onBackendUrlChanged,
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_backend_url_6cf98b")) },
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
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_test_save_connectivity_cbcd3c"), color = DarkBackground, fontWeight = FontWeight.Bold)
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
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_notification_settings_76d8f3"),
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
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_push_alerts_561f0c"), fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_deliver_instant_security_notifications_22bb74"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
                            value = com.cyberraksha.ai.core.CurrentStrings.trf("f_min_severity_0_310795", state.minSeverity),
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
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_device_registration_92f904"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    InfoRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_device_name_92394a"), state.deviceName)
                    InfoRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_device_uuid_611ee9"), if (state.deviceId.isNotEmpty()) state.deviceId else com.cyberraksha.ai.core.CurrentStrings.trf("f_not_assigned_63d8c7"))
                    InfoRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_app_version_c1cb9f"), state.appVersion)

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedButton(
                        onClick = { viewModel.reregisterDevice() },
                        enabled = !state.isTesting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_re_register_device_with_backend_20951e"), color = CyberCyan)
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
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_protection_vectors_permissions_e217f4"),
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
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_whatsapp_message_shield_853ffd"), fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_inspect_incoming_previews_for_fraud_phishing_d869e3"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_telegram_message_shield_ff3994"), fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_inspect_incoming_previews_for_crypto_job_scams_cfa704"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_gmail_message_shield_opt_in_973dbf"), fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_inspect_incoming_email_previews_for_phishing_lin_636119"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_outlook_message_shield_opt_in_72bdb2"), fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_inspect_incoming_email_previews_for_spoofing_ale_6c7e03"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_instagram_dm_shield_opt_in_4b7d86"), fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_inspect_incoming_dm_previews_for_scam_links_99b174"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_auto_block_critical_extortion_calls_436d8e"), fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(if (callBlockingEnabled) com.cyberraksha.ai.core.CurrentStrings.trf("f_rejects_digital_arrest_callers_before_ring_c1cf0e") else com.cyberraksha.ai.core.CurrentStrings.trf("f_permits_ring_displays_warning_banner_73e994"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_cinematic_ui_accessibility_2089cc"), fontWeight = FontWeight.SemiBold, color = CyberCyan)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(appStrings.lightThemeLabel, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_default_is_dark_cinema_enable_for_bright_dayligh_5f6742"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(checked = lightThemeOn, onCheckedChange = { coroutineScope.launch { prefs.setLightThemeEnabled(it) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(appStrings.reducedMotionLabel, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_pauses_3d_tilt_float_and_shield_pulse_animations_ab9b44"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(checked = reducedMotionOn, onCheckedChange = { coroutineScope.launch { prefs.setReducedMotionEnabled(it) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(appStrings.elderlyModeLabel, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_larger_fonts_hindi_nav_labels_always_visible_gua_c9963f"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(checked = elderlyModeOn, onCheckedChange = { coroutineScope.launch { prefs.setElderlyModeEnabled(it) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(appStrings.soundsLabel, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_optional_tap_feedback_off_by_default_no_backgrou_c10875"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_open_permission_battery_dashboard_92cca5"), fontWeight = FontWeight.Bold)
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
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_citizen_account_data_governance_245299"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    InfoRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_account_name_5d5578"), userName ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_citizen_86f61d"))
                    InfoRow(com.cyberraksha.ai.core.CurrentStrings.trf("tabEmail"), userEmail ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_not_configured_db3f92"))
                    InfoRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_mobile_91_3e5f7f"), userMobile ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_not_linked_887992"))
                    InfoRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_mobile_status_fa812c"), if (isMobileVerified) com.cyberraksha.ai.core.CurrentStrings.trf("f_verified_protected_c6243f") else com.cyberraksha.ai.core.CurrentStrings.trf("f_pending_otp_verification_655a20"))

                    if (!isMobileVerified && !userToken.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (userMobile.isNullOrBlank()) {
                            OutlinedTextField(
                                value = otpMobileInput,
                                onValueChange = { otpMobileInput = it; otpActionError = null },
                                label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_enter_indian_mobile_91_7c9ca4")) },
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
                                    otpActionError = com.cyberraksha.ai.core.CurrentStrings.trf("f_enter_a_valid_10_digit_indian_mobile_number_fb2bc5")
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
                                            com.cyberraksha.ai.core.CurrentStrings.trf("f_sms_verification_is_coming_soon_please_try_again_5e0e85")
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
                            name = userName ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_citizen_86f61d"),
                            email = userEmail ?: "",
                            mobile = targetMob,
                            isMobileVerified = true
                        )
                        otpState = com.cyberraksha.ai.ui.auth.OtpFlowLogic.onVerifySuccess(otpState)
                    } else {
                        val detail = com.cyberraksha.ai.ui.auth.OtpFlowLogic.parseFastApiDetail(
                            resp.errorBody()?.string(),
                            com.cyberraksha.ai.core.CurrentStrings.trf("f_invalid_or_expired_otp_please_try_again_c9b929")
                        )
                        otpState = com.cyberraksha.ai.ui.auth.OtpFlowLogic.onVerifyFailure(otpState, detail)
                    }
                } catch (_: Exception) {
                    otpState = com.cyberraksha.ai.ui.auth.OtpFlowLogic.onVerifyFailure(
                        otpState,
                        com.cyberraksha.ai.core.CurrentStrings.trf("f_network_error_while_verifying_otp_please_retry_f96b90")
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
                        com.cyberraksha.ai.core.CurrentStrings.trf("f_could_not_resend_otp_right_now_495c52")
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
            title = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_delete_account_data_70aa3d"), color = SeverityCritical) },
            text = {
                Text(
                    com.cyberraksha.ai.core.CurrentStrings.trf("f_are_you_sure_you_want_to_permanently_delete_your_51ae11"),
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
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_delete_permanently_aa47bb"))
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

