package com.aico.mobile.data.comfyui

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ComfyWorkflowDuplicateTest {
    @Test
    fun `duplicate creates an editable copy without builtin identity`() {
        val original = ComfyWorkflow(
            id = "builtin-krea2-t2i",
            name = "Krea2 文生图",
            apiJson = Json.parseToJsonElement("""{"1":{"class_type":"SaveImage","inputs":{}}}""") as JsonObject,
            definition = WorkflowDefinition(),
            createdAt = 1L,
            updatedAt = 2L,
            builtin = true,
            templateVersion = 3,
        )

        val copy = original.duplicateCopy(id = "copy-id", name = "Krea2 副本", now = 99L)

        assertEquals("copy-id", copy.id)
        assertEquals("Krea2 副本", copy.name)
        assertEquals(original.apiJson, copy.apiJson)
        assertEquals(99L, copy.createdAt)
        assertEquals(99L, copy.updatedAt)
        assertFalse(copy.builtin)
        assertEquals(0, copy.templateVersion)
        assertNotEquals(original.id, copy.id)
    }
}
