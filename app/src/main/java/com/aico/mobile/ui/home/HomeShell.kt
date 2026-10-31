package com.aico.mobile.ui.home

import com.aico.mobile.ui.components.AicoGlassDialog
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aico.mobile.ActiveSession
import com.aico.mobile.AppGraph
import com.aico.mobile.LinkState
import com.aico.mobile.R
import com.aico.mobile.data.api.UnauthorizedException
import com.aico.mobile.data.dto.Conversation
import com.aico.mobile.ui.comfyui.ComfyUiShell
import com.aico.mobile.ui.components.DonateFooter
import com.aico.mobile.ui.components.liquidGlass
import com.aico.mobile.ui.mode.AppMode
import com.aico.mobile.ui.mode.AppModeSheet
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGlassHairline
import com.aico.mobile.ui.theme.AicoGlassPanelTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoOnPrimary
import com.aico.mobile.ui.theme.AicoSuccess
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoWarning
import com.aico.mobile.util.ErrorMessages
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HomeEntryMode { Auto, Existing, New }

/** A request from the shell (drawer, mode sheet, new-chat) to the home screen. */
data class HomeEntry(
    val mode: HomeEntryMode,
    val conversationId: String? = null,
    val token: Int = 0,
)

@Composable
fun HomeShell(graph: AppGraph) {
    val active by graph.active.collectAsStateWithLifecycle()
    val session = active ?: return
    val nav = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val shellBackdrop = rememberLayerBackdrop()
    val scope = rememberCoroutineScope()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: "home"

    var homeEntry by remember { mutableStateOf(HomeEntry(HomeEntryMode.Auto)) }
    var activeConversationId by remember { mutableStateOf<String?>(null) }
    var conversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var conversationsLoading by remember { mutableStateOf(false) }
    var conversationsError by remember { mutableStateOf<String?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<Conversation?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val uiPrefs = remember(context) { context.getSharedPreferences("aico_ui", Context.MODE_PRIVATE) }
    var mode by rememberSaveable {
        mutableStateOf(
            runCatching {
                AppMode.valueOf(uiPrefs.getString("lastMode", AppMode.Aico.name).orEmpty())
            }.getOrDefault(AppMode.Aico),
        )
    }
    LaunchedEffect(mode) { uiPrefs.edit().putString("lastMode", mode.name).apply() }
    var showModeSheet by remember { mutableStateOf(false) }

    suspend fun loadConversations() {
        conversationsLoading = true
        try {
            conversations = session.client.conversations()
            conversationsError = null
            graph.markOnline()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: UnauthorizedException) {
            graph.markExpired()
            conversationsError = ErrorMessages.EXPIRED
        } catch (exception: Exception) {
            conversationsError = ErrorMessages.messageFor(exception)
        } finally {
            conversationsLoading = false
        }
    }

    val drawerOpen = drawerState.isOpen
    LaunchedEffect(drawerOpen, reloadTick, session.connection.id) {
        if (drawerOpen) loadConversations()
    }

    fun goHome(entry: HomeEntry) {
        homeEntry = entry
        scope.launch { drawerState.close() }
        val popped = nav.popBackStack("home", inclusive = false)
        if (!popped) {
            nav.navigate("home") { launchSingleTop = true }
        }
    }

    fun openNewChat() {
        activeConversationId = null
        goHome(HomeEntry(HomeEntryMode.New, token = homeEntry.token + 1))
    }

    fun openConversation(id: String) {
        activeConversationId = id
        goHome(HomeEntry(HomeEntryMode.Existing, id, homeEntry.token + 1))
    }

    fun deleteConversation(conversation: Conversation) {
        if (deleting) return
        scope.launch {
            deleting = true
            try {
                session.client.deleteConversation(conversation.id)
                conversations = conversations.filterNot { it.id == conversation.id }
                pendingDelete = null
                if (activeConversationId == conversation.id ||
                    homeEntry.conversationId == conversation.id
                ) {
                    // The open chat no longer exists: fall back to an empty new chat
                    // instead of leaving the screen polling a deleted conversation.
                    openNewChat()
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: UnauthorizedException) {
                graph.markExpired()
                pendingDelete = null
            } catch (exception: Exception) {
                Toast.makeText(
                    context,
                    ErrorMessages.messageFor(exception),
                    Toast.LENGTH_SHORT,
                ).show()
            } finally {
                deleting = false
            }
        }
    }

    fun closeDrawer() {
        scope.launch { drawerState.close() }
    }

    fun openGallery() {
        scope.launch {
            drawerState.close()
            nav.navigate("gallery") { launchSingleTop = true }
        }
    }

    fun repair() {
        closeDrawer()
        graph.disconnect()
    }

    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            fadeIn(tween(180)) togetherWith fadeOut(tween(120))
        },
        label = "app-mode",
        modifier = Modifier.fillMaxSize(),
    ) { currentMode ->
        if (currentMode == AppMode.ComfyUi) {
            ComfyUiShell(
                graph = graph,
                onOpenModeSheet = { showModeSheet = true },
            )
        } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = route == "home",
            scrimColor = Color.Black.copy(alpha = 0.18f),
            drawerContent = {
                AicoDrawer(
                    backdrop = shellBackdrop,
                    graph = graph,
                    activeConversationId = activeConversationId,
                    conversations = conversations,
                    loading = conversationsLoading,
                    error = conversationsError,
                    onReload = { reloadTick += 1 },
                    onSelectConversation = { openConversation(it) },
                    onDeleteConversation = { pendingDelete = it },
                    onOpenGallery = { openGallery() },
                )
            },
        ) {
            Box(Modifier.fillMaxSize().layerBackdrop(shellBackdrop)) {
            NavHost(
                navController = nav,
                startDestination = "home",
                modifier = Modifier.fillMaxSize(),
            ) {
                composable("home") {
                    HomeScreen(
                        graph = graph,
                        entry = homeEntry,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onNewChat = { openNewChat() },
                        onOpenModeSheet = { showModeSheet = true },
                        onRepair = { repair() },
                        onConversationActive = { id ->
                            activeConversationId = id
                            // Once a conversation is loaded/created/branched, remember it
                            // so returning from another mode restores the same chat.
                            if (id != null &&
                                (homeEntry.mode != HomeEntryMode.Existing ||
                                    homeEntry.conversationId != id)
                            ) {
                                homeEntry = homeEntry.copy(
                                    mode = HomeEntryMode.Existing,
                                    conversationId = id,
                                )
                            }
                        },
                    )
                }
                composable("gallery") {
                    AicoGalleryScreen(
                        graph = graph,
                        onBack = { nav.popBackStack() },
                    )
                }
            }
            }
        }
    }
    }

    if (showModeSheet) {
        AppModeSheet(
            current = mode,
            onSelect = { selected ->
                mode = selected
                showModeSheet = false
                if (selected == AppMode.Aico) {
                    scope.launch { drawerState.close() }
                }
            },
            onDismiss = { showModeSheet = false },
            backdrop = shellBackdrop,
        )
    }

    pendingDelete?.let { conversation ->
        AicoGlassDialog(
            onDismissRequest = { if (!deleting) pendingDelete = null },
            title = { Text("删除会话", color = AicoText) },
            text = {
                Text(
                    "删除「${conversation.title.ifBlank { "新对话" }}」？" +
                        "电脑端的这个会话也会被删除，且无法恢复。",
                    color = AicoMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { deleteConversation(conversation) },
                    enabled = !deleting,
                ) {
                    Text(if (deleting) "删除中…" else "删除", color = AicoDanger)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    enabled = !deleting,
                ) { Text("取消", color = AicoMuted) }
            },
        )
    }
}

@Composable
private fun AicoDrawer(
    backdrop: LayerBackdrop,
    graph: AppGraph,
    activeConversationId: String?,
    conversations: List<Conversation>,
    loading: Boolean,
    error: String?,
    onReload: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (Conversation) -> Unit,
    onOpenGallery: () -> Unit,
) {
    val linkState by graph.linkState.collectAsStateWithLifecycle()
    val lastError by graph.lastError.collectAsStateWithLifecycle()
    val shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)

    ModalDrawerSheet(
        drawerContainerColor = Color.Transparent,
        drawerContentColor = AicoText,
        drawerShape = shape,
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.fillMaxHeight().width(320.dp),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .liquidGlass(
                    backdrop = backdrop,
                    shape = shape,
                    tint = AicoGlassPanelTint,
                    blurRadius = 28.dp,
                    refractionHeight = 18.dp,
                    refractionAmount = 22.dp,
                    chromaticAberration = false,
                )
                .clip(shape),
        ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.aico_mark),
                    contentDescription = "Aico",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(40.dp).clip(CircleShape),
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text(
                        "Aico",
                        style = MaterialTheme.typography.titleLarge,
                        color = AicoText,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .background(linkColor(linkState), CircleShape),
                        )
                        Text(
                            text = linkLabel(linkState),
                            color = AicoMuted,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }

            if (linkState == LinkState.Offline || linkState == LinkState.Expired) {
                Text(
                    text = lastError ?: if (linkState == LinkState.Expired) {
                        ErrorMessages.EXPIRED
                    } else {
                        "连接已断开"
                    },
                    color = if (linkState == LinkState.Expired) AicoDanger else AicoWarning,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            HorizontalDivider(
                color = AicoGlassHairline,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )

            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "最近会话",
                    color = AicoMuted,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = AicoMuted,
                    )
                }
                IconButton(onClick = onReload) {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = "刷新会话",
                        tint = AicoMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            error?.let {
                Text(
                    it,
                    color = AicoDanger,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    conversations.isEmpty() && !loading && error == null -> {
                        Text(
                            "还没有对话",
                            color = AicoMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                start = 10.dp,
                                end = 10.dp,
                                top = 2.dp,
                                bottom = 10.dp,
                            ),
                        ) {
                            items(conversations, key = { it.id }) { conversation ->
                                ConversationRow(
                                    conversation = conversation,
                                    selected = conversation.id == activeConversationId,
                                    onClick = { onSelectConversation(conversation.id) },
                                    onDelete = { onDeleteConversation(conversation) },
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = AicoGlassHairline, modifier = Modifier.padding(horizontal = 20.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DonateFooter(Modifier.weight(1f))
                ThemeToggleButton()
                GalleryButton(onOpenGallery)
            }
        }
        }
    }
}

@Composable
private fun ThemeToggleButton() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val dark = com.aico.mobile.ui.theme.AicoThemeState.mode ==
        com.aico.mobile.ui.theme.AicoThemeMode.Dark
    Box(
        Modifier
            .padding(end = 8.dp)
            .size(38.dp)
            .clip(CircleShape)
            .background(AicoGlassCardTint, CircleShape)
            .border(1.dp, AicoGlassBorder, CircleShape)
            .clickable {
                com.aico.mobile.ui.theme.AicoThemeState.setMode(
                    context,
                    if (dark) com.aico.mobile.ui.theme.AicoThemeMode.Light
                    else com.aico.mobile.ui.theme.AicoThemeMode.Dark,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = if (dark) "切换浅色模式" else "切换深色模式",
            tint = AicoText,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun GalleryButton(onClick: () -> Unit) {
    Box(
        Modifier
            .padding(end = 16.dp)
            .size(38.dp)
            .clip(CircleShape)
            .background(AicoGlassCardTint, CircleShape)
            .border(1.dp, AicoGlassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Outlined.PhotoLibrary,
            contentDescription = "全部图片",
            tint = AicoText,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun ConversationRow(
    conversation: Conversation,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) AicoGlassCardTint else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(1.dp, AicoGlassBorder, RoundedCornerShape(14.dp))
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 2.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                conversation.title.ifBlank { "新对话" },
                color = AicoText,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                conversation.lastMessage.ifBlank { "暂无消息" }
                    .replace('\n', ' ')
                    .take(48),
                color = AicoMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            formatConversationTime(conversation.lastMessageAt ?: conversation.updatedAt),
            color = AicoMuted,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 8.dp),
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = "删除会话",
                tint = AicoMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

internal fun linkLabel(state: LinkState): String = when (state) {
    LinkState.Online -> "已连接"
    LinkState.Offline -> "连接中断"
    LinkState.Expired -> "连接已过期"
    LinkState.Unknown -> "检查连接中"
}

internal fun linkColor(state: LinkState): Color = when (state) {
    LinkState.Online -> AicoSuccess
    LinkState.Offline -> AicoWarning
    LinkState.Expired -> AicoDanger
    LinkState.Unknown -> AicoMuted
}

private fun formatConversationTime(ms: Long): String {
    if (ms <= 0) return ""
    return SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(ms))
}
