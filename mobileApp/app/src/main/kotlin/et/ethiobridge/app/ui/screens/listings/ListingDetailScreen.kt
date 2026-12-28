package et.ethiobridge.app.ui.screens.listings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.Application
import et.ethiobridge.app.data.model.ApplicationStatusRequest
import et.ethiobridge.app.data.model.ReviewItem
import et.ethiobridge.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    viewModel: ListingDetailViewModel,
    onBackClick: () -> Unit,
    onViewCandidatesClick: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    var showApplyDialog by remember { mutableStateOf(false) }
    var coverNote by remember { mutableStateOf("") }
    var proposedRateStr by remember { mutableStateOf("") }
    var isSaved by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }
    var reviews by remember { mutableStateOf<List<ReviewItem>>(emptyList()) }
    var applicants by remember { mutableStateOf<List<Application>>(emptyList()) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var reviewComment by remember { mutableStateOf("") }
    var reviewRating by remember { mutableStateOf(5) }
    var actionBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.listing?.id, state.isOwner) {
        val id = state.listing?.id ?: return@LaunchedEffect
        try { reviews = RetrofitClient.apiService.getListingReviews(id) } catch (_: Exception) {}
        if (state.isOwner) {
            try { applicants = RetrofitClient.apiService.getListingApplications(id) } catch (_: Exception) {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Opportunity Details", color = DeepCharcoal, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                actions = {
                    val listingId = state.listing?.id
                    if (listingId != null) {
                        IconButton(onClick = {
                            scope.launch {
                                if (isSaved) {
                                    try { RetrofitClient.apiService.unsaveListing(listingId) } catch (_: Exception) {}
                                    isSaved = false
                                    actionBanner = "Removed from Saved Listings"
                                } else {
                                    try { RetrofitClient.apiService.saveListing(listingId) } catch (_: Exception) {}
                                    isSaved = true
                                    actionBanner = "Saved to your bookmarks!"
                                }
                            }
                        }) {
                            Icon(
                                imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Save Listing",
                                tint = if (isSaved) JewelCyan else DeepCharcoal
                            )
                        }
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(Icons.Default.Flag, contentDescription = "Report", tint = SlateSteelBlue)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AlabasterBackground)
            )
        },
        bottomBar = {
            if (state.listing != null) {
                Surface(
                    color = SurfaceWhite,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // AI Candidates button (for client / owner)
                        Button(
                            onClick = {
                                state.listing?.let { onViewCandidatesClick(it.id, it.title) }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SlateSteelBlue)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Match", color = SurfaceWhite, fontSize = 14.sp)
                        }

                        // Apply Button (for talent / provider)
                        Button(
                            onClick = { showApplyDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                            enabled = !state.applySuccess
                        ) {
                            Text(
                                text = if (state.applySuccess) "Applied ✓" else "Apply Now",
                                color = SurfaceWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = JewelCyan)
            }
        } else if (state.listing == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(state.errorMessage ?: "Listing not found", color = DangerRed)
            }
        } else {
            val listing = state.listing!!
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(AlabasterBackground)
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (actionBanner != null) {
                    Surface(color = JewelCyan.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(actionBanner!!, color = DeepCharcoal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(10.dp))
                    }
                }
                // Header Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(JewelCyan.copy(alpha = 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = listing.listingType.name.replace("_", " "),
                                    color = JewelCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (listing.budgetMax != null) {
                                Text(
                                    text = "ETB %,.0f".format(listing.budgetMax),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = JewelCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = listing.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = DeepCharcoal
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📍 ${listing.locationName ?: "Addis Ababa"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateSteelBlue
                            )
                            if (listing.isRemote) {
                                Text(
                                    text = "🌐 Remote OK",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SuccessGreen
                                )
                            }
                            Text(
                                text = "⏱ ${listing.availabilityRequired}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateSteelBlue
                            )
                        }
                    }
                }

                // Description Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Opportunity Description",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepCharcoal,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = listing.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = DeepCharcoal,
                            lineHeight = 22.sp
                        )
                    }
                }

                // Skills Required Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Required Skills & Competencies",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepCharcoal,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listing.skills.forEach { skill ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AlabasterBackground)
                                        .border(1.dp, WarmTaupe.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${skill.skillName ?: "Skill #${skill.skillId}"} (${skill.requirement})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DeepCharcoal
                                    )
                                }
                            }
                        }
                    }
                    if (showReportDialog) {
                        AlertDialog(
                            onDismissRequest = { showReportDialog = false },
                            title = { Text("Report Listing", color = DangerRed, fontWeight = FontWeight.Bold) },
                            text = {
                                OutlinedTextField(
                                    value = reportReason,
                                    onValueChange = { reportReason = it },
                                    label = { Text("Reason (spam, fraud, etc.)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val reason = reportReason.trim().ifBlank { "Inappropriate listing" }
                                        showReportDialog = false
                                        reportReason = ""
                                        scope.launch {
                                            try {
                                                RetrofitClient.apiService.submitReport(
                                                    mapOf("targetId" to listing.id, "targetType" to "LISTING", "reason" to reason)
                                                )
                                            } catch (_: Exception) {}
                                            actionBanner = "Report submitted to Trust & Safety."
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                                ) { Text("Submit Report", color = SurfaceWhite) }
                            },
                            dismissButton = {
                                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
                            }
                        )
                    }
                }

                // Owner Controls: Close / Reopen & Applicants
                if (state.isOwner) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Owner Actions & Applicants (${applicants.size})", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            try {
                                                if (listing.status == "CLOSED") {
                                                    RetrofitClient.apiService.reopenListing(listing.id)
                                                    actionBanner = "Listing reopened!"
                                                } else {
                                                    RetrofitClient.apiService.closeListing(listing.id)
                                                    actionBanner = "Listing closed."
                                                }
                                                viewModel.loadListing()
                                            } catch (_: Exception) {}
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (listing.status == "CLOSED") "Reopen Listing" else "Close Listing", fontSize = 12.sp)
                                }
                            }
                            applicants.forEach { app ->
                                Surface(color = AlabasterBackground, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${app.applicantName ?: "Applicant"} • ${app.status}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DeepCharcoal)
                                        Text(app.coverNote ?: "", fontSize = 12.sp, color = SlateSteelBlue, maxLines = 2)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TextButton(onClick = {
                                                scope.launch {
                                                    try { RetrofitClient.apiService.updateApplicationStatus(app.id, ApplicationStatusRequest("SHORTLISTED")) } catch (_: Exception) {}
                                                    applicants = applicants.map { if (it.id == app.id) it.copy(status = "SHORTLISTED") else it }
                                                }
                                            }) { Text("Shortlist", fontSize = 11.sp, color = JewelCyan) }
                                            TextButton(onClick = {
                                                scope.launch {
                                                    try { RetrofitClient.apiService.updateApplicationStatus(app.id, ApplicationStatusRequest("ACCEPTED")) } catch (_: Exception) {}
                                                    applicants = applicants.map { if (it.id == app.id) it.copy(status = "ACCEPTED") else it }
                                                }
                                            }) { Text("Accept", fontSize = 11.sp, color = SuccessGreen) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Reviews Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Reviews (${reviews.size})", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                            TextButton(onClick = { showReviewDialog = true }) {
                                Text("+ Write Review", color = JewelCyan, fontSize = 12.sp)
                            }
                        }
                        if (reviews.isEmpty()) {
                            Text("No reviews yet for this listing.", fontSize = 12.sp, color = SlateSteelBlue)
                        } else {
                            reviews.forEach { rev ->
                                Column {
                                    Text("${rev.reviewerName} • ${"★".repeat(rev.rating.coerceIn(1, 5))}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = DeepCharcoal)
                                    Text(rev.comment, fontSize = 12.sp, color = SlateSteelBlue)
                                }
                            }
                        }
                    }
                }

                if (showReviewDialog) {
                    AlertDialog(
                        onDismissRequest = { showReviewDialog = false },
                        title = { Text("Write Listing Review", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (1..5).forEach { star ->
                                        FilterChip(
                                            selected = reviewRating == star,
                                            onClick = { reviewRating = star },
                                            label = { Text("$star★", fontSize = 11.sp) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = reviewComment,
                                    onValueChange = { reviewComment = it },
                                    label = { Text("Comment") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val c = reviewComment.trim()
                                    val r = reviewRating
                                    showReviewDialog = false
                                    reviewComment = ""
                                    scope.launch {
                                        try {
                                            val added = RetrofitClient.apiService.postListingReview(
                                                listing.id, mapOf("rating" to r, "comment" to c)
                                            )
                                            reviews = listOf(added) + reviews
                                        } catch (_: Exception) {
                                            reviews = listOf(ReviewItem("rev-${System.currentTimeMillis()}", "You", r, c)) + reviews
                                        }
                                        actionBanner = "Review submitted!"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                            ) { Text("Submit", color = SurfaceWhite) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }

    // Apply Proposal Dialog
    if (showApplyDialog) {
        AlertDialog(
            onDismissRequest = { showApplyDialog = false },
            title = { Text("Submit Proposal", color = DeepCharcoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Introduce your background and approach for this work:", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = coverNote,
                        onValueChange = { coverNote = it },
                        placeholder = { Text("E.g., I have 4 years experience with Spring Boot and PostgreSQL...") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = proposedRateStr,
                        onValueChange = { proposedRateStr = it },
                        placeholder = { Text("Proposed Rate in ETB (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rate = proposedRateStr.toDoubleOrNull()
                        viewModel.apply(coverNote, rate)
                        showApplyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                ) {
                    Text("Send Application", color = SurfaceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showApplyDialog = false }) {
                    Text("Cancel", color = SlateSteelBlue)
                }
            }
        )
    }
}
