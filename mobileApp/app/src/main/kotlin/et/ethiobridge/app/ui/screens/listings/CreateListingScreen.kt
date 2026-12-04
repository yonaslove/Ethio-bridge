package et.ethiobridge.app.ui.screens.listings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateListingScreen(
    viewModel: CreateListingViewModel,
    onBackClick: () -> Unit,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    if (state.isSuccess) {
        onSuccess()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Post New Opportunity", color = DeepCharcoal, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AlabasterBackground)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(AlabasterBackground)
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Select Marketplace Pillar", style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.listingType == ListingType.JOB,
                            onClick = { viewModel.onTypeChange(ListingType.JOB) },
                            label = { Text("Formal Job", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PillarEmploymentColor, selectedLabelColor = SurfaceWhite)
                        )
                        FilterChip(
                            selected = state.listingType == ListingType.FREELANCE_PROJECT,
                            onClick = { viewModel.onTypeChange(ListingType.FREELANCE_PROJECT) },
                            label = { Text("Freelance Gig", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PillarFreelanceColor, selectedLabelColor = SurfaceWhite)
                        )
                        FilterChip(
                            selected = state.listingType == ListingType.LOCAL_SERVICE_REQUEST,
                            onClick = { viewModel.onTypeChange(ListingType.LOCAL_SERVICE_REQUEST) },
                            label = { Text("Local Trade", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PillarLocalTradesColor, selectedLabelColor = SurfaceWhite)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = state.title,
                        onValueChange = { viewModel.onTitleChange(it) },
                        label = { Text("Title") },
                        placeholder = { Text("e.g. Senior Backend Engineer (Java / Spring)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.description,
                        onValueChange = { viewModel.onDescChange(it) },
                        label = { Text("Detailed Requirements") },
                        placeholder = { Text("Describe duties, deliverables, or problem scope...") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.skillsInput,
                        onValueChange = { viewModel.onSkillsChange(it) },
                        label = { Text("Skills (Comma-separated for AI Matching)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.budgetMax,
                        onValueChange = { viewModel.onBudgetMaxChange(it) },
                        label = { Text("Budget / Compensation in ETB") },
                        placeholder = { Text("e.g. 25000") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.isRemote,
                            onCheckedChange = { viewModel.onRemoteToggle() },
                            colors = CheckboxDefaults.colors(checkedColor = JewelCyan)
                        )
                        Text("Remote-Friendly Work", style = MaterialTheme.typography.bodyMedium, color = DeepCharcoal)
                    }

                    if (state.errorMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(state.errorMessage!!, color = DangerRed, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.submit() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                        enabled = !state.isLoading
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(color = SurfaceWhite, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Publish Opportunity", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
