package com.cyberraksha.ai.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.ui.call_protection.CallScreeningHelper
import com.cyberraksha.ai.ui.components.CyberBackgroundBox
import com.cyberraksha.ai.ui.components.CyberGlowButton
import com.cyberraksha.ai.ui.components.CyberShieldPulse
import com.cyberraksha.ai.ui.components.CyberStatusBadge
import com.cyberraksha.ai.ui.theme.*
import com.cyberraksha.ai.vpn.CyberRakshaDnsVpnService
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    prefs: AppPreferences,
    onComplete: () -> Unit,
    viewModel: OnboardingViewModel = remember { OnboardingViewModel(prefs) }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    // Dynamically refresh permission states on lifecycle ON_RESUME
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.refreshPermissionState(context)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Launchers
    val smsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        coroutineScope.launch { prefs.setSmsProtectionEnabled(true) }
        viewModel.refreshPermissionState(context)
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionState(context)
    }

    val callRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        coroutineScope.launch { prefs.setCallProtectionEnabled(true) }
        viewModel.refreshPermissionState(context)
    }

    val vpnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            CyberRakshaDnsVpnService.start(context)
            coroutineScope.launch { prefs.setWebProtectionEnabled(true) }
        }
        viewModel.refreshPermissionState(context)
    }

    CyberBackgroundBox {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Branding Header
            CyberShieldPulse(size = 76.dp, accentColor = CyberCyan)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "CYBER RAKSHA AI",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            CyberStatusBadge(text = com.cyberraksha.ai.core.CurrentStrings.trf("f_autonomous_defense_permissions_368001"), color = CyberCyan)

            Spacer(modifier = Modifier.height(20.dp))

            // ── PERMISSION STATUS DASHBOARD ────────────────────────────────────
            PermissionStatusDashboardCard(state = state)

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_required_autonomous_defense_shields_437251"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = com.cyberraksha.ai.core.CurrentStrings.trf("f_grant_each_capability_below_to_activate_real_tim_d1dead"),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            )

            // 1. SMS Protection Card
            ShieldConfigCard(
                title = com.cyberraksha.ai.core.CurrentStrings.trf("f_1_incoming_sms_scam_shield_e0a335"),
                description = com.cyberraksha.ai.core.CurrentStrings.trf("f_enables_automatic_interception_of_sms_messages_t_dab823"),
                isActive = state.isSmsActive,
                actionLabel = com.cyberraksha.ai.core.CurrentStrings.trf("f_grant_sms_permission_20728c"),
                onAction = {
                    smsLauncher.launch(
                        arrayOf(Manifest.permission.RECEIVE_SMS)
                    )
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Notification Alerts Card
            ShieldConfigCard(
                title = com.cyberraksha.ai.core.CurrentStrings.trf("f_2_high_priority_threat_alerts_baba03"),
                description = com.cyberraksha.ai.core.CurrentStrings.trf("f_required_on_android_13_to_post_instant_heads_up_c7acbd"),
                isActive = state.isNotificationsGranted,
                actionLabel = com.cyberraksha.ai.core.CurrentStrings.trf("f_allow_threat_alerts_3c8431"),
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        }
                        context.startActivity(intent)
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 3. WhatsApp & Telegram Shield Card
            ShieldConfigCard(
                title = com.cyberraksha.ai.core.CurrentStrings.trf("f_3_whatsapp_telegram_protection_b93d28"),
                description = com.cyberraksha.ai.core.CurrentStrings.trf("f_inspects_incoming_message_previews_from_whatsapp_bd6d44"),
                isActive = state.isWhatsAppActive && state.isTelegramActive,
                actionLabel = com.cyberraksha.ai.core.CurrentStrings.trf("f_enable_notification_access_5d3294"),
                onAction = {
                    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    context.startActivity(intent)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Call Screening Card
            ShieldConfigCard(
                title = com.cyberraksha.ai.core.CurrentStrings.trf("f_4_fraud_call_screener_7355af"),
                description = com.cyberraksha.ai.core.CurrentStrings.trf("f_integrates_with_android_telecom_to_screen_incomi_5da9ff"),
                isActive = state.isCallActive,
                actionLabel = com.cyberraksha.ai.core.CurrentStrings.trf("f_set_as_call_screening_app_ce31cf"),
                onAction = {
                    val intent = CallScreeningHelper.createRequestRoleIntent(context)
                    if (intent != null) {
                        callRoleLauncher.launch(intent)
                    } else {
                        val appIntent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                        context.startActivity(appIntent)
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Battery & Background Guidance (vivo & OPPO specific)
            val manufacturer = Build.MANUFACTURER.lowercase()
            val isVivoOrOppo = manufacturer.contains("vivo") || manufacturer.contains("oppo") || manufacturer.contains("realme")
            ShieldConfigCard(
                title = com.cyberraksha.ai.core.CurrentStrings.trf("f_5_background_reliability_autostart_04f5a1"),
                description = if (isVivoOrOppo) {
                    com.cyberraksha.ai.core.CurrentStrings.trf("f_0_devices_require_enabling_autostart_and_setting_2fc277", Build.MANUFACTURER)
                } else {
                    com.cyberraksha.ai.core.CurrentStrings.trf("f_allow_background_execution_to_ensure_continuous_021c08")
                },
                isActive = state.isBatteryOptimizedIgnored,
                actionLabel = com.cyberraksha.ai.core.CurrentStrings.trf("f_configure_battery_optimization_2fd99b"),
                onAction = {
                    try {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        context.startActivity(intent)
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 6. DNS Protection Card (Optional)
            ShieldConfigCard(
                title = com.cyberraksha.ai.core.CurrentStrings.trf("f_6_dns_phishing_sinkhole_optional_ff38d0"),
                description = com.cyberraksha.ai.core.CurrentStrings.trf("f_routes_dns_queries_through_a_local_on_device_vpn_591852"),
                isActive = state.isDnsActive,
                actionLabel = com.cyberraksha.ai.core.CurrentStrings.trf("f_enable_dns_shield_1dfc75"),
                onAction = {
                    val vpnIntent = VpnService.prepare(context)
                    if (vpnIntent != null) {
                        vpnLauncher.launch(vpnIntent)
                    } else {
                        CyberRakshaDnsVpnService.start(context)
                        coroutineScope.launch { prefs.setWebProtectionEnabled(true) }
                        viewModel.refreshPermissionState(context)
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            val missingShields = listOf(
                !state.isSmsActive,
                !state.isCallActive,
                !state.isWhatsAppActive,
                !state.isDnsActive
            ).count { it }
            if (missingShields > 0) {
                Surface(
                    color = SeverityHigh.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = SeverityHigh,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = com.cyberraksha.ai.core.LocalAppStrings.current.onboardingActionWarning + " ($missingShields)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Action Button
            CyberGlowButton(
                text = if (missingShields == 0) com.cyberraksha.ai.core.CurrentStrings.trf("f_activate_enter_security_dashboard_7f6dba") else com.cyberraksha.ai.core.CurrentStrings.trf("f_continue_with_action_required_3121d0"),
                onClick = { viewModel.completeOnboardingAndRegister(onComplete) },
                isLoading = state.isLoading
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PermissionStatusDashboardCard(state: OnboardingUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(CyberCyan.copy(alpha = 0.5f))
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_protection_status_dashboard_9f2170"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Surface(
                    color = CyberCyan.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_live_posture_0cbb0e"),
                        color = CyberCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = DarkOutline)
            Spacer(modifier = Modifier.height(10.dp))

            StatusDashboardRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_sms_protection_490bc2"), state.isSmsActive)
            StatusDashboardRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_whatsapp_protection_8d1bfb"), state.isWhatsAppActive)
            StatusDashboardRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_telegram_protection_3d2140"), state.isTelegramActive)
            StatusDashboardRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_call_protection_debf6a"), state.isCallActive)
            StatusDashboardRow(com.cyberraksha.ai.core.CurrentStrings.trf("f_dns_protection_21637e"), state.isDnsActive)

            // Backend Connection Status Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (state.isBackendConnected) SeverityLow else SeverityHigh)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_backend_connection_6242c8"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
                Text(
                    text = if (state.isBackendConnected) {
                        com.cyberraksha.ai.core.CurrentStrings.trf("f_connected_0_ms_a532a1", state.backendLatencyMs ?: 0)
                    } else {
                        com.cyberraksha.ai.core.CurrentStrings.trf("f_disconnected_ef70e4")
                    },
                    color = if (state.isBackendConnected) SeverityLow else SeverityHigh,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun StatusDashboardRow(label: String, isActive: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isActive) SeverityLow else SeverityCritical)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
        }
        Surface(
            color = if (isActive) SeverityLow.copy(alpha = 0.15f) else SeverityCritical.copy(alpha = 0.15f),
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = if (isActive) com.cyberraksha.ai.core.CurrentStrings.trf("activeLabel") else com.cyberraksha.ai.core.CurrentStrings.trf("f_inactive_3cab03"),
                color = if (isActive) SeverityLow else SeverityCritical,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ShieldConfigCard(
    title: String,
    description: String,
    isActive: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                if (isActive) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = com.cyberraksha.ai.core.CurrentStrings.trf("activeLabel"),
                        tint = SeverityLow,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))
            if (isActive) {
                Surface(
                    color = SeverityLow.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = SeverityLow,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = com.cyberraksha.ai.core.CurrentStrings.trf("f_shield_active_operational_332038"),
                            color = SeverityLow,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
