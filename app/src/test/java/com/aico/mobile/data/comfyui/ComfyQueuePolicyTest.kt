package com.aico.mobile.data.comfyui

import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComfyQueuePolicyTest {
    private fun job(
        id: String,
        status: ComfyJobStatus,
        createdAt: Long = 0L,
    ) = ComfyJob(
        id = id,
        promptId = "prompt-$id",
        workflowId = "workflow",
        workflowName = "Workflow",
        status = status,
        createdAt = createdAt,
        updatedAt = createdAt,
        promptJson = JsonObject(emptyMap()),
    )

    @Test
    fun `local queued is active for queue accounting`() {
        assertTrue(ComfyJobStatus.LocalQueued.isActive)
        assertTrue(ComfyJobStatus.Queued.isActive)
        assertTrue(ComfyJobStatus.Running.isActive)
        assertFalse(ComfyJobStatus.Done.isActive)
    }

    @Test
    fun `ready jobs are oldest first and respect in-flight limit`() {
        val jobs = listOf(
            job("old", ComfyJobStatus.LocalQueued, createdAt = 1L),
            job("running", ComfyJobStatus.Running, createdAt = 2L),
            job("server", ComfyJobStatus.Queued, createdAt = 3L),
            job("new", ComfyJobStatus.LocalQueued, createdAt = 4L),
            job("newer", ComfyJobStatus.LocalQueued, createdAt = 5L),
        )

        val ready = ComfyQueuePolicy.readyJobs(jobs, maxInFlight = 3)

        assertEquals(listOf("old"), ready.map { it.id })
        assertEquals(listOf("old", "new"), ComfyQueuePolicy.readyJobs(jobs, maxInFlight = 4).map { it.id })
    }

    @Test
    fun `paused queue dispatches nothing`() {
        val jobs = listOf(job("a", ComfyJobStatus.LocalQueued))

        assertTrue(ComfyQueuePolicy.readyJobs(jobs, maxInFlight = 3, paused = true).isEmpty())
    }

    @Test
    fun `active jobs include local and server states`() {
        val jobs = listOf(
            job("local", ComfyJobStatus.LocalQueued),
            job("queued", ComfyJobStatus.Queued),
            job("running", ComfyJobStatus.Running),
            job("done", ComfyJobStatus.Done),
        )

        assertEquals(setOf("local", "queued", "running"), ComfyQueuePolicy.activeJobs(jobs).map { it.id }.toSet())
    }
}
