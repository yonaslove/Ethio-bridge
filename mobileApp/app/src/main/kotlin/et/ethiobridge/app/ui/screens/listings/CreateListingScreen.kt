package et.ethiobridge.app.ui.screens.listings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
    var selectedSkillToAdd by remember(state.availableSkills) {
        mutableStateOf(state.availableSkills.firstOrNull())
    }
    var selectedRequirement by remember { mutableStateOf("Required") }

    if (state.isSuccess) {
        onSuccess()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Post a New Listing", color = DeepCharcoal, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Connect with vetted Ethiopian professionals, freelancers, and trade specialists",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateSteelBlue
            )

            // 1. Select Marketplace Pillar
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Select Marketplace Pillar",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepCharcoal,
                        fontWeight = FontWeight.Bold
                    )
                    PillarOptionCard(
                        icon = Icons.Default.Work,
                        title = "Employment",
                        subtitle = "Full-time or part-time staff positions for companies and organizations",
                        selected = state.listingType == ListingType.JOB,
                        accent = PillarEmploymentColor,
                        onClick = { viewModel.onTypeChange(ListingType.JOB) }
                    )
                    PillarOptionCard(
                        icon = Icons.Default.Laptop,
                        title = "Freelance Project",
                        subtitle = "Contract or milestone-based deliverables (Web apps, designs, translation)",
                        selected = state.listingType == ListingType.FREELANCE_PROJECT,
                        accent = PillarFreelanceColor,
                        onClick = { viewModel.onTypeChange(ListingType.FREELANCE_PROJECT) }
                    )
                    PillarOptionCard(
                        icon = Icons.Default.Build,
                        title = "Local Service Request",
                        subtitle = "On-site specialized trade or technician assistance (Electricians, plumbing, tutoring)",
                        selected = state.listingType == ListingType.LOCAL_SERVICE_REQUEST,
                        accent = PillarLocalTradesColor,
                        onClick = { viewModel.onTypeChange(ListingType.LOCAL_SERVICE_REQUEST) }
                    )
                }
            }

            // 2. Job Opening Details
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "2. Job Opening Details",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepCharcoal,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = state.title,
                        onValueChange = { viewModel.onTitleChange(it) },
                        label = { Text("Job Title *") },
                        placeholder = { Text("e.g. Senior Java Backend Architect") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = state.description,
                        onValueChange = { viewModel.onDescChange(it) },
                        label = { Text("Role Description & Requirements *") },
                        placeholder = { Text("Describe responsibilities, day-to-day work, qualifications, and benefits...") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    SimpleDropdownField(
                        label = "Industry / Domain Category",
                        selectedText = state.selectedCategory?.name ?: "Select category...",
                        options = state.categories.map { it.name },
                        onSelect = { name ->
                            state.categories.find { it.name == name }?.let { viewModel.onCategorySelect(it) }
                        }
                    )

                    SimpleDropdownField(
                        label = "Location",
                        selectedText = state.selectedLocation?.name ?: "Select your location...",
                        options = state.locations.map { it.name },
                        onSelect = { name ->
                            state.locations.find { it.name == name }?.let { viewModel.onLocationSelect(it) }
                        }
                    )

                    SimpleDropdownField(
                        label = "Work Arrangement",
                        selectedText = state.workArrangement,
                        options = listOf("On-Site Only", "Remote", "Hybrid"),
                        onSelect = { viewModel.onWorkArrangementChange(it) }
                    )

                    SimpleDropdownField(
                        label = "Availability / Commitment",
                        selectedText = state.availability,
                        options = listOf("Full Time (40h/wk)", "Part Time (20h/wk)", "Contract / Project"),
                        onSelect = { viewModel.onAvailabilityChange(it) }
                    )

                    SimpleDropdownField(
                        label = "Experience Level Required",
                        selectedText = state.experienceLevel,
                        options = listOf("Entry (0-2 yrs)", "Mid-Level (3-4 yrs)", "Senior (5+ yrs)"),
                        onSelect = { viewModel.onExperienceChange(it) }
                    )
                }
            }

            // 3. Required & Preferred Qualifications
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "3. Required & Preferred Qualifications",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepCharcoal,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Add skills used by the AI semantic engine to rank and match top Ethiopian candidate profiles.",
                        fontSize = 12.sp,
                        color = SlateSteelBlue
                    )

                    SimpleDropdownField(
                        label = "Choose a skill to add",
                        selectedText = selectedSkillToAdd?.name ?: "Select skill...",
                        options = state.availableSkills.map { it.name },
                        onSelect = { name ->
                            selectedSkillToAdd = state.availableSkills.find { it.name == name }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SimpleDropdownField(
                                label = "Priority",
                                selectedText = selectedRequirement,
                                options = listOf("Required", "Preferred"),
                                onSelect = { selectedRequirement = it }
                            )
                        }
                        Button(
                            onClick = {
                                selectedSkillToAdd?.let { viewModel.addSkill(it, selectedRequirement) }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("+ Add Skill", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (state.addedSkills.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.addedSkills) { skill ->
                                InputChip(
                                    selected = true,
                                    onClick = { viewModel.removeSkill(skill.skillName ?: "") },
                                    label = {
                                        Text("${skill.skillName} (${skill.requirement.lowercase()})", fontSize = 11.sp)
                                    },
                                    trailingIcon = {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Monthly Salary Range (ETB)
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "4. Monthly Salary Range (ETB)",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepCharcoal,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.budgetMin,
                            onValueChange = { viewModel.onBudgetMinChange(it) },
                            label = { Text("Min Salary (ETB)") },
                            placeholder = { Text("e.g. 25000") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = state.budgetMax,
                            onValueChange = { viewModel.onBudgetMaxChange(it) },
                            label = { Text("Max Salary (ETB)") },
                            placeholder = { Text("e.g. 50000") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    if (state.errorMessage != null) {
                        Text(state.errorMessage!!, color = DangerRed, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.submit(publishImmediately = false) },
                            enabled = !state.isLoading,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Save as Draft", color = DeepCharcoal, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { viewModel.submit(publishImmediately = true) },
                            enabled = !state.isLoading,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(color = SurfaceWhite, modifier = Modifier.size(18.dp))
                            } else {
                                Text("Publish Listing", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PillarOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.08f) else AlabasterBackground.copy(alpha = 0.6f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else WarmTaupe.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) accent else SlateSteelBlue, modifier = Modifier.size(26.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = DeepCharcoal)
            Text(subtitle, fontSize = 11.sp, color = SlateSteelBlue)
        }
        if (selected) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SimpleDropdownField(
    label: String,
    selectedText: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = DeepCharcoal)
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            shape = RoundedCornerShape(10.dp),
            enabled = false,
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = DeepCharcoal,
                disabledBorderColor = WarmTaupe,
                disabledLabelColor = SlateSteelBlue,
                disabledTrailingIconColor = DeepCharcoal
            )
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, color = DeepCharcoal) },
                    onClick = {
                        expanded = false
                        onSelect(opt)
                    }
                )
            }
        }
    }
}
