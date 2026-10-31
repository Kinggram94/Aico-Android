package com.aico.mobile.data.comfyui

data class ComfyNotificationContent(
    val title: String,
    val body: String,
)

object ComfyNotificationText {
    fun forState(
        activeJobs: List<ComfyJob>,
        paused: Boolean,
        progressByPrompt: Map<String, ComfyProgress>,
    ): ComfyNotificationContent? {
        if (activeJobs.isEmpty()) return null
        val running = activeJobs.count { it.status == ComfyJobStatus.Running }
        val queued = activeJobs.count {
            it.status == ComfyJobStatus.LocalQueued || it.status == ComfyJobStatus.Queued
        }
        if (activeJobs.size == 1) {
            val job = activeJobs.single()
            val progress = progressByPrompt[job.promptId]
            val body = when {
                paused -> "${job.workflowName} · 本地排队"
                job.status == ComfyJobStatus.Running && progress != null && progress.max > 0 ->
                    "生成中 · ${progress.value} / ${progress.max}"
                job.status == ComfyJobStatus.Running -> "生成中"
                job.status == ComfyJobStatus.LocalQueued -> "本地排队"
                else -> "服务器排队"
            }
            return ComfyNotificationContent(
                title = if (paused) "Aico · 队列已暂停" else job.workflowName,
                body = body,
            )
        }
        return ComfyNotificationContent(
            title = "${activeJobs.size} 个 ComfyUI 任务",
            body = "生成中 $running · 排队 $queued",
        )
    }
}
