package com.aico.mobile.data.comfyui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComfyNotificationTextTest {
    private fun job(status: ComfyJobStatus, promptId: String = "p") = ComfyJob(
        id = "job-$promptId",
        promptId = promptId,
        workflowId = "workflow",
        workflowName = "Krea2 文生图",
        status = status,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test
    fun `single running job shows workflow and progress`() {
        val text = ComfyNotificationText.forState(
            activeJobs = listOf(job(ComfyJobStatus.Running)),
            paused = false,
            progressByPrompt = mapOf("p" to ComfyProgress(3, 8)),
        )

        assertEquals("Krea2 文生图", text?.title)
        assertEquals("生成中 · 3 / 8", text?.body)
    }

    @Test
    fun `multiple jobs show active count`() {
        val text = ComfyNotificationText.forState(
            activeJobs = listOf(
                job(ComfyJobStatus.Running, "a"),
                job(ComfyJobStatus.LocalQueued, "b"),
                job(ComfyJobStatus.Queued, "c"),
            ),
            paused = false,
            progressByPrompt = emptyMap(),
        )

        assertEquals("3 个 ComfyUI 任务", text?.title)
        assertEquals("生成中 1 · 排队 2", text?.body)
    }

    @Test
    fun `paused queue is explicit`() {
        val text = ComfyNotificationText.forState(
            activeJobs = listOf(job(ComfyJobStatus.LocalQueued)),
            paused = true,
            progressByPrompt = emptyMap(),
        )

        assertEquals("Aico · 队列已暂停", text?.title)
        assertEquals("Krea2 文生图 · 本地排队", text?.body)
    }

    @Test
    fun `no active jobs has no notification`() {
        assertNull(
            ComfyNotificationText.forState(emptyList(), paused = false, progressByPrompt = emptyMap()),
        )
    }
}
