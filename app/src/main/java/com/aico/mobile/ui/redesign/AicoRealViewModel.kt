package com.aico.mobile.ui.redesign

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aico.mobile.AppGraph
import com.aico.mobile.data.api.ApiException
import com.aico.mobile.data.api.RunEvent
import com.aico.mobile.data.api.RunEventParser
import com.aico.mobile.data.api.UnauthorizedException
import com.aico.mobile.data.api.isRetryableRequestFailure
import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.data.dto.Conversation
import com.aico.mobile.data.dto.Message
import com.aico.mobile.data.dto.Skill
import com.aico.mobile.util.ErrorMessages
import com.aico.mobile.util.PollBackoff
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AicoRealViewModel(
    private val graph: AppGraph,
) : ViewModel() {
    val active = graph.active
    val linkState = graph.linkState
    val lastError = graph.lastError

    private val _chat = MutableStateFlow(AicoChatUiState())
    val chat: StateFlow<AicoChatUiState> = _chat.asStateFlow()

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _conversationsLoading = MutableStateFlow(false)
    val conversationsLoading: StateFlow<Boolean> = _conversationsLoading.asStateFlow()

    private val _skills = MutableStateFlow<List<Skill>>(emptyList())
    val skills: StateFlow<List<Skill>> = _skills.asStateFlow()

    private val _selectedSkills = MutableStateFlow<List<Skill>>(emptyList())
    val selectedSkills: StateFlow<List<Skill>> = _selectedSkills.asStateFlow()

    private val _pendingImages = MutableStateFlow<List<Uri>>(emptyList())
    val pendingImages: StateFlow<List<Uri>> = _pendingImages.asStateFlow()

    private val _draft = MutableStateFlow("")
    val draft: StateFlow<String> = _draft.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private var pollJob: Job? = null
    private var eventJob: Job? = null

    init {
        viewModelScope.launch {
            graph.active.collect { session ->
                if (session == null) {
                    pollJob?.cancel()
                    eventJob?.cancel()
                    _chat.value = AicoChatUiState()
                    _conversations.value = emptyList()
                } else {
                    loadConversations()
                    loadSkills()
                }
            }
        }
        viewModelScope.launch {
            graph.networkEvents.collect {
                if (_chat.value.conversationId != null && !_chat.value.busy) {
                    refreshCurrent()
                }
            }
        }
    }

    fun restore() {
        viewModelScope.launch {
            graph.restore()
        }
    }

    fun retryLink() {
        viewModelScope.launch {
            graph.retryLink()
        }
    }

    fun disconnect() {
        val current = graph.active.value ?: return
        viewModelScope.launch {
            graph.remove(current.connection.id)
        }
    }

    fun updateDraft(value: String) {
        _draft.value = value
    }

    fun addPendingImages(uris: List<Uri>) {
        _pendingImages.value = (_pendingImages.value + uris).take(4)
    }

    fun removePendingImage(uri: Uri) {
        _pendingImages.value = _pendingImages.value - uri
    }

    fun toggleSkill(skill: Skill) {
        val current = _selectedSkills.value
        _selectedSkills.value = if (skill in current) current - skill else current + skill
    }

    fun loadConversations(force: Boolean = false) {
        val client = graph.active.value?.client ?: return
        if (_conversationsLoading.value && !force) return
        viewModelScope.launch {
            _conversationsLoading.value = true
            try {
                _conversations.value = client.conversations()
                graph.markOnline()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: UnauthorizedException) {
                graph.markExpired()
                _notice.value = ErrorMessages.EXPIRED
            } catch (error: Exception) {
                _notice.value = ErrorMessages.messageFor(error)
            } finally {
                _conversationsLoading.value = false
            }
        }
    }

    fun loadSkills() {
        val client = graph.active.value?.client ?: return
        viewModelScope.launch {
            try {
                _skills.value = client.skills()
            } catch (_: Exception) {
                _skills.value = emptyList()
            }
        }
    }

    fun openConversation(id: String) {
        pollJob?.cancel()
        eventJob?.cancel()
        _chat.value = AicoChatUiState(conversationId = id)
        _draft.value = ""
        _pendingImages.value = emptyList()
        _selectedSkills.value = emptyList()
        pollJob = viewModelScope.launch {
            refreshMessages(id)
            pollMessages(id)
        }
    }

    fun newChat() {
        pollJob?.cancel()
        eventJob?.cancel()
        _chat.value = AicoChatUiState()
        _draft.value = ""
        _pendingImages.value = emptyList()
        _selectedSkills.value = emptyList()
    }

    fun refreshCurrent() {
        val id = _chat.value.conversationId ?: return
        viewModelScope.launch {
            refreshMessages(id)
        }
    }

    fun send() {
        val session = graph.active.value ?: return
        val content = _draft.value.trim()
        val images = _pendingImages.value
        if (content.isBlank() && images.isEmpty()) return
        if (_chat.value.busy) return

        viewModelScope.launch {
            try {
                val conversationId = _chat.value.conversationId
                    ?: session.client.createConversation().id.also { id ->
                        _chat.value = _chat.value.copy(conversationId = id)
                    }
                val uploaded = images.map { uri -> readImage(session.connection.id, conversationId, uri) }
                val response = session.client.sendMessage(
                    conversationId = conversationId,
                    content = content,
                    attachmentIds = uploaded,
                    skillIds = _selectedSkills.value.map { it.id },
                )
                _draft.value = ""
                _pendingImages.value = emptyList()
                _selectedSkills.value = emptyList()
                _chat.value = _chat.value.copy(
                    runId = response.runId,
                    streaming = "",
                    reasoning = "",
                    tools = emptyList(),
                    error = null,
                )
                pollJob?.cancel()
                pollJob = viewModelScope.launch { refreshMessages(conversationId) }
                watchRun(response.runId, conversationId)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: UnauthorizedException) {
                graph.markExpired()
                _chat.value = _chat.value.copy(error = ErrorMessages.EXPIRED)
            } catch (error: Exception) {
                _chat.value = _chat.value.copy(error = ErrorMessages.messageFor(error))
            }
        }
    }

    fun cancelRun() {
        val runId = _chat.value.runId ?: return
        val session = graph.active.value ?: return
        viewModelScope.launch {
            try {
                session.client.cancel(runId)
            } catch (error: Exception) {
                _notice.value = ErrorMessages.messageFor(error)
            }
        }
    }

    fun resolveApproval(id: String, approved: Boolean) {
        val session = graph.active.value ?: return
        viewModelScope.launch {
            try {
                session.client.approve(id, approved)
            } catch (error: Exception) {
                _notice.value = ErrorMessages.messageFor(error)
            }
        }
    }

    fun clearNotice() {
        _notice.value = null
    }

    private suspend fun refreshMessages(conversationId: String) {
        val client = graph.active.value?.client ?: return
        try {
            val messages = client.messages(conversationId)
            _chat.value = _chat.value.copy(messages = messages)
            graph.markOnline()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: UnauthorizedException) {
            graph.markExpired()
            _chat.value = _chat.value.copy(error = ErrorMessages.EXPIRED)
        } catch (error: Exception) {
            _chat.value = _chat.value.copy(error = ErrorMessages.messageFor(error))
        }
    }

    private fun pollMessages(conversationId: String) {
        viewModelScope.launch {
            var failures = 0
            while (true) {
                if (_chat.value.busy) {
                    delay(1200L)
                    continue
                }
                delay(if (failures == 0) 3000L else PollBackoff.delayMs(failures))
                if (PollBackoff.exhausted(failures)) {
                    graph.markOffline(ErrorMessages.GENERIC)
                    break
                }
                val before = _chat.value.refreshTick
                refreshMessages(conversationId)
                if (_chat.value.refreshTick == before) {
                    failures += 1
                } else {
                    failures = 0
                }
            }
        }
    }

    private fun watchRun(runId: String, conversationId: String) {
        eventJob?.cancel()
        eventJob = viewModelScope.launch {
            var since = 0
            var failures = 0
            while (true) {
                val session = graph.active.value ?: break
                val response = try {
                    session.client.events(runId, since)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: UnauthorizedException) {
                    graph.markExpired()
                    _chat.value = _chat.value.copy(error = ErrorMessages.EXPIRED, runId = null)
                    break
                } catch (error: ApiException) {
                    if (error.status == 404 || error.status in 400..499) {
                        _chat.value = _chat.value.copy(runId = null)
                        refreshMessages(conversationId)
                        break
                    }
                    failures += 1
                    if (PollBackoff.exhausted(failures)) {
                        _chat.value = _chat.value.copy(
                            error = ErrorMessages.messageFor(error),
                            runId = null,
                        )
                        refreshMessages(conversationId)
                        break
                    }
                    delay(PollBackoff.delayMs(failures))
                    continue
                } catch (error: Exception) {
                    if (!isRetryableRequestFailure(error)) {
                        _chat.value = _chat.value.copy(
                            error = ErrorMessages.messageFor(error),
                            runId = null,
                        )
                        refreshMessages(conversationId)
                        break
                    }
                    failures += 1
                    if (PollBackoff.exhausted(failures)) {
                        _chat.value = _chat.value.copy(
                            error = ErrorMessages.GENERIC,
                            runId = null,
                        )
                        refreshMessages(conversationId)
                        break
                    }
                    delay(PollBackoff.delayMs(failures))
                    continue
                }

                failures = 0
                graph.markOnline()
                since = response.next
                var terminal = false
                for (raw in response.events) {
                    val event = runCatching { RunEventParser.parse(raw) }.getOrNull() ?: continue
                    val before = _chat.value
                    _chat.value = before.reduce(event)
                    if (_chat.value.runId == null && before.runId != null) {
                        terminal = true
                    }
                }
                if (terminal || response.finished) {
                    refreshMessages(conversationId)
                    loadConversations()
                    break
                }
            }
        }
    }

    private suspend fun readImage(connectionId: String, conversationId: String, uri: Uri): String {
        val session = graph.active.value ?: error("尚未连接桌面端")
        val context = graph.appContext()
        val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.readBytes()
        } ?: error("无法读取所选图片")
        require(bytes.size <= 20 * 1024 * 1024) { "图片不能超过 20MB" }
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        require(mime.startsWith("image/")) { "请选择图片" }
        val name = queryName(uri) ?: "photo-${System.currentTimeMillis()}.jpg"
        return session.client.uploadImage(conversationId, bytes, mime, name).id
    }

    private fun queryName(uri: Uri): String? = runCatching {
        graph.appContext().contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

    fun setNotice(message: String?) {
        _notice.value = message
    }

    private fun requireConversation(): Conversation? {
        val id = _chat.value.conversationId ?: return null
        return _conversations.value.firstOrNull { it.id == id }
    }
}
