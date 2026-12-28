package et.ethiobridge.app.ui.screens.messages

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.MessageThread
import et.ethiobridge.app.data.model.TranslateRequest
import et.ethiobridge.app.ui.theme.*
import et.ethiobridge.app.util.LocaleManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vm: MessagesViewModel = viewModel()
    val state by vm.uiState.collectAsState()
    var chatInput by remember { mutableStateOf("") }
    var searchThreadsQuery by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val targetLang by LocaleManager.currentLanguage.collectAsState()
    val translatedMap = remember { mutableStateMapOf<String, String>() }

    var showOfferDialog by remember { mutableStateOf(false) }
    var offerTitle by remember { mutableStateOf("") }
    var offerAmount by remember { mutableStateOf("") }
    var offerTerms by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }
    var chatBanner by remember { mutableStateOf<String?>(null) }

    if (state.activeThread != null) {
        val thread = state.activeThread!!
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(AlabasterBackground)
        ) {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(thread.participantName, color = DeepCharcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.Verified, contentDescription = "Verified", tint = JewelCyan, modifier = Modifier.size(15.dp))
                        }
                        Text(thread.participantRole.ifBlank { "Verified Ethiopian Talent" }, color = SlateSteelBlue, fontSize = 11.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { vm.closeThread() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                actions = {
                    IconButton(onClick = { showReportDialog = true }) {
                        Icon(Icons.Default.Flag, contentDescription = "Report User", tint = DangerRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )

            // Quick Action Bar matching web /messages: Video Interview & Send Job Offer
            Surface(color = SurfaceWhite, shadowElevation = 1.dp) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Button(
                            onClick = {
                                val roomUrl = "https://p2p.mirotalk.com/join/ethiobridge-${thread.id.take(8)}"
                                scope.launch {
                                    try {
                                        RetrofitClient.apiService.sendCallSignal(
                                            thread.id,
                                            mapOf("signalType" to "CALL_RINGING", "roomUrl" to roomUrl)
                                        )
                                    } catch (_: Exception) {}
                                    vm.sendMessage(thread.id, "[Video Interview Room] Live 1-on-1 Video Interview started: $roomUrl")
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(roomUrl)))
                                    } catch (_: Exception) {}
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.VideoCall, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Video Interview", color = SurfaceWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    item {
                        Button(
                            onClick = { showOfferDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send Job Offer / Contract", color = SurfaceWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (chatBanner != null) {
                Surface(color = SuccessGreen.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Text(chatBanner!!, color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(8.dp))
                }
            }

            if (state.isLoadingMessages) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = JewelCyan)
                }
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(state.messages.size) {
                    if (state.messages.isNotEmpty()) {
                        listState.animateScrollToItem(state.messages.size - 1)
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.messages) { msg ->
                        val isVideoCard = msg.content.contains("[Video Interview Room]") || msg.content.contains("mirotalk.com")
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (msg.isFromMe) Alignment.End else Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (msg.isFromMe) JewelCyan else SurfaceWhite)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (isVideoCard) {
                                        Surface(
                                            color = Color(0xFF0F172A),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                    Text("Live 1-on-1 Video Interview", color = SurfaceWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    Text("• READY", color = SuccessGreen, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                                }
                                                Button(
                                                    onClick = {
                                                        val url = Regex("https://\\S+").find(msg.content)?.value
                                                            ?: "https://p2p.mirotalk.com/join/ethiobridge-${thread.id.take(8)}"
                                                        try {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                        } catch (_: Exception) {}
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Icon(Icons.Default.VideoCall, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Enter Video Interview Room", color = SurfaceWhite, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = msg.content,
                                            color = if (msg.isFromMe) SurfaceWhite else DeepCharcoal,
                                            fontSize = 13.sp
                                        )
                                    }
                                    val translated = translatedMap[msg.id]
                                    if (translated != null) {
                                        Text(
                                            text = "🌐 $translated",
                                            color = if (msg.isFromMe) SurfaceWhite.copy(alpha = 0.9f) else JewelCyan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            if (!msg.isFromMe && !isVideoCard && !translatedMap.containsKey(msg.id)) {
                                Text(
                                    text = "🌐 Translate",
                                    fontSize = 11.sp,
                                    color = SlateSteelBlue,
                                    modifier = Modifier
                                        .padding(top = 2.dp, start = 4.dp)
                                        .clickable {
                                            scope.launch {
                                                try {
                                                    val res = RetrofitClient.apiService.translateMessage(
                                                        TranslateRequest(msg.content, targetLang)
                                                    )
                                                    if (res.translatedText.isNotBlank()) {
                                                        translatedMap[msg.id] = res.translatedText
                                                    }
                                                } catch (_: Exception) {
                                                    translatedMap[msg.id] = "[Translation requires online server]"
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }

            Surface(color = SurfaceWhite, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        placeholder = { Text("Type a secure message in English or Amharic...", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            vm.sendMessage(thread.id, chatInput)
                            chatInput = ""
                        },
                        enabled = chatInput.isNotBlank() && !state.isSending
                    ) {
                        if (state.isSending) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = JewelCyan)
                        } else {
                            Icon(Icons.Default.Send, contentDescription = "Send", tint = JewelCyan)
                        }
                    }
                }
            }
        }

        if (showOfferDialog) {
            AlertDialog(
                onDismissRequest = { showOfferDialog = false },
                title = { Text("Send Job Offer / Contract", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = offerTitle, onValueChange = { offerTitle = it }, label = { Text("Contract Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = offerAmount, onValueChange = { offerAmount = it }, label = { Text("Amount (ETB)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = offerTerms, onValueChange = { offerTerms = it }, label = { Text("Deliverables & Terms") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val titleVal = offerTitle.trim().ifBlank { "Direct Contract Offer" }
                            val amtVal = offerAmount.toDoubleOrNull() ?: 5000.0
                            val termsVal = offerTerms.trim()
                            showOfferDialog = false
                            offerTitle = ""; offerAmount = ""; offerTerms = ""
                            scope.launch {
                                try {
                                    RetrofitClient.apiService.createOfferInThread(
                                        thread.id,
                                        mapOf("title" to titleVal, "totalAmount" to amtVal, "terms" to termsVal)
                                    )
                                } catch (_: Exception) {}
                                vm.sendMessage(thread.id, "📄 Contract Offer Sent: $titleVal — ETB %,.0f".format(amtVal))
                                chatBanner = "Offer sent in chat!"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                    ) { Text("Send Offer", color = SurfaceWhite) }
                },
                dismissButton = { TextButton(onClick = { showOfferDialog = false }) { Text("Cancel") } }
            )
        }

        if (showReportDialog) {
            AlertDialog(
                onDismissRequest = { showReportDialog = false },
                title = { Text("Report User", color = DangerRed, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(value = reportReason, onValueChange = { reportReason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val reasonVal = reportReason.trim().ifBlank { "Inappropriate behavior" }
                            showReportDialog = false
                            reportReason = ""
                            scope.launch {
                                try {
                                    RetrofitClient.apiService.submitReport(mapOf("targetId" to thread.id, "targetType" to "USER", "reason" to reasonVal))
                                } catch (_: Exception) {}
                                chatBanner = "Report submitted to Trust & Safety."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                    ) { Text("Submit Report", color = SurfaceWhite) }
                },
                dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text("Cancel") } }
            )
        }
    } else {
        // Thread List View matching web /messages
        var showNewChatDialog by remember { mutableStateOf(false) }
        var recipientEmail by remember { mutableStateOf("") }
        var newSubject by remember { mutableStateOf("Project Inquiry") }

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(AlabasterBackground)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Conversations (${state.threads.size})", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                    Text(
                        "Direct messaging between seekers and verified talent",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSteelBlue
                    )
                }
                Button(
                    onClick = { showNewChatDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("+ New Chat", color = SurfaceWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchThreadsQuery,
                onValueChange = { searchThreadsQuery = it },
                placeholder = { Text("Search users or messages...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = SurfaceWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (showNewChatDialog) {
                AlertDialog(
                    onDismissRequest = { showNewChatDialog = false },
                    title = { Text("Start Conversation", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = recipientEmail,
                                onValueChange = { recipientEmail = it },
                                label = { Text("Recipient Email") },
                                placeholder = { Text("provider1@ethiobridge.et") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newSubject,
                                onValueChange = { newSubject = it },
                                label = { Text("Subject") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val em = recipientEmail.trim()
                                val subj = newSubject.trim()
                                showNewChatDialog = false
                                recipientEmail = ""
                                if (em.isNotBlank()) {
                                    scope.launch {
                                        try {
                                            val created = RetrofitClient.apiService.createOrGetThread(
                                                mapOf("recipientEmail" to em, "subject" to subj)
                                            )
                                            vm.openThread(created)
                                        } catch (_: Exception) {}
                                        vm.loadThreads()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                        ) { Text("Start Chat", color = SurfaceWhite) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showNewChatDialog = false }) { Text("Cancel") }
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val filteredThreads = state.threads.filter {
                searchThreadsQuery.isBlank() ||
                    it.participantName.contains(searchThreadsQuery, ignoreCase = true) ||
                    it.lastMessage.contains(searchThreadsQuery, ignoreCase = true)
            }

            if (state.isLoadingThreads) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = JewelCyan)
                }
            } else if (filteredThreads.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No conversations yet.", color = SlateSteelBlue)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredThreads) { thread ->
                        ThreadCard(thread = thread, onClick = { vm.openThread(thread) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreadCard(thread: MessageThread, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(JewelCyan.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = thread.participantName.take(1).uppercase(),
                    color = JewelCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(thread.participantName, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                        Icon(Icons.Default.Verified, contentDescription = null, tint = JewelCyan, modifier = Modifier.size(14.dp))
                    }
                    Text(thread.lastMessageTime, style = MaterialTheme.typography.labelSmall, color = SlateSteelBlue)
                }
                Text(thread.participantRole, fontSize = 11.sp, color = JewelCyan)
                Spacer(modifier = Modifier.height(2.dp))
                Text(thread.lastMessage, style = MaterialTheme.typography.bodyMedium, color = SlateSteelBlue, maxLines = 1)
            }

            if (thread.unreadCount > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(JewelCyan),
                    contentAlignment = Alignment.Center
                ) {
                    Text(thread.unreadCount.toString(), color = SurfaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
