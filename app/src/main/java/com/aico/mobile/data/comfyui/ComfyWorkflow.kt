package com.aico.mobile.data.comfyui

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

@Serializable
enum class FieldKind { TEXT, INT, FLOAT, BOOLEAN, COMBO }

/**
 * One editable literal input of an API-format workflow.
 *
 * [currentValue] is the literal stored in the exported JSON; inputs that are
 * links (`["4", 0]`) are never exposed as fields, because editing them would
 * silently break the graph.
 */
@Serializable
data class FieldRef(
    val nodeId: String,
    val classType: String,
    val inputName: String,
    val label: String = inputName,
    val kind: FieldKind = FieldKind.TEXT,
    val currentValue: JsonElement = JsonPrimitive(""),
    val min: Double? = null,
    val max: Double? = null,
    val step: Double? = null,
) {
    /** Stable key used by drafts: `"<nodeId>/<inputName>"`. */
    val key: String get() = "$nodeId/$inputName"
}

@Serializable
data class ImageSlot(
    val nodeId: String,
    val inputName: String,
    val label: String,
)

@Serializable
enum class ModelOptionSource { CHECKPOINTS, VAE, LORAS }

@Serializable
data class ModelField(
    val nodeId: String,
    val classType: String,
    val inputName: String,
    val label: String,
    val currentValue: JsonElement = JsonPrimitive(""),
    val optionsSource: ModelOptionSource,
) {
    val key: String get() = "$nodeId/$inputName"
}

@Serializable
data class LoraField(
    val nodeId: String,
    val classType: String,
    val inputName: String,
    val label: String,
    val currentValue: JsonElement = JsonPrimitive(""),
    val strengthModel: FieldRef? = null,
    val strengthClip: FieldRef? = null,
)

@Serializable
data class SizeTarget(
    val nodeId: String,
    val classType: String,
    val width: FieldRef,
    val height: FieldRef,
    val batch: FieldRef? = null,
)

@Serializable
data class SamplingDefaults(
    val steps: JsonElement? = null,
    val cfg: JsonElement? = null,
    val sampler: JsonElement? = null,
    val scheduler: JsonElement? = null,
)

@Serializable
data class WorkflowDefinition(
    val positive: FieldRef? = null,
    val negative: FieldRef? = null,
    /** Additional literal prompt inputs (multi-encoder / custom text nodes). */
    val extraPrompts: List<FieldRef> = emptyList(),
    val images: List<ImageSlot> = emptyList(),
    val size: SizeTarget? = null,
    val seed: FieldRef? = null,
    val steps: FieldRef? = null,
    val cfg: FieldRef? = null,
    val sampler: FieldRef? = null,
    val scheduler: FieldRef? = null,
    val batch: FieldRef? = null,
    val models: List<ModelField> = emptyList(),
    val loras: List<LoraField> = emptyList(),
    val outputs: List<String> = emptyList(),
    val generic: List<FieldRef> = emptyList(),
)

fun ComfyWorkflow.duplicateCopy(id: String, name: String, now: Long): ComfyWorkflow = copy(
    id = id,
    name = name,
    createdAt = now,
    updatedAt = now,
    samplingDefaults = definition.snapshotSampling(),
    builtin = false,
    templateVersion = 0,
)

fun WorkflowDefinition.snapshotSampling(): SamplingDefaults = SamplingDefaults(
    steps = steps?.currentValue,
    cfg = cfg?.currentValue,
    sampler = sampler?.currentValue,
    scheduler = scheduler?.currentValue,
)

@Serializable
data class ComfyWorkflow(
    val id: String,
    val name: String,
    val apiJson: JsonObject,
    val definition: WorkflowDefinition,
    val createdAt: Long,
    val updatedAt: Long,
    /** Import-time sampling values; editable settings remain in [definition]. */
    val samplingDefaults: SamplingDefaults? = null,
    val builtin: Boolean = false,
    val templateVersion: Int = 0,
    /** Card palette index; -1 keeps the deterministic hash colour. */
    val tintIndex: Int = -1,
)

/** A picked image that still has to be uploaded before submission. */
class ComfyImageSource(
    val bytes: ByteArray,
    val mime: String,
    val name: String,
)

@Serializable
data class LoraSetting(
    val enabled: Boolean = true,
    val strength: Double? = null,
    val clipStrength: Double? = null,
    /** Per-run LoRA file override; null keeps the workflow value. */
    val name: String? = null,
)

@Serializable
data class ComfyPendingImage(
    val nodeId: String,
    val fileName: String,
    val mime: String = "image/png",
    val sourceName: String = "",
)

@Serializable
data class ComfyPendingDraft(
    val prompt: String? = null,
    val negative: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val batch: Int? = null,
    val seed: Long? = null,
    val steps: Int? = null,
    val cfg: Double? = null,
    val sampler: String? = null,
    val scheduler: String? = null,
    val models: Map<String, String> = emptyMap(),
    val loras: Map<String, LoraSetting> = emptyMap(),
    val extra: Map<String, JsonElement> = emptyMap(),
    val images: List<ComfyPendingImage> = emptyList(),
)

fun ComfyPendingDraft.toWorkflowDraft(
    imageLoader: (ComfyPendingImage) -> ComfyImageSource?,
): WorkflowDraft = WorkflowDraft(
    prompt = prompt,
    negative = negative,
    images = emptyMap(),
    imageSources = images.mapNotNull { image ->
        imageLoader(image)?.let { source -> image.nodeId to source }
    }.toMap(),
    width = width,
    height = height,
    batch = batch,
    seed = seed,
    steps = steps,
    cfg = cfg,
    sampler = sampler,
    scheduler = scheduler,
    models = models,
    loras = loras,
    extra = extra,
)

/**
 * User-editable values for one submission. Null (or an absent map entry) means
 * "keep whatever the workflow already contains"; blank text is applied as-is.
 */
data class WorkflowDraft(
    val prompt: String? = null,
    val negative: String? = null,
    /** nodeId -> filename already present in ComfyUI's input folder. */
    val images: Map<String, String> = emptyMap(),
    /** nodeId -> local image that [ComfyUiRepository] uploads before building. */
    val imageSources: Map<String, ComfyImageSource> = emptyMap(),
    val width: Int? = null,
    val height: Int? = null,
    val batch: Int? = null,
    val seed: Long? = null,
    val steps: Int? = null,
    val cfg: Double? = null,
    val sampler: String? = null,
    val scheduler: String? = null,
    /** "<nodeId>/<inputName>" -> value (checkpoint, VAE, ...). */
    val models: Map<String, String> = emptyMap(),
    /** nodeId -> enabled/strength. */
    val loras: Map<String, LoraSetting> = emptyMap(),
    /** "<nodeId>/<inputName>" -> literal for advanced/generic fields. */
    val extra: Map<String, JsonElement> = emptyMap(),
)

private val SAMPLER_CLASSES = setOf("KSampler", "KSamplerAdvanced", "QwenImage21FastSampler")
private val TEXT_ENCODER_CLASSES = setOf(
    "CLIPTextEncode",
    "CLIPTextEncodeSDXL",
    "CLIPTextEncodeFlux",
    "TextEncodeQwenImage",
    "TextEncodeQwenImage21",
    "TextEncodeQwenImageEdit",
    "TextEncodeFlux",
)
private val LATENT_CLASSES = setOf("EmptyLatentImage", "EmptySD3LatentImage", "EmptyFlux2LatentImage")
private val OUTPUT_CLASSES = setOf("SaveImage", "SaveImageAdvanced", "PreviewImage")

private class ApiNode(
    val id: String,
    val classType: String,
    val title: String?,
    val inputs: JsonObject,
) {
    fun literal(name: String): JsonPrimitive? =
        (inputs[name] as? JsonPrimitive)?.takeIf { it !is JsonNull }

    fun linkNodeId(name: String): String? =
        (inputs[name] as? JsonArray)?.firstOrNull()?.jsonPrimitive?.contentOrNull

    fun label(fallback: String): String = title?.takeIf { it.isNotBlank() } ?: fallback
}

private fun kindOf(value: JsonPrimitive): FieldKind = when {
    value.isString -> FieldKind.TEXT
    value.booleanOrNull != null -> FieldKind.BOOLEAN
    value.intOrNull != null -> FieldKind.INT
    value.doubleOrNull != null -> FieldKind.FLOAT
    else -> FieldKind.TEXT
}

private fun literalField(
    node: ApiNode?,
    inputName: String,
    label: String,
    kind: FieldKind? = null,
): FieldRef? {
    if (node == null) return null
    val value = node.literal(inputName) ?: return null
    return FieldRef(
        nodeId = node.id,
        classType = node.classType,
        inputName = inputName,
        label = label,
        kind = kind ?: kindOf(value),
        currentValue = value,
    )
}

private fun encoderTextInput(node: ApiNode): String? = when {
    node.classType == "CLIPTextEncodeSDXL" -> listOf("text_g", "text", "text_l")
        .firstOrNull { node.literal(it)?.isString == true }
    node.classType.startsWith("TextEncodeQwen") -> listOf("prompt", "text")
        .firstOrNull { node.literal(it)?.isString == true }
    node.classType in TEXT_ENCODER_CLASSES -> listOf("text", "prompt")
        .firstOrNull { node.literal(it)?.isString == true }
    else -> null
}

/** Literal inputs that carry prompt text, including custom text nodes. */
private val PROMPT_INPUT_NAMES = setOf(
    "prompt",
    "text",
    "positive",
    "positive_prompt",
    "positive_text",
    "negative_prompt",
    "negative",
    "neg_prompt",
    "negative_text",
    "text_g",
    "text_l",
    "clip_g",
    "clip_l",
    "string",
    "value",
    "text_value",
    "content",
)

private fun isPromptInputName(name: String): Boolean {
    val normalized = name.lowercase()
    return normalized in PROMPT_INPUT_NAMES ||
        normalized.contains("prompt") ||
        normalized.contains("caption") ||
        normalized.contains("text")
}

private val NEGATIVE_INPUT_NAMES = setOf(
    "negative_prompt",
    "negative",
    "neg_prompt",
    "negative_text",
)

/**
 * Prompt-enhancer templates keep a fixed instruction node next to the user text
 * (title says "System prompt"). Editing it is never the user's intent, and
 * showing it buries the real prompt fields.
 */
private fun isSystemPromptNode(node: ApiNode): Boolean =
    node.title?.contains("system", ignoreCase = true) == true

private fun promptInputs(
    node: ApiNode,
    includeNegative: Boolean = true,
): List<Pair<String, JsonPrimitive>> {
    val matched = node.inputs.entries.mapNotNull { (name, element) ->
        if (!isPromptInputName(name)) return@mapNotNull null
        if (!includeNegative && name.lowercase() in NEGATIVE_INPUT_NAMES) return@mapNotNull null
        val value = element as? JsonPrimitive ?: return@mapNotNull null
        if (value is JsonNull || !value.isString) return@mapNotNull null
        name to value
    }
    if (matched.isNotEmpty()) return matched

    // Custom text nodes often use an arbitrary input name; fall back to their
    // title/class so their literal strings still become editable prompts.
    if (node.classType.contains("Loader", ignoreCase = true) ||
        node.classType in SAMPLER_CLASSES ||
        node.classType in LATENT_CLASSES ||
        node.classType in OUTPUT_CLASSES
    ) {
        return emptyList()
    }
    val title = node.title?.lowercase().orEmpty()
    val looksLikeTextNode = node.classType.contains("text", ignoreCase = true) ||
        node.classType.contains("string", ignoreCase = true) ||
        title.contains("提示词") ||
        title.contains("文本") ||
        title.contains("文字") ||
        title.contains("prompt") ||
        title.contains("text")
    if (!looksLikeTextNode) return emptyList()
    return node.inputs.entries.mapNotNull { (name, element) ->
        val value = element as? JsonPrimitive ?: return@mapNotNull null
        if (value is JsonNull || !value.isString) return@mapNotNull null
        val key = name.lowercase()
        if (key in NON_PROMPT_STRING_INPUTS) return@mapNotNull null
        if (!includeNegative && key in NEGATIVE_INPUT_NAMES) return@mapNotNull null
        name to value
    }.take(6)
}

/** Catches dedicated negative inputs such as Qwen's `negative_prompt`. */
private fun explicitNegativeText(nodes: List<ApiNode>, positive: TextLiteral?): TextLiteral? {
    val names = listOf("negative_prompt", "negative", "neg_prompt", "negative_text")
    for (node in nodes) {
        val input = names.firstOrNull { node.literal(it)?.isString == true } ?: continue
        if (positive?.node?.id == node.id && positive.inputName == input) continue
        return TextLiteral(node, input, node.literal(input)!!)
    }
    for (node in nodes) {
        val title = node.title?.lowercase().orEmpty()
        if (!title.contains("负") && !title.contains("negative")) continue
        val input = listOf("text", "prompt").firstOrNull { node.literal(it)?.isString == true }
            ?: continue
        if (positive?.node?.id == node.id && positive.inputName == input) continue
        return TextLiteral(node, input, node.literal(input)!!)
    }
    return null
}

private class TextLiteral(val node: ApiNode, val inputName: String, val value: JsonPrimitive)

private fun textLiteral(node: ApiNode?): TextLiteral? {
    if (node == null || node.classType !in TEXT_ENCODER_CLASSES) return null
    val inputName = encoderTextInput(node) ?: return null
    val value = node.literal(inputName) ?: return null
    if (!value.isString) return null
    return TextLiteral(node, inputName, value)
}

private fun textKey(text: TextLiteral): String = "${text.node.id}/${text.inputName}"

private val NON_PROMPT_STRING_INPUTS = setOf(
    "image",
    "mtp",
    "sampling_mode",
    "delimiter",
    "system_prompt",
    "aspect_ratio",
    "sigmas",
    "clip",
    "model",
    "vae",
    "lora_name",
    "ckpt_name",
    "unet_name",
    "clip_name",
    "vae_name",
    "filename_prefix",
    "upload",
    "sampler_name",
    "scheduler",
    "control_after_generate",
    "upscale_method",
    "resize_mode",
    "crop",
    "format",
    "output_format",
    "save_format",
    "mode",
    "type",
    "device",
    "dtype",
    "precision",
    "weight_dtype",
    "clip_type",
    "attention",
    "interpolation",
    "method",
)

/**
 * Walks the conditioning graph from a sampler input. Workflows often combine
 * several text nodes (ConditioningCombine, custom text boxes), so every
 * reachable literal prompt is collected instead of only the direct link.
 */
private fun collectPromptTexts(
    startId: String?,
    byId: Map<String, ApiNode>,
    includeNegative: Boolean,
): List<TextLiteral> {
    val result = mutableListOf<TextLiteral>()
    val visited = mutableSetOf<String>()
    fun visit(id: String, depth: Int) {
        if (depth > 12 || !visited.add(id)) return
        val node = byId[id] ?: return
        if (isSystemPromptNode(node)) return
        val inputs = promptInputs(node, includeNegative)
        if (inputs.isNotEmpty()) {
            inputs.forEach { (name, value) -> result += TextLiteral(node, name, value) }
            return
        }
        // Some workflows feed encoders from primitive string nodes whose class
        // and input name are arbitrary; inside the conditioning chain a lone
        // literal string is safe to treat as prompt text.
        val strings = node.inputs.entries.mapNotNull { (name, element) ->
            val key = name.lowercase()
            if (key in NON_PROMPT_STRING_INPUTS) return@mapNotNull null
            if (!includeNegative && key in NEGATIVE_INPUT_NAMES) return@mapNotNull null
            val value = element as? JsonPrimitive ?: return@mapNotNull null
            if (value is JsonNull || !value.isString) return@mapNotNull null
            name to value
        }
        if (strings.size == 1) {
            result += TextLiteral(node, strings[0].first, strings[0].second)
            return
        }
        for (element in node.inputs.values) {
            val link = (element as? JsonArray)?.firstOrNull()?.jsonPrimitive?.contentOrNull
                ?: continue
            visit(link, depth + 1)
        }
    }
    if (startId != null) visit(startId, 0)
    return result
}

private fun promptField(text: TextLiteral, label: String): FieldRef = FieldRef(
    nodeId = text.node.id,
    classType = text.node.classType,
    inputName = text.inputName,
    label = label,
    kind = FieldKind.TEXT,
    currentValue = text.value,
)

/**
 * Infers editable targets from a ComfyUI API-format workflow.
 *
 * Throws [IllegalArgumentException] with a user-facing Chinese message when the
 * document is UI format (which cannot be executed directly) or has no output.
 */
fun inferWorkflow(apiJson: JsonObject): WorkflowDefinition {
    require(apiJson["nodes"] !is JsonArray && apiJson["links"] !is JsonArray) {
        "请在 ComfyUI 里导出 API 格式工作流（界面格式的工作流无法直接运行）"
    }
    val nodes = apiJson.entries
        .mapNotNull { (id, element) ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val classType = obj["class_type"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            ApiNode(
                id = id,
                classType = classType,
                title = (obj["_meta"] as? JsonObject)
                    ?.get("title")?.jsonPrimitive?.contentOrNull,
                inputs = (obj["inputs"] as? JsonObject) ?: JsonObject(emptyMap()),
            )
        }
        .sortedWith(compareBy({ it.id.toIntOrNull() ?: Int.MAX_VALUE }, { it.id }))
    require(nodes.isNotEmpty()) { "工作流为空，或不是 ComfyUI API 格式" }

    val byId = nodes.associateBy { it.id }
    val samplerNode = nodes.firstOrNull { it.classType in SAMPLER_CLASSES }
    // Custom-advanced graphs wire conditioning through a guider (CFGGuider +
    // SamplerCustomAdvanced) instead of a KSampler.
    val conditioningNode = samplerNode ?: nodes.firstOrNull {
        it.inputs.containsKey("positive") && it.inputs.containsKey("negative")
    }

    // Resolve the sampler conditioning links first; fall back to the first and
    // second literal text encoders when a workflow wires them indirectly.
    val positiveEncoderId = conditioningNode?.linkNodeId("positive")
    val negativeEncoderId = conditioningNode?.linkNodeId("negative")
    val literals = nodes.filter { it.classType in TEXT_ENCODER_CLASSES }.mapNotNull { textLiteral(it) }
    val positiveLinked = collectPromptTexts(positiveEncoderId, byId, includeNegative = false)
    val negativeLinked = collectPromptTexts(negativeEncoderId, byId, includeNegative = true)
    val positiveKeys = positiveLinked.map(::textKey).toSet()
    val positiveText = positiveLinked.firstOrNull()
        ?: literals.firstOrNull { it.node.id != negativeEncoderId }
        ?: literals.firstOrNull()
    val primaryKey = positiveText?.let(::textKey)
    val negativeText = explicitNegativeText(nodes, positiveText)
        ?: negativeLinked.firstOrNull {
            val key = textKey(it)
            key != primaryKey && key !in positiveKeys
        }
        ?: if (positiveLinked.isEmpty() && negativeLinked.isEmpty()) {
            literals.firstOrNull { textKey(it) != primaryKey }
        } else {
            null
        }

    val positive = positiveText?.let { promptField(it, "正向提示词") }
    val negative = negativeText?.let { promptField(it, "负面提示词") }

    val consumed = mutableSetOf<String>()
    fun consume(nodeId: String?, inputName: String) {
        if (nodeId != null) consumed += "$nodeId/$inputName"
    }
    if (positive != null) consume(positive.nodeId, positive.inputName)
    if (negative != null) consume(negative.nodeId, negative.inputName)

    // Workflows often chain several text nodes (positive + style + edit
    // instruction). Keep every extra literal prompt so none are silently lost.
    val extraPrompts = mutableListOf<FieldRef>()
    fun promptLabel(node: ApiNode, inputName: String, multipleInputs: Boolean): String {
        val base = node.title?.takeIf { it.isNotBlank() }
            ?: "${node.classType} ${node.id}"
        return when {
            base.contains("提示词") || base.contains("prompt", ignoreCase = true) -> base
            multipleInputs -> "提示词 · $base · $inputName"
            else -> "提示词 · $base"
        }
    }
    for (text in positiveLinked.drop(1)) {
        val key = textKey(text)
        if (key in consumed) continue
        val label = promptLabel(text.node, text.inputName, positiveLinked.size > 1)
        extraPrompts += promptField(text, label)
        consumed += key
    }
    fun addExtra(node: ApiNode, inputName: String, value: JsonPrimitive) {
        val key = "${node.id}/$inputName"
        if (key in consumed) return
        val label = promptLabel(node, inputName, node.inputs.size > 1)
        extraPrompts += FieldRef(
            nodeId = node.id,
            classType = node.classType,
            inputName = inputName,
            label = label,
            kind = FieldKind.TEXT,
            currentValue = value,
        )
        consumed += key
    }
    for (node in nodes) {
        if (isSystemPromptNode(node)) continue
        // Match the desktop importer: any text/encoder node exposes every literal
        // string input, even when a port uses a nonstandard name.
        val textLike = node.classType.contains("text", ignoreCase = true) ||
            node.classType.contains("string", ignoreCase = true) ||
            node.classType.contains("prompt", ignoreCase = true) ||
            node.title?.let { title ->
                title.contains("提示词") || title.contains("文本") ||
                    title.contains("文字") || title.contains("prompt", ignoreCase = true) ||
                    title.contains("text", ignoreCase = true) || title.contains("string", ignoreCase = true)
            } == true
        val inputs = if (textLike) {
            node.inputs.entries.mapNotNull { (name, element) ->
                if (name.lowercase() in NON_PROMPT_STRING_INPUTS) return@mapNotNull null
                val value = element as? JsonPrimitive ?: return@mapNotNull null
                if (value is JsonNull || !value.isString) return@mapNotNull null
                name to value
            }
        } else {
            promptInputs(node, includeNegative = true)
        }
        for ((inputName, value) in inputs) addExtra(node, inputName, value)
    }
    // Standalone primitive strings feeding a prompt port are prompt inputs too.
    for (node in nodes) {
        for ((inputName, element) in node.inputs) {
            if (!isPromptInputName(inputName) && !node.classType.contains("text", ignoreCase = true)) {
                continue
            }
            val link = (element as? JsonArray)?.firstOrNull()?.jsonPrimitive?.contentOrNull
                ?: continue
            val source = byId[link] ?: continue
            if (isSystemPromptNode(source)) continue
            if (source.classType in SAMPLER_CLASSES || source.classType in LATENT_CLASSES ||
                source.classType in OUTPUT_CLASSES ||
                source.classType.contains("Loader", ignoreCase = true)
            ) {
                continue
            }
            val strings = source.inputs.entries.mapNotNull { (name, value) ->
                if (name.lowercase() in NON_PROMPT_STRING_INPUTS) return@mapNotNull null
                val literal = value as? JsonPrimitive ?: return@mapNotNull null
                if (literal is JsonNull || !literal.isString) return@mapNotNull null
                name to literal
            }
            if (strings.size == 1) addExtra(source, strings[0].first, strings[0].second)
        }
    }
    // Final fallback mirrors the desktop importer: every remaining literal
    // string input is a text field, so custom prompt ports are never dropped.
    for (node in nodes) {
        if (isSystemPromptNode(node)) continue
        if (node.classType.contains("guidance", ignoreCase = true)) continue
        val textLike = node.classType.contains("text", ignoreCase = true) ||
            node.classType.contains("string", ignoreCase = true) ||
            node.title?.contains("提示词") == true ||
            node.title?.contains("prompt", ignoreCase = true) == true
        for ((name, element) in node.inputs) {
            if (name.lowercase() in NON_PROMPT_STRING_INPUTS) continue
            val value = element as? JsonPrimitive ?: continue
            if (value is JsonNull || !value.isString) continue
            // Short literals on plumbing nodes are enums and layer lists, not copy.
            if (!textLike && value.content.length < 12) continue
            addExtra(node, name, value)
        }
    }

    val seed = literalField(samplerNode, "seed", "随机种子", FieldKind.INT)
        ?: literalField(samplerNode, "noise_seed", "随机种子", FieldKind.INT)
    val steps = literalField(samplerNode, "steps", "步数", FieldKind.INT)
    val cfg = literalField(samplerNode, "cfg", "CFG", FieldKind.FLOAT)
    val sampler = literalField(samplerNode, "sampler_name", "采样器", FieldKind.COMBO)
    val scheduler = literalField(samplerNode, "scheduler", "调度器", FieldKind.COMBO)
    listOf(seed, steps, cfg, sampler, scheduler).forEach { field ->
        if (field != null) consume(field.nodeId, field.inputName)
    }

    val latentNode = nodes.firstOrNull { it.classType in LATENT_CLASSES }
    val width = literalField(latentNode, "width", "宽度", FieldKind.INT)
    val height = literalField(latentNode, "height", "高度", FieldKind.INT)
    val batch = literalField(latentNode, "batch_size", "批次", FieldKind.INT)
    listOf(width, height, batch).forEach { field ->
        if (field != null) consume(field.nodeId, field.inputName)
    }
    val size = if (latentNode != null && width != null && height != null) {
        SizeTarget(latentNode.id, latentNode.classType, width, height, batch)
    } else {
        null
    }

    val images = mutableListOf<ImageSlot>()
    val models = mutableListOf<ModelField>()
    val loras = mutableListOf<LoraField>()

    for (node in nodes) {
        when (node.classType) {
            "LoadImage" -> {
                if (node.literal("image")?.isString == true) {
                    images += ImageSlot(node.id, "image", node.label("参考图 ${node.id}"))
                    consume(node.id, "image")
                    // `upload` is a UI hint, not something worth exposing.
                    consume(node.id, "upload")
                }
            }
            "CheckpointLoaderSimple" -> node.literal("ckpt_name")?.takeIf { it.isString }?.let {
                models += ModelField(
                    nodeId = node.id,
                    classType = node.classType,
                    inputName = "ckpt_name",
                    label = node.label("模型"),
                    currentValue = it,
                    optionsSource = ModelOptionSource.CHECKPOINTS,
                )
                consume(node.id, "ckpt_name")
            }
            "UNETLoader" -> node.literal("unet_name")?.takeIf { it.isString }?.let {
                models += ModelField(
                    nodeId = node.id,
                    classType = node.classType,
                    inputName = "unet_name",
                    label = node.label("主模型"),
                    currentValue = it,
                    optionsSource = ModelOptionSource.CHECKPOINTS,
                )
                consume(node.id, "unet_name")
            }
            "CLIPLoader" -> node.literal("clip_name")?.takeIf { it.isString }?.let {
                models += ModelField(
                    nodeId = node.id,
                    classType = node.classType,
                    inputName = "clip_name",
                    label = node.label("CLIP"),
                    currentValue = it,
                    optionsSource = ModelOptionSource.CHECKPOINTS,
                )
                consume(node.id, "clip_name")
            }
            "VAELoader" -> node.literal("vae_name")?.takeIf { it.isString }?.let {
                models += ModelField(
                    nodeId = node.id,
                    classType = node.classType,
                    inputName = "vae_name",
                    label = node.label("VAE"),
                    currentValue = it,
                    optionsSource = ModelOptionSource.VAE,
                )
                consume(node.id, "vae_name")
            }
            "LoraLoader", "LoraLoaderModelOnly" -> node.literal("lora_name")?.takeIf { it.isString }
                ?.let { value ->
                    val strengthModel = literalField(node, "strength_model", "权重", FieldKind.FLOAT)
                    val strengthClip = if (node.classType == "LoraLoader") {
                        literalField(node, "strength_clip", "CLIP 权重", FieldKind.FLOAT)
                    } else {
                        null
                    }
                    loras += LoraField(
                        nodeId = node.id,
                        classType = node.classType,
                        inputName = "lora_name",
                        label = node.label("LoRA ${node.id}"),
                        currentValue = value,
                        strengthModel = strengthModel,
                        strengthClip = strengthClip,
                    )
                    consume(node.id, "lora_name")
                    if (strengthModel != null) consume(node.id, "strength_model")
                    if (strengthClip != null) consume(node.id, "strength_clip")
                }
        }
    }

    val outputs = nodes.filter { it.classType in OUTPUT_CLASSES }.map { it.id }
    require(outputs.isNotEmpty()) {
        "工作流没有输出节点（SaveImage 或 PreviewImage），无法生成图片"
    }

    val generic = mutableListOf<FieldRef>()
    for (node in nodes) {
        for ((name, element) in node.inputs) {
            val value = element as? JsonPrimitive ?: continue
            if (value is JsonNull) continue
            if ("${node.id}/$name" in consumed) continue
            val label = node.title?.takeIf { it.isNotBlank() }?.let { "$it · $name" } ?: name
            generic += FieldRef(
                nodeId = node.id,
                classType = node.classType,
                inputName = name,
                label = label,
                kind = kindOf(value),
                currentValue = value,
            )
        }
    }

    return WorkflowDefinition(
        positive = positive,
        negative = negative,
        extraPrompts = extraPrompts,
        images = images,
        size = size,
        seed = seed,
        steps = steps,
        cfg = cfg,
        sampler = sampler,
        scheduler = scheduler,
        batch = size?.batch,
        models = models,
        loras = loras,
        outputs = outputs,
        generic = generic,
    )
}

/**
 * Applies [draft] onto a copy of the workflow's API graph.
 *
 * Only literal inputs are replaced; link arrays and unrelated inputs are kept
 * verbatim, so the exported graph stays executable. The source [JsonObject] is
 * never mutated.
 */
fun buildPrompt(workflow: ComfyWorkflow, draft: WorkflowDraft): JsonObject {
    val definition = workflow.definition
    val edits = LinkedHashMap<String, JsonElement>()

    fun apply(field: FieldRef?, value: JsonElement?) {
        if (field != null && value != null) edits[field.key] = value
    }

    draft.prompt?.let { apply(definition.positive, JsonPrimitive(it)) }
    draft.negative?.let { apply(definition.negative, JsonPrimitive(it)) }
    draft.width?.let { apply(definition.size?.width, JsonPrimitive(it)) }
    draft.height?.let { apply(definition.size?.height, JsonPrimitive(it)) }
    draft.batch?.let { apply(definition.batch, JsonPrimitive(it)) }
    draft.seed?.let { apply(definition.seed, JsonPrimitive(it)) }
    draft.steps?.let { apply(definition.steps, JsonPrimitive(it)) }
    draft.cfg?.let { apply(definition.cfg, JsonPrimitive(it)) }
    draft.sampler?.let { apply(definition.sampler, JsonPrimitive(it)) }
    draft.scheduler?.let { apply(definition.scheduler, JsonPrimitive(it)) }

    for (slot in definition.images) {
        val name = draft.images[slot.nodeId]
        if (!name.isNullOrBlank()) edits["${slot.nodeId}/${slot.inputName}"] = JsonPrimitive(name)
    }

    for (model in definition.models) {
        val value = draft.models[model.key]
        if (!value.isNullOrBlank()) {
            edits["${model.nodeId}/${model.inputName}"] = JsonPrimitive(value)
        }
    }

    for (lora in definition.loras) {
        val setting = draft.loras[lora.nodeId] ?: continue
        val currentName = lora.currentValue.jsonPrimitive.contentOrNull.orEmpty()
        setting.name?.takeIf { it.isNotBlank() && it != currentName }?.let { name ->
            edits["${lora.nodeId}/${lora.inputName}"] = JsonPrimitive(name)
        }
        if (!setting.enabled) {
            // ComfyUI has no "disabled" flag for a LoRA node; zeroing both weights
            // is the least invasive way to neutralize it without rewiring links.
            apply(lora.strengthModel, JsonPrimitive(0.0))
            apply(lora.strengthClip, JsonPrimitive(0.0))
        } else {
            val clipStrength = setting.clipStrength ?: setting.strength
            setting.strength?.let { strength ->
                apply(lora.strengthModel, JsonPrimitive(strength))
            }
            clipStrength?.let { strength ->
                apply(lora.strengthClip ?: lora.strengthModel, JsonPrimitive(strength))
            }
        }
    }

    for (field in definition.generic) {
        draft.extra[field.key]?.let { edits[field.key] = it }
    }

    for (field in definition.extraPrompts) {
        draft.extra[field.key]?.let { edits[field.key] = it }
    }

    return JsonObject(
        workflow.apiJson.mapValues { (nodeId, element) ->
            val node = element as? JsonObject ?: return@mapValues element
            val inputs = node["inputs"] as? JsonObject ?: return@mapValues node
            var changed = false
            val newInputs = JsonObject(
                inputs.mapValues { (name, value) ->
                    val edit = edits["$nodeId/$name"]
                    if (edit != null && value !is JsonArray) {
                        changed = true
                        edit
                    } else {
                        value
                    }
                }
            )
            if (changed) JsonObject(node + ("inputs" to newInputs)) else node
        }
    )
}
