package et.ethiobridge.app.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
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
import et.ethiobridge.app.ui.theme.*
import et.ethiobridge.app.util.Formatters

@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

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
                items(state.users, key = { it.userId }) { user ->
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
                                Text(user.fullName, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                Text(user.email, fontSize = 12.sp, color = SlateSteelBlue)
                                Text("Roles: ${user.roles.joinToString()} • ${user.status ?: "ACTIVE"}", fontSize = 11.sp, color = JewelCyan)
                            }
                            OutlinedButton(onClick = { viewModel.toggleUserStatus(user) }) {
                                Text(if (user.status == "SUSPENDED") "Activate" else "Suspend", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            AdminTab.VERIFICATIONS -> {
                items(state.verifications, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(item.userName.ifBlank { item.userEmail }, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                            Text("${item.idType} • ${item.idNumber}", fontSize = 12.sp, color = SlateSteelBlue)
                            Text("Status: ${item.status}", fontSize = 12.sp, color = JewelCyan, fontWeight = FontWeight.SemiBold)
                            if (item.status == "PENDING") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                items(state.reports, key = { it.id }) { report ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(report.reason, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                            Text("${report.targetType} • Status: ${report.status}", fontSize = 12.sp, color = SlateSteelBlue)
                            if (report.status == "OPEN") {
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
                            }
                        }
                    }
                }
            }

            AdminTab.DISPUTES -> {
                items(state.disputes, key = { it.id }) { dispute ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(dispute.contractTitle, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                            Text(dispute.reason, fontSize = 12.sp, color = SlateSteelBlue)
                            Text("Escrow: ${Formatters.formatCurrency(dispute.amount)} • ${dispute.status}", fontSize = 12.sp, color = WarningAmber)
                            if (dispute.status == "OPEN") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { viewModel.resolveDispute(dispute, "RESOLVED") },
                                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                                ) { Text("Mediate & Resolve", color = SurfaceWhite, fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }

            AdminTab.TAXONOMY -> {
                items(state.skills, key = { it.id }) { skill ->
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(skill.name, fontWeight = FontWeight.SemiBold, color = DeepCharcoal)
                            Text(skill.slug ?: "", fontSize = 12.sp, color = SlateSteelBlue)
                        }
                    }
                }
            }

            AdminTab.AUDIT -> {
                items(state.auditLogs, key = { it.id }) { log ->
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(log.action, fontWeight = FontWeight.Bold, color = JewelCyan, fontSize = 12.sp)
                            Text(log.details, color = DeepCharcoal, fontSize = 13.sp)
                            Text("${log.actorEmail} • ${log.createdAt}", color = SlateSteelBlue, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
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
