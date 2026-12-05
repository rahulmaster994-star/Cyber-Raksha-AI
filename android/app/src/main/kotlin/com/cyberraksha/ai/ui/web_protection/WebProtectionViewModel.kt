package com.cyberraksha.ai.ui.web_protection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.data.local.ThreatIncidentDao
import com.cyberraksha.ai.data.local.ThreatIncidentEntity
import com.cyberraksha.ai.data.local.UrlScanDao
import com.cyberraksha.ai.data.local.UrlScanEntity
import com.cyberraksha.ai.data.remote.CyberRakshaApiService
import com.cyberraksha.ai.data.remote.MobileUrlAnalysisRequest
import com.cyberraksha.ai.data.remote.MobileUrlAnalysisResponse
import com.cyberraksha.ai.data.remote.ReportThreatRequest
import com.cyberraksha.ai.vpn.CyberRakshaDnsVpnService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class WebProtectionUiState(
    val urlInput: String = "",
    val isScanning: Boolean = false,
    val scanError: String? = null,
    val latestResult: MobileUrlAnalysisResponse? = null,
    val scanHistory: List<UrlScanEntity> = emptyList(),
    val isVpnRunning: Boolean = false,
    val blockedDomainsCount: Int = 0,
    val lastBlockedDomain: String? = null,
    val isReporting: Boolean = false,
    val reportFeedback: String? = null
)

class WebProtectionViewModel(
    private val api: CyberRakshaApiService,
    private val prefs: AppPreferences,
    private val urlScanDao: UrlScanDao,
    private val threatIncidentDao: ThreatIncidentDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(WebProtectionUiState())
    val uiState: StateFlow<WebProtectionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            urlScanDao.getAllScansFlow().collect { history ->
                _uiState.update { it.copy(scanHistory = history) }
            }
        }
        viewModelScope.launch {
            CyberRakshaDnsVpnService.isRunningFlow.collect { running ->
                _uiState.update { it.copy(isVpnRunning = running) }
            }
        }
        viewModelScope.launch {
            CyberRakshaDnsVpnService.blockedCountFlow.collect { count ->
                _uiState.update { it.copy(blockedDomainsCount = count) }
            }
        }
        viewModelScope.launch {
            CyberRakshaDnsVpnService.lastBlockedDomainFlow.collect { domain ->
                _uiState.update { it.copy(lastBlockedDomain = domain) }
            }
        }
    }

    fun onUrlInputChanged(value: String) {
        _uiState.update { it.copy(urlInput = value, scanError = null) }
    }

    fun clearReportFeedback() {
        _uiState.update { it.copy(reportFeedback = null) }
    }

    fun scanUrl() {
        val raw = _uiState.value.urlInput.trim()
        if (raw.isBlank()) {
            _uiState.update { it.copy(scanError = "Please enter a website URL (e.g. https://example.com).") }
            return
        }
        val lower = raw.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("data:")) {
            _uiState.update { it.copy(scanError = "Dangerous URL scheme rejected. Only http:// or https:// URLs are permitted.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, scanError = null, reportFeedback = null) }
            try {
                val deviceId = prefs.deviceId.firstOrNull()
                if (deviceId.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            scanError = "Device is not registered yet. Complete onboarding or refresh device status."
                        )
                    }
                    return@launch
                }

                val resp = api.analyzeUrl(MobileUrlAnalysisRequest(deviceId = deviceId, url = raw))
                if (resp.isSuccessful && resp.body() != null) {
                    val result = resp.body()!!
                    urlScanDao.insertScan(
                        UrlScanEntity(
                            analysisId = result.analysisId,
                            normalizedDomain = result.normalizedDomain,
                            sanitizedUrl = result.sanitizedUrl,
                            riskScore = result.riskScore,
                            riskClassification = result.riskClassification,
                            isHttps = result.isHttps,
                            hasIpAddress = result.hasIpAddress,
                            hasPunycode = result.hasPunycode,
                            subdomainCount = result.subdomainCount,
                            brandImpersonation = result.brandImpersonation,
                            detectionReasons = result.detectionReasons.joinToString("\n"),
                            modelVersion = result.modelVersion,
                            recommendedAction = result.recommendedAction
                        )
                    )

                    if (result.riskClassification in listOf("HIGH_RISK", "CRITICAL", "MEDIUM_RISK")) {
                        threatIncidentDao.insertIncident(
                            ThreatIncidentEntity(
                                incidentType = "WEB_URL",
                                indicator = result.normalizedDomain.ifBlank { result.sanitizedUrl },
                                category = result.riskClassification,
                                severity = if (result.riskClassification == "CRITICAL") "CRITICAL" else if (result.riskClassification == "HIGH_RISK") "HIGH" else "MEDIUM",
                                riskScore = result.riskScore,
                                description = result.detectionReasons.firstOrNull() ?: "Suspicious website scanned",
                                isSynced = true,
                                detectionExplanation = result.detectionReasons.joinToString("; "),
                                recommendedAction = result.recommendedAction
                            )
                        )
                    }

                    _uiState.update { it.copy(isScanning = false, latestResult = result) }
                } else {
                    val errMsg = resp.errorBody()?.string() ?: "Analysis failed (HTTP ${resp.code()})"
                    _uiState.update { it.copy(isScanning = false, scanError = errMsg) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        scanError = "Network error: ${e.localizedMessage ?: "Unable to reach analysis backend"}"
                    )
                }
            }
        }
    }

    fun reportSuspiciousWebsite(url: String, category: String, description: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isReporting = true, reportFeedback = null) }
            try {
                val deviceId = prefs.deviceId.firstOrNull()
                if (deviceId.isNullOrBlank()) {
                    _uiState.update { it.copy(isReporting = false, reportFeedback = "Device not registered.") }
                    return@launch
                }
                val resp = api.reportThreat(
                    ReportThreatRequest(
                        deviceId = deviceId,
                        threatType = "MALICIOUS_URL",
                        indicatorValue = cleanUrl,
                        fraudCategory = category,
                        description = description.ifBlank { "Reported via Android Website & Link Protection" }
                    )
                )
                if (resp.isSuccessful && resp.body() != null) {
                    _uiState.update { it.copy(isReporting = false, reportFeedback = resp.body()!!.message) }
                } else {
                    _uiState.update {
                        it.copy(isReporting = false, reportFeedback = "Report rejected (${resp.code()}): ${resp.errorBody()?.string() ?: "Rate limit or invalid URL"}")
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isReporting = false, reportFeedback = "Network error submitting report.") }
            }
        }
    }
}
