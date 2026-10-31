package com.aico.mobile.ui.redesign

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class AicoShellViewModel : ViewModel() {
    var shell by mutableStateOf(AicoShellState())
        private set

    var messages by mutableStateOf(PreviewData.chat)
        private set

    var draft by mutableStateOf("")
        private set

    fun openDrawer() {
        shell = shell.openDrawer()
    }

    fun closeDrawer() {
        shell = shell.closeDrawer()
    }

    fun navigate(destination: AppDestination) {
        shell = shell.navigate(destination)
    }

    fun openSpace(space: AppSpace) {
        shell = shell.openSpace(space)
    }

    fun selectConversation(conversation: PreviewConversation) {
        messages = PreviewData.chat
        shell = shell.copy(aicoDestination = AppDestination.Chat, drawerOpen = false)
    }

    fun newChat() {
        messages = emptyList()
        draft = ""
        shell = shell.copy(aicoDestination = AppDestination.Chat, drawerOpen = false)
    }

    fun updateDraft(value: String) {
        draft = value
    }

    fun sendDraft() {
        val text = draft.trim()
        if (text.isEmpty()) return
        messages = messages + PreviewMessage(
            id = "local-${messages.size}",
            fromUser = true,
            text = text,
        )
        draft = ""
    }
}
