package com.cyberraksha.ai.ui.sms_protection

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberraksha.ai.data.local.SmsAnalysisEntity
import com.cyberraksha.ai.data.remote.MessageAnalysisResponse
import com.cyberraksha.ai.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsProtectionScreen(
    viewModel: SmsProtectionViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.updateAccessMode(context)
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.updateAccessMode(context)
    }

    LaunchedEffect(Unit) {
        viewModel.updateAccessMode(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Sms,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            com.cyberraksha.ai.core.CurrentStrings.trf("f_sms_fraud_protection_68b820"),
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
            featureTheme = FeatureTheme.SMS,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            // 1. Status Banner
            item {
                StatusBanner(
                    accessMode = state.accessMode,
                    onRequestRole = {
                        // Request RECEIVE_SMS only (app inspects incoming broadcasts; never reads inbox history)
                        smsPermissionLauncher.launch(
                            arrayOf(android.Manifest.permission.RECEIVE_SMS)
                        )
                    }
                )
            }

            // 2. Input / Manual Scan Card
            item {
                ManualScanCard(
                    messageText = state.inputText,
                    senderText = state.senderText,
                    isLoading = state.isLoading,
                    errorMessage = state.errorMessage,
                    onMessageChange = viewModel::onInputTextChanged,
                    onSenderChange = viewModel::onSenderTextChanged,
                    onAnalyze = viewModel::analyzeCurrentMessage
                )
            }

            // 3. Current Analysis Result Card
            if (state.currentResult != null) {
                item {
                    AnalysisResultCard(
                        result = state.currentResult!!,
                        onDismiss = viewModel::clearResult
                    )
                }
            }

            // 4. Recent Local History Header
            item {
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_recent_message_inspections_6d0804"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
            }

            if (state.history.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                com.cyberraksha.ai.core.CurrentStrings.trf("f_no_inspected_messages_yet_enter_an_sms_above_to_7fc1d4"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(state.history) { item ->
                    HistoryItemCard(item)
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
        }
    }
}

@Composable
private fun StatusBanner(
    accessMode: SmsAccessMode,
    onRequestRole: () -> Unit
) {
    val (statusTitle, statusDesc, color, showAction) = when (accessMode) {
        SmsAccessMode.ROLE_DEFAULT_SMS -> Quad(
            com.cyberraksha.ai.core.CurrentStrings.trf("f_automatic_screening_active_404f67"),
            com.cyberraksha.ai.core.CurrentStrings.trf("f_app_holds_default_sms_handler_role_incoming_mess_c796fd"),
            SeverityLow,
            false
        )
        SmsAccessMode.PERMISSION_GRANTED -> Quad(
            com.cyberraksha.ai.core.CurrentStrings.trf("f_runtime_permission_active_061980"),
            com.cyberraksha.ai.core.CurrentStrings.trf("f_monitoring_messages_via_standard_telephony_permi_515891"),
            SeverityLow,
            false
        )
        SmsAccessMode.MANUAL_ONLY -> Quad(
            com.cyberraksha.ai.core.CurrentStrings.trf("f_manual_inspection_mode_eed4d5"),
            com.cyberraksha.ai.core.CurrentStrings.trf("f_automatic_sms_access_not_granted_use_manual_scan_5596bc"),
            SeverityMedium,
            true
        )
        SmsAccessMode.NOT_SUPPORTED -> Quad(
            com.cyberraksha.ai.core.CurrentStrings.trf("f_manual_scanner_791a66"),
            com.cyberraksha.ai.core.CurrentStrings.trf("f_direct_sms_access_not_available_on_this_device_a_d84dd6"),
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
                    text = statusTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = statusDesc,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (showAction) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRequestRole,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCyan))
                ) {
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_enable_automatic_interceptor_9a6593"), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ManualScanCard(
    messageText: String,
    senderText: String,
    isLoading: Boolean,
    errorMessage: String?,
    onMessageChange: (String) -> Unit,
    onSenderChange: (String) -> Unit,
    onAnalyze: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                com.cyberraksha.ai.core.CurrentStrings.trf("f_inspect_suspicious_message_233e6a"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                com.cyberraksha.ai.core.CurrentStrings.trf("f_paste_suspicious_banking_delivery_or_lottery_mes_ed3b35"),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = senderText,
                onValueChange = onSenderChange,
                label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_sender_header_optional_e_g_91_or_vm_hdfcbk_101301")) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = DarkOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = messageText,
                onValueChange = onMessageChange,
                label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_message_content_ceb7e7")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                maxLines = 6,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = DarkOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = errorMessage,
                    color = SeverityCritical,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onAnalyze,
                enabled = !isLoading && messageText.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DarkBackground, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Search, contentDescription = null, tint = DarkBackground)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_analyze_threat_vectors_45670b"), color = DarkBackground, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AnalysisResultCard(
    result: MessageAnalysisResponse,
    onDismiss: () -> Unit
) {
    val riskColor = when (result.riskLevel.uppercase()) {
        "CRITICAL" -> SeverityCritical
        "HIGH" -> SeverityHigh
        "MEDIUM" -> SeverityMedium
        else -> SeverityLow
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
                        text = "${result.riskLevel} RISK (${result.riskScore.toInt()}%)",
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
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_category_0_0b9d06", result.fraudCategory.replace('_', ' ')),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_evidence_findings_0486a4"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary
            )

            result.detectionReasons.forEach { reason ->
                Row(modifier = Modifier.padding(vertical = 2.dp)) {
                    Text("• ", color = CyberCyan)
                    Text(reason, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }

            if (result.extractedUrls.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_extracted_links_0_86a227", result.extractedUrls.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                result.extractedUrls.forEach { url ->
                    Text(url, style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                }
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
        }
    }
}

@Composable
private fun HistoryItemCard(item: SmsAnalysisEntity) {
    val color = when (item.riskLevel.uppercase()) {
        "CRITICAL" -> SeverityCritical
        "HIGH" -> SeverityHigh
        "MEDIUM" -> SeverityMedium
        else -> SeverityLow
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fraudCategory.replace('_', ' '),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_hash_0_score_1_7f7107", item.messageHash.take(12), item.riskScore.toInt()),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Surface(
                color = color.copy(alpha = 0.2f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = item.riskLevel,
                    color = color,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

