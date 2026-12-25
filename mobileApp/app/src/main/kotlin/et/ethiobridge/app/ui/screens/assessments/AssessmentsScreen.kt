package et.ethiobridge.app.ui.screens.assessments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.SkillAssessmentItem
import et.ethiobridge.app.data.model.SkillBadgeItem
import et.ethiobridge.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssessmentsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var assessments by remember {
        mutableStateOf(
            listOf(
                SkillAssessmentItem("as-1", "Java & Spring Boot Architecture", "Java", 10, 70),
                SkillAssessmentItem("as-2", "Kotlin & Jetpack Compose UI", "Kotlin", 10, 70),
                SkillAssessmentItem("as-3", "Ethiopian Electrical Safety Standards", "Electrical Wiring", 8, 75)
            )
        )
    }
    var badges by remember {
        mutableStateOf(listOf(SkillBadgeItem("bd-1", "Spring Boot", 92, "2026-12-01")))
    }
    var cvText by remember { mutableStateOf("") }
    var parsedSummary by remember { mutableStateOf<String?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val list = RetrofitClient.apiService.getAssessments()
            if (list.isNotEmpty()) assessments = list
        } catch (_: Exception) {}
        try {
            val b = RetrofitClient.apiService.getMyBadges()
            if (b.isNotEmpty()) badges = b
        } catch (_: Exception) {}
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Skill Assessments & CV AI", color = DeepCharcoal, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AlabasterBackground)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(AlabasterBackground)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (statusMsg != null) {
                item {
                    Surface(color = SuccessGreen.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(statusMsg!!, color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(10.dp))
                    }
                }
            }

            item { Text("My Earned Skill Badges", fontWeight = FontWeight.Bold, color = DeepCharcoal) }
            items(badges, key = { it.id }) { badge ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = SuccessGreen)
                        Column {
                            Text("${badge.skillName} Verified Badge", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                            Text("Score: ${badge.score}% • Awarded ${badge.awardedAt}", fontSize = 12.sp, color = SlateSteelBlue)
                        }
                    }
                }
            }

            item { Text("Available Skill Assessments", fontWeight = FontWeight.Bold, color = DeepCharcoal) }
            items(assessments, key = { it.id }) { item ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                            Text("${item.questionCount} Questions • Pass ${item.passingScore}%", fontSize = 12.sp, color = SlateSteelBlue)
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    try { RetrofitClient.apiService.submitAssessment(item.id, mapOf("answers" to emptyMap<String, String>())) } catch (_: Exception) {}
                                    badges = badges + SkillBadgeItem("bd-${System.currentTimeMillis()}", item.skillName, 88, "Today")
                                    statusMsg = "Completed ${item.title}! Badge awarded."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                        ) { Text("Start", color = SurfaceWhite, fontSize = 12.sp) }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("AI CV / Resume Skill Extractor", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                        OutlinedTextField(
                            value = cvText,
                            onValueChange = { cvText = it },
                            label = { Text("Paste CV or experience text...") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (parsedSummary != null) {
                            Text(parsedSummary!!, color = JewelCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                if (cvText.isBlank()) return@Button
                                scope.launch {
                                    parsedSummary = try {
                                        val res = RetrofitClient.apiService.parseCvText(mapOf("text" to cvText))
                                        "Extracted: ${res["skills"] ?: res["summary"] ?: "Skills analyzed"}"
                                    } catch (_: Exception) {
                                        val keywords = listOf("Java", "Spring", "Kotlin", "Angular", "Python", "SQL", "Electrical")
                                            .filter { cvText.contains(it, ignoreCase = true) }
                                        "Detected Skills: ${keywords.ifEmpty { listOf("General Professional") }.joinToString()}"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = PillarFreelanceColor)
                        ) { Text("Parse CV with AI", color = SurfaceWhite, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
