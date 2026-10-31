package com.aico.mobile

import com.aico.mobile.data.comfyui.inferWorkflow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the prompt inference on the workflows shipped in assets/builtin_templates:
 * enhancer system prompts, layer lists and format enums must never surface as
 * editable prompt fields.
 */
class BuiltinTemplateInferenceTest {

    private val bannedLabels = listOf(
        "system",
        "layers",
        "aspect_ratio",
        "megapixels",
        "mtp",
        "sampling_mode",
        "bit_depth",
        "input_color_space",
        "delimiter",
        "sigmas",
    )

    private fun asset(name: String): JsonObject {
        val candidates = listOf(
            File("src/main/assets/builtin_templates/$name"),
            File("app/src/main/assets/builtin_templates/$name"),
        )
        val file = candidates.firstOrNull { it.exists() }
        assertNotNull("builtin template asset not found: $name", file)
        return Json.parseToJsonElement(file!!.readText()) as JsonObject
    }

    @Test
    fun bundledTemplatesExposeOnlyRealPromptFields() {
        for (name in listOf(
                "Moss_T2I.json",
                "Krea2_T2I.json",
                "Krea2_I2I.json",
                "Qwen21_Edit.json",
                "Qwen21_T2I.json",
                "Zimage_T2I.json",
            )) {
            val definition = inferWorkflow(asset(name))
            val labels = mutableListOf<String>()
            definition.positive?.let { labels.add(it.label) }
            definition.negative?.let { labels.add(it.label) }
            definition.extraPrompts.forEach { labels.add(it.label) }
            println("$name -> $labels")
            assertNotNull("$name lost its positive prompt", definition.positive)
            val offenders = labels.filter { label ->
                bannedLabels.any { label.contains(it, ignoreCase = true) }
            }
            assertTrue("$name leaked non-prompt fields: $offenders", offenders.isEmpty())
        }
    }
}
