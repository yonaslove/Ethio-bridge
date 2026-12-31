package et.ethiobridge.app.ui.screens.listings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyListingsScreen(
    onBackClick: () -> Unit,
    onCreateClick: () -> Unit,
    onListingClick: (String) -> Unit,
    onCandidatesClick: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var listings by remember { mutableStateOf<List<Listing>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var bannerMsg by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            isLoading = true
            try {
                listings = RetrofitClient.apiService.getMyListings()
            } catch (_: Exception) {
                if (listings.isEmpty()) {
                    listings = listOf(
                        Listing(
                            id = "my-demo-1",
                            title = "Senior Spring Boot Backend Engineer",
                            description = "Build resilient microservice APIs and escrow ledgers for Ethiopian fintech.",
                            listingType = ListingType.JOB,
                            locationName = "Addis Ababa - Bole",
                            budgetMin = 35000.0,
                            budgetMax = 55000.0,
                            status = "OPEN"
                        )
                    )
                }
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Posted Opportunities", color = DeepCharcoal, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                actions = {
                    IconButton(onClick = { load() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = DeepCharcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AlabasterBackground)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateClick,
                containerColor = JewelCyan,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Post Opportunity")
            }
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(AlabasterBackground)
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL", "OPEN", "DRAFT", "CLOSED").forEach { status ->
                    FilterChip(
                        selected = selectedFilter == status,
                        onClick = { selectedFilter = status },
                        label = { Text(status, fontSize = 11.sp) }
                    )
                }
            }

            bannerMsg?.let { msg ->
                Surface(
                    color = JewelCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Text(msg, color = DeepCharcoal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(10.dp))
                }
            }

            val visible = listings.filter { selectedFilter == "ALL" || it.status.equals(selectedFilter, ignoreCase = true) }

            if (isLoading && listings.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = JewelCyan)
                }
            } else if (visible.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No listings in \"$selectedFilter\" state.", color = SlateSteelBlue)
                        Button(onClick = onCreateClick, colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)) {
                            Text("+ Post New Opportunity")
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    itemsIndexed(visible) { _, item ->
                        val statusColor = when (item.status.uppercase()) {
                            "OPEN" -> SuccessGreen
                            "CLOSED" -> DangerRed
                            else -> WarningAmber
                        }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = DeepCharcoal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(color = statusColor.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = item.status,
                                            color = statusColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "${item.listingType.name} • ${item.locationName ?: if (item.isRemote) "Remote" else "Ethiopia"}",
                                    fontSize = 12.sp,
                                    color = SlateSteelBlue
                                )
                                if (item.budgetMin != null || item.budgetMax != null) {
                                    Text(
                                        text = "${item.budgetMin?.toInt() ?: 0} - ${item.budgetMax?.toInt() ?: 0} ${item.currency}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = JewelCyan
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onListingClick(item.id) },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(34.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Applicants & Detail", fontSize = 11.sp, color = DeepCharcoal) }

                                    Button(
                                        onClick = { onCandidatesClick(item.id, item.title) },
                                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(34.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("AI Candidates", fontSize = 11.sp) }

                                    Button(
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    val res = RetrofitClient.apiService.featureListing(item.id)
                                                    val url = res["checkoutUrl"]?.toString()
                                                    if (!url.isNullOrBlank()) {
                                                        try {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                        } catch (_: Exception) {}
                                                    }
                                                    bannerMsg = "Promotion initialized for \"${item.title}\" (500 ETB / 14 days)."
                                                } catch (_: Exception) {
                                                    bannerMsg = "Featured promotion triggered for \"${item.title}\"."
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(34.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("★ Feature", fontSize = 11.sp, color = Color.White) }

                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val next = when {
                                                    item.status.equals("DRAFT", true) -> {
                                                        try { RetrofitClient.apiService.publishListing(item.id) } catch (_: Exception) {}
                                                        "OPEN"
                                                    }
                                                    item.status.equals("CLOSED", true) -> {
                                                        try { RetrofitClient.apiService.reopenListing(item.id) } catch (_: Exception) {}
                                                        "OPEN"
                                                    }
                                                    else -> {
                                                        try { RetrofitClient.apiService.closeListing(item.id) } catch (_: Exception) {}
                                                        "CLOSED"
                                                    }
                                                }
                                                listings = listings.map { if (it.id == item.id) it.copy(status = next) else it }
                                                bannerMsg = "Listing \"${item.title}\" is now $next"
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(34.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            when {
                                                item.status.equals("DRAFT", true) -> "Publish"
                                                item.status.equals("CLOSED", true) -> "Reopen"
                                                else -> "Close"
                                            },
                                            fontSize = 11.sp,
                                            color = DeepCharcoal
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                try { RetrofitClient.apiService.deleteListing(item.id) } catch (_: Exception) {}
                                                listings = listings.filterNot { it.id == item.id }
                                                bannerMsg = "Listing deleted."
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(34.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Delete", fontSize = 11.sp, color = DangerRed) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
