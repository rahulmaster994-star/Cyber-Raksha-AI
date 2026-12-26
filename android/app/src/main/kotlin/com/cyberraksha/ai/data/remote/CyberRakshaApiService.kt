package com.cyberraksha.ai.data.remote

import retrofit2.Response
import retrofit2.http.*

interface CyberRakshaApiService {

    // ── Health ────────────────────────────────────────────────────────────

    @GET("api/v1/health")
    suspend fun getHealth(): Response<HealthResponse>

    @GET("api/v1/monitoring/health/detailed")
    suspend fun getDetailedHealth(): Response<DetailedHealthResponse>

    // ── Device ────────────────────────────────────────────────────────────

    @POST("api/v1/devices/register")
    suspend fun registerDevice(
        @Body request: DeviceRegisterRequest,
        @Header("Authorization") bearerToken: String? = null
    ): Response<DeviceRegistrationResponse>

    @POST("api/v1/devices/{deviceId}/bind-user")
    suspend fun bindDeviceToUser(
        @Header("Authorization") bearerToken: String,
        @Path("deviceId") deviceId: String
    ): Response<Map<String, Any>>

    @GET("api/v1/devices/{deviceId}/status")
    suspend fun getDeviceStatus(
        @Path("deviceId") deviceId: String
    ): Response<DeviceStatusResponse>

    @GET("api/v1/devices/{deviceId}/activity")
    suspend fun getDeviceActivity(
        @Path("deviceId") deviceId: String,
        @Query("skip")  skip: Int = 0,
        @Query("limit") limit: Int = 20
    ): Response<DeviceActivityListResponse>

    // ── Notifications ─────────────────────────────────────────────────────

    @GET("api/v1/notifications")
    suspend fun getNotifications(
        @Query("skip")     skip: Int = 0,
        @Query("limit")    limit: Int = 50,
        @Query("severity") severity: String? = null,
        @Query("is_read")  isRead: Boolean? = null
    ): Response<NotificationListResponse>

    @GET("api/v1/notifications/unread-count")
    suspend fun getUnreadCount(): Response<UnreadCountResponse>

    @PATCH("api/v1/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") id: Int
    ): Response<MarkReadResponse>

    @POST("api/v1/notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<MarkReadResponse>

    // ── Mobile Fraud Protection (Phase B2) ───────────────────────────────

    @POST("api/v1/mobile/analyze-message")
    suspend fun analyzeMessage(
        @Body request: MessageAnalysisRequest
    ): Response<MessageAnalysisResponse>

    @POST("api/v1/mobile/analyze-url")
    suspend fun analyzeUrl(
        @Body request: MobileUrlAnalysisRequest
    ): Response<MobileUrlAnalysisResponse>

    @POST("api/v1/mobile/check-number")
    suspend fun checkNumber(
        @Body request: NumberCheckRequest
    ): Response<NumberCheckResponse>

    @GET("api/v1/mobile/threat-history")
    suspend fun getThreatHistory(
        @Query("device_id") deviceId: String,
        @Query("skip") skip: Int = 0,
        @Query("limit") limit: Int = 20
    ): Response<ThreatHistoryResponse>

    @GET("api/v1/mobile/protection-status")
    suspend fun getProtectionStatus(
        @Query("device_id") deviceId: String
    ): Response<ProtectionStatusResponse>

    @POST("api/v1/mobile/report-threat")
    suspend fun reportThreat(
        @Body request: ReportThreatRequest
    ): Response<ReportThreatResponse>

    @POST("api/v1/mobile/report-threat/dispute")
    suspend fun disputeNumber(
        @Body request: DisputeNumberRequest
    ): Response<DisputeNumberResponse>

    @POST("api/v1/devices/{deviceId}/revoke")
    suspend fun revokeDevice(
        @Path("deviceId") deviceId: String
    ): Response<Map<String, String>>

    // ── Unified Security Events (Phase B3) ─────────────────────────────────

    @POST("api/v1/security/events")
    suspend fun reportSecurityEvent(
        @Body request: SecurityEventApiRequest
    ): Response<SecurityEventApiResponse>

    @GET("api/v1/intel/indicators")
    suspend fun getThreatIndicators(
        @Query("limit") limit: Int = 500
    ): Response<List<ThreatIndicatorDto>>

    @GET("api/v1/mobile/spam-numbers")
    suspend fun getSpamNumbers(
        @Query("device_id") deviceId: String,
        @Query("skip") skip: Int = 0,
        @Query("limit") limit: Int = 1000
    ): Response<SpamNumbersResponseDto>

    // ── Authentication & User Account ─────────────────────────────────────

    @POST("api/v1/auth/register")
    suspend fun registerUser(
        @Body request: UserRegisterRequestDto
    ): Response<TokenResponseDto>

    @POST("api/v1/auth/login")
    suspend fun loginUser(
        @Body request: UserLoginRequestDto
    ): Response<TokenResponseDto>

    @POST("api/v1/auth/send-mobile-otp")
    suspend fun sendMobileOtp(
        @Header("Authorization") bearerToken: String,
        @Body request: MobileOtpRequestDto
    ): Response<Map<String, Any>>

    @POST("api/v1/auth/verify-mobile-otp")
    suspend fun verifyMobileOtp(
        @Header("Authorization") bearerToken: String,
        @Body request: MobileOtpVerifyRequestDto
    ): Response<Map<String, Any>>

    @GET("api/v1/auth/me")
    suspend fun getUserProfile(
        @Header("Authorization") bearerToken: String
    ): Response<UserProfileResponseDto>

    @DELETE("api/v1/auth/account")
    suspend fun deleteAccount(
        @Header("Authorization") bearerToken: String
    ): Response<Map<String, String>>

    // ── Cybercrime Complaints ─────────────────────────────────────────────

    @POST("api/v1/complaints/draft")
    suspend fun createComplaintDraft(
        @Header("Authorization") bearerToken: String?,
        @Body request: ComplaintDraftRequestDto
    ): Response<ComplaintResponseDto>

    @POST("api/v1/complaints/{complaintId}/ack")
    suspend fun recordOfficialAck(
        @Header("Authorization") bearerToken: String?,
        @Path("complaintId") complaintId: String,
        @Body request: RecordAckRequestDto
    ): Response<ComplaintResponseDto>

    @GET("api/v1/complaints")
    suspend fun listComplaints(
        @Header("Authorization") bearerToken: String?,
        @Query("device_id") deviceId: String? = null
    ): Response<List<ComplaintResponseDto>>

    // ── Community Threat Reporting ────────────────────────────────────────

    @POST("api/v1/community/report")
    suspend fun submitCommunityReport(
        @Header("Authorization") bearerToken: String?,
        @Body request: CommunityReportRequestDto
    ): Response<CommunityReportResponseDto>

    // ── Keypad User Protection System (Elderly Guardian Shield) ───────────

    @POST("api/v1/keypad/family")
    suspend fun registerKeypadElderlyMember(
        @Header("Authorization") bearerToken: String?,
        @Body request: KeypadElderlyUserCreateDto
    ): Response<KeypadElderlyUserResponseDto>

    @GET("api/v1/keypad/family")
    suspend fun listKeypadElderlyMembers(
        @Header("Authorization") bearerToken: String?
    ): Response<List<KeypadElderlyUserResponseDto>>

    @DELETE("api/v1/keypad/family/{elderlyId}")
    suspend fun removeKeypadElderlyMember(
        @Header("Authorization") bearerToken: String?,
        @Path("elderlyId") elderlyId: Int
    ): Response<Map<String, String>>

    @POST("api/v1/keypad/check-sms")
    suspend fun checkKeypadSms(
        @Header("Authorization") bearerToken: String?,
        @Body request: KeypadSmsCheckRequestDto
    ): Response<KeypadSmsCheckResponseDto>

    @POST("api/v1/keypad/check-call")
    suspend fun checkKeypadCall(
        @Header("Authorization") bearerToken: String?,
        @Body request: KeypadCallCheckRequestDto
    ): Response<KeypadCallCheckResponseDto>

    @POST("api/v1/keypad/report-scam")
    suspend fun reportKeypadScamNumber(
        @Header("Authorization") bearerToken: String?,
        @Body request: KeypadScamNumberReportRequestDto
    ): Response<KeypadScamNumberReportResponseDto>

    @GET("api/v1/keypad/alerts")
    suspend fun getKeypadAlerts(
        @Header("Authorization") bearerToken: String?
    ): Response<KeypadAlertSummaryResponseDto>

    @POST("api/v1/keypad/alerts/{incidentId}/acknowledge")
    suspend fun acknowledgeKeypadAlert(
        @Header("Authorization") bearerToken: String?,
        @Path("incidentId") incidentId: Int
    ): Response<Map<String, String>>

    @GET("api/v1/keypad/education")
    suspend fun getKeypadEducation(
        @Query("lang") language: String = "en"
    ): Response<KeypadEducationResponseDto>

    @GET("api/v1/keypad/helpdesks")
    suspend fun getKeypadHelpdesks(): Response<KeypadOfficialHelpdeskResponseDto>
}

