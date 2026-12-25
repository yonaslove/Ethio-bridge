package et.ethiobridge.app.ui.screens.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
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
    val vm: MessagesViewModel = viewModel()
    val state by vm.uiState.collectAsState()
    var chatInput by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val targetLang by LocaleManager.currentLanguage.collectAsState()
    val translatedMap = remember { mutableStateMapOf<String, String>() }

    if (state.activeThread != null) {
        // Chat View
        val thread = state.activeThread!!
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(AlabasterBackground)
        ) {
            TopAppBar(
                title = {
                    Column {
                        Text(thread.participantName, color = DeepCharcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(thread.participantRole, color = SlateSteelBlue, fontSize = 11.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { vm.closeThread() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )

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
                                Column {
                                    Text(
                                        text = msg.content,
                                        color = if (msg.isFromMe) SurfaceWhite else DeepCharcoal,
                                        fontSize = 13.sp
                                    )
                                    val translated = translatedMap[msg.id]
                                    if (translated != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "🌐 $translated",
                                            color = if (msg.isFromMe) SurfaceWhite.copy(alpha = 0.9f) else JewelCyan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            if (!msg.isFromMe && !translatedMap.containsKey(msg.id)) {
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
                        placeholder = { Text("Type in English or Amharic...", fontSize = 13.sp) },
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
    } else {
        // Thread List View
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
                    Text("Conversations & Inquiries", style = MaterialTheme.typography.headlineMedium, color = DeepCharcoal)
                    Text(
                        "Direct communication between clients and verified providers",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateSteelBlue
                    )
                }
                Button(
                    onClick = { showNewChatDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("+ New", color = SurfaceWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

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

            Spacer(modifier = Modifier.height(16.dp))

            if (state.isLoadingThreads) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = JewelCyan)
                }
            } else if (state.threads.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No conversations yet.", color = SlateSteelBlue)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.threads) { thread ->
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
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(JewelCyan.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = thread.participantName.take(1),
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
                    Text(thread.participantName, fontWeight = FontWeight.Bold, color = DeepCharcoal, fontSize = 14.sp)
                    Text(thread.lastMessageTime, style = MaterialTheme.typography.labelSmall, color = SlateSteelBlue)
                }
                Text(
                    text = thread.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateSteelBlue,
                    maxLines = 1
                )
            }

            if (thread.unreadCount > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(JewelCyan),
                    contentAlignment = Alignment.Center
                ) {
                    Text(thread.unreadCount.toString(), color = SurfaceWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
