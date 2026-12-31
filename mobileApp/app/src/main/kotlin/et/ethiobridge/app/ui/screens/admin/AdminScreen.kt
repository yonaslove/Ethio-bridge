package et.ethiobridge.app.ui.screens.admin

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.R
import et.ethiobridge.app.ui.theme.*
import et.ethiobridge.app.util.Formatters

@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var evidenceUrlToView by remember { mutableStateOf<String?>(null) }
    var arbitrationDispute by remember { mutableStateOf<et.ethiobridge.app.data.model.AdminDisputeItem?>(null) }
    var arbitrationAction by remember { mutableStateOf("RELEASE_PROVIDER") }
    var arbitrationNotes by remember { mutableStateOf("") }
    var newSkillName by remember { mutableStateOf("") }
    var newSkillCategory by remember { mutableStateOf("Technology") }

    LaunchedEffect(Unit) {
        et.ethiobridge.app.ui.navigation.AppNavDeepLink.adminTab?.let { target ->
            viewModel.selectTab(target)
            et.ethiobridge.app.ui.navigation.AppNavDeepLink.adminTab = null
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header matching EthioBridge Governance Console
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = JewelCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.platform_administration),
                        color = JewelCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = { viewModel.loadAll() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = DeepCharcoal)
                }
            }
            Text(
                text = stringResource(R.string.admin_console_title),
                style = MaterialTheme.typography.headlineSmall,
                color = DeepCharcoal,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.admin_console_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = SlateSteelBlue
            )
        }

        // Module Tabs (Financial, User Accounts, ID Verifications, Trust & Reports, etc.)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdminTab.entries) { tab ->
                    val selected = state.selectedTab == tab
                    val badgeCount = when (tab) {
                        AdminTab.USERS -> state.users.size
                        AdminTab.REPORTS -> state.reports.count { it.status == "OPEN" }
                        AdminTab.VERIFICATIONS -> state.verifications.count { it.status == "PENDING" }
                        else -> 0
                    }
                    val title = if (badgeCount > 0) "${tab.label} ($badgeCount)" else tab.label
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) JewelCyan.copy(alpha = 0.15f) else SurfaceWhite)
                            .border(
                                width = 1.dp,
                                color = if (selected) JewelCyan else WarmTaupe.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { viewModel.selectTab(tab) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) JewelCyan else DeepCharcoal
                        )
                    }
                }
            }
        }

        if (state.actionMessage != null) {
            item {
                Surface(
                    color = SuccessGreen.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.actionMessage!!,
                        color = SuccessGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        when (state.selectedTab) {
            AdminTab.FINANCIAL -> {
                item {
                    Text(
                        text = stringResource(R.string.platform_revenue_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepCharcoal,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    RevenueCard("TOTAL PLATFORM REVENUE", Formatters.formatCurrency(state.stats.totalRevenue), "100% Platform Net Take", JewelCyan)
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.weight(1f)) {
                            RevenueCard("10% ESCROW COMMISSIONS", Formatters.formatCurrency(state.stats.escrowCommissions), "Completed Contract Take Rate", SuccessGreen)
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            RevenueCard("CONNECTS TOKEN SALES", Formatters.formatCurrency(state.stats.connectsSales), "Telebirr Proposal Tokens", JewelCyan)
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.weight(1f)) {
                            RevenueCard("FEATURED LISTING FEES", Formatters.formatCurrency(state.stats.featuredFees), "500 ETB / 14-Day Pins", WarningAmber)
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            RevenueCard("PRO SUBSCRIPTIONS", Formatters.formatCurrency(state.stats.proSubscriptions), "299 ETB / Month Memberships", PillarFreelanceColor)
                        }
                    }
                }
            }

            AdminTab.USERS -> {
                itemsIndexed(state.users) { _, user ->
                    val safeName = (user.fullName as String?).orEmpty().ifBlank { "User" }
                    val safeEmail = (user.email as String?).orEmpty()
                    val safeRoles = (user.roles as List<String>?).orEmpty().joinToString().ifBlank { "MEMBER" }
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(safeName, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                Text(safeEmail, fontSize = 12.sp, color = SlateSteelBlue)
                                Text("Roles: $safeRoles • ${user.status ?: "ACTIVE"}", fontSize = 11.sp, color = JewelCyan)
                            }
                            OutlinedButton(onClick = { viewModel.toggleUserStatus(user) }) {
                                Text(if (user.status == "SUSPENDED") "Activate" else "Suspend", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            AdminTab.VERIFICATIONS -> {
                itemsIndexed(state.verifications) { _, item ->
                    val safeName = (item.userName as String?).orEmpty().ifBlank { (item.userEmail as String?).orEmpty() }.ifBlank { "Applicant" }
                    val safeIdType = (item.idType as String?).orEmpty().ifBlank { "FAYDA_NATIONAL_ID" }
                    val safeIdNumber = (item.idNumber as String?).orEmpty()
                    val safeStatus = (item.status as String?).orEmpty().ifBlank { "PENDING" }
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(safeName, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                            Text("$safeIdType • $safeIdNumber", fontSize = 12.sp, color = SlateSteelBlue)
                            Text("Status: $safeStatus", fontSize = 12.sp, color = JewelCyan, fontWeight = FontWeight.SemiBold)
                            if (safeStatus == "PENDING") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { viewModel.analyzeVerificationWithAi(item) }) {
                                        Text("AI Analyze", color = JewelCyan, fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { viewModel.decideVerification(item, "APPROVED") },
                                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                    ) { Text("Approve", color = SurfaceWhite, fontSize = 12.sp) }
                                    OutlinedButton(onClick = { viewModel.decideVerification(item, "REJECTED") }) {
                                        Text("Reject", color = DangerRed, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.REPORTS -> {
                itemsIndexed(state.reports) { _, report ->
                    val safeReason = (report.reason as String?).orEmpty().ifBlank { "Report" }
                    val safeTarget = (report.targetType as String?).orEmpty().ifBlank { "LISTING" }
                    val safeStatus = (report.status as String?).orEmpty().ifBlank { "OPEN" }
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(safeReason, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                            Text("$safeTarget • Status: $safeStatus", fontSize = 12.sp, color = SlateSteelBlue)
                            if (safeStatus == "OPEN" || safeStatus == "PENDING") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.resolveReport(report, "RESOLVED") },
                                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                                    ) { Text("Resolve", color = SurfaceWhite, fontSize = 12.sp) }
                                    OutlinedButton(onClick = { viewModel.resolveReport(report, "DISMISSED") }) {
                                        Text("Dismiss", fontSize = 12.sp)
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = { viewModel.resolveReport(report, "PENDING") }) {
                                    Text("Reopen Report", fontSize = 11.sp, color = DeepCharcoal)
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.DISPUTES -> {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Escrow & Milestone Dispute Mediation",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = DeepCharcoal
                                )
                                Text(
                                    "Arbitrate contested milestone deliverables between seekers and providers.",
                                    fontSize = 12.sp,
                                    color = SlateSteelBlue
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.loadAll() },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = DeepCharcoal)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Refresh", fontSize = 11.sp, color = DeepCharcoal)
                            }
                        }
                    }
                }

                itemsIndexed(state.disputes) { _, dispute ->
                    val safeStatus = (dispute.status as String?).orEmpty().ifBlank { "OPEN" }
                    val safeReason = (dispute.reason as String?).orEmpty().ifBlank { "Dispute" }
                    val safeId = (dispute.id as String?).orEmpty()
                    val safeContractId = (dispute.contractId as String?).orEmpty()
                    val safeContractTitle = (dispute.contractTitle as String?).orEmpty()
                    val isResolved = safeStatus.startsWith("RESOLVED", ignoreCase = true) ||
                        safeStatus.equals("SETTLED", ignoreCase = true)
                    val statusColor = when {
                        isResolved -> DangerRed
                        safeStatus.equals("UNDER_REVIEW", ignoreCase = true) -> WarningAmber
                        else -> JewelCyan
                    }
                    val detailsText = (dispute.details as String?).orEmpty().ifBlank { "—" }
                    val evidenceUrl = (dispute.evidenceFileUrls as String?).orEmpty()

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = safeReason,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = DeepCharcoal,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = statusColor.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = safeStatus,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Dispute ID: $safeId",
                                fontSize = 11.sp,
                                color = SlateSteelBlue
                            )
                            Text(
                                text = "Contract ID: ${safeContractId.ifBlank { safeContractTitle }}",
                                fontSize = 11.sp,
                                color = SlateSteelBlue
                            )
                            Text(
                                text = "Claim Details: $detailsText",
                                fontSize = 12.sp,
                                color = DeepCharcoal
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Supporting Evidence:", fontSize = 11.sp, color = SlateSteelBlue)
                                if (evidenceUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { evidenceUrlToView = evidenceUrl },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(13.dp), tint = WarningAmber)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("View Evidence", fontSize = 11.sp, color = DeepCharcoal)
                                    }
                                } else {
                                    Text("None", fontSize = 11.sp, color = SlateSteelBlue)
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            if (!isResolved) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            arbitrationDispute = dispute
                                            arbitrationAction = "RELEASE_PROVIDER"
                                            arbitrationNotes = "Mediation decision: Release Escrow to Provider"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Release to Provider", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            arbitrationDispute = dispute
                                            arbitrationAction = "REFUND_SEEKER"
                                            arbitrationNotes = "Mediation decision: Refund Escrow to Seeker"
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Refund Seeker", color = DangerRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            } else {
                                val decisionText = (dispute.adminResolution as String?).orEmpty().ifBlank { "Settled" }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = decisionText,
                                        fontSize = 11.sp,
                                        color = SlateSteelBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.resolveDispute(
                                                dispute,
                                                "UNDER_REVIEW",
                                                "Mediation decision reversed by administrator; reopened for active review.",
                                                "REOPEN"
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(13.dp), tint = DeepCharcoal)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reverse / Reopen", fontSize = 11.sp, color = DeepCharcoal)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.TAXONOMY -> {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Skill Taxonomy Catalog", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newSkillName,
                                    onValueChange = { newSkillName = it },
                                    placeholder = { Text("New skill name (e.g. Flutter)", fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        viewModel.createAdminSkill(newSkillName, newSkillCategory)
                                        newSkillName = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("+ Add", color = Color.White, fontSize = 12.sp)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Technology", "Trades", "Languages", "Design").forEach { cat ->
                                    FilterChip(
                                        selected = newSkillCategory == cat,
                                        onClick = { newSkillCategory = cat },
                                        label = { Text(cat, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
                itemsIndexed(state.skills) { _, skill ->
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text((skill.name as String?).orEmpty(), fontWeight = FontWeight.SemiBold, color = DeepCharcoal)
                                Text(skill.slug ?: "", fontSize = 11.sp, color = SlateSteelBlue)
                            }
                            TextButton(onClick = { viewModel.deprecateAdminSkill(skill) }) {
                                Text("Remove", color = DangerRed, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            AdminTab.AUDIT -> {
                itemsIndexed(state.auditLogs) { _, log ->
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text((log.action as String?).orEmpty(), fontWeight = FontWeight.Bold, color = JewelCyan, fontSize = 12.sp)
                            Text((log.details as String?).orEmpty(), color = DeepCharcoal, fontSize = 13.sp)
                            Text("${(log.actorEmail as String?).orEmpty()} • ${(log.createdAt as String?).orEmpty()}", color = SlateSteelBlue, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    evidenceUrlToView?.let { url ->
        AlertDialog(
            onDismissRequest = { evidenceUrlToView = null },
            title = { Text("Supporting Evidence", fontWeight = FontWeight.Bold, color = DeepCharcoal) },
            text = {
                Text(
                    text = "Evidence file:\n$url",
                    fontSize = 13.sp,
                    color = SlateSteelBlue
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            val fullUrl = if (url.startsWith("http")) url
                            else "https://ethiobridge-backend-rack.onrender.com${if (url.startsWith("/")) url else "/$url"}"
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fullUrl))
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                        evidenceUrlToView = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                ) {
                    Text("Open Evidence")
                }
            },
            dismissButton = {
                TextButton(onClick = { evidenceUrlToView = null }) {
                    Text("Close")
                }
            }
        )
    }

    arbitrationDispute?.let { d ->
        AlertDialog(
            onDismissRequest = { arbitrationDispute = null },
            title = { Text("Escrow Dispute Arbitration", fontWeight = FontWeight.Bold, color = DeepCharcoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Contract: ${(d.contractId as String?).orEmpty()}", fontSize = 12.sp, color = SlateSteelBlue)
                    Text("Reason: ${(d.reason as String?).orEmpty()}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DeepCharcoal)
                    Text(
                        text = if (arbitrationAction == "RELEASE_PROVIDER") {
                            "Release 100% of milestone escrow funds to the provider."
                        } else {
                            "Refund 100% of milestone escrow funds back to the seeker."
                        },
                        fontSize = 12.sp,
                        color = SlateSteelBlue
                    )
                    OutlinedTextField(
                        value = arbitrationNotes,
                        onValueChange = { arbitrationNotes = it },
                        label = { Text("Arbitration Notes", fontSize = 12.sp) },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val notes = arbitrationNotes.ifBlank {
                            if (arbitrationAction == "RELEASE_PROVIDER") "Mediation decision: Release Escrow to Provider"
                            else "Mediation decision: Refund Escrow to Seeker"
                        }
                        viewModel.resolveDispute(d, "RESOLVED", notes, arbitrationAction)
                        arbitrationDispute = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (arbitrationAction == "RELEASE_PROVIDER") JewelCyan else DangerRed
                    )
                ) {
                    Text(
                        if (arbitrationAction == "RELEASE_PROVIDER") "Confirm Release" else "Confirm Refund",
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { arbitrationDispute = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RevenueCard(
    label: String,
    amount: String,
    subtitle: String,
    accentColor: Color
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = SlateSteelBlue)
            Spacer(modifier = Modifier.height(4.dp))
            Text(amount, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accentColor)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = SlateSteelBlue)
        }
    }
}
