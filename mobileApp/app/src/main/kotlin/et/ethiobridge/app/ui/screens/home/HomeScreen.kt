package et.ethiobridge.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.R
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.ui.components.EthioBridgeLogo
import et.ethiobridge.app.ui.components.ListingCard
import et.ethiobridge.app.ui.theme.*

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onListingClick: (String) -> Unit,
    onPostListingClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        floatingActionButton = {
            val isClient = state.currentUser?.roles?.any { it == "SEEKER" || it == "DUAL" } ?: true
            if (isClient) {
                FloatingActionButton(
                    onClick = onPostListingClick,
                    containerColor = JewelCyan,
                    contentColor = SurfaceWhite
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Post Opportunity")
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(AlabasterBackground)
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Branded Gradient Hero Header
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(DeepCharcoal, JewelCyan)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EthioBridgeLogo(size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.app_tagline),
                                fontSize = 12.sp,
                                color = SurfaceWhite.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }

            // Persona Testing Bar
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (state.currentUser != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = state.currentUser?.fullName ?: "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DeepCharcoal
                                    )
                                    Text(
                                        text = "Role: ${state.currentUser?.roles?.joinToString()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateSteelBlue
                                    )
                                }
                                Button(
                                    onClick = { viewModel.logout() },
                                    colors = ButtonDefaults.buttonColors(containerColor = AlabasterBackground),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(text = stringResource(R.string.sign_out), color = DeepCharcoal, fontSize = 12.sp)
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.interactive_persona_switcher),
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepCharcoal
                            )
                            Text(
                                text = stringResource(R.string.persona_switcher_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateSteelBlue
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(viewModel.testPersonas) { persona ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(AlabasterBackground)
                                            .border(1.dp, WarmTaupe.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                            .clickable { viewModel.quickLogin(persona.id) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Column {
                                            Text(
                                                text = persona.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = DeepCharcoal
                                            )
                                            Text(
                                                text = persona.roleBadge,
                                                fontSize = 10.sp,
                                                color = JewelCyan
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3 Pillars Horizontal Filter Tabs + AI Recommendations
            item {
                Text(
                    text = stringResource(R.string.marketplace_pillars),
                    style = MaterialTheme.typography.titleLarge,
                    color = DeepCharcoal
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        PillarFilterChip(
                            title = stringResource(R.string.pillar_all),
                            isSelected = !state.isShowingRecommended && state.selectedPillar == null,
                            onClick = { viewModel.selectPillar(null) }
                        )
                    }
                    item {
                        PillarFilterChip(
                            title = stringResource(R.string.pillar_employment),
                            isSelected = !state.isShowingRecommended && state.selectedPillar == ListingType.JOB,
                            color = PillarEmploymentColor,
                            onClick = { viewModel.selectPillar(ListingType.JOB) }
                        )
                    }
                    item {
                        PillarFilterChip(
                            title = stringResource(R.string.pillar_freelance),
                            isSelected = !state.isShowingRecommended && state.selectedPillar == ListingType.FREELANCE_PROJECT,
                            color = PillarFreelanceColor,
                            onClick = { viewModel.selectPillar(ListingType.FREELANCE_PROJECT) }
                        )
                    }
                    item {
                        PillarFilterChip(
                            title = stringResource(R.string.pillar_local_trades),
                            isSelected = !state.isShowingRecommended && state.selectedPillar == ListingType.LOCAL_SERVICE_REQUEST,
                            color = PillarLocalTradesColor,
                            onClick = { viewModel.selectPillar(ListingType.LOCAL_SERVICE_REQUEST) }
                        )
                    }
                    if (state.currentUser != null) {
                        item {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (state.isShowingRecommended) JewelCyan else SurfaceWhite)
                                    .border(
                                        1.dp,
                                        if (state.isShowingRecommended) JewelCyan else WarmTaupe.copy(alpha = 0.5f),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .clickable { viewModel.showRecommended() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (state.isShowingRecommended) SurfaceWhite else JewelCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.ai_for_you),
                                        color = if (state.isShowingRecommended) SurfaceWhite else DeepCharcoal,
                                        fontWeight = if (state.isShowingRecommended) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Banner when Recommended tab is active
            if (state.isShowingRecommended) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = JewelCyan.copy(alpha = 0.1f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = JewelCyan, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.ai_banner_desc),
                                fontSize = 12.sp,
                                color = DeepCharcoal
                            )
                        }
                    }
                }
            }

            // Listings Feed
            val activeListings = if (state.isShowingRecommended) {
                if (state.recommendedListings.isNotEmpty()) state.recommendedListings else state.listings
            } else {
                state.listings
            }

            if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = JewelCyan)
                    }
                }
            } else if (activeListings.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (state.isShowingRecommended) stringResource(R.string.no_ai_recs) else stringResource(R.string.no_listings_found),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateSteelBlue
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { viewModel.retry() }) {
                                Text("Retry", color = JewelCyan)
                            }
                        }
                    }
                }
            } else {
                items(activeListings) { listing ->
                    ListingCard(
                        listing = listing,
                        onClick = { onListingClick(listing.id) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun PillarFilterChip(
    title: String,
    isSelected: Boolean,
    color: androidx.compose.ui.graphics.Color = JewelCyan,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) color else SurfaceWhite)
            .border(
                1.dp,
                if (isSelected) color else WarmTaupe.copy(alpha = 0.5f),
                RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            color = if (isSelected) SurfaceWhite else DeepCharcoal,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.sp
        )
    }
}
