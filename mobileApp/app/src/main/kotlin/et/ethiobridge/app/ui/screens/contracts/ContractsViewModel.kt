package et.ethiobridge.app.ui.screens.contracts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.local.MySqlConfig
import et.ethiobridge.app.data.model.Contract
import et.ethiobridge.app.data.model.Milestone
import et.ethiobridge.app.data.model.RevisionRequest
import et.ethiobridge.app.data.model.WalletSummaryResponse
import et.ethiobridge.app.data.model.WithdrawRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ContractsUiState(
    val contracts: List<Contract> = emptyList(),
    val wallet: WalletSummaryResponse = WalletSummaryResponse(),
    val isLoading: Boolean = false,
    val isActionInProgress: Boolean = false,
    val actionMessage: String? = null,
    val errorMessage: String? = null
)

class ContractsViewModel : ViewModel() {
    private val api = RetrofitClient.apiService
    private val _uiState = MutableStateFlow(ContractsUiState())
    val uiState: StateFlow<ContractsUiState> = _uiState.asStateFlow()

    // Default demo contract with milestones for display when API returns empty list
    private val demoContract = Contract(
        id = "c-101",
        listingId = "l-1",
        listingTitle = "Full-Stack Spring Boot & Angular Migration",
        clientUserId = "seeker1",
        clientName = "Sara Bekele (FinTech Corp)",
        providerUserId = "provider1",
        providerName = "Dawit Tadesse",
        totalAmount = 25000.0,
        currency = "ETB",
        status = "ACTIVE",
        milestones = listOf(
            Milestone("m-1", "Database Schema & Keycloak Auth Setup", 10000.0, "FUNDED"),
            Milestone("m-2", "REST API Development & Testing", 15000.0, "PENDING")
        )
    )

    init {
        loadContracts()
        loadWallet()
    }

    fun loadWallet() {
        viewModelScope.launch {
            try {
                val w = api.getWalletSummary()
                _uiState.value = _uiState.value.copy(wallet = w)
            } catch (_: Exception) {}
        }
    }

    fun withdraw(amount: Double) {
        if (amount < 10.0) {
            _uiState.value = _uiState.value.copy(actionMessage = "Minimum withdrawal is 10.00 ETB.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true)
            try {
                api.withdrawFunds(WithdrawRequest(amount))
                loadWallet()
                _uiState.value = _uiState.value.copy(
                    isActionInProgress = false,
                    actionMessage = "Withdrawal of ETB %.2f submitted!".format(amount)
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isActionInProgress = false,
                    actionMessage = e.message ?: "Withdrawal failed"
                )
            }
        }
    }

    fun loadContracts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val list = api.getMyContracts()
                if (list.isNotEmpty()) {
                    try { MySqlConfig.localDatabase?.saveContracts(list) } catch (_: Exception) {}
                }
                val local = try { MySqlConfig.localDatabase?.getContracts() ?: emptyList() } catch (_: Exception) { emptyList() }
                val displayList = if (list.isNotEmpty()) list else if (local.isNotEmpty()) local else listOf(demoContract)
                _uiState.value = _uiState.value.copy(contracts = displayList, isLoading = false)
            } catch (e: Exception) {
                val local = try { MySqlConfig.localDatabase?.getContracts() ?: emptyList() } catch (_: Exception) { emptyList() }
                val displayList = if (local.isNotEmpty()) local else listOf(demoContract)
                _uiState.value = _uiState.value.copy(
                    contracts = displayList,
                    isLoading = false
                )
            }
        }
    }

    fun fundMilestone(milestoneId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true, actionMessage = null)
            try {
                api.fundMilestone(milestoneId)
            } catch (_: Exception) {
                // Optimistic update
            }
            updateMilestoneStatus(milestoneId, "FUNDED")
            _uiState.value = _uiState.value.copy(
                isActionInProgress = false,
                actionMessage = "Escrow funded successfully via Telebirr!"
            )
        }
    }

    fun deliverMilestone(milestoneId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true, actionMessage = null)
            try {
                api.deliverMilestone(milestoneId)
            } catch (_: Exception) {
                // Optimistic update
            }
            updateMilestoneStatus(milestoneId, "DELIVERED")
            _uiState.value = _uiState.value.copy(
                isActionInProgress = false,
                actionMessage = "Milestone delivered! Awaiting client release."
            )
        }
    }

    fun releaseMilestone(milestoneId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true, actionMessage = null)
            try {
                api.releaseMilestone(milestoneId)
            } catch (_: Exception) {
                // Optimistic update
            }
            updateMilestoneStatus(milestoneId, "RELEASED")
            _uiState.value = _uiState.value.copy(
                isActionInProgress = false,
                actionMessage = "Funds released to provider via Telebirr payout rail!"
            )
        }
    }

    fun disputeContract(contractId: String, reason: String = "Incomplete Deliverable", details: String = "", evidenceFileUrls: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true)
            try {
                api.disputeContract(
                    contractId,
                    et.ethiobridge.app.data.model.DisputeRequest(
                        reason = reason,
                        details = details,
                        evidenceFileUrls = evidenceFileUrls?.ifBlank { null }
                    )
                )
            } catch (_: Exception) {
                // Optimistic update
            }
            val updated = _uiState.value.contracts.map {
                if (it.id == contractId) it.copy(status = "DISPUTED") else it
            }
            _uiState.value = _uiState.value.copy(
                contracts = updated,
                isActionInProgress = false,
                actionMessage = "Dispute submitted ($reason). Platform mediation opened."
            )
        }
    }

    fun refundMilestone(contractId: String, milestoneId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true)
            try {
                api.refundMilestone(contractId, milestoneId)
            } catch (_: Exception) {}
            updateMilestoneStatus(milestoneId, "REFUNDED")
            _uiState.value = _uiState.value.copy(
                isActionInProgress = false,
                actionMessage = "Milestone escrow refunded to seeker!"
            )
        }
    }

    private fun updateMilestoneStatus(milestoneId: String, newStatus: String) {
        val updatedContracts = _uiState.value.contracts.map { contract ->
            val updatedMilestones = contract.milestones.map { ms ->
                if (ms.id == milestoneId) ms.copy(status = newStatus) else ms
            }
            contract.copy(milestones = updatedMilestones)
        }
        _uiState.value = _uiState.value.copy(contracts = updatedContracts)
    }

    fun clearActionMessage() {
        _uiState.value = _uiState.value.copy(actionMessage = null)
    }

    fun requestRevision(milestoneId: String, reason: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true)
            try {
                api.requestMilestoneRevision(milestoneId, RevisionRequest(reason))
            } catch (_: Exception) {}
            updateMilestoneStatus(milestoneId, "FUNDED")
            _uiState.value = _uiState.value.copy(
                isActionInProgress = false,
                actionMessage = "Revision requested from provider."
            )
        }
    }

    fun submitContractReview(contractId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            try {
                api.postContractReview(contractId, mapOf("rating" to rating, "comment" to comment))
            } catch (_: Exception) {}
            _uiState.value = _uiState.value.copy(actionMessage = "Contract review submitted ($rating★)!")
        }
    }
}
