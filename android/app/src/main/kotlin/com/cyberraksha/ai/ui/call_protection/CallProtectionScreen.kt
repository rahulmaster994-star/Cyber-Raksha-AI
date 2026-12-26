package com.cyberraksha.ai.ui.call_protection

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.cyberraksha.ai.data.remote.NumberCheckResponse
import com.cyberraksha.ai.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallProtectionScreen(
    viewModel: CallProtectionViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = com.cyberraksha.ai.core.LocalAppStrings.current
    val state by viewModel.uiState.collectAsState()
    var showReportDialog by remember { mutableStateOf(false) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.updateStatus(context)
    }

    LaunchedEffect(Unit) {
        viewModel.updateStatus(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PhoneCallback,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            strings.callShieldTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = com.cyberraksha.ai.core.LocalAppStrings.current.tr("backDesc"), tint = CyberCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkMidnight)
            )
        },
        containerColor = DarkBackground
    ) { padding ->
        com.cyberraksha.ai.ui.components.CinematicMeshBackground(
            featureTheme = FeatureTheme.CALLS,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            // 1. Call Screening Role Status Banner
            item {
                CallScreeningBanner(
                    status = state.screeningStatus,
                    onRequestRole = {
                        val intent = CallScreeningHelper.createRequestRoleIntent(context)
                        if (intent != null) {
                            roleLauncher.launch(intent)
                        }
                    }
                )
            }

            // 2. Caller Reputation Lookup Card
            item {
                NumberLookupCard(
                    inputNumber = state.inputNumber,
                    isLoading = state.isLoading,
                    errorMessage = state.errorMessage,
                    reportSuccess = state.reportSuccessMessage,
                    onNumberChange = viewModel::onInputNumberChanged,
                    onCheck = viewModel::checkNumberReputation
                )
            }

            // 3. Number Result Card
            if (state.checkResult != null) {
                val checkedNum = state.checkResult!!.normalizedNumber
                val isBlockedLocally = state.blockedNumbers.contains(
                    CallBlocklistStore.normalizeNumber(checkedNum)
                )
                val isNotSpamLocally = state.notSpamNumbers.contains(
                    CallBlocklistStore.normalizeNumber(checkedNum)
                )
                item {
                    NumberResultCard(
                        result = state.checkResult!!,
                        isBlocked = isBlockedLocally,
                        isNotSpam = isNotSpamLocally,
                        onDismiss = viewModel::clearResult,
                        onReport = { showReportDialog = true },
                        onBlock = { viewModel.blockNumber(context, checkedNum) },
                        onUnblock = { viewModel.unblockNumber(context, checkedNum) },
                        onMarkNotSpam = { viewModel.markNotSpam(context, checkedNum) }
                    )
                }
            }

            // 3b. Local Offline Blocklist Card
            if (state.blockedNumbers.isNotEmpty()) {
                item {
                    LocalBlocklistCard(
                        blockedNumbers = state.blockedNumbers.sorted(),
                        onUnblock = { number -> viewModel.unblockNumber(context, number) }
                    )
                }
            }

            // 4. Feature Capabilities & Tips
            item {
                CapabilitiesCard()
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
        }
    }

    if (showReportDialog) {
        ReportNumberDialog(
            phoneNumber = state.checkResult?.normalizedNumber ?: state.inputNumber,
            onDismiss = { showReportDialog = false },
            onConfirm = { category, notes ->
                showReportDialog = false
                viewModel.reportCurrentNumber(category, notes)
            }
        )
    }
}

@Composable
private fun CallScreeningBanner(
    status: CallScreeningStatus,
    onRequestRole: () -> Unit
) {
    val (title, desc, color, actionRequired) = when (status) {
        CallScreeningStatus.ACTIVE -> Quad(
            com.cyberraksha.ai.core.CurrentStrings.trf("f_call_screening_active_3824bf"),
            com.cyberraksha.ai.core.CurrentStrings.trf("f_cyber_raksha_screens_incoming_callers_against_th_ba882f"),
            SeverityLow,
            false
        )
        CallScreeningStatus.PERMISSION_REQUIRED -> Quad(
            com.cyberraksha.ai.core.CurrentStrings.trf("f_call_screening_role_required_3bac86"),
            com.cyberraksha.ai.core.CurrentStrings.trf("f_to_intercept_scam_calls_before_your_phone_rings_cc8fec"),
            SeverityHigh,
            true
        )
        CallScreeningStatus.NOT_SUPPORTED -> Quad(
            com.cyberraksha.ai.core.CurrentStrings.trf("f_manual_call_lookup_only_9edf4d"),
            com.cyberraksha.ai.core.CurrentStrings.trf("f_automatic_telecom_call_screening_is_not_availabl_c74286"),
            TextSecondary,
            false
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

            if (actionRequired) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onRequestRole,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_grant_call_screening_role_2df588"), color = DarkBackground, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun NumberLookupCard(
    inputNumber: String,
    isLoading: Boolean,
    errorMessage: String?,
    reportSuccess: String?,
    onNumberChange: (String) -> Unit,
    onCheck: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                com.cyberraksha.ai.core.CurrentStrings.trf("f_verify_caller_reputation_3461ba"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                com.cyberraksha.ai.core.CurrentStrings.trf("f_check_whether_an_unknown_number_is_reported_for_09acda"),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = inputNumber,
                onValueChange = onNumberChange,
                label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_phone_number_e_g_91_or_10_digit_mobile_da7682")) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = DarkOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(errorMessage, color = SeverityCritical, style = MaterialTheme.typography.labelSmall)
            }

            if (reportSuccess != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(reportSuccess, color = SeverityLow, style = MaterialTheme.typography.labelSmall)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onCheck,
                enabled = !isLoading && inputNumber.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DarkBackground, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Search, contentDescription = null, tint = DarkBackground)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_check_reputation_863181"), color = DarkBackground, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun NumberResultCard(
    result: NumberCheckResponse,
    isBlocked: Boolean,
    isNotSpam: Boolean,
    onDismiss: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    onUnblock: () -> Unit,
    onMarkNotSpam: () -> Unit
) {
    val riskColor = when (result.riskLevel.uppercase()) {
        "CRITICAL" -> SeverityCritical
        "HIGH" -> SeverityHigh
        "MEDIUM" -> SeverityMedium
        "SAFE" -> SeverityLow
        else -> TextSecondary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = riskColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${result.riskLevel} RISK",
                        color = riskColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = com.cyberraksha.ai.core.LocalAppStrings.current.tr("dismissDesc"), tint = TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = result.normalizedNumber,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            if (!result.fraudCategory.isNullOrEmpty()) {
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_category_0_0b9d06", result.fraudCategory.replace('_', ' ')),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SeverityHigh,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_community_reports_0_source_1_fb9eab", result.reportCount, result.source),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            if (!result.notes.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Notes: ${result.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                color = riskColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = riskColor, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.localizeDynamic(result.recommendedAction),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = if (isBlocked) onUnblock else onBlock,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBlocked) DarkOutline else SeverityCritical
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = if (isBlocked) Icons.Default.LockOpen else Icons.Default.Block,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBlocked) com.cyberraksha.ai.core.CurrentStrings.trf("unblockBtn") else com.cyberraksha.ai.core.CurrentStrings.trf("blockBtn"),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onMarkNotSpam,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isNotSpam) SeverityLow else CyberCyan
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isNotSpam) com.cyberraksha.ai.core.CurrentStrings.trf("f_allowed_bb5fe5") else com.cyberraksha.ai.core.CurrentStrings.trf("notSpamBtn"),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onReport,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SeverityHigh),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = androidx.compose.ui.graphics.SolidColor(SeverityHigh)
                )
            ) {
                Icon(Icons.Default.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_report_as_fraud_spam_bf57cc"), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun LocalBlocklistCard(
    blockedNumbers: List<String>,
    onUnblock: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_local_blocklist_0_a00648", blockedNumbers.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_offline_active_501691"),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberCyan
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            blockedNumbers.forEach { number ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = number,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    TextButton(onClick = { onUnblock(number) }) {
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("unblockBtn"), color = CyberCyan, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CapabilitiesCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                com.cyberraksha.ai.core.CurrentStrings.trf("f_call_protection_capabilities_09aa75"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            CapabilityItem(icon = Icons.Default.Gavel, title = com.cyberraksha.ai.core.CurrentStrings.trf("f_digital_arrest_protection_b35696"), desc = com.cyberraksha.ai.core.CurrentStrings.trf("f_blocks_known_voip_numbers_used_in_fake_cbi_polic_b6c19b"))
            CapabilityItem(icon = Icons.Default.AccountBalance, title = com.cyberraksha.ai.core.CurrentStrings.trf("f_bank_impersonation_shield_498b90"), desc = com.cyberraksha.ai.core.CurrentStrings.trf("f_detects_personal_numbers_pretending_to_be_offici_1da4ad"))
            CapabilityItem(icon = Icons.Default.VerifiedUser, title = com.cyberraksha.ai.core.CurrentStrings.trf("f_zero_silent_bypasses_63754b"), desc = com.cyberraksha.ai.core.CurrentStrings.trf("f_requires_explicit_rolemanager_grant_before_inter_c06e9b"))
        }
    }
}

@Composable
private fun CapabilityItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String) {
    Row(modifier = Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(desc, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun ReportNumberDialog(
    phoneNumber: String,
    onDismiss: () -> Unit,
    onConfirm: (category: String, notes: String) -> Unit
) {
    var category by remember { mutableStateOf("DIGITAL_ARREST") }
    var notes by remember { mutableStateOf("") }

    val categories = listOf("DIGITAL_ARREST", "BANKING_FRAUD", "UPI_SCAM", "LOTTERY_SCAM", "TELEMARKETING")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_report_scam_number_693efa"), color = TextPrimary) },
        text = {
            Column {
                Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_report_number_0_to_the_cyber_raksha_community_de_91f669", phoneNumber), color = TextSecondary, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(12.dp))

                Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_fraud_category_5ceda9"), fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 12.sp)
                categories.forEach { cat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                    ) {
                        RadioButton(
                            selected = category == cat,
                            onClick = { category = cat },
                            colors = RadioButtonDefaults.colors(selectedColor = CyberCyan)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(cat.replace('_', ' '), color = TextPrimary, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_details_e_g_claimed_to_be_police_9d68bb")) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = DarkOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(category, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = SeverityHigh)
            ) {
                Text(com.cyberraksha.ai.core.CurrentStrings.trf("submitReportBtn"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(com.cyberraksha.ai.core.CurrentStrings.trf("cancelBtn"), color = TextSecondary)
            }
        },
        containerColor = DarkSurface
    )
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
