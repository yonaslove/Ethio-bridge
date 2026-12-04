package et.ethiobridge.app.data.model

import com.google.gson.annotations.SerializedName

data class Milestone(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("status") val status: String = "PENDING" // PENDING, FUNDED, DELIVERED, RELEASED, DISPUTED
)

data class Contract(
    @SerializedName("id") val id: String,
    @SerializedName("listingId") val listingId: String,
    @SerializedName("listingTitle") val listingTitle: String,
    @SerializedName("clientUserId") val clientUserId: String,
    @SerializedName("clientName") val clientName: String,
    @SerializedName("providerUserId") val providerUserId: String,
    @SerializedName("providerName") val providerName: String,
    @SerializedName("totalAmount") val totalAmount: Double,
    @SerializedName("currency") val currency: String = "ETB",
    @SerializedName("status") val status: String = "ACTIVE",
    @SerializedName("milestones") val milestones: List<Milestone> = emptyList()
)
