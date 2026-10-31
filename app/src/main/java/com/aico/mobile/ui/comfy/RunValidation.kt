package com.aico.mobile.ui.comfy

import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.data.dto.WorkflowInfo

fun validateRun(workflow: WorkflowInfo, media: Map<String, Attachment>): String? {
    if (workflow.mediaTargets.any { it.kind != "image" }) {
        return "该工作流需要视频素材，请在桌面端运行"
    }
    val missing = workflow.mediaTargets.filter { media[it.nodeId] == null }
    if (missing.isNotEmpty()) {
        return "还需要选择：" + missing.joinToString("、") { it.title.ifBlank { it.label } }
    }
    return null
}
