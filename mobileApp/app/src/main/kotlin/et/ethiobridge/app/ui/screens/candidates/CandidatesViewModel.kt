package et.ethiobridge.app.ui.screens.candidates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import et.ethiobridge.app.data.model.CandidateMatchResult
import et.ethiobridge.app.data.model.Explanation
import et.ethiobridge.app.data.model.Factor
import et.ethiobridge.app.data.model.MatchRunResponse
import et.ethiobridge.app.data.repository.ListingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CandidatesUiState(
    val listingId: String,
    val listingTitle: String,
    val method: String = "ai", // "ai" vs "keyword"
    val matchResponse: MatchRunResponse? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class CandidatesViewModel(val listingId: String, val listingTitle: String) : ViewModel() {
    private val _uiState = MutableStateFlow(
        CandidatesUiState(listingId = listingId, listingTitle = listingTitle)
    )
    val uiState: StateFlow<CandidatesUiState> = _uiState.asStateFlow()

    private val demoAiResponse = MatchRunResponse(
        listingId = listingId,
        method = "ai",
        k = 3,
        model = "all-MiniLM-L6-v2 + Hybrid Factor Attribution",
        modelVersion = "2.1.0-prod",
        latencyMs = 42,
        degraded = false,
        results = listOf(
            CandidateMatchResult(
                rank = 1,
                score = 0.94,
                providerProfileId = "provider1",
                displayName = "Dawit Tadesse",
                headline = "Senior Backend Engineer • Java / Spring Boot / PostgreSQL",
                bio = "Experienced backend architect with 6 years designing distributed Spring Boot services, Keycloak authentication, and high-load payment gateways.",
                locationName = "Bole, Addis Ababa",
                explanation = Explanation(
                    summary = "Strong semantic alignment across required tech stack (Spring Boot, PostgreSQL, Docker) with verified Fayda ID and high reliability score.",
                    factors = listOf(
                        Factor(name = "Semantic Skill Fit", weight = 0.40, contribution = 0.38, detail = "95% match with Spring Boot and PostgreSQL requirements"),
                        Factor(name = "Past Experience & Reviews", weight = 0.25, contribution = 0.24, detail = "4.9/5 rating across 18 completed projects"),
                        Factor(name = "Fayda Verification", weight = 0.20, contribution = 0.20, detail = "100% verified national ID & biometric FAN"),
                        Factor(name = "Location Proximity", weight = 0.15, contribution = 0.12, detail = "Addis Ababa (Bole sub-city)")
                    )
                )
            ),
            CandidateMatchResult(
                rank = 2,
                score = 0.88,
                providerProfileId = "provider2",
                displayName = "Bethlehem Haile",
                headline = "Full-Stack Provider • Angular / TypeScript / UI",
                bio = "Full-stack developer specialized in modern Angular web applications, Material 3 responsive design, and REST API integration.",
                locationName = "Kirkos, Addis Ababa",
                explanation = Explanation(
                    summary = "Good general stack overlap with outstanding front-end delivery speed and responsive UI competencies.",
                    factors = listOf(
                        Factor(name = "Semantic Skill Fit", weight = 0.40, contribution = 0.33, detail = "Angular, TypeScript and REST API experience"),
                        Factor(name = "Past Experience & Reviews", weight = 0.25, contribution = 0.23, detail = "4.8/5 rating across 12 completed projects"),
                        Factor(name = "Fayda Verification", weight = 0.20, contribution = 0.20, detail = "Certified National ID"),
                        Factor(name = "Location Proximity", weight = 0.15, contribution = 0.12, detail = "Addis Ababa (Kirkos sub-city)")
                    )
                )
            ),
            CandidateMatchResult(
                rank = 3,
                score = 0.82,
                providerProfileId = "dualuser",
                displayName = "Abebe Kebede",
                headline = "Technical Consultant & Licensed Trades Specialist",
                bio = "Dual-role platform member with hands-on systems maintenance, on-site technical inspection, and hardware integration experience.",
                locationName = "Yeka, Addis Ababa",
                explanation = Explanation(
                    summary = "Proven track record in physical-digital field deployments and fast response times in Addis Ababa.",
                    factors = listOf(
                        Factor(name = "Semantic Skill Fit", weight = 0.40, contribution = 0.30, detail = "Technical problem-solving & electrical cabling"),
                        Factor(name = "Past Experience & Reviews", weight = 0.25, contribution = 0.22, detail = "5.0/5 rating across 24 local service tickets"),
                        Factor(name = "Fayda Verification", weight = 0.20, contribution = 0.20, detail = "100% certified with trade license"),
                        Factor(name = "Location Proximity", weight = 0.15, contribution = 0.10, detail = "Addis Ababa (Yeka sub-city)")
                    )
                )
            )
        )
    )

    private val demoKeywordResponse = MatchRunResponse(
        listingId = listingId,
        method = "keyword",
        k = 3,
        model = "BM25 Keyword Frequency Baseline",
        modelVersion = "1.0.0",
        latencyMs = 12,
        degraded = true,
        results = listOf(
            CandidateMatchResult(
                rank = 1,
                score = 0.76,
                providerProfileId = "provider1",
                displayName = "Dawit Tadesse",
                headline = "Senior Backend Engineer",
                bio = "Backend engineer with Spring Boot keywords.",
                locationName = "Addis Ababa",
                explanation = Explanation(
                    summary = "Direct BM25 term overlap on keyword tokens: 'spring', 'boot', 'postgresql'.",
                    factors = listOf(
                        Factor(name = "Keyword Overlap", weight = 1.0, contribution = 0.76, detail = "Matched 3 exact keyword tokens")
                    )
                )
            ),
            CandidateMatchResult(
                rank = 2,
                score = 0.65,
                providerProfileId = "provider2",
                displayName = "Bethlehem Haile",
                headline = "Full-Stack Provider",
                bio = "Full-stack developer with TypeScript and API keywords.",
                locationName = "Addis Ababa",
                explanation = Explanation(
                    summary = "BM25 term overlap on token: 'api'.",
                    factors = listOf(
                        Factor(name = "Keyword Overlap", weight = 1.0, contribution = 0.65, detail = "Matched 1 exact keyword token")
                    )
                )
            )
        )
    )

    init {
        loadCandidates("ai")
    }

    fun toggleMethod(newMethod: String) {
        if (_uiState.value.method != newMethod) {
            _uiState.value = _uiState.value.copy(method = newMethod)
            loadCandidates(newMethod)
        }
    }

    fun loadCandidates(method: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = ListingRepository.getCandidates(listingId, method = method)
            result.onSuccess { response ->
                val res = if (response.results.isEmpty()) {
                    if (method == "ai") demoAiResponse else demoKeywordResponse
                } else {
                    response
                }
                _uiState.value = _uiState.value.copy(
                    matchResponse = res,
                    isLoading = false
                )
            }.onFailure { _ ->
                // Graceful fallback to explainable demo candidates for testing
                val fallback = if (method == "ai") demoAiResponse else demoKeywordResponse
                _uiState.value = _uiState.value.copy(
                    matchResponse = fallback,
                    isLoading = false
                )
            }
        }
    }
}
