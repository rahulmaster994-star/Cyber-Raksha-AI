package com.cyberraksha.ai.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.data.remote.NetworkModule
import com.cyberraksha.ai.data.repository.DeviceRepository
import com.cyberraksha.ai.data.repository.HealthRepository
import com.cyberraksha.ai.data.repository.Result
import com.cyberraksha.ai.domain.usecase.RegisterDeviceUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val backendUrl: String = "",
    val deviceName: String = "",
    val deviceId: String = "",
    val notificationsEnabled: Boolean = true,
    val minSeverity: String = "LOW",
    val isTesting: Boolean = false,
    val statusMessage: String? = null,
    val isSuccess: Boolean = false,
    val appVersion: String = "1.0.0"
)

class SettingsViewModel(
    private val prefs: AppPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val url = prefs.backendUrl.firstOrNull() ?: AppPreferences.DEFAULT_BACKEND_URL
            val name = prefs.deviceName.firstOrNull() ?: ""
            val id = prefs.deviceId.firstOrNull() ?: ""
            val notif = prefs.notificationsEnabled.firstOrNull() ?: true
            val sev = prefs.minSeverity.firstOrNull() ?: "LOW"

            _uiState.update {
                it.copy(
                    backendUrl = url,
                    deviceName = name,
                    deviceId = id,
                    notificationsEnabled = notif,
                    minSeverity = sev
                )
            }
        }
    }

    fun onBackendUrlChanged(url: String) {
        _uiState.update { it.copy(backendUrl = url, statusMessage = null) }
    }

    fun onNotificationsToggled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setNotificationsEnabled(enabled)
            _uiState.update { it.copy(notificationsEnabled = enabled) }
        }
    }

    fun onMinSeverityChanged(severity: String) {
        viewModelScope.launch {
            prefs.setMinSeverity(severity)
            _uiState.update { it.copy(minSeverity = severity) }
        }
    }

    fun saveBackendUrl() {
        val rawUrl = _uiState.value.backendUrl.trim()
        val normalized = NetworkModule.normalizeBaseUrl(rawUrl)
        viewModelScope.launch {
            _uiState.update { it.copy(isTesting = true, statusMessage = null) }
            val api = NetworkModule.getApiService(normalized)
            val healthRepo = HealthRepository(api)
            val report = healthRepo.checkHealthDetailed(normalized)

            if (report.isHealthy) {
                prefs.saveBackendUrl(normalized)
                _uiState.update {
                    it.copy(
                        backendUrl = normalized,
                        isTesting = false,
                        isSuccess = true,
                        statusMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_connected_successfully_0_ms_configuration_saved_a2eada", report.latencyMs)
                    )
                }
            } else {
                val err = report.exceptionType ?: "HTTP ${report.httpStatusCode}"
                val msg = report.exceptionMessage ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_connection_failed_1be415")
                _uiState.update {
                    it.copy(
                        isTesting = false,
                        isSuccess = false,
                        statusMessage = "$err: $msg (${report.latencyMs}ms)"
                    )
                }
            }
        }
    }

    fun reregisterDevice() {
        val rawUrl = _uiState.value.backendUrl.trim()
        val normalized = NetworkModule.normalizeBaseUrl(rawUrl)
        val name = _uiState.value.deviceName.trim().ifEmpty { com.cyberraksha.ai.core.CurrentStrings.trf("f_android_device_8dfdc1") }

        viewModelScope.launch {
            _uiState.update { it.copy(isTesting = true, statusMessage = null) }
            val api = NetworkModule.getApiService(normalized)
            val deviceRepo = DeviceRepository(api, prefs)
            val registerUseCase = RegisterDeviceUseCase(prefs, deviceRepo)

            when (val res = registerUseCase(name)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            isTesting = false,
                            isSuccess = true,
                            deviceId = res.data,
                            statusMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_device_re_registered_successfully_a3b4c7")
                        )
                    }
                }
                is Result.Error -> {
                    _uiState.update {
                        it.copy(
                            isTesting = false,
                            isSuccess = false,
                            statusMessage = com.cyberraksha.ai.core.CurrentStrings.trf("f_re_registration_failed_0_8a18c9", res.message)
                        )
                    }
                }
            }
        }
    }
}

