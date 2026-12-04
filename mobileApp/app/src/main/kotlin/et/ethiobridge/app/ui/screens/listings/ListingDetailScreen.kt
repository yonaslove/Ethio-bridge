package et.ethiobridge.app.ui.screens.listings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    viewModel: ListingDetailViewModel,
    onBackClick: () -> Unit,
    onViewCandidatesClick: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var showApplyDialog by remember { mutableStateOf(false) }
    var coverNote by remember { mutableStateOf("") }
    var proposedRateStr by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Opportunity Details", color = DeepCharcoal, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AlabasterBackground)
            )
        },
        bottomBar = {
            if (state.listing != null) {
                Surface(
                    color = SurfaceWhite,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // AI Candidates button (for client / owner)
                        Button(
                            onClick = {
                                state.listing?.let { onViewCandidatesClick(it.id, it.title) }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SlateSteelBlue)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Match", color = SurfaceWhite, fontSize = 14.sp)
                        }

                        // Apply Button (for talent / provider)
                        Button(
                            onClick = { showApplyDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                            enabled = !state.applySuccess
                        ) {
                            Text(
                                text = if (state.applySuccess) "Applied ✓" else "Apply Now",
                                color = SurfaceWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = JewelCyan)
            }
        } else if (state.listing == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(state.errorMessage ?: "Listing not found", color = DangerRed)
            }
        } else {
            val listing = state.listing!!
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(AlabasterBackground)
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Card
                Card(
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
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(JewelCyan.copy(alpha = 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = listing.listingType.name.replace("_", " "),
                                    color = JewelCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (listing.budgetMax != null) {
                                Text(
                                    text = "ETB %,.0f".format(listing.budgetMax),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = JewelCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = listing.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = DeepCharcoal
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📍 ${listing.locationName ?: "Addis Ababa"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateSteelBlue
                            )
                            if (listing.isRemote) {
                                Text(
                                    text = "🌐 Remote OK",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SuccessGreen
                                )
                            }
                            Text(
                                text = "⏱ ${listing.availabilityRequired}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateSteelBlue
                            )
                        }
                    }
                }

                // Description Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Opportunity Description",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepCharcoal,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = listing.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = DeepCharcoal,
                            lineHeight = 22.sp
                        )
                    }
                }

                // Skills Required Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Required Skills & Competencies",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepCharcoal,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listing.skills.forEach { skill ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AlabasterBackground)
                                        .border(1.dp, WarmTaupe.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${skill.skillName ?: "Skill #${skill.skillId}"} (${skill.requirement})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DeepCharcoal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Apply Proposal Dialog
    if (showApplyDialog) {
        AlertDialog(
            onDismissRequest = { showApplyDialog = false },
            title = { Text("Submit Proposal", color = DeepCharcoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Introduce your background and approach for this work:", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = coverNote,
                        onValueChange = { coverNote = it },
                        placeholder = { Text("E.g., I have 4 years experience with Spring Boot and PostgreSQL...") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = proposedRateStr,
                        onValueChange = { proposedRateStr = it },
                        placeholder = { Text("Proposed Rate in ETB (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rate = proposedRateStr.toDoubleOrNull()
                        viewModel.apply(coverNote, rate)
                        showApplyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                ) {
                    Text("Send Application", color = SurfaceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showApplyDialog = false }) {
                    Text("Cancel", color = SlateSteelBlue)
                }
            }
        )
    }
}
