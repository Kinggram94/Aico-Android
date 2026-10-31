package com.aico.mobile.data.comfyui

/** In-memory generation draft so switching tabs does not reset the form. */
data class ComfyDraftValues(
    val prompt: String = "",
    val negative: String = "",
    val width: String = "",
    val height: String = "",
    val batch: String = "",
    val seed: String = "",
    val customSize: Boolean = false,
    val extraPrompts: Map<String, String> = emptyMap(),
    val loras: Map<String, LoraSetting> = emptyMap(),
)

object ComfyDraftMemory {
    private val drafts = mutableMapOf<String, ComfyDraftValues>()

    fun get(workflowId: String): ComfyDraftValues? = drafts[workflowId]

    fun put(workflowId: String, values: ComfyDraftValues) {
        drafts[workflowId] = values
    }

    fun clear(workflowId: String) {
        drafts.remove(workflowId)
    }
}
