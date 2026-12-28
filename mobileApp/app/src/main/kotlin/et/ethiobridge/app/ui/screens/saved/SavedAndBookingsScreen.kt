package et.ethiobridge.app.ui.screens.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
    onBrowseClick: () -> Unit = onBackClick,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var savedListings by remember { mutableStateOf<List<Listing>>(emptyList()) }
    var savedSearches by remember { mutableStateOf<List<SavedSearchItem>>(emptyList()) }
    var bookings by remember {
        mutableStateOf(
            listOf(
                ServiceBookingItem(
                    "bk-1",
                    "Solar Inverter Inspection",
                    "Abebe Kebede",
                    "2026-12-18 10:00",
                    "CONFIRMED",
                    3500.0
                )
            )
        )
    }

    // Custom Job Alert Form State
    var alertName by remember { mutableStateOf("") }
    var alertKeywords by remember { mutableStateOf("") }
    var selectedPillar by remember { mutableStateOf("All Pillars") }
    var minBudget by remember { mutableStateOf("") }
    var selectedFrequency by remember { mutableStateOf("Daily Digest") }
    var pillarExpanded by remember { mutableStateOf(false) }
    var freqExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try { savedListings = RetrofitClient.apiService.getSavedListings() } catch (_: Exception) {}
        try { savedSearches = RetrofitClient.apiService.getSavedSearches() } catch (_: Exception) {}
        try {
            val bk = RetrofitClient.apiService.getBookings()
            if (bk.isNotEmpty()) bookings = bk
        } catch (_: Exception) {}
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Saved Opportunities & Job Alerts",
                        color = DeepCharcoal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                actions = {
                    TextButton(onClick = onBrowseClick) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = JewelCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Browse", color = JewelCyan, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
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
            Text(
                text = "Bookmark high-fit listings and receive instant alerts when new matching opportunities post.",
                fontSize = 12.sp,
                color = SlateSteelBlue,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            TabRow(selectedTabIndex = selectedTab, containerColor = SurfaceWhite, contentColor = JewelCyan) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Saved Bookmarks (${savedListings.size})", fontSize = 11.sp) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Custom Job Alerts (${savedSearches.size})", fontSize = 11.sp) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Bookings", fontSize = 11.sp) }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (savedListings.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Bookmark,
                                            contentDescription = null,
                                            tint = DangerRed,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text(
                                            "Saved Bookmarks (${savedListings.size})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = DeepCharcoal
                                        )
                                        Text(
                                            "You have no bookmarked listings yet.",
                                            fontSize = 13.sp,
                                            color = SlateSteelBlue
                                        )
                                        OutlinedButton(
                                            onClick = onBrowseClick,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Explore Open Listings →", color = DeepCharcoal, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(savedListings) { _, item ->
                                ListingCard(listing = item, onClick = { onListingClick(item.id) })
                            }
                        }
                    }

                    1 -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            "Custom Job Alerts (${savedSearches.size})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = DeepCharcoal
                                        )
                                    }

                                    OutlinedTextField(
                                        value = alertName,
                                        onValueChange = { alertName = it },
                                        placeholder = { Text("Alert Name (e.g. React Remote Jobs)", fontSize = 13.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = alertKeywords,
                                            onValueChange = { alertKeywords = it },
                                            placeholder = { Text("Keywords (e.g. Angular, Elect...", fontSize = 12.sp) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        ExposedDropdownMenuBox(
                                            expanded = pillarExpanded,
                                            onExpandedChange = { pillarExpanded = it },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            OutlinedTextField(
                                                value = selectedPillar,
                                                onValueChange = {},
                                                readOnly = true,
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = pillarExpanded) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.menuAnchor()
                                            )
                                            ExposedDropdownMenu(
                                                expanded = pillarExpanded,
                                                onDismissRequest = { pillarExpanded = false }
                                            ) {
                                                listOf("All Pillars", "Employment", "Freelance", "Local Service").forEach { option ->
                                                    DropdownMenuItem(
                                                        text = { Text(option) },
                                                        onClick = {
                                                            selectedPillar = option
                                                            pillarExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = minBudget,
                                            onValueChange = { minBudget = it },
                                            placeholder = { Text("Min Budget (ETB)", fontSize = 12.sp) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        ExposedDropdownMenuBox(
                                            expanded = freqExpanded,
                                            onExpandedChange = { freqExpanded = it },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            OutlinedTextField(
                                                value = selectedFrequency,
                                                onValueChange = {},
                                                readOnly = true,
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = freqExpanded) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.menuAnchor()
                                            )
                                            ExposedDropdownMenu(
                                                expanded = freqExpanded,
                                                onDismissRequest = { freqExpanded = false }
                                            ) {
                                                listOf("Daily Digest", "Instant", "Weekly Digest").forEach { freq ->
                                                    DropdownMenuItem(
                                                        text = { Text(freq) },
                                                        onClick = {
                                                            selectedFrequency = freq
                                                            freqExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            val label = alertName.ifBlank { alertKeywords }.trim()
                                            if (label.isBlank()) return@Button
                                            val kw = alertKeywords.ifBlank { label }.trim()
                                            val pillarVal = when (selectedPillar) {
                                                "Employment" -> "JOB"
                                                "Freelance" -> "FREELANCE"
                                                "Local Service" -> "LOCAL_SERVICE"
                                                else -> null
                                            }
                                            scope.launch {
                                                val created = try {
                                                    val body = mutableMapOf(
                                                        "name" to label,
                                                        "query" to kw,
                                                        "frequency" to selectedFrequency
                                                    )
                                                    pillarVal?.let { body["listingType"] = it }
                                                    if (minBudget.isNotBlank()) body["minBudget"] = minBudget
                                                    RetrofitClient.apiService.createSavedSearch(body)
                                                } catch (_: Exception) {
                                                    SavedSearchItem(
                                                        id = "ss-${System.currentTimeMillis()}",
                                                        query = "$label ($selectedFrequency)",
                                                        listingType = pillarVal
                                                    )
                                                }
                                                savedSearches = savedSearches + created
                                                alertName = ""
                                                alertKeywords = ""
                                                minBudget = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("+ Create Job Alert", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }

                        if (savedSearches.isEmpty()) {
                            item {
                                Text(
                                    "No job alerts created yet. Add one above to track matching opportunities.",
                                    color = SlateSteelBlue,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        } else {
                            itemsIndexed(savedSearches) { _, alert ->
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text((alert.query as String?).orEmpty(), fontWeight = FontWeight.SemiBold, color = DeepCharcoal)
                                            alert.listingType?.let {
                                                Text(it, fontSize = 11.sp, color = JewelCyan)
                                            }
                                        }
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
                    }

                    2 -> {
                        itemsIndexed(bookings) { _, bk ->
                            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text((bk.serviceTitle as String?).orEmpty(), fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                    Text("Provider: ${(bk.providerName as String?).orEmpty()} • ${(bk.scheduledDate as String?).orEmpty()}", fontSize = 12.sp, color = SlateSteelBlue)
                                    Text("${Formatters.formatCurrency(bk.price)} • Status: ${(bk.status as String?).orEmpty()}", fontSize = 12.sp, color = JewelCyan, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
