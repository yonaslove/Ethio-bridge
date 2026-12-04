package et.ethiobridge.app.data.model

import com.google.gson.annotations.SerializedName

data class Factor(
    @SerializedName("name") val name: String,
    @SerializedName("value") val value: Any? = null,
    @SerializedName("weight") val weight: Double = 0.0,
    @SerializedName("contribution") val contribution: Double = 0.0,
    @SerializedName("detail") val detail: String = ""
)

data class Explanation(
    @SerializedName("summary") val summary: String = "",
    @SerializedName("factors") val factors: List<Factor> = emptyList()
)

data class CandidateMatchResult(
    @SerializedName("rank") val rank: Int,
    @SerializedName("score") val score: Double,
    @SerializedName("providerProfileId") val providerProfileId: String,
    @SerializedName("displayName") val displayName: String,
    @SerializedName("headline") val headline: String? = null,
    @SerializedName("bio") val bio: String? = null,
    @SerializedName("locationName") val locationName: String? = null,
    @SerializedName("explanation") val explanation: Explanation
)

data class MatchRunResponse(
    @SerializedName("listingId") val listingId: String,
    @SerializedName("method") val method: String,
    @SerializedName("k") val k: Int,
    @SerializedName("model") val model: String,
    @SerializedName("modelVersion") val modelVersion: String,
    @SerializedName("latencyMs") val latencyMs: Long,
    @SerializedName("degraded") val degraded: Boolean,
    @SerializedName("results") val results: List<CandidateMatchResult> = emptyList()
)
