package et.ethiobridge.app.ui.screens.applications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.local.MySqlConfig
import et.ethiobridge.app.data.model.Application
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ApplicationsUiState(
    val applications: List<Application> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class ApplicationsViewModel : ViewModel() {
    private val api = RetrofitClient.apiService
    private val _uiState = MutableStateFlow(ApplicationsUiState())
    val uiState: StateFlow<ApplicationsUiState> = _uiState.asStateFlow()

    private val demoApplications = listOf(
        Application(
            id = "app-01",
            listingId = "l-1",
            listingTitle = "Senior Backend Java Engineer (Spring Boot & PostgreSQL)",
            applicantName = "Dawit Tadesse",
            headline = "Senior Backend Provider • Java / Spring Boot",
            coverNote = "I have 6 years experience developing scalable microservices with Spring Boot, Keycloak, and PostgreSQL in financial applications.",
            proposedRate = 45000.0,
            status = "UNDER_REVIEW",
            createdAt = "Nov 19, 2026"
        ),
        Application(
            id = "app-02",
            listingId = "l-2",
            listingTitle = "E-Commerce Angular Marketplace UI Redesign",
            applicantName = "Bethlehem Haile",
            headline = "Full-Stack Provider • Angular / TypeScript",
            coverNote = "I can deliver a high-converting, mobile-first Angular frontend using Material Design in 3 weeks.",
            proposedRate = 22000.0,
            status = "SHORTLISTED",
            createdAt = "Nov 18, 2026"
        ),
        Application(
            id = "app-03",
            listingId = "l-3",
            listingTitle = "Commercial Office Complex Electrical Rewiring",
            applicantName = "Abebe Kebede",
            headline = "Licensed Commercial Electrician",
            coverNote = "Licensed and certified with full safety compliance gear. Ready to inspect on site tomorrow.",
            proposedRate = 18500.0,
            status = "ACCEPTED",
            createdAt = "Nov 15, 2026"
        )
    )

    init {
        loadApplications()
    }

    fun loadApplications() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val list = api.getMyApplications()
                if (list.isNotEmpty()) {
                    try { MySqlConfig.localDatabase?.saveApplications(list) } catch (_: Exception) {}
                }
                val local = try { MySqlConfig.localDatabase?.getApplications() ?: emptyList() } catch (_: Exception) { emptyList() }
                val displayList = if (list.isNotEmpty()) list else if (local.isNotEmpty()) local else demoApplications
                _uiState.value = _uiState.value.copy(applications = displayList, isLoading = false)
            } catch (e: Exception) {
                val local = try { MySqlConfig.localDatabase?.getApplications() ?: emptyList() } catch (_: Exception) { emptyList() }
                val displayList = if (local.isNotEmpty()) local else demoApplications
                _uiState.value = _uiState.value.copy(
                    applications = displayList,
                    isLoading = false
                )
            }
        }
    }

    fun withdrawApplication(applicationId: String) {
        viewModelScope.launch {
            try {
                api.withdrawApplication(applicationId)
            } catch (_: Exception) {}
            val updated = _uiState.value.applications.filter { it.id != applicationId }
            _uiState.value = _uiState.value.copy(applications = updated)
        }
    }
}
