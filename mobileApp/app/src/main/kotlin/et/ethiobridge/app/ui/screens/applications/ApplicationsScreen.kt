package et.ethiobridge.app.ui.screens.applications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplicationsScreen(
    viewModel: ApplicationsViewModel,
    onListingClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterBackground)
            .padding(16.dp)
    ) {
        Text(
            text = "My Applications & Proposals",
            style = MaterialTheme.typography.headlineMedium,
            color = DeepCharcoal
        )
        Text(
            text = "Track your submissions from proposal to offer acceptance",
            style = MaterialTheme.typography.bodyMedium,
            color = SlateSteelBlue
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = JewelCyan)
            }
        } else if (state.applications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No applications submitted yet. Browse opportunities to apply!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateSteelBlue
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = { viewModel.loadApplications() }) {
                        Text("Refresh", color = JewelCyan)
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.applications) { app ->
                    val statusColor = when (app.status) {
                        "OFFERED", "ACCEPTED" -> SuccessGreen
                        "SHORTLISTED" -> JewelCyan
                        "REJECTED" -> DangerRed
                        else -> SlateSteelBlue
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onListingClick(app.listingId) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = app.listingTitle ?: "Opportunity #${app.listingId.take(8)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepCharcoal,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(statusColor.copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = app.status,
                                        color = statusColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            app.proposedRate?.let {
                                Text(
                                    text = "Proposed Rate: ETB %,.0f".format(it),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JewelCyan,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            app.coverNote?.let {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "\"$it\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateSteelBlue,
                                    maxLines = 2
                                )
                            }

                            if (app.status == "SUBMITTED" || app.status == "UNDER_REVIEW") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = { viewModel.withdrawApplication(app.id) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Withdraw", color = DangerRed, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
