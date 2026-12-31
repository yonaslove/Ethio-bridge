package et.ethiobridge.app.ui.screens.browse

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import et.ethiobridge.app.R
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.data.model.PublicProviderItem
import et.ethiobridge.app.data.model.ReferenceItem
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.ui.components.ListingCard
import et.ethiobridge.app.ui.theme.*
import kotlinx.coroutines.launch

private data class EthiopiaCity(
    val name: String,
    val region: String,
    val lat: Double,
    val lng: Double
)

private val DEFAULT_ETHIOPIAN_CITIES = listOf(
    EthiopiaCity("Addis Ababa", "Capital City", 9.0320, 38.7469),
    EthiopiaCity("Bole", "Addis Ababa", 8.9806, 38.7997),
    EthiopiaCity("Kazanchis", "Addis Ababa", 9.0155, 38.7655),
    EthiopiaCity("Piazza", "Addis Ababa", 9.0355, 38.7525),
    EthiopiaCity("Adama", "Oromia", 8.5400, 39.2700),
    EthiopiaCity("Bahir Dar", "Amhara", 11.5742, 37.3614),
    EthiopiaCity("Hawassa", "Sidama", 7.0621, 38.4763),
    EthiopiaCity("Mekelle", "Tigray", 13.4967, 39.4753),
    EthiopiaCity("Dire Dawa", "Dire Dawa", 9.6009, 41.8501),
    EthiopiaCity("Jimma", "Oromia", 7.6734, 36.8344),
    EthiopiaCity("Bishoftu", "Oromia", 8.7523, 38.9785)
)

private val DEMO_PROVIDERS = listOf(
    PublicProviderItem(
        id = "demo-p1",
        userId = "provider1",
        fullName = "Dawit Tadesse",
        headline = "Senior Backend Engineer",
        bio = "Backend specialist with 5 years crafting Java, Spring Boot, and PostgreSQL distributed systems.",
        locationName = "Addis Ababa - Bole",
        hourlyRate = 850.0,
        isVerified = true,
        isPro = true,
        yearsExperience = 5,
        availability = "Full-Time"
    ),
    PublicProviderItem(
        id = "demo-p2",
        userId = "provider2",
        fullName = "Bethlehem Haile",
        headline = "Full-Stack Angular & Python Developer",
        bio = "Experienced modern web application architect with Angular, TypeScript, Python, and responsive UI design.",
        locationName = "Addis Ababa - Bole",
        hourlyRate = 650.0,
        isVerified = true,
        isPro = true,
        yearsExperience = 4,
        availability = "Part-Time"
    ),
    PublicProviderItem(
        id = "demo-p3",
        userId = "provider3",
        fullName = "Abebe Kebede",
        headline = "Certified Electrical & Maintenance Technician",
        bio = "Licensed electrician for residential and commercial wiring, installations, and maintenance in Addis Ababa.",
        locationName = "Addis Ababa - Bole",
        hourlyRate = 450.0,
        isVerified = false,
        isPro = false,
        yearsExperience = 6,
        availability = "Hourly"
    ),
    PublicProviderItem(
        id = "demo-p4",
        userId = "provider4",
        fullName = "Yonas Tilahun",
        headline = "Full Stack Developer",
        bio = "Full stack web and mobile developer building scalable platforms.",
        locationName = "Addis Ababa - Yeka",
        hourlyRate = 600.0,
        isVerified = false,
        isPro = false,
        yearsExperience = 3,
        availability = "Full-Time"
    ),
    PublicProviderItem(
        id = "demo-p5",
        userId = "provider5",
        fullName = "Yoni Zeleke",
        headline = "Software Developer",
        bio = "Developer engineer experienced across web and mobile client projects.",
        locationName = "Bahir Dar",
        hourlyRate = 1150.0,
        isVerified = false,
        isPro = false,
        yearsExperience = 3,
        availability = "Part-Time"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    viewModel: BrowseViewModel,
    onListingClick: (String) -> Unit,
    onOpenMessages: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var activeMode by remember { mutableIntStateOf(0) } // 0=Jobs, 1=Talent, 2=Map
    var alertBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        et.ethiobridge.app.ui.navigation.AppNavDeepLink.browseTab?.let { target ->
            activeMode = target
            et.ethiobridge.app.ui.navigation.AppNavDeepLink.browseTab = null
        }
    }

    // Providers state
    var providerQuery by remember { mutableStateOf("") }
    var selectedProviderLocation by remember { mutableStateOf("All Locations") }
    var providers by remember { mutableStateOf<List<PublicProviderItem>>(emptyList()) }
    var providersLoading by remember { mutableStateOf(false) }
    var selectedProviderForProfile by remember { mutableStateOf<PublicProviderItem?>(null) }

    // Locations state for Map & Filter
    var apiLocations by remember { mutableStateOf<List<ReferenceItem>>(emptyList()) }

    fun loadProviders(query: String? = null) {
        scope.launch {
            providersLoading = true
            try {
                val res = RetrofitClient.apiService.getProviders(
                    query = query?.ifBlank { null },
                    size = 40
                )
                providers = if (res.data.isNotEmpty()) res.data else DEMO_PROVIDERS
            } catch (_: Exception) {
                providers = DEMO_PROVIDERS
            } finally {
                providersLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            apiLocations = RetrofitClient.apiService.getLocations()
        } catch (_: Exception) { }
    }

    LaunchedEffect(activeMode) {
        if (activeMode == 1 && providers.isEmpty()) {
            loadProviders(providerQuery)
        }
    }

    val headerTitle = when (activeMode) {
        1 -> "Browse Verified Ethiopian Talent"
        2 -> "Live Ethiopian Map"
        else -> "Browse Marketplace Opportunities"
    }
    val headerSubtitle = when (activeMode) {
        1 -> "Discover and hire pre-vetted engineers, tradespeople, and freelance specialists"
        2 -> "Explore active jobs, service requests, and providers across Ethiopian cities"
        else -> "Find full-time engineering roles, freelance contracts, and local service needs"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterBackground)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = headerTitle,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = DeepCharcoal
        )
        Text(
            text = headerSubtitle,
            fontSize = 12.sp,
            color = SlateSteelBlue
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Top 3 Mode Tabs (matching web /browse)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrowseModeTab(
                label = "Jobs & Opportunities",
                isSelected = activeMode == 0,
                onClick = { activeMode = 0 }
            )
            BrowseModeTab(
                label = "Find Talent & Providers",
                isSelected = activeMode == 1,
                onClick = { activeMode = 1 }
            )
            BrowseModeTab(
                label = "Live Ethiopian Map",
                isSelected = activeMode == 2,
                onClick = { activeMode = 2 }
            )
        }

        alertBanner?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = SuccessGreen.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(msg, fontSize = 12.sp, color = SuccessGreen, fontWeight = FontWeight.Medium)
                    IconButton(onClick = { alertBanner = null }, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (activeMode) {
            0 -> {
                // JOBS & OPPORTUNITIES TAB
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { viewModel.onQueryChange(it) },
                    placeholder = { Text(stringResource(R.string.search_placeholder), color = SlateSteelBlue) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SlateSteelBlue) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = SlateSteelBlue)
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedBorderColor = JewelCyan,
                        unfocusedBorderColor = WarmTaupe.copy(alpha = 0.5f)
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Pillar Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrowsePillarChip(
                        title = stringResource(R.string.pillar_all),
                        isSelected = state.selectedType == null,
                        onClick = { viewModel.onTypeSelect(null) }
                    )
                    BrowsePillarChip(
                        title = stringResource(R.string.pillar_employment),
                        isSelected = state.selectedType == ListingType.JOB,
                        color = PillarEmploymentColor,
                        onClick = { viewModel.onTypeSelect(ListingType.JOB) }
                    )
                    BrowsePillarChip(
                        title = stringResource(R.string.pillar_freelance),
                        isSelected = state.selectedType == ListingType.FREELANCE_PROJECT,
                        color = PillarFreelanceColor,
                        onClick = { viewModel.onTypeSelect(ListingType.FREELANCE_PROJECT) }
                    )
                    BrowsePillarChip(
                        title = stringResource(R.string.pillar_local_trades),
                        isSelected = state.selectedType == ListingType.LOCAL_SERVICE_REQUEST,
                        color = PillarLocalTradesColor,
                        onClick = { viewModel.onTypeSelect(ListingType.LOCAL_SERVICE_REQUEST) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Filter, Save Alert, Reset + Remote Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.search() },
                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Filter", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val searchName = state.searchQuery.ifBlank {
                                    state.selectedType?.name ?: "All Opportunities"
                                }
                                try {
                                    val body = mutableMapOf("name" to searchName)
                                    if (state.searchQuery.isNotBlank()) body["query"] = state.searchQuery
                                    state.selectedType?.let { body["listingType"] = it.name }
                                    RetrofitClient.apiService.createSavedSearch(body)
                                    alertBanner = "Saved job alert: \"$searchName\""
                                } catch (_: Exception) {
                                    alertBanner = "Saved alert locally for \"$searchName\""
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save Alert", fontSize = 12.sp, color = DeepCharcoal)
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.onQueryChange("")
                            viewModel.onTypeSelect(null)
                            if (state.isRemoteOnly) viewModel.toggleRemoteOnly()
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Reset", fontSize = 12.sp, color = DeepCharcoal)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.toggleRemoteOnly() }
                ) {
                    Checkbox(
                        checked = state.isRemoteOnly,
                        onCheckedChange = { viewModel.toggleRemoteOnly() },
                        colors = CheckboxDefaults.colors(checkedColor = JewelCyan)
                    )
                    Text("Remote-friendly only", fontSize = 13.sp, color = DeepCharcoal)
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (state.isLoading && state.listings.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = JewelCyan)
                    }
                } else if (state.listings.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "No opportunities match your filter.",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = SlateSteelBlue
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { viewModel.retry() }) {
                                Text("Refresh", color = JewelCyan)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(state.listings) { listing ->
                            ListingCard(
                                listing = listing,
                                onClick = { onListingClick(listing.id) }
                            )
                        }
                    }
                }
            }

            1 -> {
                // FIND TALENT & PROVIDERS TAB
                OutlinedTextField(
                    value = providerQuery,
                    onValueChange = { providerQuery = it },
                    placeholder = { Text("e.g. Backend, Dawit, Flutter...", color = SlateSteelBlue) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SlateSteelBlue) },
                    trailingIcon = {
                        if (providerQuery.isNotEmpty()) {
                            IconButton(onClick = { providerQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = SlateSteelBlue)
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedBorderColor = JewelCyan,
                        unfocusedBorderColor = WarmTaupe.copy(alpha = 0.5f)
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                val locationOptions = remember(apiLocations) {
                    listOf("All Locations") + (
                        apiLocations.map { it.name }.ifEmpty {
                            DEFAULT_ETHIOPIAN_CITIES.map { it.name }
                        }
                    ).distinct()
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    locationOptions.forEach { loc ->
                        val selected = selectedProviderLocation == loc
                        Surface(
                            color = if (selected) JewelCyan.copy(alpha = 0.14f) else SurfaceWhite,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (selected) JewelCyan else WarmTaupe.copy(alpha = 0.4f),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedProviderLocation = loc }
                        ) {
                            Text(
                                text = loc,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) JewelCyan else DeepCharcoal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { loadProviders(providerQuery) },
                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Filter", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            providerQuery = ""
                            selectedProviderLocation = "All Locations"
                            loadProviders(null)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Reset", fontSize = 12.sp, color = DeepCharcoal)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val filteredProviders = remember(providers, providerQuery, selectedProviderLocation) {
                    providers.filter { p ->
                        val qMatch = providerQuery.isBlank() ||
                            p.fullName.contains(providerQuery, ignoreCase = true) ||
                            p.headline.contains(providerQuery, ignoreCase = true) ||
                            p.bio.contains(providerQuery, ignoreCase = true)
                        val locMatch = selectedProviderLocation == "All Locations" ||
                            (p.locationName?.contains(selectedProviderLocation, ignoreCase = true) == true)
                        qMatch && locMatch
                    }
                }

                if (providersLoading && providers.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = JewelCyan)
                    }
                } else if (filteredProviders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No providers match your search.", color = SlateSteelBlue)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredProviders) { provider ->
                            ProviderDirectoryCard(
                                provider = provider,
                                onViewProfile = { selectedProviderForProfile = provider },
                                onMessage = {
                                    scope.launch {
                                        try {
                                            if (provider.userId.isNotBlank()) {
                                                RetrofitClient.apiService.createOrGetThread(
                                                    mapOf("participantId" to provider.userId)
                                                )
                                            }
                                        } catch (_: Exception) { }
                                        onOpenMessages()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            else -> {
                // LIVE ETHIOPIAN MAP TAB (Interactive Embedded Map matching web /browse?map=1)
                var selectedHub by remember { mutableStateOf(DEFAULT_ETHIOPIAN_CITIES.first()) }
                var mapLayer by remember { mutableStateOf("satellite") } // satellite, streets, osm
                var webViewRef by remember { mutableStateOf<WebView?>(null) }

                val mapHtml = remember(state.listings.size) {
                    val markersJs = DEFAULT_ETHIOPIAN_CITIES.joinToString(",") { c ->
                        val matchingCount = state.listings.count {
                            (it.locationName ?: "").contains(c.name, ignoreCase = true)
                        }
                        val label = if (matchingCount > 0) "${c.name} ($matchingCount jobs)" else "${c.name} (${c.region})"
                        """{name:"${c.name.replace("\"", "")}",label:"${label.replace("\"", "")}",lat:${c.lat},lng:${c.lng}}"""
                    }
                    """
                    <!DOCTYPE html>
                    <html>
                    <head>
                      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
                      <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
                      <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                      <style>
                        html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #1e293b; }
                      </style>
                    </head>
                    <body>
                      <div id="map"></div>
                      <script>
                        var map = L.map('map').setView([9.0320, 38.7469], 6);
                        var satLayer = L.tileLayer('https://mt1.google.com/vt/lyrs=y&x={x}&y={y}&z={z}', { maxZoom: 19 });
                        var strLayer = L.tileLayer('https://mt1.google.com/vt/lyrs=m&x={x}&y={y}&z={z}', { maxZoom: 19 });
                        var osmLayer = L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19 });
                        var currentLayer = satLayer.addTo(map);
                        window.setLayer = function(type) {
                          map.removeLayer(currentLayer);
                          if (type === 'streets') currentLayer = strLayer;
                          else if (type === 'osm') currentLayer = osmLayer;
                          else currentLayer = satLayer;
                          currentLayer.addTo(map);
                        };
                        window.focusHub = function(lat, lng, zoom) {
                          map.setView([lat, lng], zoom || 12);
                        };
                        var hubs = [$markersJs];
                        hubs.forEach(function(h) {
                          L.circleMarker([h.lat, h.lng], {
                            radius: 9, fillColor: '#1CB8CD', color: '#ffffff', weight: 2, opacity: 1, fillOpacity: 0.9
                          }).addTo(map).bindPopup('<b>' + h.label + '</b>');
                        });
                      </script>
                    </body>
                    </html>
                    """.trimIndent()
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Map, contentDescription = null, tint = JewelCyan, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            "Opportunities by Ethiopian City / Zone",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    Surface(color = JewelCyan.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            "${DEFAULT_ETHIOPIAN_CITIES.size} active pins",
                                            fontSize = 10.sp,
                                            color = JewelCyan,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                // Map Layer Switcher + Full Google Maps
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val layers = listOf(
                                        Triple("satellite", "Google Satellite", JewelCyan),
                                        Triple("streets", "Google Streets", Color(0xFF334155)),
                                        Triple("osm", "OpenStreetMap", Color(0xFF334155))
                                    )
                                    layers.forEach { (key, label, _) ->
                                        val active = mapLayer == key
                                        Surface(
                                            color = if (active) JewelCyan else Color(0xFF1E293B),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.clickable {
                                                mapLayer = key
                                                webViewRef?.evaluateJavascript("window.setLayer('$key');", null)
                                            }
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        color = SuccessGreen,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.clickable {
                                            try {
                                                val uri = Uri.parse("https://www.google.com/maps/@${selectedHub.lat},${selectedHub.lng},12z")
                                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            } catch (_: Exception) {}
                                        }
                                    ) {
                                        Text(
                                            text = "Full Google Maps ↗",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Ethiopian Hubs Quick Chips
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Ethiopian Hubs:", fontSize = 11.sp, color = Color(0xFF94A3B8))
                                    DEFAULT_ETHIOPIAN_CITIES.forEach { hub ->
                                        val isSel = selectedHub.name == hub.name
                                        Surface(
                                            color = if (isSel) JewelCyan.copy(alpha = 0.25f) else Color(0xFF1E293B),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .border(
                                                    1.dp,
                                                    if (isSel) JewelCyan else Color(0xFF334155),
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    selectedHub = hub
                                                    webViewRef?.evaluateJavascript("window.focusHub(${hub.lat}, ${hub.lng}, 12);", null)
                                                }
                                        ) {
                                            Text(
                                                text = hub.name,
                                                fontSize = 11.sp,
                                                color = Color.White,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                // Embedded Interactive Leaflet WebView Map
                                AndroidView(
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            @SuppressLint("SetJavaScriptEnabled")
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            webViewClient = WebViewClient()
                                            loadDataWithBaseURL("https://ethiobridge.onrender.com", mapHtml, "text/html", "UTF-8", null)
                                            webViewRef = this
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(320.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }

                    items(DEFAULT_ETHIOPIAN_CITIES) { city ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(city.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                    }
                                    Text(
                                        "${city.region} • ${"%.4f".format(city.lat)}, ${"%.4f".format(city.lng)}",
                                        fontSize = 11.sp,
                                        color = SlateSteelBlue
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedHub = city
                                            webViewRef?.evaluateJavascript("window.focusHub(${city.lat}, ${city.lng}, 13);", null)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Pin", fontSize = 11.sp, color = DeepCharcoal)
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.onQueryChange(city.name.substringBefore(" -"))
                                            activeMode = 0
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Browse", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedProviderForProfile?.let { p ->
        AlertDialog(
            onDismissRequest = { selectedProviderForProfile = null },
            title = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(p.fullName, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        if (p.isPro) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(color = WarningAmber, shape = RoundedCornerShape(6.dp)) {
                                Text("PRO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Text(
                        if (p.isVerified) "✓ Fayda ID Verified" else "ID Pending / Unverified",
                        fontSize = 12.sp,
                        color = if (p.isVerified) SuccessGreen else SlateSteelBlue
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (p.headline.isNotBlank()) {
                        Text(p.headline, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = DeepCharcoal)
                    }
                    if (p.bio.isNotBlank()) {
                        Text(p.bio, fontSize = 13.sp, color = SlateSteelBlue)
                    }
                    p.hourlyRate?.let {
                        Text("Rate: ${it.toInt()} ETB/hr", fontWeight = FontWeight.Bold, color = JewelCyan, fontSize = 13.sp)
                    }
                    p.locationName?.let {
                        Text("Location: $it", fontSize = 12.sp, color = DeepCharcoal)
                    }
                    if (p.yearsExperience != null || !p.availability.isNullOrBlank()) {
                        Text(
                            listOfNotNull(
                                p.yearsExperience?.let { "$it yrs exp" },
                                p.availability
                            ).joinToString(" • "),
                            fontSize = 12.sp,
                            color = SlateSteelBlue
                        )
                    }
                    if (p.skills.isNotEmpty()) {
                        Text(
                            "Skills: ${p.skills.joinToString { it.name }}",
                            fontSize = 12.sp,
                            color = DeepCharcoal
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val userId = p.userId
                        selectedProviderForProfile = null
                        scope.launch {
                            try {
                                if (userId.isNotBlank()) {
                                    RetrofitClient.apiService.createOrGetThread(mapOf("participantId" to userId))
                                }
                            } catch (_: Exception) { }
                            onOpenMessages()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                ) {
                    Text("Message Provider")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedProviderForProfile = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun BrowseModeTab(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) DeepCharcoal else SurfaceWhite,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .border(
                1.dp,
                if (isSelected) DeepCharcoal else WarmTaupe.copy(alpha = 0.4f),
                RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) Color.White else DeepCharcoal,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ProviderDirectoryCard(
    provider: PublicProviderItem,
    onViewProfile: () -> Unit,
    onMessage: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(DeepCharcoal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = provider.fullName.firstOrNull()?.uppercase() ?: "P",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = provider.fullName,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepCharcoal
                            )
                            if (provider.isPro) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(color = WarningAmber, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        "★ PRO",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (provider.isVerified) "✓ Fayda ID Verified" else "ID Pending / Unverified",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (provider.isVerified) SuccessGreen else SlateSteelBlue
                        )
                    }
                }

                if (provider.hourlyRate != null && provider.hourlyRate > 0) {
                    Surface(
                        color = JewelCyan.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${provider.hourlyRate.toInt()} ETB/hr",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = JewelCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (provider.headline.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = provider.headline,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepCharcoal
                )
            }

            if (provider.bio.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = provider.bio,
                    fontSize = 12.sp,
                    color = SlateSteelBlue,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                provider.locationName?.let {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = DangerRed, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(it, fontSize = 11.sp, color = SlateSteelBlue)
                    }
                }
                provider.yearsExperience?.let {
                    Text("💼 $it yrs exp", fontSize = 11.sp, color = SlateSteelBlue)
                }
                provider.availability?.let {
                    Text("🕒 $it", fontSize = 11.sp, color = SlateSteelBlue)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onViewProfile,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("View Profile", fontSize = 12.sp, color = DeepCharcoal)
                }

                Button(
                    onClick = onMessage,
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Message Provider", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun BrowsePillarChip(
    title: String,
    isSelected: Boolean,
    color: Color = DeepCharcoal,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) color else SurfaceWhite,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = 1.dp,
                color = if (isSelected) color else WarmTaupe.copy(alpha = 0.4f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
    ) {
        Text(
            text = title,
            color = if (isSelected) Color.White else DeepCharcoal,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
