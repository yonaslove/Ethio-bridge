package et.ethiobridge.app.data.repository

import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.local.MySqlConfig
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.data.model.MatchRunResponse

object ListingRepository {
    private val api = RetrofitClient.apiService
    private val localDb get() = MySqlConfig.localDatabase

    suspend fun getListings(type: ListingType? = null, query: String? = null): Result<List<Listing>> {
        return try {
            val res = api.getListings(type = type?.name, query = query)
            // Cache into mobile SQL database
            try {
                localDb?.saveListings(res.data)
            } catch (_: Exception) {}
            Result.success(res.data)
        } catch (e: Exception) {
            // Offline fallback: query local mobile SQL database
            val cached = try {
                localDb?.getListings(type) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
            if (cached.isNotEmpty()) {
                Result.success(cached)
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun getListingDetail(id: String): Result<Listing> {
        return try {
            val res = api.getListingDetail(id)
            try {
                localDb?.saveListings(listOf(res))
            } catch (_: Exception) {}
            Result.success(res)
        } catch (e: Exception) {
            val cached = try {
                localDb?.getListingById(id)
            } catch (_: Exception) {
                null
            }
            if (cached != null) {
                Result.success(cached)
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun getCandidates(listingId: String, method: String = "ai"): Result<MatchRunResponse> {
        return try {
            val res = api.getCandidates(listingId, method = method)
            Result.success(res)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getRecommendedListings(method: String = "ai"): Result<List<Listing>> {
        return try {
            val res = api.getRecommendedListings(method = method)
            Result.success(res)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createListing(listing: Listing): Result<Listing> {
        return try {
            val res = api.createListing(listing)
            Result.success(res)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
