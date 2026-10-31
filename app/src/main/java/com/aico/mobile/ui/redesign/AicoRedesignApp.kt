package com.aico.mobile.ui.redesign

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aico.mobile.AppGraph
import com.aico.mobile.ui.redesign.chat.AicoRealChatScreen
import com.aico.mobile.ui.redesign.comfy.ComfyGalleryRealScreen
import com.aico.mobile.ui.redesign.comfy.ComfyPromptRealScreen
import com.aico.mobile.ui.redesign.comfy.ComfyQueueRealScreen
import com.aico.mobile.ui.redesign.comfy.ComfyServerScreen
import com.aico.mobile.ui.redesign.comfy.ComfyWorkflowRealEditorScreen
import com.aico.mobile.ui.redesign.comfy.ComfyWorkflowRealLibraryScreen
import com.aico.mobile.ui.redesign.components.AicoDrawer
import com.aico.mobile.ui.redesign.components.AicoGlassHost
import com.aico.mobile.util.ErrorMessages
import com.aico.mobile.util.PairQrParser
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.launch

@Composable
fun AicoRedesignApp(graph: AppGraph) {
    val shell: AicoShellViewModel = viewModel()
    val real: AicoRealViewModel = viewModel { AicoRealViewModel(graph) }
    val comfy: ComfyRealViewModel = viewModel { ComfyRealViewModel(graph) }
    val comfyConnection by comfy.connection.collectAsStateWithLifecycle()
    val comfyServers by comfy.savedServers.collectAsStateWithLifecycle()
    val comfyWorkflows by comfy.workflows.collectAsStateWithLifecycle()
    val comfySelected by comfy.selected.collectAsStateWithLifecycle()
    val comfyJobs by comfy.jobs.collectAsStateWithLifecycle()
    val comfyActiveJobs by comfy.activeJobs.collectAsStateWithLifecycle()
    val comfyProgressByPrompt by comfy.progressByPrompt.collectAsStateWithLifecycle()
    val comfyQueuePaused by comfy.queuePaused.collectAsStateWithLifecycle()
    val comfyEditor by comfy.editor.collectAsStateWithLifecycle()
    val comfyOptions by comfy.options.collectAsStateWithLifecycle()
    val comfyDiscovered by comfy.discovered.collectAsStateWithLifecycle()
    val comfyScanning by comfy.scanning.collectAsStateWithLifecycle()
    val comfyPrompts by comfy.prompts.collectAsStateWithLifecycle()
    val comfyNotice by comfy.notice.collectAsStateWithLifecycle()
    val activeSession by real.active.collectAsStateWithLifecycle()
    val linkState by real.linkState.collectAsStateWithLifecycle()
    val linkError by real.lastError.collectAsStateWithLifecycle()
    val conversations by real.conversations.collectAsStateWithLifecycle()
    val chatState by real.chat.collectAsStateWithLifecycle()
    val draft by real.draft.collectAsStateWithLifecycle()
    val pendingImages by real.pendingImages.collectAsStateWithLifecycle()
    val skills by real.skills.collectAsStateWithLifecycle()
    val selectedSkills by real.selectedSkills.collectAsStateWithLifecycle()
    val realNotice by real.notice.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) com.aico.mobile.comfy.ComfyQueueService.start(context)
    }
    val preferences = remember(context) { AicoAppearancePreferences(context) }
    var appearance by rememberSaveable { mutableStateOf(preferences.loadAppearance()) }
    var glassEnabled by rememberSaveable { mutableStateOf(preferences.loadGlassEnabled()) }
    var workflowId by rememberSaveable { mutableStateOf(PreviewData.workflows.first().id) }

    LaunchedEffect(appearance) {
        preferences.saveAppearance(appearance)
    }
    LaunchedEffect(glassEnabled) {
        preferences.saveGlassEnabled(glassEnabled)
    }
    LaunchedEffect(Unit) {
        real.restore()
    }
    LaunchedEffect(comfyActiveJobs.isNotEmpty()) {
        if (Build.VERSION.SDK_INT >= 33 &&
            comfyActiveJobs.isNotEmpty() &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    AicoRedesignTheme(appearance) {
        val colors = LocalAicoColors.current
        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val state = shell.shell
        val snackbarHost: (String) -> Unit = { message ->
            scope.launch {
                snackbar.showSnackbar(message)
            }
        }
        LaunchedEffect(realNotice) {
            realNotice?.let { message ->
                snackbarHost(message)
                real.clearNotice()
            }
        }
        LaunchedEffect(comfyNotice) {
            comfyNotice?.let { message ->
                snackbarHost(message)
                comfy.clearNotice()
            }
        }
        val openChat: () -> Unit = {
            shell.navigate(AppDestination.Chat)
        }

        BackHandler(enabled = state.drawerOpen) {
            shell.closeDrawer()
        }

        AicoGlassHost(glassEnabled = glassEnabled) { backdrop ->
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .background(colors.canvas),
            ) {
                val drawerWidth = if (maxWidth - AicoSpacing.drawerMaxInset < AicoSpacing.drawerWidth) {
                    maxWidth - AicoSpacing.drawerMaxInset
                } else {
                    AicoSpacing.drawerWidth
                }
                val layout = NavigationLayout.forWidth(maxWidth.value)
                if (layout == NavigationLayout.Permanent) {
                    Row(Modifier.fillMaxSize()) {
                        AicoDrawer(
                            state = state,
                            conversations = conversations,
                            backdrop = backdrop,
                            permanent = true,
                            width = drawerWidth,
                            onOpenSpace = shell::openSpace,
                            onNavigate = shell::navigate,
                            onNewChat = {
                                real.newChat()
                                openChat()
                            },
                            onConversation = { id ->
                                real.openConversation(id)
                                openChat()
                            },
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            WorkspaceContent(
                                shell = shell,
                                real = real,
                                comfy = comfy,
                                activeSession = activeSession,
                                linkState = linkState,
                                linkError = linkError,
                                chatState = chatState,
                                draft = draft,
                                pendingImages = pendingImages,
                                skills = skills,
                                selectedSkills = selectedSkills,
                                conversations = conversations,
                                backdrop = backdrop,
                                workflowId = workflowId,
                                onWorkflowId = { workflowId = it },
                                appearance = appearance,
                                glassEnabled = glassEnabled,
                                onCycleAppearance = { appearance = appearance.next() },
                                onGlassEnabled = { glassEnabled = it },
                                onNotice = snackbarHost,
                                onPairQr = { raw ->
                                    scope.launch {
                                        val payload = PairQrParser.parse(raw)
                                        if (payload == null) {
                                            snackbarHost("连接码格式不正确")
                                        } else {
                                            runCatching {
                                                graph.pair(
                                                    baseUrlRaw = payload.baseUrl,
                                                    token = payload.token,
                                                    name = payload.name,
                                                    comfyUrl = payload.comfyUrl,
                                                )
                                            }.onFailure { error ->
                                                snackbarHost(ErrorMessages.messageFor(error))
                                            }
                                        }
                                    }
                                },
                                onPairManual = { url, token ->
                                    scope.launch {
                                        runCatching {
                                            graph.pair(baseUrlRaw = url, token = token, name = null)
                                        }.onFailure { error ->
                                            snackbarHost(ErrorMessages.messageFor(error))
                                        }
                                    }
                                },
                                comfyConnection = comfyConnection,
                                comfyServers = comfyServers,
                                comfyWorkflows = comfyWorkflows,
                                comfySelected = comfySelected,
                                comfyJobs = comfyJobs,
                                comfyActiveJobs = comfyActiveJobs,
                                comfyProgressByPrompt = comfyProgressByPrompt,
                                comfyQueuePaused = comfyQueuePaused,
                                comfyEditor = comfyEditor,
                                comfyOptions = comfyOptions,
                                comfyDiscovered = comfyDiscovered,
                                comfyScanning = comfyScanning,
                                comfyPrompts = comfyPrompts,
                                comfyNotice = comfyNotice,
                            )
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize()) {
                        WorkspaceContent(
                            shell = shell,
                            real = real,
                            comfy = comfy,
                            activeSession = activeSession,
                            linkState = linkState,
                            linkError = linkError,
                            chatState = chatState,
                            draft = draft,
                            pendingImages = pendingImages,
                            skills = skills,
                            selectedSkills = selectedSkills,
                            conversations = conversations,
                            backdrop = backdrop,
                            workflowId = workflowId,
                            onWorkflowId = { workflowId = it },
                            appearance = appearance,
                            glassEnabled = glassEnabled,
                            onCycleAppearance = { appearance = appearance.next() },
                            onGlassEnabled = { glassEnabled = it },
                            onNotice = snackbarHost,
                            onPairQr = { raw ->
                                scope.launch {
                                    val payload = PairQrParser.parse(raw)
                                    if (payload == null) {
                                        snackbarHost("连接码格式不正确")
                                    } else {
                                        runCatching {
                                            graph.pair(
                                                baseUrlRaw = payload.baseUrl,
                                                token = payload.token,
                                                name = payload.name,
                                                comfyUrl = payload.comfyUrl,
                                            )
                                        }.onFailure { error ->
                                            snackbarHost(ErrorMessages.messageFor(error))
                                        }
                                    }
                                }
                            },
                            onPairManual = { url, token ->
                                scope.launch {
                                    runCatching {
                                        graph.pair(baseUrlRaw = url, token = token, name = null)
                                    }.onFailure { error ->
                                        snackbarHost(ErrorMessages.messageFor(error))
                                    }
                                }
                            },
                            comfyConnection = comfyConnection,
                            comfyServers = comfyServers,
                            comfyWorkflows = comfyWorkflows,
                            comfySelected = comfySelected,
                            comfyJobs = comfyJobs,
                            comfyActiveJobs = comfyActiveJobs,
                            comfyProgressByPrompt = comfyProgressByPrompt,
                            comfyQueuePaused = comfyQueuePaused,
                            comfyEditor = comfyEditor,
                            comfyOptions = comfyOptions,
                            comfyDiscovered = comfyDiscovered,
                            comfyScanning = comfyScanning,
                            comfyPrompts = comfyPrompts,
                            comfyNotice = comfyNotice,
                        )
                        if (state.drawerOpen) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.18f))
                                    .clickable(
                                        interactionSource = null,
                                        indication = null,
                                    ) { shell.closeDrawer() },
                            )
                        }
                        AnimatedVisibility(
                            visible = state.drawerOpen,
                            enter = slideInHorizontally { -it } + fadeIn(),
                            exit = slideOutHorizontally { -it } + fadeOut(),
                            modifier = Modifier.align(Alignment.CenterStart),
                        ) {
                            AicoDrawer(
                                state = state,
                                conversations = conversations,
                                backdrop = backdrop,
                                permanent = false,
                                width = drawerWidth,
                                onOpenSpace = shell::openSpace,
                                onNavigate = shell::navigate,
                                onNewChat = {
                                    real.newChat()
                                    openChat()
                                },
                                onConversation = { id ->
                                    real.openConversation(id)
                                    openChat()
                                },
                            )
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 104.dp),
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = colors.raised,
                        contentColor = colors.text,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceContent(
    shell: AicoShellViewModel,
    real: AicoRealViewModel,
    comfy: ComfyRealViewModel,
    activeSession: com.aico.mobile.ActiveSession?,
    linkState: com.aico.mobile.LinkState,
    linkError: String?,
    chatState: AicoChatUiState,
    draft: String,
    pendingImages: List<android.net.Uri>,
    skills: List<com.aico.mobile.data.dto.Skill>,
    selectedSkills: List<com.aico.mobile.data.dto.Skill>,
    conversations: List<com.aico.mobile.data.dto.Conversation>,
    backdrop: Backdrop?,
    workflowId: String,
    onWorkflowId: (String) -> Unit,
    appearance: AppearanceMode,
    glassEnabled: Boolean,
    onCycleAppearance: () -> Unit,
    onGlassEnabled: (Boolean) -> Unit,
    onNotice: (String) -> Unit,
    onPairQr: (String) -> Unit,
    onPairManual: (String, String) -> Unit,
    comfyConnection: com.aico.mobile.data.comfyui.ComfyConnection?,
    comfyServers: List<com.aico.mobile.data.comfyui.ComfySavedServer>,
    comfyWorkflows: List<com.aico.mobile.data.comfyui.ComfyWorkflowSummary>,
    comfySelected: com.aico.mobile.data.comfyui.ComfyWorkflow?,
    comfyJobs: List<com.aico.mobile.data.comfyui.ComfyJob>,
    comfyActiveJobs: List<com.aico.mobile.data.comfyui.ComfyJob>,
    comfyProgressByPrompt: Map<String, com.aico.mobile.data.comfyui.ComfyProgress>,
    comfyQueuePaused: Boolean,
    comfyEditor: ComfyEditorState,
    comfyOptions: ComfyOptionState,
    comfyDiscovered: List<String>,
    comfyScanning: Boolean,
    comfyPrompts: List<com.aico.mobile.data.comfyui.PromptEntry>,
    comfyNotice: String?,
) {
    val state = shell.shell
    val destination = when {
        activeSession == null && state.space == AppSpace.Aico -> AppDestination.Connection
        state.space == AppSpace.Comfy && comfyConnection == null &&
            state.destination != AppDestination.ComfyServers -> AppDestination.ComfyServers
        else -> state.destination
    }
    when (destination) {
        AppDestination.Chat -> AicoRealChatScreen(
            backdrop = backdrop,
            session = activeSession,
            chat = chatState,
            draft = draft,
            onDraftChange = real::updateDraft,
            onSend = real::send,
            onMenu = shell::openDrawer,
            onNewChat = {
                real.newChat()
                shell.navigate(AppDestination.Chat)
            },
            onPickImages = real::addPendingImages,
            onRemoveImage = real::removePendingImage,
            pendingImages = pendingImages,
            skills = skills,
            selectedSkills = selectedSkills,
            onToggleSkill = real::toggleSkill,
            onApprove = real::resolveApproval,
            onCancelRun = real::cancelRun,
            onDisconnect = real::disconnect,
            onRefresh = real::refreshCurrent,
            onNotice = onNotice,
        )

        AppDestination.AicoGallery -> AicoGalleryScreen(
            backdrop = backdrop,
            onMenu = shell::openDrawer,
            onNotice = onNotice,
        )

        AppDestination.Connection -> AicoPairingScreen(
            backdrop = backdrop,
            linkState = linkState,
            error = linkError ?: chatState.error,
            onPairQr = onPairQr,
            onPairManual = onPairManual,
            onNotice = onNotice,
            onMenu = shell::openDrawer,
        )

        AppDestination.Settings -> AicoSettingsScreen(
            backdrop = backdrop,
            appearance = appearance,
            glassEnabled = glassEnabled,
            onCycleAppearance = onCycleAppearance,
            onGlassEnabled = onGlassEnabled,
            onMenu = shell::openDrawer,
            onNotice = onNotice,
        )

        AppDestination.ComfyServers -> ComfyServerScreen(
            backdrop = backdrop,
            connectionName = comfyConnection?.name.orEmpty(),
            connectionUrl = comfyConnection?.baseUrl.orEmpty(),
            connected = comfyConnection != null,
            savedServers = comfyServers,
            discovered = comfyDiscovered,
            scanning = comfyScanning,
            notice = comfyNotice,
            onMenu = shell::openDrawer,
            onTest = { url, user, pass -> comfy.testServer(url, user, pass) },
            onConnect = { url, name, user, pass -> comfy.connect(url, name, user, pass) },
            onConnectSaved = comfy::connectSaved,
            onRemoveSaved = comfy::removeSaved,
            onScan = comfy::scanLan,
            onDisconnect = comfy::disconnect,
        )

        AppDestination.ComfyWorkflows -> ComfyWorkflowRealLibraryScreen(
            backdrop = backdrop,
            workflows = comfyWorkflows,
            selectedId = comfySelected?.id,
            notice = comfyNotice,
            onMenu = shell::openDrawer,
            onSelect = { id ->
                comfy.selectWorkflow(id)
                shell.navigate(AppDestination.ComfyWorkflowEditor)
            },
            onDelete = comfy::deleteWorkflow,
            onRename = comfy::renameWorkflow,
            onDuplicate = comfy::duplicateWorkflow,
            onExport = comfy::exportWorkflow,
            onRestore = comfy::restoreBuiltin,
            onImport = comfy::importWorkflow,
        )

        AppDestination.ComfyWorkflowEditor -> {
            val selectedJob = comfyActiveJobs.firstOrNull { it.workflowId == comfySelected?.id }
            ComfyWorkflowRealEditorScreen(
                backdrop = backdrop,
                workflow = comfySelected,
                connectionUrl = comfyConnection?.baseUrl.orEmpty(),
                editor = comfyEditor,
                options = comfyOptions,
                notice = comfyNotice,
                progress = selectedJob?.let { comfyProgressByPrompt[it.promptId] },
                onMenu = shell::openDrawer,
                onServers = { shell.navigate(AppDestination.ComfyServers) },
                onEditorChange = comfy::updateEditor,
                onSetImage = comfy::setImage,
                onClearImage = comfy::clearImage,
                onSubmit = comfy::submit,
                onCancel = { selectedJob?.let { comfy.cancel(it.id) } },
            )
        }

        AppDestination.ComfyQueue -> ComfyQueueRealScreen(
            backdrop = backdrop,
            jobs = comfyJobs,
            activeJobs = comfyActiveJobs,
            progressByPrompt = comfyProgressByPrompt,
            paused = comfyQueuePaused,
            notice = comfyNotice,
            onMenu = shell::openDrawer,
            onCancelJob = comfy::cancel,
            onTogglePause = { if (comfyQueuePaused) comfy.resumeQueue() else comfy.pauseQueue() },
            onClearServerQueue = comfy::clearServerQueue,
            onOpenGallery = { shell.navigate(AppDestination.ComfyGallery) },
        )

        AppDestination.ComfyGallery -> ComfyGalleryRealScreen(
            backdrop = backdrop,
            jobs = comfyJobs,
            notice = comfyNotice,
            onMenu = shell::openDrawer,
            onNotice = onNotice,
        )

        AppDestination.PromptLibrary -> ComfyPromptRealScreen(
            backdrop = backdrop,
            prompts = comfyPrompts,
            notice = comfyNotice,
            onMenu = shell::openDrawer,
            onUse = { prompt ->
                comfy.usePrompt(prompt)
                shell.navigate(AppDestination.ComfyWorkflowEditor)
            },
            onAdd = comfy::addPrompt,
            onDelete = comfy::deletePrompt,
            onNotice = onNotice,
        )
    }
}
