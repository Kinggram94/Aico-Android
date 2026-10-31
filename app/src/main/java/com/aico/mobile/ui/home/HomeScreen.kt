package com.aico.mobile.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.aico.mobile.AppGraph
import com.aico.mobile.R
import com.aico.mobile.LinkState
import com.aico.mobile.data.api.ApiException
import com.aico.mobile.data.api.RunEvent
import com.aico.mobile.data.api.RunEventParser
import com.aico.mobile.data.api.UnauthorizedException
import com.aico.mobile.data.api.isRetryableRequestFailure
import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.data.dto.Skill
import com.aico.mobile.data.dto.Message
import com.aico.mobile.data.dto.MessagePromptCard
import com.aico.mobile.data.dto.attachments
import com.aico.mobile.data.dto.promptCards
import com.aico.mobile.ui.comfy.ResultViewer
import com.aico.mobile.ui.components.AicoCircleIconButton
import com.aico.mobile.ui.components.AicoGlassDialog
import com.aico.mobile.ui.components.AicoPhotoPickerSheet
import com.aico.mobile.ui.components.PressableBox
import com.aico.mobile.ui.components.AicoScreenBackground
import com.aico.mobile.ui.components.liquidGlass
import com.aico.mobile.ui.components.rememberAicoBackdrop
import com.aico.mobile.ui.mode.ModePill
import com.aico.mobile.ui.theme.AicoAccent
import com.aico.mobile.ui.theme.AicoContentBorder
import com.aico.mobile.ui.theme.AicoContentCard
import com.aico.mobile.ui.theme.AicoContentField
import com.aico.mobile.ui.theme.AicoBackground
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoCard
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGlassHairline
import com.aico.mobile.ui.theme.AicoGlassPanelTint
import com.aico.mobile.ui.theme.AicoGlassTint
import com.aico.mobile.ui.theme.AicoElevated
import com.aico.mobile.ui.theme.AicoOnAccent
import com.aico.mobile.ui.theme.AicoOnPrimary
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoRadiusBubble
import com.aico.mobile.ui.theme.AicoRadiusCard
import com.aico.mobile.ui.theme.AicoRadiusComposer
import com.aico.mobile.ui.theme.AicoRadiusImage
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoWarning
import com.aico.mobile.util.ErrorMessages
import com.aico.mobile.util.PollBackoff
import com.aico.mobile.util.PollResult
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

private data class ViewerRequest(val attachments: List<Attachment>, val index: Int)

@Composable
fun HomeScreen(
    graph: AppGraph,
    entry: HomeEntry,
    onOpenDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onOpenModeSheet: () -> Unit,
    onRepair: () -> Unit,
    onConversationActive: (String?) -> Unit,
) {
    val active by graph.active.collectAsStateWithLifecycle()
    val session = active ?: return
    val linkState by graph.linkState.collectAsStateWithLifecycle()
    val lastError by graph.lastError.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var conversationId by remember(entry.token) {
        mutableStateOf(entry.conversationId.takeIf { entry.mode == HomeEntryMode.Existing })
    }
    var messages by remember(entry.token) { mutableStateOf<List<Message>>(emptyList()) }
    var loading by remember(entry.token) { mutableStateOf(entry.mode != HomeEntryMode.New) }
    var input by rememberSaveable(entry.token) { mutableStateOf("") }
    var pendingImages by remember(entry.token) { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedSkills by remember(entry.token) { mutableStateOf<List<Skill>>(emptyList()) }
    var showSkillPicker by remember { mutableStateOf(false) }
    var sending by remember(entry.token) { mutableStateOf(false) }
    var currentRunId by remember(entry.token) { mutableStateOf<String?>(null) }
    var streaming by remember(entry.token) { mutableStateOf("") }
    var runStartedAt by remember(entry.token) { mutableStateOf<Long?>(null) }
    var error by remember(entry.token) { mutableStateOf<String?>(null) }
    var pollError by remember(entry.token) { mutableStateOf<String?>(null) }
    var viewing by remember { mutableStateOf<ViewerRequest?>(null) }
    var pollGeneration by remember { mutableIntStateOf(0) }
    var showConnectionInfo by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showPhotoPicker by remember { mutableStateOf(false) }
    BackHandler(menuOpen) { menuOpen = false }
    val approvals = remember(entry.token) { mutableStateMapOf<String, RunEvent.ApprovalRequested>() }
    val resolving = remember(entry.token) { mutableStateMapOf<String, Boolean>() }
    val reasoningSeconds = remember(entry.token) { mutableStateMapOf<String, Long>() }
    val expandedReasoning = remember(entry.token) { mutableStateMapOf<String, Boolean>() }

    suspend fun refresh(cid: String): PollResult {
        return try {
            messages = session.client.messages(cid)
            pollError = null
            graph.markOnline()
            // A successful poll means no run stream is driving this screen. Drop
            // any run UI left over from an aborted stream (ghost bubble/cards),
            // but never clear the state of a live run.
            if (currentRunId == null) {
                streaming = ""
                approvals.clear()
                resolving.clear()
            }
            PollResult.Ok
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: UnauthorizedException) {
            graph.markExpired()
            pollError = ErrorMessages.EXPIRED
            PollResult.Expired
        } catch (exception: ApiException) {
            pollError = ErrorMessages.messageFor(exception)
            if (exception.status in 400..499) PollResult.Terminal else PollResult.Failed(exception)
        } catch (exception: Exception) {
            pollError = ErrorMessages.messageFor(exception)
            PollResult.Failed(exception)
        } finally {
            loading = false
        }
    }

    fun clearRunUi() {
        streaming = ""
        approvals.clear()
        resolving.clear()
    }

    // Initial entry: load the latest conversation for "auto", otherwise use the
    // explicit conversation/new-chat request.
    LaunchedEffect(
        entry.token,
        entry.mode,
        entry.conversationId,
        session.connection.id,
        pollGeneration,
    ) {
        when (entry.mode) {
            HomeEntryMode.Auto -> {
                loading = true
                try {
                    val list = session.client.conversations()
                    graph.markOnline()
                    val latest = list.firstOrNull()
                    if (latest != null && conversationId == null) {
                        conversationId = latest.id
                    } else if (latest == null) {
                        loading = false
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (exception: UnauthorizedException) {
                    graph.markExpired()
                    pollError = ErrorMessages.EXPIRED
                    loading = false
                } catch (exception: Exception) {
                    pollError = ErrorMessages.messageFor(exception)
                    loading = false
                }
            }

            HomeEntryMode.Existing -> Unit
            HomeEntryMode.New -> loading = false
        }
    }

    LaunchedEffect(conversationId) {
        onConversationActive(conversationId)
    }

    // Never hold the whole home behind a spinner on a dead link: after a short
    // grace period show the empty state; any late response still renders.
    LaunchedEffect(entry.token, conversationId) {
        if (loading) {
            delay(5_000)
            loading = false
        }
    }

    // Message polling: 3 s while idle, shared backoff budget for transport/5xx,
    // stop on 401 / non-retryable 4xx. A live run owns the screen instead.
    LaunchedEffect(lifecycleOwner, conversationId, pollGeneration, entry.token) {
        val cid = conversationId ?: return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var failures = 0
            var initial = true
            while (true) {
                if (!initial) {
                    if (currentRunId != null) {
                        failures = 0
                        delay(3000)
                        continue
                    }
                    val wait = if (failures == 0) 3000L else PollBackoff.delayMs(failures)
                    delay(wait)
                    if (PollBackoff.exhausted(failures)) {
                        graph.markOffline(pollError)
                        break
                    }
                }
                initial = false
                if (currentRunId != null) continue
                when (val result = refresh(cid)) {
                    PollResult.Ok -> failures = 0
                    PollResult.Expired, PollResult.Terminal -> {
                        failures = 0
                        break
                    }
                    is PollResult.Failed -> {
                        if (!isRetryableRequestFailure(result.error)) {
                            failures = 0
                            break
                        }
                        failures += 1
                    }
                }
            }
        }
    }

    // Resume polling as soon as the OS reports a usable network again.
    LaunchedEffect(session.connection.id) {
        graph.networkEvents.collect {
            if (graph.linkState.value != LinkState.Expired) pollGeneration += 1
        }
    }

    LaunchedEffect(lifecycleOwner, currentRunId, entry.token) {
        val runId = currentRunId ?: return@LaunchedEffect
        var since = 0
        var failures = 0
        var initial = true
        var lastFailure: Exception? = null
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                if (!initial) {
                    val wait = if (failures == 0) 1200L else PollBackoff.delayMs(failures)
                    delay(wait)
                    if (PollBackoff.exhausted(failures)) {
                        val message = lastFailure?.let { ErrorMessages.messageFor(it) }
                            ?: ErrorMessages.GENERIC
                        pollError = message
                        graph.markOffline(message)
                        clearRunUi()
                        currentRunId = null
                        scope.launch { refresh(conversationId ?: return@launch) }
                        break
                    }
                }
                initial = false
                val response = try {
                    session.client.events(runId, since)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (exception: UnauthorizedException) {
                    graph.markExpired()
                    pollError = ErrorMessages.EXPIRED
                    clearRunUi()
                    currentRunId = null
                    break
                } catch (exception: ApiException) {
                    graph.markOnline()
                    if (exception.status == 404) {
                        // The desktop has no such run (finished or restarted):
                        // stop polling and reconcile from stored messages.
                        clearRunUi()
                        currentRunId = null
                        scope.launch { refresh(conversationId ?: return@launch) }
                        break
                    }
                    if (exception.status in 400..499) {
                        pollError = ErrorMessages.messageFor(exception)
                        clearRunUi()
                        currentRunId = null
                        scope.launch { refresh(conversationId ?: return@launch) }
                        break
                    }
                    failures += 1
                    lastFailure = exception
                    continue
                } catch (exception: Exception) {
                    if (!isRetryableRequestFailure(exception)) {
                        pollError = ErrorMessages.messageFor(exception)
                        clearRunUi()
                        currentRunId = null
                        scope.launch { refresh(conversationId ?: return@launch) }
                        break
                    }
                    failures += 1
                    lastFailure = exception
                    continue
                }
                failures = 0
                graph.markOnline()
                since = response.next
                var terminal = false
                for (raw in response.events) {
                    val event = runCatching { RunEventParser.parse(raw) }.getOrNull()
                        ?: continue
                    when (event) {
                        is RunEvent.Delta -> streaming += event.content
                        is RunEvent.ApprovalRequested -> approvals[event.id] = event
                        is RunEvent.ApprovalResolved -> {
                            approvals.remove(event.id)
                            resolving.remove(event.id)
                        }
                        is RunEvent.Done -> {
                            val started = runStartedAt
                            if (started != null && event.assistant.reasoning.isNotBlank()) {
                                val seconds = max(1L, (System.currentTimeMillis() - started) / 1000)
                                reasoningSeconds[event.assistant.id] = seconds
                            }
                            runStartedAt = null
                            clearRunUi()
                            scope.launch { refresh(conversationId ?: return@launch) }
                            terminal = true
                        }
                        is RunEvent.Error -> {
                            error = event.message.ifBlank { "回复失败" }
                            runStartedAt = null
                            clearRunUi()
                            scope.launch { refresh(conversationId ?: return@launch) }
                            terminal = true
                        }
                        is RunEvent.Cancelled -> {
                            runStartedAt = null
                            clearRunUi()
                            scope.launch { refresh(conversationId ?: return@launch) }
                            terminal = true
                        }
                        else -> Unit
                    }
                }
                if (terminal || response.finished) {
                    if (response.finished && !terminal) {
                        clearRunUi()
                        scope.launch { refresh(conversationId ?: return@launch) }
                    }
                    currentRunId = null
                    break
                }
            }
        }
    }

    val hasStreamingItem = currentRunId != null || streaming.isNotBlank()
    // Only follow the conversation when a run is active or an approval appears.
    // A freshly opened conversation starts at the top so the first image and
    // question are visible, like the reference and most reading-oriented chats.
    LaunchedEffect(currentRunId, streaming, approvals.size) {
        val extra = (if (hasStreamingItem) 1 else 0) + approvals.size
        if (currentRunId != null || approvals.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(messages.size + extra) }
        }
    }

    fun send() {
        if (sending) return
        if (input.isBlank() && pendingImages.isEmpty()) return
        scope.launch {
            sending = true
            try {
                val cid = conversationId ?: session.client.createConversation().id.also {
                    conversationId = it
                }
                val uploaded = pendingImages.map { uri ->
                    val (bytes, mime, name) = readImage(context, uri)
                    require(mime.startsWith("image/")) { "请选择图片" }
                    require(bytes.size <= 20 * 1024 * 1024) { "图片不能超过 20MB" }
                    session.client.uploadImage(cid, bytes, mime, name)
                }
                val response = session.client.sendMessage(
                    conversationId = cid,
                    content = input.trim(),
                    attachmentIds = uploaded.map { it.id },
                    skillIds = selectedSkills.map { it.id },
                )
                pollError = null
                input = ""
                pendingImages = emptyList()
                selectedSkills = emptyList()
                streaming = ""
                currentRunId = response.runId
                runStartedAt = System.currentTimeMillis()
                refresh(cid)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: UnauthorizedException) {
                graph.markExpired()
                error = ErrorMessages.EXPIRED
            } catch (exception: Exception) {
                error = ErrorMessages.messageFor(exception)
            } finally {
                sending = false
            }
        }
    }

    fun cancelRun() {
        val runId = currentRunId ?: return
        scope.launch {
            try {
                session.client.cancel(runId)
            } catch (exception: UnauthorizedException) {
                graph.markExpired()
                error = ErrorMessages.EXPIRED
            } catch (exception: Exception) {
                error = ErrorMessages.messageFor(exception)
            }
        }
    }

    fun regenerate(message: Message) {
        if (currentRunId != null || sending) return
        val cid = conversationId ?: return
        scope.launch {
            try {
                val response = session.client.regenerate(cid, message.id)
                pollError = null
                streaming = ""
                currentRunId = response.runId
                runStartedAt = System.currentTimeMillis()
                messages = messages.takeWhile { it.id != message.id }
                refresh(cid)
            } catch (exception: UnauthorizedException) {
                graph.markExpired()
                error = ErrorMessages.EXPIRED
            } catch (exception: ApiException) {
                error = if (exception.status == 404) {
                    "电脑端版本过旧，请更新 Aico 桌面端后再使用重新生成"
                } else {
                    ErrorMessages.messageFor(exception)
                }
            } catch (exception: Exception) {
                error = ErrorMessages.messageFor(exception)
            }
        }
    }

    fun branch(message: Message) {
        if (sending) return
        val cid = conversationId ?: return
        scope.launch {
            try {
                val result = session.client.branch(cid, message.id)
                currentRunId = null
                streaming = ""
                approvals.clear()
                messages = emptyList()
                conversationId = result.conversation.id
                if (result.prefill.isNotBlank()) input = result.prefill
                onConversationActive(result.conversation.id)
                Toast.makeText(context, "已创建分支对话", Toast.LENGTH_SHORT).show()
            } catch (exception: UnauthorizedException) {
                graph.markExpired()
                error = ErrorMessages.EXPIRED
            } catch (exception: ApiException) {
                error = if (exception.status == 404) {
                    "电脑端版本过旧，请更新 Aico 桌面端后再使用分支"
                } else {
                    ErrorMessages.messageFor(exception)
                }
            } catch (exception: Exception) {
                error = ErrorMessages.messageFor(exception)
            }
        }
    }

    fun retryLink() {
        pollGeneration += 1
        scope.launch { graph.retryLink() }
    }

    val canSend = input.isNotBlank() || pendingImages.isNotEmpty()
    val banner = when {
        linkState == LinkState.Expired -> ErrorMessages.EXPIRED to AicoDanger
        linkState == LinkState.Offline -> (lastError ?: "连接已断开，请检查网络") to AicoWarning
        pollError != null -> pollError!! to AicoWarning
        else -> null
    }

    val backdrop = rememberAicoBackdrop()
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            AicoScreenBackground()
            Box(Modifier.fillMaxSize()) {
                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    messages.isEmpty() && !hasStreamingItem && approvals.isEmpty() ->
                        EmptyChatState()

                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            start = 28.dp,
                            end = 28.dp,
                            top = topInset + 66.dp,
                            bottom = 142.dp + if (selectedSkills.isEmpty()) 0.dp else 44.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(22.dp),
                    ) {
                        items(messages, key = { it.id }) { message ->
                            MessageItem(
                                message = message,
                                session = session,
                                context = context,
                                reasoningSeconds = reasoningSeconds[message.id],
                                reasoningExpanded = expandedReasoning[message.id] == true,
                                onToggleReasoning = {
                                    expandedReasoning[message.id] = !(expandedReasoning[message.id] == true)
                                },
                                onOpenAttachment = { list, start -> viewing = ViewerRequest(list, start) },
                                onRegenerate = { regenerate(message) },
                                onBranch = { branch(message) },
                                busy = currentRunId != null || sending,
                            )
                        }
                        if (hasStreamingItem) {
                            item(key = "streaming") {
                                StreamingAssistant(
                                    text = streaming,
                                )
                            }
                        }
                        approvals.values.toList().forEach { approval ->
                            item(key = "approval-${approval.id}") {
                                ApprovalCard(
                                    event = approval,
                                    busy = resolving[approval.id] == true,
                                    onResolve = { approved ->
                                        if (resolving[approval.id] != true) {
                                            resolving[approval.id] = true
                                            scope.launch {
                                                try {
                                                    session.client.approve(approval.id, approved)
                                                    approvals.remove(approval.id)
                                                } catch (exception: UnauthorizedException) {
                                                    graph.markExpired()
                                                    error = ErrorMessages.EXPIRED
                                                } catch (exception: Exception) {
                                                    error = ErrorMessages.messageFor(exception)
                                                } finally {
                                                    resolving.remove(approval.id)
                                                }
                                            }
                                        }
                                    },
                                )
                            }
                        }
                        item(key = "bottom-space") { Spacer(Modifier.height(2.dp)) }
                    }
                }

                banner?.let { (message, color) ->
                    Row(
                        Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 58.dp)
                            .background(color.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            message,
                            color = color,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (linkState == LinkState.Expired) "重新连接" else "重试",
                            color = color,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier
                                .clickable {
                                    if (linkState == LinkState.Expired) onRepair() else retryLink()
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
        HomeTopBar(
            backdrop = backdrop,
            onOpenDrawer = onOpenDrawer,
            onOpenModeSheet = onOpenModeSheet,
            onNewChat = onNewChat,
            onMenuOpen = { menuOpen = true },
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            SelectedSkillsRow(
                skills = selectedSkills,
                onRemove = { skill ->
                    selectedSkills = selectedSkills.filterNot { it.id == skill.id }
                },
            )
            Composer(
                backdrop = backdrop,
                input = input,
                onInputChange = { input = it },
                pendingImages = pendingImages,
                onRemoveImage = { pendingImages = pendingImages - it },
                onPickImage = {
                    if (pendingImages.size >= 4) {
                        Toast.makeText(context, "最多添加 4 张图片", Toast.LENGTH_SHORT).show()
                    } else {
                        showPhotoPicker = true
                    }
                },
                running = currentRunId != null,
                sending = sending,
                canSend = canSend,
                onAction = {
                    when {
                        currentRunId != null -> cancelRun()
                        canSend -> send()
                    }
                },
            )
        }
        if (menuOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.10f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { menuOpen = false },
            )
        }
        AnimatedVisibility(
            visible = menuOpen,
            modifier = Modifier.align(Alignment.TopEnd),
            enter = fadeIn(tween(120)) + scaleIn(
                initialScale = 0.92f,
                transformOrigin = TransformOrigin(1f, 0f),
                animationSpec = tween(150),
            ),
            exit = fadeOut(tween(90)) + scaleOut(
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(1f, 0f),
                animationSpec = tween(100),
            ),
        ) {
            HomeOverflowMenu(
                backdrop = backdrop,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 62.dp, end = 20.dp)
                    .width(218.dp),
                onRefresh = {
                    menuOpen = false
                    pollGeneration += 1
                    scope.launch { graph.refreshLink() }
                },
                onConnectionInfo = {
                    menuOpen = false
                    showConnectionInfo = true
                },
                onSkills = {
                    menuOpen = false
                    showSkillPicker = true
                },
                onRepair = {
                    menuOpen = false
                    onRepair()
                },
            )
        }
    }

    if (showConnectionInfo) {
        ConnectionInfoDialog(
            session = session,
            linkState = linkState,
            lastError = lastError,
            onDismiss = { showConnectionInfo = false },
        )
    }

    if (error != null) {
        AicoGlassDialog(
            onDismissRequest = { error = null },
            title = { Text("出错了", color = AicoText) },
            text = { Text(error!!, color = AicoMuted) },
            confirmButton = { TextButton(onClick = { error = null }) { Text("知道了") } },
        )
    }

    viewing?.let { request ->
        ResultViewer(
            attachments = request.attachments,
            startIndex = request.index,
            client = session.client,
            useThumbnails = session.supportsThumbnails,
            onDismiss = { viewing = null },
        )
    }

    if (showSkillPicker) {
        SkillPickerSheet(
            client = session.client,
            selectedIds = selectedSkills.map { it.id }.toSet(),
            onToggle = { skill ->
                selectedSkills = if (selectedSkills.any { it.id == skill.id }) {
                    selectedSkills.filterNot { it.id == skill.id }
                } else {
                    selectedSkills + skill
                }
            },
            onDismiss = { showSkillPicker = false },
        )
    }

    if (showPhotoPicker) {
        AicoPhotoPickerSheet(
            remainingSlots = (4 - pendingImages.size).coerceAtLeast(1),
            onPicked = { uris ->
                pendingImages = (pendingImages + uris).take(4)
                showPhotoPicker = false
            },
            onDismiss = { showPhotoPicker = false },
        )
    }
}

@Composable
private fun HomeTopBar(
    backdrop: Backdrop,
    onOpenDrawer: () -> Unit,
    onOpenModeSheet: () -> Unit,
    onNewChat: () -> Unit,
    onMenuOpen: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModePill(label = "Aico", onClick = onOpenModeSheet, backdrop = backdrop)
        Spacer(Modifier.weight(1f))
        HomeTopActionPill(
            backdrop = backdrop,
            onNewChat = onNewChat,
            onMore = onMenuOpen,
        )
    }
}

@Composable
private fun HomeTopActionPill(
    backdrop: Backdrop,
    onNewChat: () -> Unit,
    onMore: () -> Unit,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        Modifier
            .height(44.dp)
            .liquidGlass(
                backdrop = backdrop,
                shape = shape,
                tint = AicoGlassTint,
                blurRadius = 12.dp,
                refractionHeight = 12.dp,
                refractionAmount = 26.dp,
            )
            .clip(shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PressableBox(
            onClick = onNewChat,
            modifier = Modifier.size(width = 46.dp, height = 44.dp),
            shape = shape,
            pressedScale = 0.9f,
            showOverlay = false,
        ) {
            Icon(
                Icons.Outlined.DriveFileRenameOutline,
                contentDescription = "新对话",
                tint = AicoText,
                modifier = Modifier.align(Alignment.Center).size(21.dp),
            )
        }
        PressableBox(
            onClick = onMore,
            modifier = Modifier.size(width = 46.dp, height = 44.dp),
            shape = shape,
            pressedScale = 0.9f,
            showOverlay = false,
        ) {
            Icon(
                Icons.Outlined.MoreHoriz,
                contentDescription = "更多",
                tint = AicoText,
                modifier = Modifier.align(Alignment.Center).size(21.dp),
            )
        }
    }
}

@Composable
private fun HomeOverflowMenu(
    backdrop: Backdrop,
    onRefresh: () -> Unit,
    onConnectionInfo: () -> Unit,
    onSkills: () -> Unit,
    onRepair: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .shadow(20.dp, shape, clip = false)
            .liquidGlass(
                backdrop = backdrop,
                shape = shape,
                tint = AicoGlassPanelTint,
                blurRadius = 24.dp,
                refractionHeight = 14.dp,
                refractionAmount = 20.dp,
            )
            .clip(shape)
            .padding(vertical = 6.dp),
    ) {
        HomeMenuRow(Icons.Outlined.Refresh, "刷新对话", onRefresh)
        HomeMenuRow(Icons.Outlined.Info, "连接信息", onConnectionInfo)
        HomeMenuRow(Icons.Outlined.AutoFixHigh, "使用 Skill", onSkills)
        HorizontalDivider(
            color = AicoGlassHairline,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )
        HomeMenuRow(Icons.Outlined.QrCodeScanner, "重新配对", onRepair)
    }
}

@Composable
private fun HomeMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = AicoText, modifier = Modifier.size(19.dp))
        Text(
            label,
            color = AicoText,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun EmptyChatState() {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.aico_mark),
            contentDescription = "Aico",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(58.dp).clip(CircleShape),
        )
        Text(
            "开始和 Aico 聊聊",
            color = AicoText,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 18.dp),
        )
        Text(
            "问点什么，或者点左下角 + 添加一张图片",
            color = AicoMuted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun Message.reasoningSeconds(): Long? {
    val milliseconds = (metadata["reasoningMs"] as? JsonPrimitive)?.longOrNull ?: return null
    if (milliseconds <= 0) return null
    return ((milliseconds + 500) / 1000).coerceAtLeast(1)
}

@Composable
private fun MessageItem(
    message: Message,
    session: com.aico.mobile.ActiveSession,
    context: Context,
    reasoningSeconds: Long?,
    reasoningExpanded: Boolean,
    onToggleReasoning: () -> Unit,
    onOpenAttachment: (List<Attachment>, Int) -> Unit,
    onRegenerate: () -> Unit,
    onBranch: () -> Unit,
    busy: Boolean,
) {
    val attachments = message.attachments()
    val storedReasoningSeconds = message.reasoningSeconds()
    if (message.content.isBlank() && attachments.isEmpty()) return
    if (message.role == "user") {
        UserMessage(
            message = message,
            attachments = attachments,
            session = session,
            context = context,
            onOpenAttachment = onOpenAttachment,
        )
    } else {
        AssistantMessage(
            message = message,
            attachments = attachments,
            session = session,
            context = context,
            reasoningSeconds = reasoningSeconds ?: storedReasoningSeconds,
            reasoningExpanded = reasoningExpanded,
            onToggleReasoning = onToggleReasoning,
            onOpenAttachment = onOpenAttachment,
            onRegenerate = onRegenerate,
            onBranch = onBranch,
            busy = busy,
        )
    }
}

@Composable
private fun UserMessage(
    message: Message,
    attachments: List<Attachment>,
    session: com.aico.mobile.ActiveSession,
    context: Context,
    onOpenAttachment: (List<Attachment>, Int) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
    ) {
        Column(
            Modifier.widthIn(max = 260.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            attachments.forEachIndexed { index, item ->
                UserImageCard(
                    item = item,
                    session = session,
                    context = context,
                    onClick = { onOpenAttachment(attachments, index) },
                )
            }
            if (message.content.isNotBlank()) {
                Box(
                    Modifier
                        .widthIn(max = 260.dp)
                        .background(AicoAccent, RoundedCornerShape(AicoRadiusBubble))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = message.content,
                            color = AicoOnAccent,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserImageCard(
    item: Attachment,
    session: com.aico.mobile.ActiveSession,
    context: Context,
    onClick: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val aspect = imageAspect(item)
        val height = (maxWidth / aspect).coerceAtMost(360.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(AicoRadiusImage))
                .background(AicoCard)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (item.kind == "video") {
                Text("视频", color = AicoMuted)
            } else {
                AsyncImage(
                    model = attachmentRequest(context, session, item),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun AssistantMessage(
    message: Message,
    attachments: List<Attachment>,
    session: com.aico.mobile.ActiveSession,
    context: Context,
    reasoningSeconds: Long?,
    reasoningExpanded: Boolean,
    onToggleReasoning: () -> Unit,
    onOpenAttachment: (List<Attachment>, Int) -> Unit,
    onRegenerate: () -> Unit,
    onBranch: () -> Unit,
    busy: Boolean,
) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AssistantHeader()
        if (message.reasoning.isNotBlank()) {
            ThoughtRow(
                title = reasoningSeconds?.let { "思考了 $it 秒" } ?: "思考过程",
                expanded = reasoningExpanded,
                onClick = onToggleReasoning,
            )
            if (reasoningExpanded) {
                Text(
                    message.reasoning,
                    color = AicoMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AicoElevated, RoundedCornerShape(16.dp))
                        .border(1.dp, AicoBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                )
            }
        }
        if (message.content.isNotBlank()) {
            MarkdownText(message.content)
        }
        message.promptCards().forEach { card ->
            AssistantPromptCard(card)
        }
        if (attachments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                attachments.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { item ->
                            val index = attachments.indexOf(item)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(156.dp)
                                    .clip(RoundedCornerShape(AicoRadiusImage))
                                    .background(AicoCard)
                                    .clickable { onOpenAttachment(attachments, index) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (item.kind == "video") {
                                    Text("视频", color = AicoMuted)
                                } else {
                                    AsyncImage(
                                        model = attachmentRequest(context, session, item),
                                        contentDescription = item.name,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantPromptCard(card: MessagePromptCard) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AicoContentCard, shape)
            .border(1.dp, AicoContentBorder, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            card.title.ifBlank { "提示词" },
            color = AicoText,
            style = MaterialTheme.typography.titleSmall,
        )
        val meta = listOfNotNull(
            card.model.takeIf { it.isNotBlank() },
            card.aspectRatio.takeIf { it.isNotBlank() },
            card.resolution.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(meta, color = AicoMuted, style = MaterialTheme.typography.labelSmall)
        }
        if (card.prompt.isNotBlank()) {
            PromptCardBlock("提示词", card.prompt)
        }
        if (card.negative.isNotBlank()) {
            PromptCardBlock("负面提示词", card.negative)
        }
        if (card.notes.isNotBlank()) {
            Text(card.notes, color = AicoMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PromptCardBlock(label: String, text: String) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                color = AicoMuted,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            PressableBox(
                onClick = {
                    val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Aico", text))
                    Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.size(24.dp),
                shape = CircleShape,
                pressedScale = 0.85f,
                showOverlay = false,
            ) {
                Icon(
                    Icons.Outlined.ContentCopy,
                    contentDescription = "复制$label",
                    tint = AicoMuted,
                    modifier = Modifier.align(Alignment.Center).size(14.dp),
                )
            }
        }
        SelectionContainer {
            Text(
                text,
                color = AicoText,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AicoContentField)
                    .padding(10.dp),
            )
        }
    }
}

@Composable
private fun MessageActionsRow(
    content: String,
    busy: Boolean,
    context: Context,
    onRegenerate: () -> Unit,
    onBranch: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        MessageActionButton(
            icon = Icons.Outlined.ContentCopy,
            description = "复制回复",
            enabled = content.isNotBlank(),
        ) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Aico", content))
            Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
        }
        MessageActionButton(
            icon = Icons.Outlined.Refresh,
            description = "重新生成",
            enabled = !busy,
            onClick = onRegenerate,
        )
        MessageActionButton(
            icon = Icons.Outlined.CallSplit,
            description = "分支到新对话",
            enabled = !busy,
            onClick = onBranch,
        )
    }
}

@Composable
private fun MessageActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    PressableBox(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(30.dp)
            .background(AicoGlassCardTint.copy(alpha = 0.55f), CircleShape),
        shape = CircleShape,
        pressedScale = 0.88f,
        showOverlay = false,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = description,
                tint = AicoMuted.copy(alpha = if (enabled) 1f else 0.4f),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun StreamingAssistant(text: String) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AssistantHeader()
        if (text.isBlank()) {
            Text(
                "正在思考…",
                color = AicoMuted,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            MarkdownText(text)
        }
    }
}

@Composable
private fun AssistantHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.aico_mark),
            contentDescription = "Aico",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(28.dp).clip(CircleShape),
        )
        Text(
            "Aico",
            color = AicoText,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun ThoughtRow(title: String, expanded: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = AicoMuted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = if (expanded) "收起思考过程" else "展开思考过程",
            tint = AicoMuted,
            modifier = Modifier
                .padding(start = 2.dp)
                .size(16.dp)
                .rotate(if (expanded) 90f else 0f),
        )
    }
}

@Composable
private fun Composer(
    backdrop: Backdrop,
    input: String,
    onInputChange: (String) -> Unit,
    pendingImages: List<Uri>,
    onRemoveImage: (Uri) -> Unit,
    onPickImage: () -> Unit,
    running: Boolean,
    sending: Boolean,
    canSend: Boolean,
    onAction: () -> Unit,
) {
    val shape = RoundedCornerShape(AicoRadiusComposer)
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .liquidGlass(
                backdrop = backdrop,
                shape = shape,
                tint = AicoGlassTint,
                blurRadius = 18.dp,
                refractionHeight = 18.dp,
                refractionAmount = 28.dp,
            )
            .clip(shape)
            .border(1.dp, AicoGlassBorder, shape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
            if (pendingImages.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pendingImages.forEach { uri ->
                        Box(Modifier.size(56.dp).clickable { onRemoveImage(uri) }) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "移除图片",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(AicoRadiusImage))
                                    .border(1.dp, AicoBorder, RoundedCornerShape(AicoRadiusImage)),
                            )
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(17.dp)
                                    .background(Color.Black.copy(alpha = 0.62f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPickImage, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = "添加图片",
                        tint = AicoText,
                        modifier = Modifier.size(24.dp),
                    )
                }
                BasicTextField(
                    value = input,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .padding(vertical = 10.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = AicoText),
                    cursorBrush = SolidColor(AicoText),
                    maxLines = 5,
                    decorationBox = { innerTextField ->
                        Box {
                            if (input.isEmpty()) {
                                Text(
                                    "问问 Aico",
                                    color = AicoMuted,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                val actionEnabled = running || (canSend && !sending)
                Box(
                    Modifier
                        .size(36.dp)
                        .background(AicoAccent, CircleShape)
                        .then(
                            if (actionEnabled) {
                                Modifier.clickable(onClick = onAction)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        sending -> CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = AicoOnAccent,
                        )
                        running -> Icon(
                            Icons.Filled.Stop,
                            contentDescription = "停止",
                            tint = AicoOnAccent,
                            modifier = Modifier.size(17.dp),
                        )
                        else -> Icon(
                            Icons.Filled.ArrowUpward,
                            contentDescription = "发送",
                            tint = AicoOnAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
}

@Composable
private fun ConnectionInfoDialog(
    session: com.aico.mobile.ActiveSession,
    linkState: LinkState,
    lastError: String?,
    onDismiss: () -> Unit,
) {
    AicoGlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("连接信息", color = AicoText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(session.connection.name, color = AicoText, style = MaterialTheme.typography.titleSmall)
                Text(session.connection.baseUrl, color = AicoMuted, style = MaterialTheme.typography.bodySmall)
                Text(
                    "模式：" + if (session.connection.mode == "public") "公网" else "局域网明文",
                    color = AicoMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "协议：v${session.protocol} · " +
                        if (session.supportsComfy) "支持生成" else "仅聊天",
                    color = AicoMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "状态：" + linkLabel(linkState),
                    color = AicoMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (!lastError.isNullOrBlank() && linkState != LinkState.Online) {
                    Text(lastError, color = AicoMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}

@Composable
private fun ApprovalCard(
    event: RunEvent.ApprovalRequested,
    busy: Boolean,
    onResolve: (Boolean) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(AicoBackground, RoundedCornerShape(AicoRadiusBubble))
            .border(1.dp, AicoBorder, RoundedCornerShape(AicoRadiusBubble))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "需要确认：${event.tool}",
            color = AicoWarning,
            style = MaterialTheme.typography.titleSmall,
        )
        Text(event.detail, color = AicoMuted, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onResolve(true) }, enabled = !busy) {
                if (busy) {
                    CircularProgressIndicator(
                        Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = AicoOnPrimary,
                    )
                } else {
                    Text("同意")
                }
            }
            OutlinedButton(
                onClick = { onResolve(false) },
                enabled = !busy,
                border = BorderStroke(1.dp, AicoBorder),
            ) { Text("拒绝", color = AicoText) }
        }
    }
}

private fun imageAspect(item: Attachment): Float {
    val width = item.width ?: 0
    val height = item.height ?: 0
    if (width <= 0 || height <= 0) return 4f / 3f
    return (width.toFloat() / height.toFloat()).coerceIn(0.45f, 2.2f)
}

private fun attachmentRequest(
    context: Context,
    session: com.aico.mobile.ActiveSession,
    item: Attachment,
): ImageRequest =
    ImageRequest.Builder(context)
        .data(
            if (session.supportsThumbnails) {
                session.client.attachmentThumbUrl(item.id)
            } else {
                session.client.attachmentUrl(item.id)
            },
        )
        .httpHeaders(
            NetworkHeaders.Builder()
                .add("Authorization", "Bearer ${session.client.session}")
                .build(),
        )
        .build()

private suspend fun readImage(context: Context, uri: Uri): Triple<ByteArray, String, String> =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "image/jpeg"
        val name = resolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            ?: "image"
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("无法读取图片")
        Triple(bytes, mime, name)
    }
