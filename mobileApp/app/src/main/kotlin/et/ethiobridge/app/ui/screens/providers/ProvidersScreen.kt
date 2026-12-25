package et.ethiobridge.app.ui.screens.providers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.ProfileSkill
import et.ethiobridge.app.data.model.PublicProviderItem
import et.ethiobridge.app.ui.theme.*
import et.ethiobridge.app.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var providers by remember {
        mutableStateOf(
            listOf(
                PublicProviderItem(
                    id = "p-1",
                    fullName = "Dawit Tadesse",
                    headline = "Senior Java & Spring Boot Backend Engineer",
                    bio = "6+ years building Ethiopian fintech APIs, Keycloak SSO, and PostgreSQL microservices.",
                    locationName = "Addis Ababa (Bole)",
                    hourlyRate = 850.0,
                    isVerified = true,
                    skills = listOf(ProfileSkill("Java", "EXPERT"), ProfileSkill("Spring Boot", "EXPERT"))
                ),
                PublicProviderItem(
                    id = "p-2",
                    fullName = "Bethlehem Haile",
                    headline = "Full-Stack Angular, TypeScript & UI/UX Designer",
                    bio = "Designs modern web & mobile interfaces with Amharic/English localization.",
                    locationName = "Remote (Ethiopia)",
                    hourlyRate = 700.0,
                    isVerified = true,
                    skills = listOf(ProfileSkill("Angular", "EXPERT"), ProfileSkill("Figma", "ADVANCED"))
                ),
                PublicProviderItem(
                    id = "p-3",
                    fullName = "Abebe Kebede",
                    headline = "Licensed Commercial Electrician & Solar Technician",
                    bio = "Hybrid solar inverter installation, industrial wiring, and safety compliance.",
                    locationName = "Addis Ababa (Kazanchis)",
                    hourlyRate = 500.0,
                    isVerified = true,
                    skills = listOf(ProfileSkill("Solar Installation", "EXPERT"))
                )
            )
        )
    }

    fun load(q: String?) {
        scope.launch {
            try {
                val res = RetrofitClient.apiService.getProviders(query = q?.ifBlank { null })
                if (res.data.isNotEmpty()) providers = res.data
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(Unit) { load(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Browse Talent & Providers", color = DeepCharcoal, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AlabasterBackground)
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(AlabasterBackground)
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    load(it)
                },
                placeholder = { Text("Search skills, city, or name...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val filtered = providers.filter {
                    query.isBlank() ||
                        it.fullName.contains(query, ignoreCase = true) ||
                        it.headline.contains(query, ignoreCase = true) ||
                        it.skills.any { s -> s.name.contains(query, ignoreCase = true) }
                }
                items(filtered, key = { it.id }) { p ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(p.fullName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DeepCharcoal)
                                if (p.isVerified) {
                                    Icon(Icons.Default.Verified, contentDescription = "Verified", tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(p.headline, fontSize = 13.sp, color = JewelCyan, fontWeight = FontWeight.SemiBold)
                            if (p.bio.isNotBlank()) {
                                Text(p.bio, fontSize = 12.sp, color = SlateSteelBlue, maxLines = 2)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(p.locationName ?: "Ethiopia", fontSize = 11.sp, color = SlateSteelBlue)
                                if (p.hourlyRate != null) {
                                    Text("${Formatters.formatCurrency(p.hourlyRate)}/hr", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
