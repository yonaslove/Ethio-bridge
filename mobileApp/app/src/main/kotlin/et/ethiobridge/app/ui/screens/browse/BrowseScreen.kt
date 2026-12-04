package et.ethiobridge.app.ui.screens.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.R
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.ui.components.ListingCard
import et.ethiobridge.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    viewModel: BrowseViewModel,
    onListingClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterBackground)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Search Bar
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

        // 3 Pillar Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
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

        // Remote filter toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Checkbox(
                checked = state.isRemoteOnly,
                onCheckedChange = { viewModel.toggleRemoteOnly() },
                colors = CheckboxDefaults.colors(checkedColor = JewelCyan)
            )
            Text(
                text = "Remote-friendly only",
                style = MaterialTheme.typography.bodyMedium,
                color = DeepCharcoal
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Results List
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = JewelCyan)
            }
        } else if (state.listings.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No listings match your criteria.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateSteelBlue
                    )
                    if (state.errorMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { viewModel.retry() }) {
                            Text("Retry", color = JewelCyan)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
}

@Composable
private fun BrowsePillarChip(
    title: String,
    isSelected: Boolean,
    color: Color = JewelCyan,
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
