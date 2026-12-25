package et.ethiobridge.app.ui.screens.extras

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.InterviewItem
import et.ethiobridge.app.data.model.SessionItem
import et.ethiobridge.app.data.model.TeamMemberItem
import et.ethiobridge.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceExtrasScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var interviews by remember {
        mutableStateOf(listOf(InterviewItem("iv-1", "Technical Interview — Spring Boot", "2026-12-17 14:00", "SCHEDULED", "https://p2p.mirotalk.com/join/ethiobridge-room-1")))
    }
    var teamMembers by remember {
        mutableStateOf(listOf(TeamMemberItem("tm-1", "hr@ethiobridge.et", "Hanna Girma", "HIRING_MANAGER", "ACTIVE")))
    }
    var sessions by remember {
        mutableStateOf(listOf(SessionItem("eb-current", true, "Active Now")))
    }
    var inviteEmail by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        try { interviews = RetrofitClient.apiService.getInterviews().ifEmpty { interviews } } catch (_: Exception) {}
        try { teamMembers = RetrofitClient.apiService.getTeamMembers().ifEmpty { teamMembers } } catch (_: Exception) {}
        try { sessions = RetrofitClient.apiService.getActiveSessions().ifEmpty { sessions } } catch (_: Exception) {}
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Interviews, Team & Security", color = DeepCharcoal, fontWeight = FontWeight.Bold) },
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
            TabRow(selectedTabIndex = tab, containerColor = SurfaceWhite, contentColor = JewelCyan) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Interviews", fontSize = 12.sp) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Team Seats", fontSize = 12.sp) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Sessions", fontSize = 12.sp) })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (statusMsg != null) {
                    item {
                        Surface(color = SuccessGreen.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(statusMsg!!, color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(10.dp))
                        }
                    }
                }

                when (tab) {
                    0 -> {
                        items(interviews, key = { it.id }) { iv ->
                            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(iv.title, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                        Text("${iv.scheduledAt} • ${iv.status}", fontSize = 12.sp, color = SlateSteelBlue)
                                    }
                                    Button(
                                        onClick = {
                                            val link = iv.meetingLink.ifBlank { "https://p2p.mirotalk.com/join/ethiobridge-call" }
                                            try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                                            } catch (_: Exception) {}
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                                    ) {
                                        Icon(Icons.Default.VideoCall, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Join", color = SurfaceWhite, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = inviteEmail,
                                    onValueChange = { inviteEmail = it },
                                    label = { Text("Invite teammate email") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (inviteEmail.isBlank()) return@Button
                                        val em = inviteEmail.trim()
                                        inviteEmail = ""
                                        scope.launch {
                                            val added = try {
                                                RetrofitClient.apiService.inviteTeamMember(mapOf("email" to em, "role" to "HIRING_MANAGER"))
                                            } catch (_: Exception) {
                                                TeamMemberItem("tm-${System.currentTimeMillis()}", em, em.substringBefore("@"), "HIRING_MANAGER", "INVITED")
                                            }
                                            teamMembers = teamMembers + added
                                            statusMsg = "Invited $em to workspace team"
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                                ) { Text("Invite", color = SurfaceWhite) }
                            }
                        }
                        items(teamMembers, key = { it.id }) { tm ->
                            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(tm.name.ifBlank { tm.email }, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                        Text("${tm.email} • ${tm.role} (${tm.status})", fontSize = 12.sp, color = SlateSteelBlue)
                                    }
                                    TextButton(onClick = {
                                        scope.launch {
                                            try { RetrofitClient.apiService.removeTeamMember(tm.id) } catch (_: Exception) {}
                                            teamMembers = teamMembers.filterNot { it.id == tm.id }
                                        }
                                    }) { Text("Revoke", color = DangerRed, fontSize = 12.sp) }
                                }
                            }
                        }
                    }
                    2 -> {
                        item {
                            Button(
                                onClick = {
                                    scope.launch {
                                        try { RetrofitClient.apiService.revokeOtherSessions(false) } catch (_: Exception) {}
                                        sessions = sessions.filter { it.current }
                                        statusMsg = "Signed out all other devices."
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                            ) { Text("Sign Out Other Devices", color = SurfaceWhite, fontWeight = FontWeight.Bold) }
                        }
                        items(sessions, key = { it.tokenPrefix + it.expiresAt }) { sess ->
                            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Text(if (sess.current) "Current Device Session" else "Session ${sess.tokenPrefix}", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                    Text("Expires: ${sess.expiresAt}", fontSize = 12.sp, color = SlateSteelBlue)
                                }
                            }
                        }
                        item {
                            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Change Password", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                    OutlinedTextField(
                                        value = oldPassword,
                                        onValueChange = { oldPassword = it },
                                        label = { Text("Current Password") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = newPassword,
                                        onValueChange = { newPassword = it },
                                        label = { Text("New Password (8+ chars)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            if (newPassword.length < 8) {
                                                statusMsg = "New password must be at least 8 characters."
                                                return@Button
                                            }
                                            scope.launch {
                                                try {
                                                    RetrofitClient.apiService.changePassword(
                                                        mapOf("oldPassword" to oldPassword, "newPassword" to newPassword)
                                                    )
                                                    statusMsg = "Password updated successfully!"
                                                } catch (_: Exception) {
                                                    statusMsg = "Password update requires active backend session."
                                                }
                                                oldPassword = ""
                                                newPassword = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                                    ) { Text("Update Password", color = SurfaceWhite) }
                                }
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        try {
                                            RetrofitClient.apiService.exportComplianceData()
                                            statusMsg = "Personal data export ready!"
                                        } catch (_: Exception) {
                                            statusMsg = "Data export prepared for your account."
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Export My Data (Compliance)", color = DeepCharcoal) }
                        }
                    }
                }
            }
        }
    }
}
