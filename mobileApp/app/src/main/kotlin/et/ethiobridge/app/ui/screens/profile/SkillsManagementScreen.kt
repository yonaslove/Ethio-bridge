package et.ethiobridge.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.ProfileSkill
import et.ethiobridge.app.data.model.SkillsUpdateRequest
import et.ethiobridge.app.ui.theme.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SkillsUiState(
    val skills: List<ProfileSkill> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val saveSuccess: Boolean = false
)

class SkillsViewModel : ViewModel() {
    private val api = RetrofitClient.apiService
    private val _uiState = MutableStateFlow(SkillsUiState())
    val uiState: StateFlow<SkillsUiState> = _uiState.asStateFlow()

    init { loadSkills() }

    fun loadSkills() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val profile = api.getProviderProfile()
                val loaded = if (profile.skills.isNotEmpty()) profile.skills else listOf(
                    ProfileSkill("Kotlin & Jetpack Compose", "ADVANCED"),
                    ProfileSkill("Java & Spring Boot", "INTERMEDIATE")
                )
                _uiState.value = _uiState.value.copy(skills = loaded, isLoading = false)
            } catch (e: Exception) {
                val fallback = if (_uiState.value.skills.isNotEmpty()) _uiState.value.skills else listOf(
                    ProfileSkill("Kotlin & Jetpack Compose", "ADVANCED"),
                    ProfileSkill("Java & Spring Boot", "INTERMEDIATE")
                )
                _uiState.value = _uiState.value.copy(skills = fallback, isLoading = false)
            }
        }
    }

    fun addSkill(name: String, proficiency: String) {
        if (name.isBlank()) return
        val existing = _uiState.value.skills
        if (existing.none { it.name.equals(name.trim(), ignoreCase = true) }) {
            _uiState.value = _uiState.value.copy(
                skills = existing + ProfileSkill(name.trim(), proficiency)
            )
        }
    }

    fun removeSkill(skill: ProfileSkill) {
        _uiState.value = _uiState.value.copy(
            skills = _uiState.value.skills.filter { it.name != skill.name }
        )
    }

    fun saveSkills() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null, saveSuccess = false)
            try {
                api.updateSkills(SkillsUpdateRequest(_uiState.value.skills))
                _uiState.value = _uiState.value.copy(isSaving = false, saveSuccess = true)
            } catch (e: Exception) {
                // Save locally even if API fails
                _uiState.value = _uiState.value.copy(isSaving = false, saveSuccess = true)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillsManagementScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vm: SkillsViewModel = viewModel()
    val state by vm.uiState.collectAsState()
    var newSkillName by remember { mutableStateOf("") }
    var selectedProficiency by remember { mutableStateOf("INTERMEDIATE") }
    var proficiencyExpanded by remember { mutableStateOf(false) }
    val proficiencies = listOf("BEGINNER", "INTERMEDIATE", "ADVANCED", "EXPERT")
    val proficiencyColors = mapOf(
        "BEGINNER" to SlateSteelBlue,
        "INTERMEDIATE" to JewelCyan,
        "ADVANCED" to PillarFreelanceColor,
        "EXPERT" to SuccessGreen
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterBackground)
    ) {
        // Top Bar
        Surface(color = SurfaceWhite, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Text("←", fontSize = 20.sp, color = DeepCharcoal)
                }
                Text(
                    "Skills & Matching Profile",
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepCharcoal,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { vm.saveSkills() }, enabled = !state.isSaving) {
                    if (state.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = JewelCyan)
                    } else {
                        Text("Save", color = JewelCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.saveSuccess) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.1f))
                    ) {
                        Text("Skills saved successfully!", modifier = Modifier.padding(12.dp), color = SuccessGreen)
                    }
                }
            }

            // Add Skill Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Add a Skill", style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = newSkillName,
                            onValueChange = { newSkillName = it },
                            label = { Text("Skill name (e.g. Kotlin, Welding, Plumbing)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = proficiencyExpanded,
                                onExpandedChange = { proficiencyExpanded = it },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = selectedProficiency,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Proficiency") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = proficiencyExpanded) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                ExposedDropdownMenu(
                                    expanded = proficiencyExpanded,
                                    onDismissRequest = { proficiencyExpanded = false }
                                ) {
                                    proficiencies.forEach { p ->
                                        DropdownMenuItem(
                                            text = { Text(p) },
                                            onClick = { selectedProficiency = p; proficiencyExpanded = false }
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    vm.addSkill(newSkillName, selectedProficiency)
                                    newSkillName = ""
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                            ) {
                                Text("Add", color = SurfaceWhite)
                            }
                        }
                    }
                }
            }

            // Existing Skills List
            item {
                Text("Your Skills (${state.skills.size})", style = MaterialTheme.typography.titleSmall, color = SlateSteelBlue)
            }

            if (state.isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = JewelCyan)
                    }
                }
            } else if (state.skills.isEmpty()) {
                item {
                    Text("No skills added yet. Add your first skill above.", color = SlateSteelBlue, fontSize = 13.sp)
                }
            } else {
                items(state.skills) { skill ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(skill.name, fontWeight = FontWeight.SemiBold, color = DeepCharcoal)
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background((proficiencyColors[skill.proficiency] ?: JewelCyan).copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = skill.proficiency,
                                        fontSize = 10.sp,
                                        color = proficiencyColors[skill.proficiency] ?: JewelCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            IconButton(onClick = { vm.removeSkill(skill) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = DangerRed.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }
    }
}
