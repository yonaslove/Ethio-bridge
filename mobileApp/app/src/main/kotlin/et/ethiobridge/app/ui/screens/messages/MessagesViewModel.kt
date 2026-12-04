package et.ethiobridge.app.ui.screens.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.Message
import et.ethiobridge.app.data.model.MessageThread
import et.ethiobridge.app.data.model.SendMessageRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MessagesUiState(
    val threads: List<MessageThread> = emptyList(),
    val activeThread: MessageThread? = null,
    val messages: List<Message> = emptyList(),
    val isLoadingThreads: Boolean = false,
    val isLoadingMessages: Boolean = false,
    val isSending: Boolean = false,
    val errorMessage: String? = null
)

class MessagesViewModel : ViewModel() {
    private val api = RetrofitClient.apiService

    private val _uiState = MutableStateFlow(MessagesUiState())
    val uiState: StateFlow<MessagesUiState> = _uiState.asStateFlow()

    // Fallback mock threads used when API is unavailable
    private val mockThreads = listOf(
        MessageThread("1", "Sara Bekele", "Talent Client", "Hi Dawit, reviewed your profile for Senior Backend role.", "10:45 AM", 1),
        MessageThread("2", "Abebe Kebede", "Client (Bole)", "Can you inspect the electrical circuit breaker tomorrow morning?", "Yesterday"),
        MessageThread("3", "Bethlehem Haile", "Frontend Dev", "The responsive UI components have been pushed to repo.", "Nov 18")
    )

    private val mockMessages = listOf(
        Message("m1", "other", "Hello! Thank you for applying to our opportunity.", isFromMe = false),
        Message("m2", "other", "I checked your profile and explainable match score was 94%.", isFromMe = false),
        Message("m3", "me", "Thank you! I am available for an interview in Bole.", isFromMe = true)
    )

    init {
        loadThreads()
    }

    fun loadThreads() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingThreads = true, errorMessage = null)
            try {
                val threads = api.getMessageThreads()
                _uiState.value = _uiState.value.copy(threads = threads, isLoadingThreads = false)
            } catch (e: Exception) {
                // Fallback to mock data for demo purposes
                _uiState.value = _uiState.value.copy(
                    threads = mockThreads,
                    isLoadingThreads = false
                )
            }
        }
    }

    fun openThread(thread: MessageThread) {
        _uiState.value = _uiState.value.copy(activeThread = thread)
        loadMessages(thread.id)
    }

    fun closeThread() {
        _uiState.value = _uiState.value.copy(activeThread = null, messages = emptyList())
    }

    fun loadMessages(threadId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingMessages = true)
            try {
                val msgs = api.getThreadMessages(threadId)
                _uiState.value = _uiState.value.copy(messages = msgs, isLoadingMessages = false)
            } catch (e: Exception) {
                // Fallback to mock messages
                _uiState.value = _uiState.value.copy(
                    messages = mockMessages,
                    isLoadingMessages = false
                )
            }
        }
    }

    fun sendMessage(threadId: String, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSending = true)
            try {
                val sent = api.sendMessage(threadId, SendMessageRequest(content))
                val updated = _uiState.value.messages + sent.copy(isFromMe = true)
                _uiState.value = _uiState.value.copy(messages = updated, isSending = false)
            } catch (e: Exception) {
                // Optimistic update for demo
                val optimistic = Message(
                    id = System.currentTimeMillis().toString(),
                    senderId = "me",
                    content = content,
                    isFromMe = true
                )
                val updated = _uiState.value.messages + optimistic
                _uiState.value = _uiState.value.copy(messages = updated, isSending = false)
            }
        }
    }
}
