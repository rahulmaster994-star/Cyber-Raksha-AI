package com.cyberraksha.ai.ui.dashboard

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.data.local.AppDatabase
import com.cyberraksha.ai.data.remote.SecurityEventItem
import com.cyberraksha.ai.ui.call_protection.CallScreeningHelper
import com.cyberraksha.ai.ui.components.CyberBackgroundBox
import com.cyberraksha.ai.ui.components.CyberGlassCard
import com.cyberraksha.ai.ui.components.CyberShieldPulse
import com.cyberraksha.ai.ui.components.CyberStatusBadge
import com.cyberraksha.ai.ui.theme.*
import com.cyberraksha.ai.vpn.CyberRakshaDnsVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    prefs: AppPreferences,
    onNavigateToAlerts: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToSmsProtection: () -> Unit = {},
    onNavigateToCallProtection: () -> Unit = {},
    onNavigateToWebProtection: () -> Unit = {},
    onNavigateToThreatHistory: () -> Unit = {},
    onNavigateToComplaints: () -> Unit = {},
    onNavigateToKeypadProtection: () -> Unit = {},
    onNavigateToSafetyToolkit: () -> Unit = {},
    onNavigateToOnboarding: () -> Unit = {}
) {
    val context = LocalContext.current
    val db = remember {
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "cyber_raksha_db"
        ).fallbackToDestructiveMigration().build()
    }
    val viewModel = remember { DashboardViewModel(prefs, db.notificationDao(), db.threatIncidentDao()) }
    val state by viewModel.uiState.collectAsState()
    val lightTheme by prefs.lightThemeEnabled.collectAsState(initial = false)
    val reducedMotion by prefs.reducedMotionEnabled.collectAsState(initial = false)
    val elderlyMode by prefs.elderlyModeEnabled.collectAsState(initial = false)
    val motionEnabled = com.cyberraksha.ai.ui.theme.CinematicStateMapper.is3DMotionEnabled(
        reducedMotion = reducedMotion,
        elderlyMode = elderlyMode,
        isForeground = true
    )
    val tilt by com.cyberraksha.ai.ui.components.rememberDeviceTilt(enabled = motionEnabled)
    val realActiveCount = listOf(
        state.smsProtectionEnabled && state.realProtectionStatus.smsPermissionGranted,
        state.callProtectionEnabled && state.realProtectionStatus.callScreeningRoleHeld,
        state.webProtectionEnabled && state.realProtectionStatus.vpnServiceRunning,
        state.realProtectionStatus.notificationListenerEnabled
    ).count { it }

    LaunchedEffect(Unit) {
        viewModel.refreshRealProtectionStatus(context)
    }

    val vpnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            CyberRakshaDnsVpnService.start(context)
            viewModel.toggleWebProtection(true)
        }
        viewModel.refreshRealProtectionStatus(context)
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val smsGranted = permissions[Manifest.permission.RECEIVE_SMS] == true
        viewModel.toggleSmsProtection(smsGranted)
        viewModel.refreshRealProtectionStatus(context)
    }

    val callRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val active = CallScreeningHelper.getScreeningStatus(context) == com.cyberraksha.ai.ui.call_protection.CallScreeningStatus.ACTIVE
        viewModel.toggleCallProtection(active)
        viewModel.refreshRealProtectionStatus(context)
    }

    fun enableProtection() {
        // 1. Request SMS permission if not already granted
        val hasSms = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasSms) {
            smsPermissionLauncher.launch(
                arrayOf(Manifest.permission.RECEIVE_SMS)
            )
        }

        // 2. Request Call Screening role if available and not held
        val callIntent = CallScreeningHelper.createRequestRoleIntent(context)
        if (callIntent != null && CallScreeningHelper.getScreeningStatus(context) != com.cyberraksha.ai.ui.call_protection.CallScreeningStatus.ACTIVE) {
            callRoleLauncher.launch(callIntent)
        }

        // 3. Prepare & start local DNS VPN filter
        val vpnIntent = VpnService.prepare(context)
        if (vpnIntent != null) {
            vpnLauncher.launch(vpnIntent)
        } else {
            CyberRakshaDnsVpnService.start(context)
            viewModel.toggleWebProtection(true)
        }

        viewModel.toggleAutonomousProtection(true)
    }

    fun disableProtection() {
        CyberRakshaDnsVpnService.stop(context)
        viewModel.toggleWebProtection(false)
        viewModel.toggleAutonomousProtection(false)
    }

    val userName by prefs.userName.collectAsState(initial = null)
    val totalUrlsScanned by db.urlScanDao().getTotalScansCountFlow().collectAsState(initial = 0)
    val vpnConnected by CyberRakshaDnsVpnService.isRunningFlow.collectAsState()
    val blockedDomainsCount by CyberRakshaDnsVpnService.blockedCountFlow.collectAsState()
    val lastBlockedDomain by CyberRakshaDnsVpnService.lastBlockedDomainFlow.collectAsState()
    val activeShieldsCount = listOf(
        state.smsProtectionEnabled && state.realProtectionStatus.smsPermissionGranted,
        state.callProtectionEnabled && state.realProtectionStatus.callScreeningRoleHeld,
        state.webProtectionEnabled && state.realProtectionStatus.vpnServiceRunning,
        state.realProtectionStatus.notificationListenerEnabled
    ).count { it }
    // Truthful real OS-state score: never 100% unless all 4 real OS shields are active
    val realProtectionScore = (activeShieldsCount * 100) / 4

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = com.cyberraksha.ai.core.CurrentStrings.trf("f_shield_970da5"),
                            tint = CyberCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "CYBER RAKSHA AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = if (state.isConnected) com.cyberraksha.ai.core.CurrentStrings.trf("f_soc_cloud_linked_8d7705") else com.cyberraksha.ai.core.CurrentStrings.trf("f_local_defense_active_7f97bb"),
                                fontSize = 10.sp,
                                color = if (state.isConnected) SeverityLow else SeverityMedium
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToAlerts) {
                        BadgedBox(
                            badge = {
                                if (state.unreadCount > 0) {
                                    Badge(containerColor = SeverityCritical) {
                                        Text("${state.unreadCount}")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = com.cyberraksha.ai.core.LocalAppStrings.current.navAlerts,
                                tint = TextPrimary
                            )
                        }
                    }
                    IconButton(onClick = onNavigateToSafetyToolkit) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = com.cyberraksha.ai.core.LocalAppStrings.current.safetyToolkitTitle,
                            tint = CyberCyan
                        )
                    }
                    IconButton(onClick = onNavigateToComplaints) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = com.cyberraksha.ai.core.CurrentStrings.trf("f_cybercrime_complaint_assistant_d00729"),
                            tint = CyberCyan
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = com.cyberraksha.ai.core.LocalAppStrings.current.settingsTitle,
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkMidnight)
            )
        },
        containerColor = DarkBackground
    ) { padding ->
        com.cyberraksha.ai.ui.components.CinematicMeshBackground(
            featureTheme = com.cyberraksha.ai.ui.theme.FeatureTheme.HOME,
            lightTheme = lightTheme,
            tilt = tilt,
            modifier = Modifier.padding(padding)
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                com.cyberraksha.ai.ui.components.Hero3DShield(
                    posture = state.securityPosture,
                    activeShieldCount = realActiveCount,
                    totalShieldCount = 4,
                    tilt = tilt,
                    motionEnabled = motionEnabled,
                    elderlyMode = elderlyMode,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item { Spacer(modifier = Modifier.height(6.dp)) }

            // Futuristic Hero Welcome & Real Protection Score Card
            item {
                val scoreColor = when {
                    realProtectionScore >= 80 -> SeverityLow
                    realProtectionScore >= 40 -> SeverityMedium
                    else -> SeverityCritical
                }
                CyberGlassCard(
                    borderColor = scoreColor.copy(alpha = 0.45f),
                    contentPadding = 18.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            CyberStatusBadge(
                                text = if (state.autonomousProtectionEnabled) "DEVICE ${state.securityPosture}" else com.cyberraksha.ai.core.CurrentStrings.trf("f_shields_paused_683a1c"),
                                color = scoreColor
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_welcome_0_68cc4b", userName?.takeIf { it.isNotBlank() } ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_protector_abf2ef")),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_0_5_defense_shields_enabled_1_threats_flagged_97e4d0", activeShieldsCount, state.totalThreatsBlocked),
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_security_score_0_bcf2fd", realProtectionScore),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = scoreColor
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        CyberShieldPulse(size = 78.dp, accentColor = scoreColor)
                    }
                }
            }

            // Website & Link Protection Card (Real DB & Live VPN Status)
            item {
                CyberGlassCard(borderColor = CyberCyan.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_website_link_protection_b96d85"),
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = if (vpnConnected) com.cyberraksha.ai.core.CurrentStrings.trf("f_dns_web_shield_connected_70a59c") else com.cyberraksha.ai.core.CurrentStrings.trf("f_url_ai_scanner_ready_vpn_off_0e909d"),
                                    fontSize = 11.sp,
                                    color = if (vpnConnected) SeverityLow else TextSecondary
                                )
                            }
                        }
                        CyberStatusBadge(
                            text = if (state.webProtectionEnabled) com.cyberraksha.ai.core.CurrentStrings.trf("f_enabled_c8cf6e") else com.cyberraksha.ai.core.CurrentStrings.trf("f_paused_99b243"),
                            color = if (state.webProtectionEnabled) SeverityLow else SeverityMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_urls_scanned_0_domains_blocked_1_750ea5", totalUrlsScanned, blockedDomainsCount),
                        fontSize = 12.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_last_threat_0_6332a6", lastBlockedDomain ?: state.localIncidents.firstOrNull { it.incidentType.startsWith("WEB") }?.indicator ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_none_recorded_a4b5a9")),
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onNavigateToWebProtection,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = DarkBackground),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_open_website_link_protection_a8da88"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Offline Banner
            if (state.isOffline) {
                item {
                    OfflineBanner(
                        diagnosticReport = state.diagnosticReport,
                        onRetry = { viewModel.refresh() }
                    )
                }
            }

            // Card 0: Master Autonomous Protection Toggle Card
            item {
                MasterProtectionCard(
                    isProtected = state.autonomousProtectionEnabled,
                    onToggleProtection = { shouldEnable ->
                        if (shouldEnable) {
                            enableProtection()
                        } else {
                            disableProtection()
                        }
                    }
                )
            }

            // Card 0.5: Autonomous SMS Shield Health & Diagnostics
            item {
                SmsDiagnosticsCard(
                    onTriggerTestSms = {
                        val testSender = "+919876501234"
                        val testBody = com.cyberraksha.ai.core.CurrentStrings.trf("f_urgent_your_bank_account_will_be_blocked_within_72c4cf")
                        val assessment = com.cyberraksha.ai.engine.UnifiedRiskEngine.evaluate(testBody, testSender)

                        CoroutineScope(Dispatchers.IO).launch {
                            db.threatIncidentDao().insertIncident(
                                com.cyberraksha.ai.data.local.ThreatIncidentEntity(
                                    incidentType = "SMS",
                                    indicator = testSender,
                                    category = assessment.category,
                                    severity = assessment.severity,
                                    riskScore = assessment.riskScore,
                                    description = com.cyberraksha.ai.core.CurrentStrings.trf("f_test_sms_fraud_intercepted_0_634387", assessment.category)
                                )
                            )
                            com.cyberraksha.ai.notifications.NotificationHelper.showNotification(
                                context = context,
                                title = com.cyberraksha.ai.core.CurrentStrings.trf("f_fake_bank_kyc_suspension_alert_70e66e"),
                                message = com.cyberraksha.ai.core.CurrentStrings.trf("f_sender_0_n_1_03005f", testSender, assessment.recommendedAction),
                                severity = assessment.severity,
                                notificationId = testBody.hashCode()
                            )
                            com.cyberraksha.ai.receiver.SmsReceiverDiagnostics.recordTrace(
                                com.cyberraksha.ai.receiver.SmsReceiverDiagnostics.SmsTrace(
                                    senderMasked = com.cyberraksha.ai.receiver.SmsReceiverDiagnostics.maskSender(testSender),
                                    partsCount = 1,
                                    charLength = testBody.length,
                                    category = assessment.category,
                                    riskScore = assessment.riskScore,
                                    severity = assessment.severity,
                                    reasonsCount = assessment.reasons.size,
                                    notificationPosted = true,
                                    incidentSaved = true,
                                    permissionReceiveSms = true,
                                    permissionPostNotifications = true,
                                    statusMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_self_test_executed_successfully_79743d")
                                )
                            )
                        }
                    }
                )
            }

            // Card 1: Device Status
            item {
                ProtectionStatusCard(
                    deviceName = state.deviceName,
                    posture = state.securityPosture,
                    isConnected = state.isConnected,
                    lastSync = state.lastSyncFormatted,
                    onRefresh = { viewModel.refresh() },
                    isRefreshing = state.isRefreshing
                )
            }

            // Card 2: Security Overview (Dynamic Threat Counters)
            item {
                SecurityOverviewCard(
                    totalBlocked = state.totalThreatsBlocked,
                    criticalCount = state.criticalCount,
                    highCount = state.highCount,
                    smsThreats = state.smsThreatsCount,
                    callThreats = state.callThreatsCount,
                    whatsappThreats = state.whatsappThreatsCount,
                    telegramThreats = state.telegramThreatsCount,
                    webThreats = state.webThreatsCount,
                    onClickAlerts = onNavigateToAlerts
                )
            }

            // Card 3: Defense Capabilities / Protection Modules
            item {
                ProtectionModulesCard(
                    smsActive = state.smsProtectionEnabled,
                    callActive = state.callProtectionEnabled,
                    webActive = state.webProtectionEnabled,
                    whatsappActive = state.whatsappProtectionEnabled,
                    telegramActive = state.telegramProtectionEnabled,
                    onOpenSms = onNavigateToSmsProtection,
                    onOpenCall = onNavigateToCallProtection,
                    onOpenHistory = onNavigateToThreatHistory,
                    onOpenPermissions = onNavigateToOnboarding
                )
            }

            // Cybercrime Complaint Assistant Card (cybercrime.gov.in & Helpline 1930)
            item {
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Gavel,
                                    contentDescription = null,
                                    tint = CyberCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_cybercrime_complaint_assistant_d00729"),
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "cybercrime.gov.in & Emergency 1930",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_structure_legal_evidence_drafts_from_detected_in_d34fc3"),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onNavigateToComplaints,
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_open_complaint_assistant_e6c45a"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Keypad User Protection Card (Guardian Shield for Elderly Traditional Phones)
            item {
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = null,
                                    tint = CyberCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_keypad_user_protection_26cf66"),
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_elderly_shield_for_nokia_samsung_jio_bharat_3c5ef8"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_protect_elderly_family_members_against_digital_a_ff3e78"),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onNavigateToKeypadProtection,
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_open_keypad_protection_shield_9a52f0"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Card 4: Recent Activity Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_recent_security_events_3546d3"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    TextButton(onClick = onNavigateToAlerts) {
                        Text(com.cyberraksha.ai.core.CurrentStrings.trf("viewAllBtn"), color = CyberCyan)
                    }
                }
            }

            // Recent Activity / Local Threat Incidents
            if (state.localIncidents.isNotEmpty()) {
                items(state.localIncidents) { incident ->
                    LocalIncidentCard(incident)
                }
            } else if (state.recentActivity.isNotEmpty()) {
                items(state.recentActivity) { event ->
                    RecentActivityItem(event)
                }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                com.cyberraksha.ai.core.CurrentStrings.trf("f_no_recent_security_incidents_recorded_5a773c"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
        }
    }
}


@Composable
private fun OfflineBanner(
    diagnosticReport: com.cyberraksha.ai.data.repository.DiagnosticReport?,
    onRetry: () -> Unit
) {
    var showDetails by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SeverityHigh.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).clickable { showDetails = !showDetails }
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = com.cyberraksha.ai.core.CurrentStrings.trf("f_offline_8d9da4"),
                        tint = SeverityHigh,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (diagnosticReport?.exceptionType != null)
                                "Offline: ${diagnosticReport.exceptionType}"
                            else
                                com.cyberraksha.ai.core.CurrentStrings.trf("f_backend_offline_1c945f"),
                            fontWeight = FontWeight.SemiBold,
                            color = SeverityHigh,
                            fontSize = 13.sp
                        )
                        Text(
                            text = diagnosticReport?.exceptionMessage?.take(40) ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_tap_for_network_diagnostics_a791b7"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }
                TextButton(onClick = onRetry) {
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("retryBtn"), color = CyberCyan, fontWeight = FontWeight.Bold)
                }
            }

            if (showDetails && diagnosticReport != null) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = DarkOutline)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Endpoint: ${diagnosticReport.healthEndpointUrl}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_http_code_0_bfd091", diagnosticReport.httpStatusCode ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_no_http_response_375a3f")),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_dns_ips_0_6c44cc", diagnosticReport.dnsResolvedIps.joinToString(", ")),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
                Text(
                    text = "Latency: ${diagnosticReport.latencyMs} ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
                if (!diagnosticReport.stackTraceSnippet.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = diagnosticReport.stackTraceSnippet,
                        style = MaterialTheme.typography.labelSmall,
                        color = SeverityCritical,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtectionStatusCard(
    deviceName: String,
    posture: String,
    isConnected: Boolean,
    lastSync: String,
    onRefresh: () -> Unit,
    isRefreshing: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = deviceName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) SeverityLow else SeverityHigh)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isConnected) com.cyberraksha.ai.core.CurrentStrings.trf("f_backend_online_c0b723") else com.cyberraksha.ai.core.CurrentStrings.trf("f_offline_fallback_e75995"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConnected) SeverityLow else SeverityHigh
                        )
                    }
                }

                IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = CyberCyan,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = com.cyberraksha.ai.core.CurrentStrings.trf("f_sync_d8e87c"),
                            tint = CyberCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Posture Badge
            val isProtected = posture.equals("PROTECTED", ignoreCase = true)
            Surface(
                color = if (isProtected) SeverityLow.copy(alpha = 0.15f) else SeverityCritical.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isProtected) Icons.Default.VerifiedUser else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isProtected) SeverityLow else SeverityCritical,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isProtected) com.cyberraksha.ai.core.CurrentStrings.trf("f_system_protected_01f274") else com.cyberraksha.ai.core.CurrentStrings.trf("f_attention_required_aeb10d"),
                            fontWeight = FontWeight.Bold,
                            color = if (isProtected) SeverityLow else SeverityCritical,
                            fontSize = 14.sp
                        )
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_threat_rules_synchronized_0_438300", lastSync),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MasterProtectionCard(
    isProtected: Boolean,
    onToggleProtection: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isProtected) Color(0xFF0F2B26) else DarkSurface
        ),
        shape = RoundedCornerShape(16.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(
                if (isProtected) SeverityLow else DarkOutline
            )
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isProtected) Icons.Default.Security else Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (isProtected) SeverityLow else TextSecondary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_autonomous_protection_2f5449"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isProtected) SeverityLow else TextPrimary
                        )
                        Text(
                            text = if (isProtected) com.cyberraksha.ai.core.CurrentStrings.trf("f_live_ai_fraud_interception_active_182124") else com.cyberraksha.ai.core.CurrentStrings.trf("f_protection_inactive_tap_to_enable_cb5358"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Switch(
                    checked = isProtected,
                    onCheckedChange = { onToggleProtection(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = DarkBackground,
                        checkedTrackColor = SeverityLow,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = DarkOutline
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = if (isProtected) SeverityLow.copy(alpha = 0.3f) else DarkOutline)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatusPill(com.cyberraksha.ai.core.CurrentStrings.trf("f_sms_shield_4c6f55"), isProtected)
                StatusPill(com.cyberraksha.ai.core.CurrentStrings.trf("f_call_screener_e63858"), isProtected)
                StatusPill(com.cyberraksha.ai.core.CurrentStrings.trf("f_dns_sinkhole_bdc92a"), isProtected)
            }
        }
    }
}

@Composable
private fun SmsDiagnosticsCard(
    onTriggerTestSms: () -> Unit
) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(false) }

    val hasReceiveSms = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECEIVE_SMS
    ) == PackageManager.PERMISSION_GRANTED

    val hasPostNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else true

    val lastTrace = com.cyberraksha.ai.receiver.SmsReceiverDiagnostics.lastTrace

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.BugReport,
                        contentDescription = com.cyberraksha.ai.core.CurrentStrings.trf("f_diagnostics_36b64a"),
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        com.cyberraksha.ai.core.CurrentStrings.trf("f_autonomous_sms_shield_health_ae84c9"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                TextButton(onClick = { isExpanded = !isExpanded }) {
                    Text(if (isExpanded) com.cyberraksha.ai.core.CurrentStrings.trf("f_hide_62a5e4") else com.cyberraksha.ai.core.CurrentStrings.trf("f_inspect_35a9db"), color = CyberCyan, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatusBadge(
                    label = "RECEIVE_SMS",
                    isOk = hasReceiveSms
                )
                StatusBadge(
                    label = com.cyberraksha.ai.core.CurrentStrings.trf("f_notifications_222037"),
                    isOk = hasPostNotif
                )
                StatusBadge(
                    label = com.cyberraksha.ai.core.CurrentStrings.trf("f_receiver_c2e128"),
                    isOk = true
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = DarkOutline)
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_broadcasts_intercepted_0_ca7964", com.cyberraksha.ai.receiver.SmsReceiverDiagnostics.totalBroadcastsReceived),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_threats_detected_0_34b76c", com.cyberraksha.ai.receiver.SmsReceiverDiagnostics.totalThreatsDetected),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (com.cyberraksha.ai.receiver.SmsReceiverDiagnostics.totalThreatsDetected > 0) SeverityCritical else TextSecondary
                )

                if (lastTrace != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_last_broadcast_trace_1124e5"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan
                    )
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_sender_0_1_parts_2_chars_989e29", lastTrace.senderMasked, lastTrace.partsCount, lastTrace.charLength),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_classification_0_1_risk_2_97e823", lastTrace.category, lastTrace.severity, lastTrace.riskScore),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (lastTrace.severity == "CRITICAL" || lastTrace.severity == "HIGH") SeverityCritical else SeverityLow
                    )
                    Text(
                        text = "• Notification: ${if (lastTrace.notificationPosted) "Delivered ✅" else "None"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "• Status: ${lastTrace.statusMessage}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_no_incoming_sms_intercepted_yet_receiver_is_regi_191092"),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onTriggerTestSms,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan.copy(alpha = 0.2f), contentColor = CyberCyan),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_simulate_live_test_sms_c38606"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(label: String, isOk: Boolean) {
    Surface(
        color = if (isOk) SeverityLow.copy(alpha = 0.15f) else SeverityCritical.copy(alpha = 0.15f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isOk) SeverityLow else SeverityCritical)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$label: ${if (isOk) "OK" else "DENIED"}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isOk) SeverityLow else SeverityCritical
            )
        }
    }
}

@Composable
private fun StatusPill(label: String, active: Boolean) {
    Surface(
        color = if (active) SeverityLow.copy(alpha = 0.15f) else DarkBackground,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (active) SeverityLow else TextSecondary)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (active) SeverityLow else TextSecondary
            )
        }
    }
}

@Composable
private fun SecurityOverviewCard(
    totalBlocked: Int,
    criticalCount: Int,
    highCount: Int,
    smsThreats: Int,
    callThreats: Int,
    whatsappThreats: Int,
    telegramThreats: Int,
    webThreats: Int,
    onClickAlerts: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClickAlerts() },
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_security_overview_a27606"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_live_telemetry_7da16d"),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberCyan
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            // Primary Severity Counters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricItem(label = com.cyberraksha.ai.core.CurrentStrings.trf("f_total_threats_40778b"), count = "$totalBlocked", color = SeverityCritical)
                MetricItem(label = com.cyberraksha.ai.core.CurrentStrings.trf("f_critical_278d01"), count = "$criticalCount", color = SeverityCritical)
                MetricItem(label = com.cyberraksha.ai.core.CurrentStrings.trf("f_high_risk_d0bf2d"), count = "$highCount", color = SeverityHigh)
                MetricItem(label = com.cyberraksha.ai.core.CurrentStrings.trf("f_web_phishing_e4508d"), count = "$webThreats", color = TextPrimary)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = DarkOutline)
            Spacer(modifier = Modifier.height(10.dp))

            // Breakdown by Vector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                VectorCounter("SMS", smsThreats)
                VectorCounter(com.cyberraksha.ai.core.CurrentStrings.trf("f_calls_b21c39"), callThreats)
                VectorCounter("WhatsApp", whatsappThreats)
                VectorCounter("Telegram", telegramThreats)
            }
        }
    }
}

@Composable
private fun VectorCounter(label: String, count: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$count",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (count > 0) SeverityHigh else TextSecondary
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextSecondary
        )
    }
}

@Composable
private fun MetricItem(label: String, count: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun ProtectionModulesCard(
    smsActive: Boolean,
    callActive: Boolean,
    webActive: Boolean,
    whatsappActive: Boolean,
    telegramActive: Boolean,
    onOpenSms: () -> Unit,
    onOpenCall: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_autonomous_defense_vectors_7a2340"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                TextButton(onClick = onOpenHistory) {
                    Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_threat_log_bdb633"), color = CyberCyan, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            ModuleRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_sms_scam_guard_ecbd9d"), com.cyberraksha.ai.core.CurrentStrings.trf("f_telephony_broadcastreceiver_active_0bfb39"), smsActive, onClick = onOpenSms)
            ModuleRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_fraud_call_screener_830977"), com.cyberraksha.ai.core.CurrentStrings.trf("f_android_callscreeningservice_active_fad462"), callActive, onClick = onOpenCall)
            ModuleRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_whatsapp_shield_17eb0b"), com.cyberraksha.ai.core.CurrentStrings.trf("f_notificationlistener_preview_scanner_bdc4f3"), whatsappActive)
            ModuleRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_telegram_shield_093a5b"), com.cyberraksha.ai.core.CurrentStrings.trf("f_notificationlistener_preview_scanner_bdc4f3"), telegramActive)
            ModuleRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_dns_phishing_sinkhole_3b6f55"), com.cyberraksha.ai.core.CurrentStrings.trf("f_local_udp_53_vpnservice_active_c0504a"), webActive)

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenPermissions,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan)
            ) {
                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_permissions_protection_dashboard_9947a5"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ModuleRow(
    name: String,
    statusText: String,
    active: Boolean,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(text = statusText, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Surface(
            color = if (active) SeverityLow.copy(alpha = 0.2f) else DarkOutline,
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = if (active) com.cyberraksha.ai.core.CurrentStrings.trf("f_active_18ff74") else com.cyberraksha.ai.core.CurrentStrings.trf("f_queued_9df29c"),
                color = if (active) SeverityLow else TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun RecentActivityItem(event: SecurityEventItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val color = when (event.severity.uppercase()) {
                "CRITICAL" -> SeverityCritical
                "HIGH" -> SeverityHigh
                "MEDIUM" -> SeverityMedium
                else -> SeverityLow
            }

            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.localizeDynamic(event.description),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                )
                if (!event.targetDomain.isNullOrEmpty()) {
                    Text(
                        text = "Target: ${event.targetDomain}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan
                    )
                }
                Text(
                    text = event.createdAt,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun LocalIncidentCard(incident: com.cyberraksha.ai.data.local.ThreatIncidentEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val color = when (incident.severity.uppercase()) {
                        "CRITICAL" -> SeverityCritical
                        "HIGH" -> SeverityHigh
                        "MEDIUM" -> SeverityMedium
                        else -> SeverityLow
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = CyberCyan.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = incident.incidentType,
                            color = CyberCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = incident.indicator,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
                Surface(
                    color = when (incident.severity.uppercase()) {
                        "CRITICAL" -> SeverityCritical.copy(alpha = 0.15f)
                        "HIGH" -> SeverityHigh.copy(alpha = 0.15f)
                        else -> SeverityLow.copy(alpha = 0.15f)
                    },
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "${incident.severity} (${incident.riskScore.toInt()}%)",
                        color = when (incident.severity.uppercase()) {
                            "CRITICAL" -> SeverityCritical
                            "HIGH" -> SeverityHigh
                            else -> SeverityLow
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.localizeDynamic(incident.description),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2
            )

            if (!incident.recommendedAction.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_action_0_773b9c", incident.recommendedAction),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberCyan,
                    maxLines = 1
                )
            }
        }
    }
}

