package et.ethiobridge.app.data.model

import com.google.gson.annotations.SerializedName

enum class ListingType {
    @SerializedName("JOB") JOB,
    @SerializedName("FREELANCE_PROJECT") FREELANCE_PROJECT,
    @SerializedName("LOCAL_SERVICE_REQUEST") LOCAL_SERVICE_REQUEST
}

data class ListingSkill(
    @SerializedName("skillId") val skillId: Int,
    @SerializedName("skillName") val skillName: String? = null,
    @SerializedName("requirement") val requirement: String = "REQUIRED",
    @SerializedName("weight") val weight: Double = 1.0
)

data class Listing(
    @SerializedName("id") val id: String,
    @SerializedName("ownerUserId") val ownerUserId: String? = null,
    @SerializedName("ownerName") val ownerName: String? = null,
    @SerializedName("listingType") val listingType: ListingType = ListingType.JOB,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("serviceCategoryId") val serviceCategoryId: Int? = null,
    @SerializedName("serviceCategoryName") val serviceCategoryName: String? = null,
    @SerializedName("locationId") val locationId: Int? = null,
    @SerializedName("locationName") val locationName: String? = null,
    @SerializedName("isRemote") val isRemote: Boolean = false,
    @SerializedName("budgetMin") val budgetMin: Double? = null,
    @SerializedName("budgetMax") val budgetMax: Double? = null,
    @SerializedName("currency") val currency: String = "ETB",
    @SerializedName("availabilityRequired") val availabilityRequired: String = "FULL_TIME",
    @SerializedName("seniority") val seniority: String = "MID",
    @SerializedName("status") val status: String = "OPEN",
    @SerializedName("skills") val skills: List<ListingSkill> = emptyList(),
    @SerializedName("createdAt") val createdAt: String? = null
)

data class PagedResponse<T>(
    @SerializedName("data") val data: List<T> = emptyList(),
    @SerializedName("page") val page: Int = 0,
    @SerializedName("size") val size: Int = 20,
    @SerializedName("totalElements") val totalElements: Long = 0,
    @SerializedName("totalPages") val totalPages: Int = 0
)
