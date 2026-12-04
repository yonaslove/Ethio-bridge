package et.ethiobridge.app.data.model

import com.google.gson.annotations.SerializedName

data class Application(
    @SerializedName("id") val id: String,
    @SerializedName("listingId") val listingId: String,
    @SerializedName("listingTitle") val listingTitle: String? = null,
    @SerializedName("applicantUserId") val applicantUserId: String? = null,
    @SerializedName("applicantName") val applicantName: String? = null,
    @SerializedName("providerProfileId") val providerProfileId: String? = null,
    @SerializedName("headline") val headline: String? = null,
    @SerializedName("coverNote") val coverNote: String? = null,
    @SerializedName("proposedRate") val proposedRate: Double? = null,
    @SerializedName("status") val status: String = "SUBMITTED",
    @SerializedName("createdAt") val createdAt: String? = null
)

data class ApplyRequest(
    @SerializedName("coverNote") val coverNote: String,
    @SerializedName("proposedRate") val proposedRate: Double? = null
)
