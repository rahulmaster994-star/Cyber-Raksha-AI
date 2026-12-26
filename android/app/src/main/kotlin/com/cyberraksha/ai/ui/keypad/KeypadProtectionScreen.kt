package com.cyberraksha.ai.ui.keypad

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberraksha.ai.data.remote.*
import com.cyberraksha.ai.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeypadProtectionScreen(
    viewModel: KeypadProtectionViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val tabs = listOf(
        com.cyberraksha.ai.core.CurrentStrings.trf("navFamily"),
        com.cyberraksha.ai.core.CurrentStrings.trf("f_sms_scan_8ed482"),
        com.cyberraksha.ai.core.CurrentStrings.trf("f_call_check_26a17a"),
        com.cyberraksha.ai.core.CurrentStrings.trf("f_report_scam_95074a"),
        com.cyberraksha.ai.core.CurrentStrings.trf("navAlerts"),
        com.cyberraksha.ai.core.CurrentStrings.trf("f_education_de7a22"),
        com.cyberraksha.ai.core.CurrentStrings.trf("f_helpline_611d2c")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = com.cyberraksha.ai.core.LocalAppStrings.current.keypadShieldTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_guardian_device_local_alert_shield_ae0eb1"),
                            fontSize = 12.sp,
                            color = CyberCyan
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = com.cyberraksha.ai.core.LocalAppStrings.current.tr("backDesc"),
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground
                )
            )
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        com.cyberraksha.ai.ui.components.CinematicMeshBackground(
            featureTheme = FeatureTheme.FAMILY,
            modifier = Modifier.fillMaxSize().padding(paddingValues)
        ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Notice banner: Guardian-Assisted Architecture
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceVar),
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_protects_nokia_itel_samsung_lava_jio_bharat_via_054416"),
                        fontSize = 11.sp,
                        color = TextSecondary,
                        lineHeight = 14.sp
                    )
                }
            }

            // Tabs
            ScrollableTabRow(
                selectedTabIndex = state.selectedTab,
                containerColor = DarkSurface,
                contentColor = CyberCyan,
                edgePadding = 8.dp
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = state.selectedTab == index,
                        onClick = { viewModel.selectTab(index) },
                        text = {
                            Text(
                                text = title,
                                fontSize = 13.sp,
                                fontWeight = if (state.selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (state.selectedTab == index) CyberCyan else TextSecondary
                            )
                        }
                    )
                }
            }

            // Feedback / Status Snackbar Banner
            state.userFeedbackMessage?.let { msg ->
                val bannerBg = if (state.isErrorMessage) SeverityCritical.copy(alpha = 0.2f) else CyberCyanDark.copy(alpha = 0.25f)
                val textCol = if (state.isErrorMessage) SeverityCritical else CyberCyan
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bannerBg)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = msg, color = textCol, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.clearFeedback() }, modifier = Modifier.size(20.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = com.cyberraksha.ai.core.LocalAppStrings.current.closeBtn, tint = textCol, modifier = Modifier.size(14.dp))
                    }
                }
            }

            // Tab Content
            Box(modifier = Modifier.fillMaxSize()) {
                when (state.selectedTab) {
                    0 -> FamilyRegistrationTab(viewModel, state)
                    1 -> SmsScannerTab(viewModel, state)
                    2 -> CallRiskTab(viewModel, state)
                    3 -> ReportScamTab(viewModel, state)
                    4 -> AlertsTab(viewModel, state)
                    5 -> EducationTab(viewModel, state)
                    6 -> HelplineTab(viewModel, state)
                }
            }
        }
        }
    }
}

// ── Tab 0: Family Registration ──────────────────────────────────────────────

@Composable
fun FamilyRegistrationTab(viewModel: KeypadProtectionViewModel, state: KeypadUiState) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_register_elderly_family_member_d59a89"),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 16.sp
                    )
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_link_a_keypad_feature_phone_under_your_guardian_2eeeca"),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = state.newMemberName,
                        onValueChange = { viewModel.onNewMemberNameChanged(it) },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_full_name_e_g_ramesh_kumar_a35fab")) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = state.newMemberPhone,
                        onValueChange = { viewModel.onNewMemberPhoneChanged(it) },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_mobile_number_10_digits_562c5d")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        colors = outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.newMemberRelation,
                            onValueChange = { viewModel.onNewMemberRelationChanged(it) },
                            label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_relationship_fbc977")) },
                            modifier = Modifier.weight(1f),
                            colors = outlinedTextFieldColors()
                        )
                        OutlinedTextField(
                            value = state.newMemberDevice,
                            onValueChange = { viewModel.onNewMemberDeviceChanged(it) },
                            label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_device_model_561ddf")) },
                            modifier = Modifier.weight(1f),
                            colors = outlinedTextFieldColors()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Language Selection
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_preferred_alert_language_85a5d3"), fontSize = 12.sp, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("en" to "English", "hi" to "हिन्दी", "kn" to "ಕನ್ನಡ").forEach { (code, label) ->
                            FilterChip(
                                selected = state.newMemberLang == code,
                                onClick = { viewModel.onNewMemberLangChanged(code) },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyan,
                                    selectedLabelColor = Color.Black
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.newMemberConsent,
                            onCheckedChange = { viewModel.onNewMemberConsentChanged(it) },
                            colors = CheckboxDefaults.colors(checkedColor = CyberCyan)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_elderly_member_has_consented_to_guardian_assista_bd411e"),
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.registerFamilyMember() },
                        enabled = !state.isRegisteringMember,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isRegisteringMember) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black)
                        } else {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_add_to_family_shield_46a8e8"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_protected_family_members_0_d0c1da", state.members.size),
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 15.sp
            )
        }

        if (state.members.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_no_elderly_family_members_registered_yet_add_a_f_4efc9d"),
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(state.members) { m ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = m.fullName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = CyberCyan.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = m.relationship,
                                        color = CyberCyan,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Phone: ${m.maskedMobileNumber} • ${m.deviceType}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Text(
                                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_preferred_lang_0_e25739", m.preferredLanguage.uppercase()),
                                fontSize = 11.sp,
                                color = TextDisabled
                            )
                        }
                        IconButton(onClick = { viewModel.removeMember(m.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = com.cyberraksha.ai.core.CurrentStrings.trf("f_remove_1063e3"),
                                tint = SeverityCritical.copy(alpha = 0.8f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Tab 1: SMS Threat Scanner ───────────────────────────────────────────────

@Composable
fun SmsScannerTab(viewModel: KeypadProtectionViewModel, state: KeypadUiState) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_keypad_phone_sms_threat_scanner_e4f55c"),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 16.sp
                    )
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_paste_text_from_an_sms_received_on_your_elder_s_8a8952"),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.smsInputSender,
                        onValueChange = { viewModel.onSmsSenderChanged(it) },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_sender_id_phone_e_g_919876543210_or_vk_bescom_857084")) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = state.smsInputText,
                        onValueChange = { viewModel.onSmsTextChanged(it) },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_exact_sms_message_text_cce165")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        maxLines = 5,
                        colors = outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_explanation_language_b61011"), fontSize = 12.sp, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("en" to "English", "hi" to "हिन्दी", "kn" to "ಕನ್ನಡ").forEach { (code, label) ->
                            FilterChip(
                                selected = state.smsSelectedLang == code,
                                onClick = { viewModel.onSmsLangSelected(code) },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyan,
                                    selectedLabelColor = Color.Black
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.checkSms() },
                        enabled = !state.isAnalyzingSms,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isAnalyzingSms) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black)
                        } else {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_analyze_keypad_sms_4b6cbc"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Analysis Result Card
        state.smsAnalysisResult?.let { res ->
            item {
                val sevColor = when (res.riskLevel) {
                    "CRITICAL" -> SeverityCritical
                    "HIGH" -> SeverityHigh
                    "MEDIUM" -> SeverityMedium
                    else -> SeverityLow
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_analysis_result_bc1429"),
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 16.sp
                            )
                            Surface(
                                color = sevColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${res.riskLevel} (${res.riskScore.toInt()}%)",
                                    color = sevColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_fraud_category_0_197b4b", res.category),
                            color = CyberCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.localizeDynamic(res.explanation),
                            color = TextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Divider(color = DarkOutline)
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_recommended_action_for_elder_d088ab"),
                            fontWeight = FontWeight.Bold,
                            color = SeverityHigh,
                            fontSize = 12.sp
                        )
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.localizeDynamic(res.recommendedAction),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_official_helpline_0_f66b95", res.helpline),
                            color = CyberCyan,
                            fontSize = 11.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = res.disclaimer,
                            fontSize = 10.sp,
                            color = TextDisabled
                        )
                    }
                }
            }
        }
    }
}

// ── Tab 2: Call Risk Check ──────────────────────────────────────────────────

@Composable
fun CallRiskTab(viewModel: KeypadProtectionViewModel, state: KeypadUiState) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_keypad_phone_call_reputation_check_768ecb"),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 16.sp
                    )
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_check_an_unknown_incoming_call_received_on_a_key_ee1789"),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.callInputNumber,
                        onValueChange = { viewModel.onCallNumberChanged(it) },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_caller_phone_number_62610b")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        colors = outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = state.callInputIdentity,
                        onValueChange = { viewModel.onCallIdentityChanged(it) },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_claimed_identity_e_g_mumbai_police_bescom_ddb790")) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_explanation_language_b61011"), fontSize = 12.sp, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("en" to "English", "hi" to "हिन्दी", "kn" to "ಕನ್ನಡ").forEach { (code, label) ->
                            FilterChip(
                                selected = state.callSelectedLang == code,
                                onClick = { viewModel.onCallLangSelected(code) },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyan,
                                    selectedLabelColor = Color.Black
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.checkCall() },
                        enabled = !state.isCheckingCall,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isCheckingCall) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black)
                        } else {
                            Icon(imageVector = Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_check_call_reputation_627daa"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Call Result Card
        state.callCheckResult?.let { res ->
            item {
                val sevColor = when (res.riskLevel) {
                    "CRITICAL" -> SeverityCritical
                    "HIGH" -> SeverityHigh
                    "MEDIUM" -> SeverityMedium
                    "UNKNOWN" -> TextSecondary
                    else -> SeverityLow
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = res.normalizedNumber,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 15.sp
                            )
                            Surface(
                                color = sevColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = res.riskLevel,
                                    color = sevColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_verification_0_reports_1_babf2b", res.verificationStatus, res.reportCount),
                            fontSize = 11.sp,
                            color = if (res.verificationStatus == "CORROBORATED") SeverityHigh else TextSecondary
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.localizeDynamic(res.explanation),
                            color = TextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Advice: ${res.recommendedAction}",
                            color = SeverityMedium,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = res.disclaimer,
                            fontSize = 10.sp,
                            color = TextDisabled
                        )
                    }
                }
            }
        }
    }
}

// ── Tab 3: Report Scam Number ────────────────────────────────────────────────

@Composable
fun ReportScamTab(viewModel: KeypadProtectionViewModel, state: KeypadUiState) {
    val categories = listOf(
        "DIGITAL_ARREST" to com.cyberraksha.ai.core.CurrentStrings.trf("f_digital_arrest_police_cbi_79c053"),
        "ELECTRICITY_BILL" to com.cyberraksha.ai.core.CurrentStrings.trf("f_electricity_disconnection_0ed28b"),
        "BANK_KYC" to com.cyberraksha.ai.core.CurrentStrings.trf("f_bank_kyc_sim_expiry_53cdc7"),
        "LOTTERY_PRIZE" to com.cyberraksha.ai.core.CurrentStrings.trf("f_lottery_kbc_cash_prize_ef6257"),
        "PENSION_SCHEME" to com.cyberraksha.ai.core.CurrentStrings.trf("f_pension_govt_scheme_0bc91f"),
        "SUSPICIOUS_CALL" to com.cyberraksha.ai.core.CurrentStrings.trf("f_general_fraud_call_67b47c")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_report_scam_number_targeting_keypad_user_0d3668"),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 16.sp
                    )
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_contribute_predatory_numbers_into_the_cyber_inte_ad99cd"),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = state.reportNumber,
                        onValueChange = { viewModel.onReportNumberChanged(it) },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_predatory_phone_number_19e20c")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        colors = outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_fraud_category_5ceda9"), fontSize = 12.sp, color = TextSecondary)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        categories.forEach { (catId, catLabel) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.onReportCategoryChanged(catId) }
                            ) {
                                RadioButton(
                                    selected = state.reportCategory == catId,
                                    onClick = { viewModel.onReportCategoryChanged(catId) },
                                    colors = RadioButtonDefaults.colors(selectedColor = CyberCyan)
                                )
                                Text(text = catLabel, fontSize = 12.sp, color = TextPrimary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = state.reportIdentity,
                        onValueChange = { viewModel.onReportIdentityChanged(it) },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_claimed_identity_e_g_fake_cbi_inspector_bfaf0a")) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = state.reportNotes,
                        onValueChange = { viewModel.onReportNotesChanged(it) },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_evidence_notes_what_did_the_scammer_say_806bb7")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp),
                        maxLines = 4,
                        colors = outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.submitScamReport() },
                        enabled = !state.isSubmittingReport,
                        colors = ButtonDefaults.buttonColors(containerColor = SeverityCritical, contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isSubmittingReport) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                        } else {
                            Icon(imageVector = Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_submit_threat_intelligence_report_9c6e43"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        state.scamReportResult?.let { res ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.localizeDynamic(res.message),
                            color = CyberCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_status_0_number_1_e7b9f2", res.verificationStatus, res.normalizedNumber),
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

// ── Tab 4: Guardian Alerts & Incident History ────────────────────────────────

@Composable
fun AlertsTab(viewModel: KeypadProtectionViewModel, state: KeypadUiState) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Summary metrics
        state.alertSummary?.let { sum ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricCard(title = com.cyberraksha.ai.core.CurrentStrings.trf("f_dependents_cbb16b"), value = sum.totalDependents.toString(), color = CyberCyan, modifier = Modifier.weight(1f))
                    MetricCard(title = com.cyberraksha.ai.core.CurrentStrings.trf("f_incidents_515b05"), value = sum.totalIncidents.toString(), color = SeverityHigh, modifier = Modifier.weight(1f))
                    MetricCard(title = com.cyberraksha.ai.core.CurrentStrings.trf("f_unreviewed_8b87ba"), value = sum.unacknowledgedAlerts.toString(), color = SeverityCritical, modifier = Modifier.weight(1f))
                }
            }

            item {
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_incident_history_0_c32399", sum.recentIncidents.size),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 15.sp
                )
            }

            if (sum.recentIncidents.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_no_suspicious_incidents_submitted_yet_real_incid_4da1ee"),
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(sum.recentIncidents) { inc ->
                    val sevCol = when (inc.severity) {
                        "CRITICAL" -> SeverityCritical
                        "HIGH" -> SeverityHigh
                        "MEDIUM" -> SeverityMedium
                        else -> SeverityLow
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = sevCol.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = inc.severity,
                                            color = sevCol,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = inc.incidentType.replace('_', ' '),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = TextPrimary
                                    )
                                }

                                if (!inc.isAcknowledged) {
                                    OutlinedButton(
                                        onClick = { viewModel.acknowledgeAlert(inc.id) },
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_mark_reviewed_a6746a"), fontSize = 10.sp, color = CyberCyan)
                                    }
                                } else {
                                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_reviewed_621761"), fontSize = 11.sp, color = SeverityLow)
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_target_0_category_1_ba1bc7", inc.indicator, inc.category),
                                fontSize = 11.sp,
                                color = CyberCyan
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = com.cyberraksha.ai.core.CurrentStrings.localizeDynamic(inc.explanation),
                                fontSize = 12.sp,
                                color = TextSecondary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        } ?: item {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CyberCyan)
            }
        }
    }
}

// ── Tab 5: Multilingual Fraud Education ──────────────────────────────────────

@Composable
fun EducationTab(viewModel: KeypadProtectionViewModel, state: KeypadUiState) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_fraud_awareness_for_elders_7618b7"),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 16.sp
                )

                // Language Switcher
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("en" to "EN", "hi" to "हिन्दी", "kn" to "ಕನ್ನಡ").forEach { (code, label) ->
                        Surface(
                            color = if (state.educationLanguage == code) CyberCyan else DarkSurfaceVar,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.clickable { viewModel.setEducationLanguage(code) }
                        ) {
                            Text(
                                text = label,
                                color = if (state.educationLanguage == code) Color.Black else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        state.educationContent?.let { edu ->
            // The Golden Rule Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SeverityHigh.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = SeverityHigh,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = edu.goldenRuleTitle,
                                fontWeight = FontWeight.Bold,
                                color = SeverityHigh,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = edu.goldenRuleDescription,
                            fontSize = 13.sp,
                            color = TextPrimary,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_never_share_on_phone_or_sms_464834"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = SeverityCritical
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        edu.doNotShareItems.forEach { item ->
                            Row(modifier = Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
                                Text("• ", color = SeverityCritical, fontSize = 12.sp)
                                Text(item, color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_common_scams_targeting_keypad_phones_f47f3f"),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 15.sp
                )
            }

            items(edu.commonScams) { scam ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.localizeDynamic(scam.title),
                            fontWeight = FontWeight.Bold,
                            color = CyberCyan,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = scam.summary,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_danger_indicators_f01cbd"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SeverityHigh
                        )
                        scam.dangerIndicators.forEach { d ->
                            Row(modifier = Modifier.padding(vertical = 1.dp)) {
                                Text("! ", color = SeverityHigh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(d, fontSize = 11.sp, color = TextSecondary)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_safe_action_0_ca97c5", scam.safeBehavior),
                            fontSize = 11.sp,
                            color = SeverityLow
                        )
                    }
                }
            }
        } ?: item {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CyberCyan)
            }
        }
    }
}

// ── Tab 6: Official Helpdesks ────────────────────────────────────────────────

@Composable
fun HelplineTab(viewModel: KeypadProtectionViewModel, state: KeypadUiState) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_official_government_helpdesks_helplines_b99877"),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_reporting_to_government_authorities_triggers_inv_91f603"),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        // Helplines list
        item {
            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_emergency_dialers_one_tap_call_9b8367"),
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 15.sp
            )
        }

        val helplines = listOf(
            Triple("1930", com.cyberraksha.ai.core.CurrentStrings.trf("f_national_cyber_crime_helpline_c856b3"), com.cyberraksha.ai.core.CurrentStrings.trf("f_instant_reporting_of_financial_fraud_frozen_bank_2e5228")),
            Triple("1909", com.cyberraksha.ai.core.CurrentStrings.trf("f_trai_dnd_telecom_spam_9f29af"), com.cyberraksha.ai.core.CurrentStrings.trf("f_report_spam_calls_and_predatory_marketing_number_ed99ad")),
            Triple("112", com.cyberraksha.ai.core.CurrentStrings.trf("f_national_emergency_number_24bb79"), com.cyberraksha.ai.core.CurrentStrings.trf("f_immediate_police_and_emergency_assistance_across_5b4300"))
        )

        items(helplines) { (num, name, desc) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = num, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = CyberCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = desc, fontSize = 11.sp, color = TextSecondary)
                    }
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num"))
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_dial_8f6c4a"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_official_reporting_portals_78dab1"),
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 15.sp
            )
        }

        val portals = listOf(
            Pair(com.cyberraksha.ai.core.CurrentStrings.trf("f_sanchar_saathi_chakshu_de5f33"), "https://sancharsaathi.gov.in/sfc/"),
            Pair(com.cyberraksha.ai.core.CurrentStrings.trf("f_national_cyber_crime_portal_a75f63"), "https://cybercrime.gov.in"),
            Pair(com.cyberraksha.ai.core.CurrentStrings.trf("f_trai_telecom_consumer_portal_1d7004"), "https://telecomservice.gov.in")
        )

        items(portals) { (portalName, url) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = portalName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = url, fontSize = 11.sp, color = CyberCyan)
                    }
                    IconButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            context.startActivity(intent)
                        }
                    ) {
                        Icon(imageVector = Icons.Default.OpenInNew, contentDescription = com.cyberraksha.ai.core.CurrentStrings.trf("f_open_c3bf44"), tint = CyberCyan)
                    }
                }
            }
        }
    }
}

// ── Reusable Helpers ────────────────────────────────────────────────────────

@Composable
fun MetricCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = title, fontSize = 11.sp, color = TextSecondary)
        }
    }
}

@Composable
fun outlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyberCyan,
    unfocusedBorderColor = DarkOutline,
    focusedLabelColor = CyberCyan,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = CyberCyan
)

