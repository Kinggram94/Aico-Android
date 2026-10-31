package com.aico.mobile.ui.comfyui

import com.aico.mobile.data.comfyui.ComfyWorkflow
import com.aico.mobile.data.comfyui.FieldRef
import com.aico.mobile.data.comfyui.ModelField
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Plain text of a workflow literal, without JSON quotes. */
internal fun JsonElement.fieldText(): String = when (this) {
    is JsonPrimitive -> content
    else -> toString()
}

/** Recursively copies a JSON tree so edits never mutate the stored workflow. */
internal fun JsonElement.deepCopyJson(): JsonElement = when (this) {
    is JsonObject -> JsonObject(entries.associate { (key, value) -> key to value.deepCopyJson() })
    is JsonArray -> JsonArray(map { it.deepCopyJson() })
    else -> this
}

/**
 * Applies a new model literal onto a deep copy of the workflow and mirrors it
 * into the inferred definition so the UI updates without a reload.
 */
internal fun ComfyWorkflow.withModelValue(model: ModelField, value: String): ComfyWorkflow {
    val root = apiJson.deepCopyJson() as? JsonObject ?: return this
    val node = root[model.nodeId] as? JsonObject ?: return this
    val inputs = node["inputs"] as? JsonObject ?: return this
    val updatedNode = JsonObject(
        node + ("inputs" to JsonObject(inputs + (model.inputName to JsonPrimitive(value))))
    )
    return copy(
        apiJson = JsonObject(root + (model.nodeId to updatedNode)),
        definition = definition.copy(
            models = definition.models.map { field ->
                if (field.key == model.key) field.copy(currentValue = JsonPrimitive(value)) else field
            },
        ),
    )
}

/**
 * Applies a new literal for any inferred field and mirrors it into the
 * definition so parameter edits on the sampling page are visible immediately.
 */
internal fun ComfyWorkflow.withFieldValue(field: FieldRef, value: JsonElement): ComfyWorkflow {
    val root = apiJson.deepCopyJson() as? JsonObject ?: return this
    val node = root[field.nodeId] as? JsonObject ?: return this
    val inputs = node["inputs"] as? JsonObject ?: return this
    val updatedNode = JsonObject(
        node + ("inputs" to JsonObject(inputs + (field.inputName to value)))
    )
    val updatedField = field.copy(currentValue = value)
    fun replace(candidate: FieldRef?): FieldRef? =
        if (candidate?.key == field.key) updatedField else candidate
    val size = definition.size?.let { target ->
        target.copy(
            width = replace(target.width) ?: target.width,
            height = replace(target.height) ?: target.height,
            batch = target.batch?.let { replace(it) },
        )
    }
    return copy(
        apiJson = JsonObject(root + (field.nodeId to updatedNode)),
        definition = definition.copy(
            positive = replace(definition.positive),
            negative = replace(definition.negative),
            extraPrompts = definition.extraPrompts.map { candidate ->
                if (candidate.key == field.key) updatedField else candidate
            },
            seed = replace(definition.seed),
            steps = replace(definition.steps),
            cfg = replace(definition.cfg),
            sampler = replace(definition.sampler),
            scheduler = replace(definition.scheduler),
            batch = replace(definition.batch),
            size = size,
            generic = definition.generic.map { candidate ->
                if (candidate.key == field.key) updatedField else candidate
            },
        ),
    )
}

/** True when at least one of the common sampling fields can be edited. */
internal fun ComfyWorkflow.hasSamplingFields(): Boolean =
    definition.steps != null ||
        definition.cfg != null ||
        definition.sampler != null ||
        definition.scheduler != null

/**
 * Turns an import failure into the Chinese hint the library promises.
 *
 * The core inference layer already rejects UI-format documents, but the
 * message can arrive wrapped (or from a file-format error), so the UI folds
 * every API/UI-format failure into one actionable sentence.
 */
internal fun workflowImportError(message: String?): String {
    val text = message?.trim().orEmpty()
    val uiFormat = text.contains("界面格式") ||
        text.contains("UI 格式") ||
        text.contains("请在 ComfyUI 里导出 API 格式")
    return if (uiFormat) {
        "请在 ComfyUI 导出 API 格式工作流（界面格式无法直接运行）"
    } else {
        text.ifBlank { "导入失败，请检查文件" }
    }
}
