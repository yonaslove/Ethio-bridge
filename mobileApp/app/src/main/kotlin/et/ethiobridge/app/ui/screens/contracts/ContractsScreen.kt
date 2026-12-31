package et.ethiobridge.app.ui.screens.contracts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.R
import et.ethiobridge.app.data.model.Contract
import et.ethiobridge.app.data.model.Milestone
import et.ethiobridge.app.ui.theme.*

@Composable
fun ContractsScreen(
    viewModel: ContractsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var selectedMilestoneForFund by remember { mutableStateOf<Milestone?>(null) }
    var selectedMilestoneForRevision by remember { mutableStateOf<Milestone?>(null) }
    var revisionReason by remember { mutableStateOf("") }
    var selectedContractForDispute by remember { mutableStateOf<Contract?>(null) }
    var disputeReason by remember { mutableStateOf("Incomplete Deliverable") }
    var disputeDetails by remember { mutableStateOf("") }
    var disputeEvidenceUrl by remember { mutableStateOf("") }
    var selectedContractForReview by remember { mutableStateOf<Contract?>(null) }
    var reviewRating by remember { mutableStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterBackground)
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.contracts_header),
            style = MaterialTheme.typography.headlineMedium,
            color = DeepCharcoal
        )
        Text(
            text = stringResource(R.string.contracts_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = SlateSteelBlue
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Success / Action notification banner
        if (state.actionMessage != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(state.actionMessage!!, color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { viewModel.clearActionMessage() }) {
                        Text(stringResource(R.string.dismiss), color = DeepCharcoal, fontSize = 11.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = JewelCyan)
            }
        } else if (state.contracts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_contracts_found), color = SlateSteelBlue)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                items(state.contracts) { contract ->
                    ContractCard(
                        contract = contract,
                        onFundClick = { milestone -> selectedMilestoneForFund = milestone },
                        onDeliverClick = { milestone -> viewModel.deliverMilestone(milestone.id) },
                        onRevisionClick = { milestone ->
                            revisionReason = ""
                            selectedMilestoneForRevision = milestone
                        },
                        onRefundClick = { milestone -> viewModel.refundMilestone(contract.id, milestone.id) },
                        onReleaseClick = { milestone -> viewModel.releaseMilestone(milestone.id) },
                        onDisputeClick = {
                            disputeReason = "Incomplete Deliverable"
                            disputeDetails = ""
                            disputeEvidenceUrl = ""
                            selectedContractForDispute = contract
                        },
                        onReviewClick = { selectedContractForReview = contract }
                    )
                }
            }
        }
    }

    // Telebirr Funding Modal
    if (selectedMilestoneForFund != null) {
        val ms = selectedMilestoneForFund!!
        AlertDialog(
            onDismissRequest = { selectedMilestoneForFund = null },
            title = { Text("Fund Milestone via Telebirr") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Milestone: ${ms.title}", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                    Text("Amount to Escrow: ETB %,.0f".format(ms.amount), color = JewelCyan, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Your funds will be held in the official National Escrow rail. The provider will only receive payout after you review and approve work.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSteelBlue
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.fundMilestone(ms.id)
                        selectedMilestoneForFund = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                ) {
                    Text("Pay ETB %,.0f".format(ms.amount), color = SurfaceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedMilestoneForFund = null }) {
                    Text("Cancel", color = SlateSteelBlue)
                }
            }
        )
    }

    // Revision Modal
    if (selectedMilestoneForRevision != null) {
        val ms = selectedMilestoneForRevision!!
        AlertDialog(
            onDismissRequest = { selectedMilestoneForRevision = null },
            title = { Text("Request Milestone Revision", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Milestone: ${ms.title}", fontSize = 13.sp, color = DeepCharcoal)
                    OutlinedTextField(
                        value = revisionReason,
                        onValueChange = { revisionReason = it },
                        label = { Text("What needs to be revised?") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.requestRevision(ms.id, revisionReason.ifBlank { "Additional changes requested" })
                        selectedMilestoneForRevision = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber)
                ) { Text("Send Revision Request", color = SurfaceWhite) }
            },
            dismissButton = {
                TextButton(onClick = { selectedMilestoneForRevision = null }) { Text("Cancel") }
            }
        )
    }

    // Dispute Modal
    if (selectedContractForDispute != null) {
        val c = selectedContractForDispute!!
        AlertDialog(
            onDismissRequest = { selectedContractForDispute = null },
            title = { Text("Open Escrow Dispute", color = DangerRed, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Contract: ${c.listingTitle}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DeepCharcoal)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Incomplete Deliverable", "Quality Divergence", "Missed Deadline").forEach { reason ->
                            FilterChip(
                                selected = disputeReason == reason,
                                onClick = { disputeReason = reason },
                                label = { Text(reason.substringBefore(" "), fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = disputeDetails,
                        onValueChange = { disputeDetails = it },
                        label = { Text("Claim Details *") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = disputeEvidenceUrl,
                        onValueChange = { disputeEvidenceUrl = it },
                        label = { Text("Supporting Evidence URL (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.disputeContract(
                            c.id,
                            reason = disputeReason,
                            details = disputeDetails.trim(),
                            evidenceFileUrls = disputeEvidenceUrl.trim().ifBlank { null }
                        )
                        selectedContractForDispute = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Submit Dispute", color = SurfaceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedContractForDispute = null }) {
                    Text("Cancel", color = SlateSteelBlue)
                }
            }
        )
    }

    // Two-Way Contract Review Modal
    if (selectedContractForReview != null) {
        val c = selectedContractForReview!!
        AlertDialog(
            onDismissRequest = { selectedContractForReview = null },
            title = { Text("Rate & Review Contract", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { star ->
                            FilterChip(
                                selected = reviewRating == star,
                                onClick = { reviewRating = star },
                                label = { Text("$star★", fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        label = { Text("Review comment") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitContractReview(c.id, reviewRating, reviewComment.trim())
                        selectedContractForReview = null
                        reviewComment = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                ) { Text("Submit Review", color = SurfaceWhite) }
            },
            dismissButton = {
                TextButton(onClick = { selectedContractForReview = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ContractCard(
    contract: Contract,
    onFundClick: (Milestone) -> Unit,
    onDeliverClick: (Milestone) -> Unit,
    onRevisionClick: (Milestone) -> Unit,
    onRefundClick: (Milestone) -> Unit,
    onReleaseClick: (Milestone) -> Unit,
    onDisputeClick: () -> Unit,
    onReviewClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = contract.listingTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepCharcoal,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val badgeColor = when (contract.status) {
                    "ACTIVE" -> SuccessGreen
                    "DISPUTED" -> DangerRed
                    else -> SlateSteelBlue
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(contract.status, color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Client: ${contract.clientName} • Provider: ${contract.providerName}",
                style = MaterialTheme.typography.bodySmall,
                color = SlateSteelBlue
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Total Contract Value: ETB %,.0f".format(contract.totalAmount),
                style = MaterialTheme.typography.titleMedium,
                color = JewelCyan,
                fontWeight = FontWeight.Bold
            )

            // Milestones Section
            if (contract.milestones.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Milestones & Escrow Allocation",
                    style = MaterialTheme.typography.labelMedium,
                    color = DeepCharcoal,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                contract.milestones.forEach { ms ->
                    MilestoneRow(
                        milestone = ms,
                        onFundClick = { onFundClick(ms) },
                        onDeliverClick = { onDeliverClick(ms) },
                        onRevisionClick = { onRevisionClick(ms) },
                        onRefundClick = { onRefundClick(ms) },
                        onReleaseClick = { onReleaseClick(ms) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onReviewClick) {
                    Text("Leave Review ★", color = JewelCyan, fontSize = 11.sp)
                }
                if (contract.status != "DISPUTED") {
                    TextButton(onClick = onDisputeClick) {
                        Text("Need Mediation? Dispute", color = DangerRed, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneRow(
    milestone: Milestone,
    onFundClick: () -> Unit,
    onDeliverClick: () -> Unit,
    onRevisionClick: () -> Unit,
    onRefundClick: () -> Unit,
    onReleaseClick: () -> Unit
) {
    val statusBg = when (milestone.status) {
        "FUNDED" -> JewelCyan.copy(alpha = 0.12f)
        "DELIVERED" -> WarningAmber.copy(alpha = 0.15f)
        "RELEASED" -> SuccessGreen.copy(alpha = 0.15f)
        else -> AlabasterBackground
    }
    val statusColor = when (milestone.status) {
        "FUNDED" -> JewelCyan
        "DELIVERED" -> WarningAmber
        "RELEASED" -> SuccessGreen
        else -> SlateSteelBlue
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(statusBg)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = milestone.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepCharcoal
                )
                Text(
                    text = "ETB %,.0f • ${milestone.status}".format(milestone.amount),
                    fontSize = 11.sp,
                    color = statusColor,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            when (milestone.status) {
                "PENDING" -> {
                    Button(
                        onClick = onFundClick,
                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Fund Escrow", fontSize = 11.sp, color = SurfaceWhite)
                    }
                }
                "FUNDED" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(
                            onClick = onDeliverClick,
                            colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Submit Work", fontSize = 10.sp, color = SurfaceWhite)
                        }
                        OutlinedButton(
                            onClick = onRefundClick,
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Refund", fontSize = 10.sp, color = DangerRed)
                        }
                    }
                }
                "DELIVERED" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = onRevisionClick,
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Revision", fontSize = 10.sp, color = WarningAmber)
                        }
                        Button(
                            onClick = onReleaseClick,
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Release", fontSize = 10.sp, color = SurfaceWhite)
                        }
                    }
                }
                "RELEASED" -> {
                    Text("Paid ✓", color = SuccessGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                "REFUNDED" -> {
                    Text("Refunded", color = DangerRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
