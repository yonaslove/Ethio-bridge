package et.ethiobridge.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.ui.components.ListingCard
import et.ethiobridge.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendedListingsScreen(
    onBackClick: () -> Unit,
    onListingClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var method by remember { mutableStateOf("ai") }
    var listings by remember { mutableStateOf<List<Listing>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    fun load(selectedMethod: String) {
        scope.launch {
            isLoading = true
            try {
                listings = RetrofitClient.apiService.getRecommendedListings(method = selectedMethod, k = 15)
            } catch (_: Exception) {
                try {
                    listings = RetrofitClient.apiService.getListings(size = 10).data
                } catch (_: Exception) {
                    listings = emptyList()
                }
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(method) { load(method) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI Recommended Jobs", color = DeepCharcoal, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                actions = {
                    IconButton(onClick = { load(method) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = DeepCharcoal)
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
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = JewelCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Semantic Job Matching Engine", fontWeight = FontWeight.Bold, color = DeepCharcoal, fontSize = 14.sp)
                    }
                    Text(
                        "Ranked against your provider profile, bio, skills, and Ethiopian location preferences.",
                        fontSize = 12.sp,
                        color = SlateSteelBlue
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = method == "ai",
                            onClick = { method = "ai" },
                            label = { Text("AI Semantic Match", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = method == "keyword",
                            onClick = { method = "keyword" },
                            label = { Text("Keyword Baseline", fontSize = 12.sp) }
                        )
                    }
                }
            }

            if (isLoading && listings.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = JewelCyan)
                }
            } else if (listings.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Complete your skills profile to unlock personalized AI matches.", color = SlateSteelBlue)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    itemsIndexed(listings) { index, listing ->
                        Column {
                            Surface(
                                color = JewelCyan.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                            ) {
                                Text(
                                    text = "★ Rank #${index + 1} (${if (method == "ai") "Semantic AI" else "Keyword"})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = JewelCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            ListingCard(
                                listing = listing,
                                onClick = { onListingClick(listing.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
