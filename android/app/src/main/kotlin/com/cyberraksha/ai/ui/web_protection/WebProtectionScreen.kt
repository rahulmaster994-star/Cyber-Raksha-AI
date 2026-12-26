package com.cyberraksha.ai.ui.web_protection

import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberraksha.ai.data.local.UrlScanEntity
import com.cyberraksha.ai.data.remote.MobileUrlAnalysisResponse
import com.cyberraksha.ai.ui.components.*
import com.cyberraksha.ai.ui.theme.*
import com.cyberraksha.ai.vpn.CyberRakshaDnsVpnService
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WebProtectionScreen(
    viewModel: WebProtectionViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedHistoryItem by remember { mutableStateOf<UrlScanEntity?>(null) }

    val vpnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            CyberRakshaDnsVpnService.start(context)
        }
    }

    Scaffold(
        topBar = {
            CyberTopBar(
                title = com.cyberraksha.ai.core.CurrentStrings.trf("f_website_link_protection_b96d85"),
                subtitle = if (state.isVpnRunning) com.cyberraksha.ai.core.CurrentStrings.trf("f_dns_shield_active_4d797d") else com.cyberraksha.ai.core.CurrentStrings.trf("f_url_ai_scanner_ready_9fc2ca"),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showReportDialog = true }) {
                        Icon(Icons.Default.Flag, contentDescription = com.cyberraksha.ai.core.LocalAppStrings.current.reportBtn, tint = CyberCyan)
                    }
                }
            )
        },
        containerColor = DarkBackground
    ) { padding ->
        CinematicMeshBackground(
            featureTheme = FeatureTheme.WEB,
            modifier = Modifier.padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(6.dp)) }

                // 1. Real-Time DNS Web Shield Status Card
                item {
                    val vpnColor = if (state.isVpnRunning) SeverityLow else SeverityMedium
                    CyberGlassCard(borderColor = vpnColor.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                CyberStatusBadge(
                                    text = if (state.isVpnRunning) com.cyberraksha.ai.core.CurrentStrings.trf("f_dns_vpn_connected_688d15") else com.cyberraksha.ai.core.CurrentStrings.trf("f_dns_vpn_disconnected_b39dec"),
                                    color = vpnColor
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_real_time_dns_web_shield_3ec09c"),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_blocked_domains_this_session_0_5c51d0", state.blockedDomainsCount),
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                state.lastBlockedDomain?.let { dom ->
                                    Text(
                                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_last_blocked_0_e7e66a", dom),
                                        fontSize = 11.sp,
                                        color = SeverityCritical
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            CyberShieldPulse(size = 64.dp, accentColor = vpnColor, icon = Icons.Default.Public)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_note_dns_filtering_inspects_domain_lookups_witho_226397"),
                            fontSize = 11.sp,
                            color = TextSecondary,
                            lineHeight = 15.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        CyberGlowButton(
                            text = if (state.isVpnRunning) com.cyberraksha.ai.core.CurrentStrings.trf("f_disconnect_dns_web_shield_249a6f") else com.cyberraksha.ai.core.CurrentStrings.trf("f_enable_real_time_dns_shield_60fb00"),
                            onClick = {
                                if (state.isVpnRunning) {
                                    CyberRakshaDnsVpnService.stop(context)
                                } else {
                                    val intent = VpnService.prepare(context)
                                    if (intent != null) vpnLauncher.launch(intent)
                                    else CyberRakshaDnsVpnService.start(context)
                                }
                            },
                            icon = if (state.isVpnRunning) Icons.Default.GppBad else Icons.Default.VerifiedUser
                        )
                    }
                }

                // 2. Website URL Scanner Card
                item {
                    CyberGlassCard {
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_ai_website_link_scanner_6ab238"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_paste_any_link_to_analyze_domain_structure_punyc_73fdf7"),
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = state.urlInput,
                            onValueChange = viewModel::onUrlInputChanged,
                            label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_enter_website_url_26a1e8")) },
                            placeholder = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_https_example_com_c984d0")) },
                            leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = CyberCyan) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = DarkOutline,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        state.scanError?.let { err ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = err, color = SeverityCritical, fontSize = 12.sp)
                        }

                        state.reportFeedback?.let { fb ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = fb, color = CyberCyan, fontSize = 12.sp)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        CyberGlowButton(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_scan_website_5c1833"),
                            onClick = { viewModel.scanUrl() },
                            isLoading = state.isScanning,
                            icon = Icons.Default.Search
                        )
                    }
                }

                // 3. Detection Result Card
                state.latestResult?.let { result ->
                    item {
                        UrlAnalysisResultCard(
                            result = result,
                            onReportClick = { showReportDialog = true }
                        )
                    }
                }

                // 4. Scan History Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_scan_history_0_f197c9", state.scanHistory.size),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_tap_any_scan_for_details_3db870"),
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                if (state.scanHistory.isEmpty()) {
                    item {
                        CyberGlassCard {
                            Text(
                                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_no_website_scans_recorded_yet_enter_a_url_above_761612"),
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(state.scanHistory, key = { it.analysisId }) { scan ->
                        val badgeColor = classificationColor(scan.riskClassification)
                        CyberGlassCard(
                            modifier = Modifier.clickable { selectedHistoryItem = scan },
                            borderColor = badgeColor.copy(alpha = 0.35f),
                            contentPadding = 14.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = scan.normalizedDomain.ifBlank { scan.sanitizedUrl },
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(scan.analyzedAt)),
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                CyberStatusBadge(
                                    text = "${scan.riskClassification} • ${scan.riskScore.toInt()}/100",
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    // Detailed History Modal
    selectedHistoryItem?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedHistoryItem = null },
            containerColor = DarkSurface,
            title = { Text(item.normalizedDomain.ifBlank { com.cyberraksha.ai.core.CurrentStrings.trf("f_scan_report_c6395f") }, color = CyberCyan, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_classification_0_1_100_3bbf8d", item.riskClassification, item.riskScore.toInt()), color = classificationColor(item.riskClassification), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_https_0_subdomains_1_aeda3e", if (item.isHttps) com.cyberraksha.ai.core.CurrentStrings.trf("f_enabled_00d23a") else com.cyberraksha.ai.core.CurrentStrings.trf("f_not_https_7e786c"), item.subdomainCount), color = TextSecondary, fontSize = 12.sp)
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_ip_url_0_punycode_1_c9fa30", if (item.hasIpAddress) com.cyberraksha.ai.core.CurrentStrings.trf("f_yes_93cba0") else com.cyberraksha.ai.core.CurrentStrings.trf("f_no_bafd73"), if (item.hasPunycode) com.cyberraksha.ai.core.CurrentStrings.trf("f_detected_495ede") else com.cyberraksha.ai.core.CurrentStrings.trf("f_no_bafd73")), color = TextSecondary, fontSize = 12.sp)
                    item.brandImpersonation?.let {
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_brand_impersonation_0_294dab", it), color = SeverityHigh, fontSize = 12.sp)
                    }
                    if (item.detectionReasons.isNotBlank()) {
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_detection_reasons_97c3c8"), color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text(item.detectionReasons, color = TextSecondary, fontSize = 11.sp)
                    }
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_recommendation_0_917aa4", item.recommendedAction), color = CyberCyan, fontSize = 12.sp)
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_model_0_20574b", item.modelVersion), color = TextDisabled, fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedHistoryItem = null }) {
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("closeBtn"), color = CyberCyan)
                }
            }
        )
    }

    // Report Suspicious Website Dialog
    if (showReportDialog) {
        var reportUrl by remember { mutableStateOf(state.latestResult?.sanitizedUrl ?: state.urlInput) }
        var reportCategory by remember { mutableStateOf("PHISHING") }
        var reportDesc by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = DarkSurface,
            title = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_report_suspicious_website_a04d89"), color = CyberCyan, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = reportUrl,
                        onValueChange = { reportUrl = it },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_website_url_or_domain_2888fa")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reportCategory,
                        onValueChange = { reportCategory = it },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_threat_category_e_g_phishing_scam_225105")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reportDesc,
                        onValueChange = { reportDesc = it },
                        label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_description_optional_0ba330")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reportSuspiciousWebsite(reportUrl, reportCategory, reportDesc)
                        showReportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = DarkBackground)
                ) {
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("submitReportBtn"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("cancelBtn"), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun UrlAnalysisResultCard(
    result: MobileUrlAnalysisResponse,
    onReportClick: () -> Unit
) {
    val color = classificationColor(result.riskClassification)
    CyberGlassCard(borderColor = color.copy(alpha = 0.55f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                CyberStatusBadge(text = result.riskClassification, color = color)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = result.normalizedDomain.ifBlank { result.sanitizedUrl },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Text(
                text = "${result.riskScore.toInt()}/100",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_https_0_subdomains_1_ip_url_2_punycode_3_7517b5", if (result.isHttps) com.cyberraksha.ai.core.CurrentStrings.trf("f_yes_93cba0") else com.cyberraksha.ai.core.CurrentStrings.trf("f_no_insecure_http_285367"), result.subdomainCount, if (result.hasIpAddress) com.cyberraksha.ai.core.CurrentStrings.trf("f_yes_93cba0") else com.cyberraksha.ai.core.CurrentStrings.trf("f_no_bafd73"), if (result.hasPunycode) com.cyberraksha.ai.core.CurrentStrings.trf("f_yes_93cba0") else com.cyberraksha.ai.core.CurrentStrings.trf("f_no_bafd73")),
            fontSize = 11.sp,
            color = TextSecondary
        )

        result.brandImpersonation?.let { brand ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_brand_impersonation_indicator_0_3da24a", brand),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SeverityHigh
            )
        }

        if (result.detectionReasons.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_detection_reasons_97c3c8"), fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            result.detectionReasons.forEach { reason ->
                Text("• $reason", fontSize = 12.sp, color = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_recommended_action_79a5a5"), fontWeight = FontWeight.SemiBold, color = CyberCyan, fontSize = 12.sp)
        Text(result.recommendedAction, fontSize = 12.sp, color = TextPrimary)

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_model_v_0_43add5", result.modelVersion), fontSize = 10.sp, color = TextDisabled)
            TextButton(onClick = onReportClick) {
                Icon(Icons.Default.Flag, contentDescription = null, tint = SeverityHigh, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_report_suspicious_url_f129ab"), color = SeverityHigh, fontSize = 12.sp)
            }
        }
    }
}

private fun classificationColor(classification: String): Color = when (classification.uppercase()) {
    "CRITICAL" -> SeverityCritical
    "HIGH_RISK", "HIGH" -> SeverityHigh
    "MEDIUM_RISK", "MEDIUM" -> SeverityMedium
    "LOW_RISK", "LOW" -> CyberCyan
    "SAFE" -> SeverityLow
    else -> TextSecondary
}
