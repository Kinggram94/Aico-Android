package com.aico.mobile.data.comfyui

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * One-shot bridge from the gallery to the Generate screen.
 *
 * The gallery has no navigation authority; it only offers the picked result,
 * closes itself and asks the shell to switch tabs. Generate consumes the value
 * on composition and assigns it to an image slot.
 */
object ComfyReferenceHandoff {
    val pending = MutableStateFlow<ComfyImageSource?>(null)

    fun offer(source: ComfyImageSource) {
        pending.value = source
    }

    fun consume(): ComfyImageSource? {
        val source = pending.value
        pending.value = null
        return source
    }
}
