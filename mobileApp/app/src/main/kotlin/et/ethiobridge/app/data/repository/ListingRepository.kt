package et.ethiobridge.app.data.repository

import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.local.MySqlConfig
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.data.model.ListingSkill
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.data.model.MatchRunResponse

object ListingRepository {
    private val api = RetrofitClient.apiService
    private val localDb get() = MySqlConfig.localDatabase

    private val demoListings = listOf(
        Listing(
            id = "demo-1",
            ownerUserId = "seeker1",
            ownerName = "Sara Bekele (FinTech Corp)",
            listingType = ListingType.JOB,
            title = "Senior Java & Spring Boot Backend Engineer",
            description = "Build scalable Ethiopian payment integrations (Telebirr, Chapa, CBE Birr) and REST APIs with PostgreSQL & Docker.",
            serviceCategoryName = "Software Engineering",
            locationName = "Addis Ababa (Bole)",
            isRemote = false,
            budgetMin = 35000.0,
            budgetMax = 55000.0,
            currency = "ETB",
            availabilityRequired = "FULL_TIME",
            seniority = "SENIOR",
            status = "OPEN",
            skills = listOf(
                ListingSkill(1, "Java", "REQUIRED"),
                ListingSkill(2, "Spring Boot", "REQUIRED"),
                ListingSkill(3, "PostgreSQL", "PREFERRED")
            )
        ),
        Listing(
            id = "demo-2",
            ownerUserId = "seeker1",
            ownerName = "EthioDigital Studio",
            listingType = ListingType.FREELANCE_PROJECT,
            title = "Mobile UI/UX & Jetpack Compose Redesign",
            description = "Design and implement responsive Material 3 screens with Amharic/Oromo/Tigrigna localization for our fintech marketplace.",
            serviceCategoryName = "Design & Mobile",
            locationName = "Remote (Ethiopia)",
            isRemote = true,
            budgetMin = 18000.0,
            budgetMax = 28000.0,
            currency = "ETB",
            availabilityRequired = "PROJECT_BASED",
            seniority = "MID",
            status = "OPEN",
            skills = listOf(
                ListingSkill(4, "Kotlin", "REQUIRED"),
                ListingSkill(5, "Jetpack Compose", "REQUIRED"),
                ListingSkill(6, "Figma", "PREFERRED")
            )
        ),
        Listing(
            id = "demo-3",
            ownerUserId = "dualuser",
            ownerName = "Bole Residence Association",
            listingType = ListingType.LOCAL_SERVICE_REQUEST,
            title = "Licensed Electrician for Solar Inverter & Wiring",
            description = "Install 5kW hybrid solar inverter, surge protection, and circuit breaker panel inspection in Bole Atlas.",
            serviceCategoryName = "Electrical & Solar",
            locationName = "Addis Ababa (Bole Atlas)",
            isRemote = false,
            budgetMin = 8500.0,
            budgetMax = 14000.0,
            currency = "ETB",
            availabilityRequired = "ON_SITE",
            seniority = "SENIOR",
            status = "OPEN",
            skills = listOf(
                ListingSkill(7, "Solar Installation", "REQUIRED"),
                ListingSkill(8, "Electrical Wiring", "REQUIRED")
            )
        ),
        Listing(
            id = "demo-4",
            ownerUserId = "seeker1",
            ownerName = "Addis Tech Hub",
            listingType = ListingType.JOB,
            title = "Full-Stack Angular & TypeScript Developer",
            description = "Maintain enterprise admin dashboards, Keycloak SSO flows, and real-time analytics charts.",
            serviceCategoryName = "Web Development",
            locationName = "Addis Ababa (Kazanchis)",
            isRemote = true,
            budgetMin = 28000.0,
            budgetMax = 42000.0,
            currency = "ETB",
            availabilityRequired = "FULL_TIME",
            seniority = "MID",
            status = "OPEN",
            skills = listOf(
                ListingSkill(9, "Angular", "REQUIRED"),
                ListingSkill(10, "TypeScript", "REQUIRED")
            )
        )
    )

    suspend fun getListings(type: ListingType? = null, query: String? = null): Result<List<Listing>> {
        return try {
            val res = api.getListings(type = type?.name, query = query)
            if (res.data.isNotEmpty()) {
                try { localDb?.saveListings(res.data) } catch (_: Exception) {}
                Result.success(res.data)
            } else {
                Result.success(filterDemoListings(type, query))
            }
        } catch (_: Exception) {
            val cached = try {
                localDb?.getListings(type) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
            if (cached.isNotEmpty()) {
                val filtered = if (query.isNullOrBlank()) cached else cached.filter {
                    it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true)
                }
                Result.success(filtered)
            } else {
                try { localDb?.saveListings(demoListings) } catch (_: Exception) {}
                Result.success(filterDemoListings(type, query))
            }
        }
    }

    private fun filterDemoListings(type: ListingType?, query: String?): List<Listing> {
        return demoListings.filter { item ->
            val typeMatch = type == null || item.listingType == type
            val queryMatch = query.isNullOrBlank() ||
                item.title.contains(query, ignoreCase = true) ||
                item.description.contains(query, ignoreCase = true) ||
                (item.locationName?.contains(query, ignoreCase = true) == true)
            typeMatch && queryMatch
        }
    }

    suspend fun getListingDetail(id: String): Result<Listing> {
        return try {
            val res = api.getListingDetail(id)
            try { localDb?.saveListings(listOf(res)) } catch (_: Exception) {}
            Result.success(res)
        } catch (e: Exception) {
            val cached = try { localDb?.getListingById(id) } catch (_: Exception) { null }
            val fallback = cached ?: demoListings.find { it.id == id }
            if (fallback != null) {
                Result.success(fallback)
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
            Result.success(if (res.isNotEmpty()) res else demoListings.take(2))
        } catch (_: Exception) {
            Result.success(demoListings.take(2))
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
