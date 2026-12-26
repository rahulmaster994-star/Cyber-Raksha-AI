package com.cyberraksha.ai.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.data.remote.NetworkModule
import com.cyberraksha.ai.data.remote.UserLoginRequestDto
import com.cyberraksha.ai.data.remote.UserRegisterRequestDto
import com.cyberraksha.ai.data.remote.MobileOtpRequestDto
import com.cyberraksha.ai.data.remote.MobileOtpVerifyRequestDto
import com.cyberraksha.ai.ui.components.CyberBackgroundBox
import com.cyberraksha.ai.ui.components.CyberGlassCard
import com.cyberraksha.ai.ui.components.CyberGlowButton
import com.cyberraksha.ai.ui.components.CyberShieldPulse
import com.cyberraksha.ai.ui.components.CyberStatusBadge
import com.cyberraksha.ai.ui.theme.*
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    prefs: AppPreferences,
    onAuthSuccess: () -> Unit
) {
    var isRegisterTab by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var consentGiven by remember { mutableStateOf(true) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    // OTP Verification Dialog state (driven by OtpFlowLogic)
    var otpState by remember { mutableStateOf(OtpUiState()) }
    var activeToken by remember { mutableStateOf<String?>(null) }
    var activeMobile by remember { mutableStateOf<String?>(null) }
    var activeUsername by remember { mutableStateOf("") }
    var activeEmail by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()
    val backendUrl by prefs.backendUrl.collectAsState(initial = AppPreferences.DEFAULT_BACKEND_URL)

    CyberBackgroundBox {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Futuristic Shield Header
            CyberShieldPulse(size = 84.dp, accentColor = CyberCyan)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "CYBER RAKSHA AI",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                letterSpacing = 2.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            CyberStatusBadge(text = com.cyberraksha.ai.core.CurrentStrings.trf("f_autonomous_digital_fraud_defense_a7e254"), color = CyberCyan)

            Spacer(modifier = Modifier.height(20.dp))

            CyberGlassCard(contentPadding = 18.dp) {
                // Tabs for Register vs Login
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkBackground.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(4.dp)
                ) {
                    Button(
                        onClick = { isRegisterTab = true; errorMessage = null; successMessage = null },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRegisterTab) CyberCyan else Color.Transparent,
                            contentColor = if (isRegisterTab) DarkBackground else TextSecondary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(com.cyberraksha.ai.core.LocalAppStrings.current.tr("registerTab"), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { isRegisterTab = false; errorMessage = null; successMessage = null },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isRegisterTab) CyberCyan else Color.Transparent,
                            contentColor = if (!isRegisterTab) DarkBackground else TextSecondary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(com.cyberraksha.ai.core.LocalAppStrings.current.tr("loginTab"), fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

            // Form Fields
            if (isRegisterTab) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_full_name_630058")) },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = CyberCyan) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_username_f6039d")) },
                    leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = CyberCyan) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { mobileNumber = it },
                    label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_mobile_number_india_91_ec7a9f")) },
                    placeholder = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_10_digit_number_e_g_9876543210_1aceb5")) },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = CyberCyan) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(if (isRegisterTab) com.cyberraksha.ai.core.CurrentStrings.trf("f_email_address_643a86") else com.cyberraksha.ai.core.CurrentStrings.trf("f_email_mobile_username_e451ee")) },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = CyberCyan) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(com.cyberraksha.ai.core.CurrentStrings.trf("f_password_min_8_chars_dfd0e9")) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = CyberCyan) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = com.cyberraksha.ai.core.CurrentStrings.trf("f_toggle_password_9dd3eb"),
                            tint = TextSecondary
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (isRegisterTab) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = consentGiven,
                        onCheckedChange = { consentGiven = it },
                        colors = CheckboxDefaults.colors(checkedColor = CyberCyan)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = com.cyberraksha.ai.core.CurrentStrings.trf("f_i_consent_to_on_device_threat_analysis_of_messag_6eb015"),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Error & Success Feedback
            errorMessage?.let {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0x33FF3B30)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = it,
                        color = Color(0xFFFF453A),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            successMessage?.let {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0x3330D158)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = it,
                        color = Color(0xFF30D158),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Button
            Button(
                onClick = {
                    errorMessage = null
                    successMessage = null

                    if (isRegisterTab) {
                        if (email.isBlank() || username.isBlank() || password.length < 8) {
                            errorMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_please_enter_valid_email_username_and_password_a_41db9c")
                            return@Button
                        }
                        if (!consentGiven) {
                            errorMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_please_accept_the_privacy_and_defense_consent_to_6fc9c2")
                            return@Button
                        }
                    } else {
                        if (email.isBlank() || password.isBlank()) {
                            errorMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_please_enter_your_identifier_and_password_301ee1")
                            return@Button
                        }
                    }

                    isLoading = true
                    coroutineScope.launch {
                        try {
                            val api = NetworkModule.getApiService(backendUrl)
                            if (isRegisterTab) {
                                val resp = api.registerUser(
                                    UserRegisterRequestDto(
                                        email = email.trim(),
                                        username = username.trim(),
                                        password = password,
                                        fullName = fullName.ifBlank { null },
                                        mobileNumber = mobileNumber.ifBlank { null },
                                        consentGiven = consentGiven
                                    )
                                )
                                if (resp.isSuccessful && resp.body() != null) {
                                    val tokenData = resp.body()!!
                                    prefs.saveUserToken(tokenData.accessToken)
                                    prefs.saveUserProfile(
                                        name = fullName.ifBlank { tokenData.username },
                                        email = tokenData.email,
                                        mobile = tokenData.mobileNumber,
                                        isMobileVerified = tokenData.isMobileVerified
                                    )
                                    prefs.setConsentGiven(true)
                                    activeToken = tokenData.accessToken

                                    // Associate current device with newly registered user
                                    val devId = prefs.deviceId.firstOrNull()
                                    if (!devId.isNullOrBlank()) {
                                        runCatching { api.bindDeviceToUser("Bearer ${tokenData.accessToken}", devId) }
                                    }

                                    // If mobile provided, trigger honest OTP send -> coming-soon if not delivered
                                    if (!tokenData.mobileNumber.isNullOrBlank()) {
                                        activeMobile = tokenData.mobileNumber
                                        activeUsername = fullName.ifBlank { tokenData.username }
                                        activeEmail = tokenData.email
                                        val otpResp = runCatching {
                                            api.sendMobileOtp(
                                                bearerToken = "Bearer ${tokenData.accessToken}",
                                                request = MobileOtpRequestDto(tokenData.mobileNumber)
                                            )
                                        }.getOrNull()
                                        val bodyMap = otpResp?.body()
                                        val delivered = bodyMap?.get("telecom_delivered") as? Boolean ?: false
                                        val masked = bodyMap?.get("masked_mobile")?.toString()
                                        val expiry = (bodyMap?.get("expiry_minutes") as? Number)?.toInt() ?: 10
                                        val cooldown = (bodyMap?.get("resend_cooldown_seconds") as? Number)?.toInt() ?: 30
                                        otpState = OtpFlowLogic.onSendResult(
                                            success = otpResp?.isSuccessful == true,
                                            telecomDelivered = delivered,
                                            maskedMobile = masked,
                                            expiryMinutes = expiry,
                                            resendCooldownSeconds = cooldown
                                        )
                                    } else {
                                        onAuthSuccess()
                                    }
                                } else {
                                    errorMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_registration_failed_0_eee7c3", resp.errorBody()?.string() ?: resp.message())
                                }
                            } else {
                                val resp = api.loginUser(
                                    UserLoginRequestDto(
                                        identifier = email.trim(),
                                        password = password
                                    )
                                )
                                if (resp.isSuccessful && resp.body() != null) {
                                    val tokenData = resp.body()!!
                                    prefs.saveUserToken(tokenData.accessToken)
                                    prefs.saveUserProfile(
                                        name = tokenData.username,
                                        email = tokenData.email,
                                        mobile = tokenData.mobileNumber,
                                        isMobileVerified = tokenData.isMobileVerified
                                    )
                                    // Associate current device with authenticated user
                                    val devId = prefs.deviceId.firstOrNull()
                                    if (!devId.isNullOrBlank()) {
                                        runCatching { api.bindDeviceToUser("Bearer ${tokenData.accessToken}", devId) }
                                    }
                                    onAuthSuccess()
                                } else {
                                    errorMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_login_failed_invalid_credentials_or_account_erro_ab6167")
                                }
                            }
                        } catch (e: Exception) {
                            errorMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_connection_error_0_ea5c0e", e.localizedMessage ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_unable_to_reach_server"))
                        } finally {
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        text = if (isRegisterTab) com.cyberraksha.ai.core.CurrentStrings.trf("f_create_account_continue_bd3c89") else com.cyberraksha.ai.core.CurrentStrings.trf("f_sign_in_f2fdea"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
            }
        }
    }

    // Shared Truthful OTP Dialog (coming-soon if telecom_delivered=false; stays open on error)
    MobileOtpDialog(
        state = otpState,
        onVerifyCode = { code ->
            otpState = otpState.copy(isBusy = true, errorText = null)
            coroutineScope.launch {
                try {
                    val api = NetworkModule.getApiService(backendUrl)
                    val resp = api.verifyMobileOtp(
                        bearerToken = "Bearer ${activeToken ?: ""}",
                        request = MobileOtpVerifyRequestDto(code)
                    )
                    if (resp.isSuccessful) {
                        prefs.saveUserProfile(
                            name = activeUsername,
                            email = activeEmail,
                            mobile = activeMobile,
                            isMobileVerified = true
                        )
                        otpState = OtpFlowLogic.onVerifySuccess(otpState)
                        onAuthSuccess()
                    } else {
                        val detail = OtpFlowLogic.parseFastApiDetail(
                            resp.errorBody()?.string(),
                            com.cyberraksha.ai.core.CurrentStrings.trf("f_invalid_or_expired_otp_please_try_again_c9b929")
                        )
                        otpState = OtpFlowLogic.onVerifyFailure(otpState, detail)
                    }
                } catch (e: Exception) {
                    otpState = OtpFlowLogic.onVerifyFailure(
                        otpState,
                        com.cyberraksha.ai.core.CurrentStrings.trf("f_network_error_while_verifying_otp_please_check_y_a7806c")
                    )
                }
            }
        },
        onResend = {
            val mob = activeMobile ?: return@MobileOtpDialog
            otpState = otpState.copy(isBusy = true, errorText = null)
            coroutineScope.launch {
                val api = NetworkModule.getApiService(backendUrl)
                val otpResp = runCatching {
                    api.sendMobileOtp(
                        bearerToken = "Bearer ${activeToken ?: ""}",
                        request = MobileOtpRequestDto(mob)
                    )
                }.getOrNull()
                if (otpResp?.isSuccessful == true) {
                    val bodyMap = otpResp.body()
                    val delivered = bodyMap?.get("telecom_delivered") as? Boolean ?: false
                    otpState = OtpFlowLogic.onSendResult(
                        success = true,
                        telecomDelivered = delivered,
                        maskedMobile = bodyMap?.get("masked_mobile")?.toString(),
                        expiryMinutes = (bodyMap?.get("expiry_minutes") as? Number)?.toInt() ?: 10,
                        resendCooldownSeconds = (bodyMap?.get("resend_cooldown_seconds") as? Number)?.toInt() ?: 30
                    )
                } else {
                    val detail = OtpFlowLogic.parseFastApiDetail(
                        otpResp?.errorBody()?.string(),
                        com.cyberraksha.ai.core.CurrentStrings.trf("f_could_not_resend_otp_right_now_please_try_again_2154ff")
                    )
                    otpState = OtpFlowLogic.onVerifyFailure(otpState, detail)
                }
            }
        },
        onContinueUnverified = {
            otpState = OtpUiState()
            onAuthSuccess()
        }
    )
}
