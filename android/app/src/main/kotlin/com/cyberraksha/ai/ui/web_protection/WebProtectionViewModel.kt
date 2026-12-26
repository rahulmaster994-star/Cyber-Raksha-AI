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
            _uiState.update { it.copy(scanError = com.cyberraksha.ai.core.CurrentStrings.trf("f_please_enter_a_website_url_e_g_https_example_com_ffe6b7")) }
            return
        }
        val lower = raw.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("data:")) {
            _uiState.update { it.copy(scanError = com.cyberraksha.ai.core.CurrentStrings.trf("f_dangerous_url_scheme_rejected_only_http_or_https_38cb91")) }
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
                            scanError = com.cyberraksha.ai.core.CurrentStrings.trf("f_device_is_not_registered_yet_complete_onboarding_836e16")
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
                                description = result.detectionReasons.firstOrNull() ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_suspicious_website_scanned_c13078"),
                                isSynced = true,
                                detectionExplanation = result.detectionReasons.joinToString("; "),
                                recommendedAction = result.recommendedAction
                            )
                        )
                    }

                    _uiState.update { it.copy(isScanning = false, latestResult = result) }
                } else {
                    val errMsg = resp.errorBody()?.string() ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_analysis_failed_http_0_2ca35b", resp.code())
                    _uiState.update { it.copy(isScanning = false, scanError = errMsg) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        scanError = com.cyberraksha.ai.core.CurrentStrings.trf("f_network_error_0_7a3b5d", e.localizedMessage ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_unable_to_reach_analysis_backend"))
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
                    _uiState.update { it.copy(isReporting = false, reportFeedback = com.cyberraksha.ai.core.CurrentStrings.trf("f_device_not_registered_925957")) }
                    return@launch
                }
                val resp = api.reportThreat(
                    ReportThreatRequest(
                        deviceId = deviceId,
                        threatType = "MALICIOUS_URL",
                        indicatorValue = cleanUrl,
                        fraudCategory = category,
                        description = description.ifBlank { com.cyberraksha.ai.core.CurrentStrings.trf("f_reported_via_android_website_link_protection_d0419f") }
                    )
                )
                if (resp.isSuccessful && resp.body() != null) {
                    _uiState.update { it.copy(isReporting = false, reportFeedback = resp.body()!!.message) }
                } else {
                    _uiState.update {
                        it.copy(isReporting = false, reportFeedback = com.cyberraksha.ai.core.CurrentStrings.trf("f_report_rejected_0_1_9f02ad", resp.code(), resp.errorBody()?.string() ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_rate_limit_or_invalid_url")))
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isReporting = false, reportFeedback = com.cyberraksha.ai.core.CurrentStrings.trf("f_network_error_submitting_report_4c9ca2")) }
            }
        }
    }
}
