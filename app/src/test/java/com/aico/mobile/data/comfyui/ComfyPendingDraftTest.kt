package com.aico.mobile.data.comfyui

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ComfyPendingDraftTest {
    @Test
    fun `pending draft survives json round trip`() {
        val draft = ComfyPendingDraft(
            prompt = "boat",
            negative = "blurry",
            width = 1024,
            height = 768,
            batch = 2,
            seed = 42L,
            steps = 8,
            cfg = 1.0,
            sampler = "euler",
            scheduler = "simple",
            models = mapOf("4/ckpt_name" to "model.safetensors"),
            loras = mapOf("10" to LoraSetting(enabled = false, strength = 0.0)),
            extra = mapOf("12/denoise" to JsonPrimitive(0.8)),
            images = listOf(
                ComfyPendingImage(
                    nodeId = "20",
                    fileName = "ref.png",
                    mime = "image/png",
                    sourceName = "photo.png",
                ),
            ),
        )

        val json = Json { encodeDefaults = true }
        val restored = json.decodeFromString<ComfyPendingDraft>(json.encodeToString(draft))

        assertEquals(draft, restored)
    }

    @Test
    fun `pending draft converts to workflow draft with restored images`() {
        val pending = ComfyPendingDraft(
            prompt = "boat",
            width = 1024,
            models = mapOf("4/ckpt_name" to "model.safetensors"),
            extra = mapOf("12/denoise" to JsonPrimitive(0.8)),
            images = listOf(
                ComfyPendingImage("20", "ref.png", "image/png", "photo.png"),
                ComfyPendingImage("21", "missing.png", "image/png", "photo.png"),
            ),
        )
        val restoredImage = ComfyImageSource(ByteArray(4), "image/png", "photo.png")

        val draft = pending.toWorkflowDraft { image ->
            if (image.nodeId == "20") restoredImage else null
        }

        assertEquals("boat", draft.prompt)
        assertEquals(1024, draft.width)
        assertEquals("model.safetensors", draft.models["4/ckpt_name"])
        assertEquals(JsonPrimitive(0.8), draft.extra["12/denoise"])
        assertEquals("20", draft.imageSources.keys.single())
        assertEquals(restoredImage, draft.imageSources["20"])
        assertNull(draft.imageSources["21"])
        assertNotNull(draft)
    }
}
