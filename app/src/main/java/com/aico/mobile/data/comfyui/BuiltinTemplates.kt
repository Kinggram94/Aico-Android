package com.aico.mobile.data.comfyui

data class BuiltinTemplate(
    val id: String,
    val name: String,
    val asset: String,
    val version: Int = 1,
)

// 10 overwrites devices that briefly carried the desktop-exported templates.
private const val TEMPLATE_VERSION = 10

val BuiltinTemplates = listOf(
    BuiltinTemplate("builtin-krea2-t2i", "Krea2 文生图", "Krea2_T2I.json", version = TEMPLATE_VERSION),
    BuiltinTemplate("builtin-krea2-i2i", "Krea2 图生图", "Krea2_I2I.json", version = TEMPLATE_VERSION),
    BuiltinTemplate("builtin-qwen21-t2i", "Qwen 2.1 文生图", "Qwen21_T2I.json", version = TEMPLATE_VERSION),
    BuiltinTemplate("builtin-qwen21-edit", "Qwen 2.1 图片编辑", "Qwen21_Edit.json", version = TEMPLATE_VERSION),
    BuiltinTemplate("builtin-zimage-t2i", "Z-Image 文生图", "Zimage_T2I.json", version = TEMPLATE_VERSION),
    BuiltinTemplate("builtin-moss-t2i", "Moss 文生图", "Moss_T2I.json", version = TEMPLATE_VERSION),
)
