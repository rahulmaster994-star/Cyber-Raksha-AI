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
                title = "Website & Link Protection",
                subtitle = if (state.isVpnRunning) "DNS SHIELD ACTIVE" else "URL AI SCANNER READY",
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
                                    text = if (state.isVpnRunning) "DNS VPN CONNECTED" else "DNS VPN DISCONNECTED",
                                    color = vpnColor
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Real-Time DNS Web Shield",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Blocked domains this session: ${state.blockedDomainsCount}",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                state.lastBlockedDomain?.let { dom ->
                                    Text(
                                        text = "Last blocked: $dom",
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
                            text = "Note: DNS filtering inspects domain lookups without decrypting HTTPS traffic or reading cookies/passwords. Private DNS / DoH in browsers may bypass local DNS filtering.",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            lineHeight = 15.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        CyberGlowButton(
                            text = if (state.isVpnRunning) "Disconnect DNS Web Shield" else "Enable Real-Time DNS Shield",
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
                            text = "AI Website & Link Scanner",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Paste any link to analyze domain structure, Punycode/homoglyphs, brand impersonation, and threat intelligence.",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = state.urlInput,
                            onValueChange = viewModel::onUrlInputChanged,
                            label = { Text("Enter Website URL") },
                            placeholder = { Text("https://example.com") },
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
                            text = "Scan Website",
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
                            text = "Scan History (${state.scanHistory.size})",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tap any scan for details",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                if (state.scanHistory.isEmpty()) {
                    item {
                        CyberGlassCard {
                            Text(
                                text = "No website scans recorded yet. Enter a URL above to run your first AI scan.",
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
            title = { Text(item.normalizedDomain.ifBlank { "Scan Report" }, color = CyberCyan, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Classification: ${item.riskClassification} (${item.riskScore.toInt()}/100)", color = classificationColor(item.riskClassification), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("HTTPS: ${if (item.isHttps) "Enabled" else "Not HTTPS"} • Subdomains: ${item.subdomainCount}", color = TextSecondary, fontSize = 12.sp)
                    Text("IP URL: ${if (item.hasIpAddress) "Yes" else "No"} • Punycode: ${if (item.hasPunycode) "Detected" else "No"}", color = TextSecondary, fontSize = 12.sp)
                    item.brandImpersonation?.let {
                        Text("Brand Impersonation: $it", color = SeverityHigh, fontSize = 12.sp)
                    }
                    if (item.detectionReasons.isNotBlank()) {
                        Text("Detection Reasons:", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text(item.detectionReasons, color = TextSecondary, fontSize = 11.sp)
                    }
                    Text("Recommendation: ${item.recommendedAction}", color = CyberCyan, fontSize = 12.sp)
                    Text("Model: ${item.modelVersion}", color = TextDisabled, fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedHistoryItem = null }) {
                    Text("Close", color = CyberCyan)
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
            title = { Text("Report Suspicious Website", color = CyberCyan, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = reportUrl,
                        onValueChange = { reportUrl = it },
                        label = { Text("Website URL or Domain") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reportCategory,
                        onValueChange = { reportCategory = it },
                        label = { Text("Threat Category (e.g. PHISHING, SCAM)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reportDesc,
                        onValueChange = { reportDesc = it },
                        label = { Text("Description (optional)") },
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
                    Text("Submit Report", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("Cancel", color = TextSecondary)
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
            text = "HTTPS: ${if (result.isHttps) "Yes" else "No (Insecure HTTP)"}  •  Subdomains: ${result.subdomainCount}  •  IP URL: ${if (result.hasIpAddress) "Yes" else "No"}  •  Punycode: ${if (result.hasPunycode) "Yes" else "No"}",
            fontSize = 11.sp,
            color = TextSecondary
        )

        result.brandImpersonation?.let { brand ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Brand Impersonation Indicator: $brand",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SeverityHigh
            )
        }

        if (result.detectionReasons.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text("Detection Reasons:", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            result.detectionReasons.forEach { reason ->
                Text("• $reason", fontSize = 12.sp, color = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Recommended Action:", fontWeight = FontWeight.SemiBold, color = CyberCyan, fontSize = 12.sp)
        Text(result.recommendedAction, fontSize = 12.sp, color = TextPrimary)

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Model v${result.modelVersion}", fontSize = 10.sp, color = TextDisabled)
            TextButton(onClick = onReportClick) {
                Icon(Icons.Default.Flag, contentDescription = null, tint = SeverityHigh, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Report Suspicious URL", color = SeverityHigh, fontSize = 12.sp)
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
