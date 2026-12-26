package com.cyberraksha.ai.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cyberraksha.ai.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Shared truthful Mobile OTP dialog used by both AuthScreen and SettingsScreen.
 * - COMING_SOON mode: NO input field, calm message, single Continue button (unverified).
 * - AWAITING_CODE mode: 6-digit input, masked number, expiry note, inline red error, Resend OTP cooldown.
 */
@Composable
fun MobileOtpDialog(
    state: OtpUiState,
    onVerifyCode: (String) -> Unit,
    onResend: () -> Unit,
    onContinueUnverified: () -> Unit
) {
    if (state.mode == OtpDialogMode.CLOSED || state.mode == OtpDialogMode.VERIFIED) return

    var otpInput by remember(state.mode) { mutableStateOf("") }
    var cooldown by remember(state.mode, state.resendCooldownSeconds) {
        mutableIntStateOf(if (state.mode == OtpDialogMode.AWAITING_CODE) state.resendCooldownSeconds else 0)
    }

    LaunchedEffect(cooldown) {
        if (cooldown > 0) {
            delay(1000L)
            cooldown -= 1
        }
    }

    val strings = com.cyberraksha.ai.core.LocalAppStrings.current

    if (state.mode == OtpDialogMode.COMING_SOON) {
        AlertDialog(
            onDismissRequest = onContinueUnverified,
            title = { Text(strings.tr("otpComingSoonTitle"), color = CyberCyan, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = strings.tr("otpComingSoonBody"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = onContinueUnverified,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                ) {
                    Text(strings.tr("continueBtn"), fontWeight = FontWeight.Bold)
                }
            },
            containerColor = DarkSurface
        )
        return
    }

    // AWAITING_CODE mode (only shown when telecom_delivered == true)
    AlertDialog(
        onDismissRequest = { /* Keep open until verified or explicit Verify Later */ },
        title = { Text(strings.tr("verifyMobileTitle"), color = CyberCyan, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.localizeDynamic(state.message),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = com.cyberraksha.ai.core.CurrentStrings.trf("f_valid_for_0_minutes_1_97ce00", state.expiryMinutes, strings.doNotActionLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = otpInput,
                    onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) otpInput = it },
                    label = { Text(strings.tr("enterOtpLabel")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = !state.errorText.isNullOrBlank(),
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!state.errorText.isNullOrBlank()) {
                    Text(
                        text = state.errorText,
                        color = SeverityCritical,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    onClick = {
                        cooldown = state.resendCooldownSeconds
                        onResend()
                    },
                    enabled = !state.isBusy && cooldown == 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (cooldown > 0) "${strings.tr("resendOtpBtn")} (${cooldown}s)" else strings.tr("resendOtpBtn"),
                        color = if (cooldown == 0 && !state.isBusy) CyberCyan else TextSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (otpInput.length == 6) onVerifyCode(otpInput) },
                enabled = otpInput.length == 6 && !state.isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                } else {
                    Text(strings.tr("verifyAndContinueBtn"), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onContinueUnverified, enabled = !state.isBusy) {
                Text(strings.tr("verifyLaterBtn"), color = TextSecondary)
            }
        },
        containerColor = DarkSurface
    )
}
