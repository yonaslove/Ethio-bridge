package et.ethiobridge.app.data.model

import com.google.gson.annotations.SerializedName

data class User(
    @SerializedName("userId") val userId: String,
    @SerializedName("keycloakSubject") val keycloakSubject: String? = null,
    @SerializedName("email") val email: String,
    @SerializedName("fullName") val fullName: String,
    @SerializedName("roles") val roles: List<String> = emptyList(),
    @SerializedName("status") val status: String? = "ACTIVE",
    @SerializedName("phoneNumber") val phoneNumber: String? = null,
    @SerializedName("isVerified") val isVerified: Boolean = false,
    @SerializedName("connectsBalance") val connectsBalance: Int = 40,
    @SerializedName("trustScore") val trustScore: Int = 100
)

data class AuthResponse(
    @SerializedName("token") val token: String,
    @SerializedName("tokenType") val tokenType: String = "Bearer",
    @SerializedName("user") val user: User,
    @SerializedName("roles") val roles: List<String> = emptyList(),
    @SerializedName("refreshToken") val refreshToken: String? = null
)

data class LoginRequest(
    @SerializedName("emailOrUsername") val emailOrUsername: String,
    @SerializedName("password") val password: String = "password123"
)

data class RegisterRequest(
    @SerializedName("email") val email: String,
    @SerializedName("fullName") val fullName: String,
    @SerializedName("password") val password: String,
    @SerializedName("phoneNumber") val phoneNumber: String,
    @SerializedName("role") val role: String = "SEEKER"
)

data class ApplicationStatusRequest(
    @SerializedName("status") val status: String
)

data class MessageThread(
    @SerializedName("id") val id: String,
    @SerializedName("participantName") val participantName: String,
    @SerializedName("participantRole") val participantRole: String = "",
    @SerializedName("lastMessage") val lastMessage: String = "",
    @SerializedName("lastMessageTime") val lastMessageTime: String = "",
    @SerializedName("unreadCount") val unreadCount: Int = 0,
    @SerializedName("listingTitle") val listingTitle: String? = null
)

data class Message(
    @SerializedName("id") val id: String,
    @SerializedName("senderId") val senderId: String,
    @SerializedName("content") val content: String,
    @SerializedName("sentAt") val sentAt: String = "",
    @SerializedName("isFromMe") val isFromMe: Boolean = false
)

data class SendMessageRequest(
    @SerializedName("content") val content: String
)

data class NotificationItem(
    @SerializedName("id") val id: String,
    @SerializedName("type") val type: String,
    @SerializedName("title") val title: String,
    @SerializedName("message") val message: String,
    @SerializedName("isRead") val isRead: Boolean = false,
    @SerializedName("createdAt") val createdAt: String = ""
)

data class UnreadCountResponse(
    @SerializedName("unreadCount") val count: Int = 0
)

data class FundMilestoneRequest(
    @SerializedName("paymentMethod") val paymentMethod: String = "TELEBIRR"
)

data class DisputeRequest(
    @SerializedName("reason") val reason: String = "Contract dispute raised from mobile",
    @SerializedName("details") val details: String = "",
    @SerializedName("evidenceFileUrls") val evidenceFileUrls: String? = null
)

data class RevisionRequest(
    @SerializedName("revisionReason") val revisionReason: String
)

data class ReferenceItem(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String,
    @SerializedName("slug") val slug: String? = null
)

data class CustomReferenceRequest(
    @SerializedName("name") val name: String
)

data class VerificationStatusResponse(
    @SerializedName("status") val status: String = "UNVERIFIED",
    @SerializedName("idType") val idType: String? = null,
    @SerializedName("idNumber") val idNumber: String? = null,
    @SerializedName("phoneVerified") val phoneVerified: Boolean = false,
    @SerializedName("aiScore") val aiScore: Int? = null,
    @SerializedName("aiRecommendation") val aiRecommendation: String? = null,
    @SerializedName("aiNotes") val aiNotes: String? = null,
    @SerializedName("documentUrl") val documentUrl: String? = null,
    @SerializedName("documentBackUrl") val documentBackUrl: String? = null
)

data class SendOtpRequest(
    @SerializedName("phoneNumber") val phoneNumber: String
)

data class VerifyOtpRequest(
    @SerializedName("phoneNumber") val phoneNumber: String,
    @SerializedName("code") val code: String
)

data class VerificationSubmitRequest(
    @SerializedName("idType") val idType: String = "FAYDA_NATIONAL_ID",
    @SerializedName("idNumber") val idNumber: String,
    @SerializedName("phoneNumber") val phoneNumber: String,
    @SerializedName("documentUrl") val documentUrl: String? = null,
    @SerializedName("documentBackUrl") val documentBackUrl: String? = null,
    @SerializedName("selfieUrl") val selfieUrl: String? = null
)

data class AdminVerificationItem(
    @SerializedName("id") val id: String,
    @SerializedName("userName") val userName: String = "",
    @SerializedName("userEmail") val userEmail: String = "",
    @SerializedName("idType") val idType: String = "FAYDA_NATIONAL_ID",
    @SerializedName("idNumber") val idNumber: String = "",
    @SerializedName("status") val status: String = "PENDING",
    @SerializedName("submittedAt") val submittedAt: String = ""
)

data class AdminReportItem(
    @SerializedName("id") val id: String,
    @SerializedName("reason") val reason: String = "",
    @SerializedName("targetType") val targetType: String = "LISTING",
    @SerializedName("status") val status: String = "OPEN",
    @SerializedName("createdAt") val createdAt: String = ""
)

data class AdminDisputeItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("contractId") val contractId: String = "",
    @SerializedName("contractTitle") val contractTitle: String = "",
    @SerializedName("reason") val reason: String = "",
    @SerializedName("details") val details: String = "",
    @SerializedName("evidenceFileUrls") val evidenceFileUrls: String? = null,
    @SerializedName("amount") val amount: Double = 0.0,
    @SerializedName("status") val status: String = "OPEN",
    @SerializedName("adminResolution") val adminResolution: String? = null
)

data class AuditLogItem(
    @SerializedName("id") val id: String,
    @SerializedName("action") val action: String = "",
    @SerializedName("actorEmail") val actorEmail: String = "",
    @SerializedName("details") val details: String = "",
    @SerializedName("createdAt") val createdAt: String = ""
)

data class MonetizationStats(
    @SerializedName("totalRevenue") val totalRevenue: Double = 14043.0,
    @SerializedName("escrowCommissions") val escrowCommissions: Double = 6750.0,
    @SerializedName("connectsSales") val connectsSales: Double = 2200.0,
    @SerializedName("featuredFees") val featuredFees: Double = 3000.0,
    @SerializedName("proSubscriptions") val proSubscriptions: Double = 2093.0
)

data class HealthResponse(
    @SerializedName("status") val status: String = "UP",
    @SerializedName("database") val database: String = "UP"
)

data class RefreshTokenRequest(
    @SerializedName("refreshToken") val refreshToken: String
)

data class PhoneOtpSendRequest(
    @SerializedName("phoneNumber") val phoneNumber: String
)

data class PhoneOtpLoginRequest(
    @SerializedName("phoneNumber") val phoneNumber: String,
    @SerializedName("code") val code: String
)

data class TranslateRequest(
    @SerializedName("text") val text: String,
    @SerializedName("targetLang") val targetLang: String
)

data class TranslateResponse(
    @SerializedName("translatedText") val translatedText: String = "",
    @SerializedName("provider") val provider: String = ""
)

data class WalletSummaryResponse(
    @SerializedName("totalNetEarnings") val totalNetEarnings: Double = 0.0,
    @SerializedName("totalWithdrawn") val totalWithdrawn: Double = 0.0,
    @SerializedName("availableBalance") val availableBalance: Double = 0.0,
    @SerializedName("currency") val currency: String = "ETB",
    @SerializedName("withdrawalsCount") val withdrawalsCount: Int = 0
)

data class WithdrawRequest(
    @SerializedName("amount") val amount: Double
)

data class PayoutSettings(
    @SerializedName("payoutMethod") val payoutMethod: String = "TELEBIRR",
    @SerializedName("payoutAccount") val payoutAccount: String = "",
    @SerializedName("payoutAccountName") val payoutAccountName: String = "",
    @SerializedName("bankName") val bankName: String = ""
)

data class PaymentMethodItem(
    @SerializedName("code") val code: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("minAmount") val minAmount: Double = 1.0,
    @SerializedName("maxAmount") val maxAmount: Double = 100000.0
)

data class ServiceBookingItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("serviceTitle") val serviceTitle: String = "",
    @SerializedName("providerName") val providerName: String = "",
    @SerializedName("scheduledDate") val scheduledDate: String = "",
    @SerializedName("status") val status: String = "PENDING",
    @SerializedName("price") val price: Double = 0.0
)

data class SavedSearchItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("query") val query: String = "",
    @SerializedName("listingType") val listingType: String? = null
)

data class SkillAssessmentItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("skillName") val skillName: String = "",
    @SerializedName("questionCount") val questionCount: Int = 5,
    @SerializedName("passingScore") val passingScore: Int = 70
)

data class SkillBadgeItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("skillName") val skillName: String = "",
    @SerializedName("score") val score: Int = 0,
    @SerializedName("awardedAt") val awardedAt: String = ""
)

data class InterviewItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("scheduledAt") val scheduledAt: String = "",
    @SerializedName("status") val status: String = "SCHEDULED",
    @SerializedName("meetingLink") val meetingLink: String = ""
)

data class TeamMemberItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("email") val email: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("role") val role: String = "HIRING_MANAGER",
    @SerializedName("status") val status: String = "INVITED"
)

data class SessionItem(
    @SerializedName("tokenPrefix") val tokenPrefix: String = "",
    @SerializedName("current") val current: Boolean = false,
    @SerializedName("expiresAt") val expiresAt: String = ""
)

data class PublicProviderItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("userId") val userId: String = "",
    @SerializedName("fullName") val fullName: String = "",
    @SerializedName("headline") val headline: String = "",
    @SerializedName("bio") val bio: String = "",
    @SerializedName("locationName") val locationName: String? = null,
    @SerializedName("hourlyRate") val hourlyRate: Double? = null,
    @SerializedName("isVerified") val isVerified: Boolean = false,
    @SerializedName("isPro") val isPro: Boolean = false,
    @SerializedName("yearsExperience") val yearsExperience: Int? = null,
    @SerializedName("availability") val availability: String? = null,
    @SerializedName("skills") val skills: List<ProfileSkill> = emptyList()
)

data class ReviewItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("reviewerName") val reviewerName: String = "",
    @SerializedName("rating") val rating: Int = 5,
    @SerializedName("comment") val comment: String = "",
    @SerializedName("createdAt") val createdAt: String = ""
)

data class ChapaInitResponse(
    @SerializedName("checkoutUrl") val checkoutUrl: String = "",
    @SerializedName("txRef") val txRef: String = ""
)

data class ProviderProfile(
    @SerializedName("userId") val userId: String = "",
    @SerializedName("headline") val headline: String = "",
    @SerializedName("bio") val bio: String = "",
    @SerializedName("yearsExperience") val yearsExperience: Int? = null,
    @SerializedName("locationName") val locationName: String? = null,
    @SerializedName("availability") val availability: String? = null,
    @SerializedName("hourlyRate") val hourlyRate: Double? = null,
    @SerializedName("avatarUrl") val avatarUrl: String? = null,
    @SerializedName("portfolioUrl") val portfolioUrl: String? = null,
    @SerializedName("education") val education: String? = null,
    @SerializedName("languages") val languages: String? = null,
    @SerializedName("isPro") val isPro: Boolean = false,
    @SerializedName("skills") val skills: List<ProfileSkill> = emptyList()
)

data class SeekerProfile(
    @SerializedName("id") val id: String? = null,
    @SerializedName("userId") val userId: String = "",
    @SerializedName("fullName") val fullName: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("headline") val headline: String = "",
    @SerializedName("bio") val bio: String = "",
    @SerializedName("locationName") val locationName: String? = null,
    @SerializedName("isVerified") val isVerified: Boolean = false
)

data class FileUploadResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("filename") val filename: String = "",
    @SerializedName("fileUrl") val fileUrl: String = "",
    @SerializedName("signedUrl") val signedUrl: String = ""
)

data class ProfileSkill(
    @SerializedName("name") val name: String,
    @SerializedName("proficiency") val proficiency: String = "INTERMEDIATE" // BEGINNER, INTERMEDIATE, ADVANCED, EXPERT
)

data class SkillsUpdateRequest(
    @SerializedName("skills") val skills: List<ProfileSkill>
)
