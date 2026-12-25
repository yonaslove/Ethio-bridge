package et.ethiobridge.app.ui.screens.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.data.model.SavedSearchItem
import et.ethiobridge.app.data.model.ServiceBookingItem
import et.ethiobridge.app.ui.components.ListingCard
import et.ethiobridge.app.ui.theme.*
import et.ethiobridge.app.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedAndBookingsScreen(
    onBackClick: () -> Unit,
    onListingClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(0) }
    var savedListings by remember { mutableStateOf<List<Listing>>(emptyList()) }
    var savedSearches by remember {
        mutableStateOf(listOf(SavedSearchItem("ss-1", "Spring Boot Addis Ababa", "JOB")))
    }
    var bookings by remember {
        mutableStateOf(listOf(ServiceBookingItem("bk-1", "Solar Inverter Inspection", "Abebe Kebede", "2026-12-18 10:00", "CONFIRMED", 3500.0)))
    }
    var newAlertQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        try { savedListings = RetrofitClient.apiService.getSavedListings() } catch (_: Exception) {}
        try {
            val ss = RetrofitClient.apiService.getSavedSearches()
            if (ss.isNotEmpty()) savedSearches = ss
        } catch (_: Exception) {}
        try {
            val bk = RetrofitClient.apiService.getBookings()
            if (bk.isNotEmpty()) bookings = bk
        } catch (_: Exception) {}
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Saved, Alerts & Bookings", color = DeepCharcoal, fontWeight = FontWeight.Bold) },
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
        ) {
            TabRow(selectedTabIndex = selectedTab, containerColor = SurfaceWhite, contentColor = JewelCyan) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Saved (${savedListings.size})", fontSize = 12.sp) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Job Alerts", fontSize = 12.sp) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Bookings", fontSize = 12.sp) })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (savedListings.isEmpty()) {
                            item { Text("No saved listings yet. Tap bookmark on any listing to save it.", color = SlateSteelBlue) }
                        } else {
                            items(savedListings, key = { it.id }) { item ->
                                ListingCard(listing = item, onClick = { onListingClick(item.id) })
                            }
                        }
                    }
                    1 -> {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newAlertQuery,
                                    onValueChange = { newAlertQuery = it },
                                    label = { Text("Alert keyword (e.g. Kotlin, Bole)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (newAlertQuery.isBlank()) return@Button
                                        val q = newAlertQuery.trim()
                                        newAlertQuery = ""
                                        scope.launch {
                                            val created = try {
                                                RetrofitClient.apiService.createSavedSearch(mapOf("query" to q))
                                            } catch (_: Exception) {
                                                SavedSearchItem("ss-${System.currentTimeMillis()}", q)
                                            }
                                            savedSearches = savedSearches + created
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                                ) { Text("Add", color = SurfaceWhite) }
                            }
                        }
                        items(savedSearches, key = { it.id }) { alert ->
                            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(alert.query, fontWeight = FontWeight.SemiBold, color = DeepCharcoal)
                                    IconButton(onClick = {
                                        scope.launch {
                                            try { RetrofitClient.apiService.deleteSavedSearch(alert.id) } catch (_: Exception) {}
                                            savedSearches = savedSearches.filterNot { it.id == alert.id }
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        items(bookings, key = { it.id }) { bk ->
                            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(bk.serviceTitle, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                    Text("Provider: ${bk.providerName} • ${bk.scheduledDate}", fontSize = 12.sp, color = SlateSteelBlue)
                                    Text("${Formatters.formatCurrency(bk.price)} • Status: ${bk.status}", fontSize = 12.sp, color = JewelCyan, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
