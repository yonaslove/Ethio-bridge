package et.ethiobridge.app.data.api

import et.ethiobridge.app.data.model.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.*

interface ApiService {
    @GET("health")
    suspend fun getHealth(): HealthResponse

    // Identity & Auth
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @POST("auth/send-login-otp")
    suspend fun sendLoginOtp(@Body request: PhoneOtpSendRequest): Map<String, Any>

    @POST("auth/login-phone-otp")
    suspend fun loginWithPhoneOtp(@Body request: PhoneOtpLoginRequest): AuthResponse

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): AuthResponse

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body body: Map<String, String>): Map<String, String>

    @DELETE("auth/account")
    suspend fun deleteAccount(): Map<String, String>

    @GET("me")
    suspend fun getMe(): User

    @PUT("me/password")
    suspend fun changePassword(@Body body: Map<String, String>): Map<String, String>

    @GET("me/export")
    suspend fun exportMyData(): Map<String, Any>

    // Listings
    @GET("listings")
    suspend fun getListings(
        @Query("type") type: String? = null,
        @Query("q") query: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): PagedResponse<Listing>

    @GET("listings/my")
    suspend fun getMyListings(): List<Listing>

    @GET("listings/{id}")
    suspend fun getListingDetail(@Path("id") id: String): Listing

    @POST("listings")
    suspend fun createListing(@Body listing: Listing): Listing

    @POST("listings/{id}/publish")
    suspend fun publishListing(@Path("id") id: String): Listing

    @POST("listings/{id}/reopen")
    suspend fun reopenListing(@Path("id") id: String): Listing

    @POST("listings/{id}/close")
    suspend fun closeListing(@Path("id") id: String): Listing

    @GET("me/recommended-listings")
    suspend fun getRecommendedListings(
        @Query("method") method: String = "ai",
        @Query("k") k: Int = 10
    ): List<Listing>

    // Explainable AI Candidates Matching
    @GET("listings/{id}/candidates")
    suspend fun getCandidates(
        @Path("id") listingId: String,
        @Query("method") method: String = "ai",
        @Query("k") k: Int = 5
    ): MatchRunResponse

    // Applications
    @POST("listings/{id}/applications")
    suspend fun applyToListing(
        @Path("id") listingId: String,
        @Body request: ApplyRequest
    ): Application

    @GET("me/applications")
    suspend fun getMyApplications(): List<Application>

    @PATCH("applications/{id}/status")
    suspend fun updateApplicationStatus(
        @Path("id") applicationId: String,
        @Body status: ApplicationStatusRequest
    ): Application

    @DELETE("applications/{id}")
    suspend fun withdrawApplication(@Path("id") applicationId: String): Unit

    // Contracts & Escrow
    @GET("contracts")
    suspend fun getMyContracts(): List<Contract>

    @POST("contracts/milestones/{id}/fund")
    suspend fun fundMilestone(
        @Path("id") milestoneId: String,
        @Body request: FundMilestoneRequest = FundMilestoneRequest()
    ): Milestone

    @POST("contracts/milestones/{id}/deliver")
    suspend fun deliverMilestone(@Path("id") milestoneId: String): Milestone

    @POST("contracts/milestones/{id}/revision")
    suspend fun requestMilestoneRevision(
        @Path("id") milestoneId: String,
        @Body request: RevisionRequest
    ): Milestone

    @POST("contracts/milestones/{id}/release")
    suspend fun releaseMilestone(@Path("id") milestoneId: String): Milestone

    @POST("contracts/{id}/dispute")
    suspend fun disputeContract(
        @Path("id") contractId: String,
        @Body request: DisputeRequest = DisputeRequest()
    ): Contract

    // Messages
    @GET("messages/threads")
    suspend fun getMessageThreads(): List<MessageThread>

    @POST("messages/threads")
    suspend fun createOrGetThread(@Body body: Map<String, String>): MessageThread

    @GET("messages/threads/{id}")
    suspend fun getThreadMessages(@Path("id") threadId: String): List<Message>

    @POST("messages/threads/{id}")
    suspend fun sendMessage(
        @Path("id") threadId: String,
        @Body request: SendMessageRequest
    ): Message

    @POST("messages/threads/{id}/offer")
    suspend fun createOfferInThread(
        @Path("id") threadId: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Map<String, Any>

    @POST("messages/threads/{id}/call-signal")
    suspend fun sendCallSignal(
        @Path("id") threadId: String,
        @Body body: Map<String, String>
    ): Map<String, Any>

    @GET("messages/unread-count")
    suspend fun getUnreadMessageCount(): UnreadCountResponse

    @POST("messages/translate")
    suspend fun translateMessage(@Body request: TranslateRequest): TranslateResponse

    // Wallet & Withdrawals
    @GET("payments/wallet/summary")
    suspend fun getWalletSummary(): WalletSummaryResponse

    @POST("payments/withdraw")
    suspend fun withdrawFunds(@Body request: WithdrawRequest): Map<String, Any>

    @GET("payments/payout-settings")
    suspend fun getPayoutSettings(): PayoutSettings

    @PUT("payments/payout-settings")
    suspend fun updatePayoutSettings(@Body settings: PayoutSettings): PayoutSettings

    @GET("payments/methods")
    suspend fun getPaymentMethods(): List<PaymentMethodItem>

    @POST("monetization/connects/topup")
    suspend fun topupConnects(@Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>

    @POST("monetization/pro/subscribe")
    suspend fun subscribePro(@Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>

    @POST("monetization/listings/{id}/feature")
    suspend fun featureListing(
        @Path("id") listingId: String,
        @Body body: Map<String, String> = mapOf("paymentMethod" to "TELEBIRR")
    ): Map<String, Any>

    @GET("payments/escrow/ledger/{contractId}")
    suspend fun getEscrowLedger(@Path("contractId") contractId: String): List<Map<String, Any>>

    // Saved Searches & Service Bookings
    @GET("saved-searches")
    suspend fun getSavedSearches(): List<SavedSearchItem>

    @POST("saved-searches")
    suspend fun createSavedSearch(@Body body: Map<String, String>): SavedSearchItem

    @DELETE("saved-searches/{id}")
    suspend fun deleteSavedSearch(@Path("id") id: String): Unit

    @GET("bookings")
    suspend fun getBookings(): List<ServiceBookingItem>

    @POST("bookings")
    suspend fun createBooking(@Body body: Map<String, @JvmSuppressWildcards Any>): ServiceBookingItem

    @PATCH("bookings/{id}/status")
    suspend fun updateBookingStatus(@Path("id") id: String, @Body body: Map<String, String>): ServiceBookingItem

    // Skill Assessments, Badges & CV Parser
    @GET("assessments")
    suspend fun getAssessments(): List<SkillAssessmentItem>

    @POST("assessments/{id}/submit")
    suspend fun submitAssessment(@Path("id") id: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>

    @GET("assessments/my-badges")
    suspend fun getMyBadges(): List<SkillBadgeItem>

    @POST("cv/parse-text")
    suspend fun parseCvText(@Body body: Map<String, String>): Map<String, Any>

    // Video Interviews, Team Seats & Active Sessions
    @GET("interviews")
    suspend fun getInterviews(): List<InterviewItem>

    @POST("interviews")
    suspend fun createInterview(@Body body: Map<String, String>): InterviewItem

    @GET("team")
    suspend fun getTeamMembers(): List<TeamMemberItem>

    @POST("team/invite")
    suspend fun inviteTeamMember(@Body body: Map<String, String>): TeamMemberItem

    @DELETE("team/{id}")
    suspend fun removeTeamMember(@Path("id") id: String): Unit

    @GET("auth/sessions")
    suspend fun getActiveSessions(): List<SessionItem>

    @DELETE("auth/sessions")
    suspend fun revokeOtherSessions(@Query("includeCurrent") includeCurrent: Boolean = false): Unit

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body body: Map<String, String>): Map<String, String>

    @POST("auth/send-phone-otp")
    suspend fun sendProfilePhoneOtp(@Body body: Map<String, String>): Map<String, Any>

    @POST("auth/verify-phone-otp")
    suspend fun verifyProfilePhoneOtp(@Body body: Map<String, String>): Map<String, Any>

    @DELETE("auth/account")
    suspend fun deleteAccount(): Map<String, String>

    @GET("auth/lookup")
    suspend fun lookupUserByEmail(@Query("email") email: String): User

    // Seeker Profile, Password & Public Providers Directory
    @PUT("me/password")
    suspend fun changePassword(@Body body: Map<String, String>): Map<String, String>

    @GET("me/seeker-profile")
    suspend fun getSeekerProfile(): ProviderProfile

    @PUT("me/seeker-profile")
    suspend fun updateSeekerProfile(@Body profile: ProviderProfile): ProviderProfile

    @GET("providers")
    suspend fun getProviders(
        @Query("q") query: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): PagedResponse<PublicProviderItem>

    @GET("providers/{id}")
    suspend fun getProviderDetail(@Path("id") id: String): PublicProviderItem

    @GET("providers/{id}/reviews")
    suspend fun getProviderReviews(@Path("id") id: String): List<ReviewItem>

    // Listings Edit/Delete, Employer Applicants & Reviews
    @PUT("listings/{id}")
    suspend fun updateListing(@Path("id") id: String, @Body listing: Listing): Listing

    @DELETE("listings/{id}")
    suspend fun deleteListing(@Path("id") id: String): Unit

    @GET("listings/{id}/applications")
    suspend fun getListingApplications(@Path("id") listingId: String): List<Application>

    @POST("listings/{id}/candidates/feedback")
    suspend fun sendCandidateFeedback(
        @Path("id") listingId: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Unit

    @POST("listings/{id}/reviews")
    suspend fun postListingReview(
        @Path("id") listingId: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): ReviewItem

    @GET("listings/{id}/reviews")
    suspend fun getListingReviews(@Path("id") listingId: String): List<ReviewItem>

    // Contract Creation, Refund & Two-Way Review
    @POST("contracts")
    suspend fun createContract(@Body body: Map<String, @JvmSuppressWildcards Any>): Contract

    @POST("contracts/{contractId}/milestones/{milestoneId}/refund")
    suspend fun refundMilestone(
        @Path("contractId") contractId: String,
        @Path("milestoneId") milestoneId: String
    ): Milestone

    @POST("contracts/{contractId}/review")
    suspend fun postContractReview(
        @Path("contractId") contractId: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): ReviewItem

    // Chapa Checkout, Payouts & History
    @POST("payments/chapa/initialize")
    suspend fun initializeChapaPayment(@Body body: Map<String, @JvmSuppressWildcards Any>): ChapaInitResponse

    @GET("payments/chapa/verify/{txRef}")
    suspend fun verifyChapaPayment(@Path("txRef") txRef: String): Map<String, Any>

    @POST("payments/chapa/sandbox-confirm/{txRef}")
    suspend fun confirmSandboxPayment(@Path("txRef") txRef: String): Map<String, Any>

    @GET("payments/me")
    suspend fun getMyPayments(): List<Map<String, Any>>

    @GET("payments/escrow/payouts/me")
    suspend fun getMyPayouts(): List<Map<String, Any>>

    @GET("payments/withdrawals")
    suspend fun getMyWithdrawals(): List<Map<String, Any>>

    // Device Push Registration, Reports & Compliance
    @POST("notifications/register-device")
    suspend fun registerDevice(@Body body: Map<String, String>): Unit

    @DELETE("notifications/unregister-device")
    suspend fun unregisterDevice(@Query("token") token: String): Unit

    @POST("reports")
    suspend fun submitReport(@Body body: Map<String, String>): Map<String, Any>

    @GET("compliance/export")
    suspend fun exportComplianceData(): Map<String, Any>

    @POST("compliance/consent")
    suspend fun saveComplianceConsent(@Body body: Map<String, Boolean>): Map<String, Any>

    // Notifications
    @GET("notifications")
    suspend fun getNotifications(): List<NotificationItem>

    @GET("notifications/unread-count")
    suspend fun getUnreadNotificationCount(): UnreadCountResponse

    @PUT("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") notificationId: String): Unit

    @PUT("notifications/mark-all-read")
    suspend fun markAllNotificationsRead(): Unit

    // Skills & Profile
    @GET("me/provider-profile")
    suspend fun getProviderProfile(): ProviderProfile

    @PUT("me/provider-profile")
    suspend fun updateProviderProfile(@Body profile: ProviderProfile): ProviderProfile

    @PUT("me/provider-profile/skills")
    suspend fun updateSkills(@Body request: SkillsUpdateRequest): ProviderProfile

    @Multipart
    @POST("files/upload")
    suspend fun uploadFile(
        @Part file: MultipartBody.Part,
        @Part("category") category: RequestBody
    ): FileUploadResponse

    // Verification (Fayda & Phone OTP)
    @GET("verification/status")
    suspend fun getVerificationStatus(): VerificationStatusResponse

    @POST("verification/send-otp")
    suspend fun sendVerificationOtp(@Body request: SendOtpRequest): Map<String, Any>

    @POST("verification/verify-otp")
    suspend fun verifyVerificationOtp(@Body request: VerifyOtpRequest): Map<String, Any>

    @POST("verification/submit")
    suspend fun submitVerification(@Body request: VerificationSubmitRequest): VerificationStatusResponse

    // Reference Data & Custom Additions
    @GET("skills")
    suspend fun getSkills(): List<ReferenceItem>

    @POST("skills/custom")
    suspend fun addCustomSkill(@Body request: CustomReferenceRequest): ReferenceItem

    @GET("categories")
    suspend fun getCategories(): List<ReferenceItem>

    @POST("categories/custom")
    suspend fun addCustomCategory(@Body request: CustomReferenceRequest): ReferenceItem

    @GET("locations")
    suspend fun getLocations(): List<ReferenceItem>

    @POST("locations/custom")
    suspend fun addCustomLocation(@Body request: CustomReferenceRequest): ReferenceItem

    // Saved Listings
    @GET("saved-listings")
    suspend fun getSavedListings(): List<Listing>

    @POST("saved-listings/{listingId}")
    suspend fun saveListing(@Path("listingId") listingId: String): Unit

    @DELETE("saved-listings/{listingId}")
    suspend fun unsaveListing(@Path("listingId") listingId: String): Unit

    // Admin Governance Console
    @GET("monetization/stats")
    suspend fun getMonetizationStats(): MonetizationStats

    @GET("admin/users")
    suspend fun getAdminUsers(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 50
    ): PagedResponse<User>

    @PATCH("admin/users/{id}/status")
    suspend fun updateAdminUserStatus(
        @Path("id") userId: String,
        @Body body: Map<String, String>
    ): User

    @GET("admin/verifications")
    suspend fun getAdminVerifications(): List<AdminVerificationItem>

    @POST("admin/verifications/{id}/ai-analyze")
    suspend fun analyzeAdminVerification(@Path("id") verificationId: String): AdminVerificationItem

    @POST("admin/skills")
    suspend fun createAdminSkill(@Body body: Map<String, String>): ReferenceItem

    @DELETE("admin/skills/{id}")
    suspend fun deprecateAdminSkill(@Path("id") skillId: Int): Unit

    @PUT("admin/verifications/{id}")
    suspend fun updateAdminVerification(
        @Path("id") verificationId: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): AdminVerificationItem

    @GET("admin/reports")
    suspend fun getAdminReports(): List<AdminReportItem>

    @PUT("admin/reports/{id}")
    suspend fun updateAdminReport(
        @Path("id") reportId: String,
        @Body body: Map<String, String>
    ): AdminReportItem

    @GET("admin/disputes")
    suspend fun getAdminDisputes(): List<AdminDisputeItem>

    @PUT("admin/disputes/{id}")
    suspend fun updateAdminDispute(
        @Path("id") disputeId: String,
        @Body body: Map<String, String>
    ): AdminDisputeItem

    @GET("admin/audit-logs")
    suspend fun getAdminAuditLogs(): List<AuditLogItem>
}
