package com.aico.mobile.data.comfyui

object ComfyQueuePolicy {
    const val DEFAULT_MAX_IN_FLIGHT = 3

    fun activeJobs(jobs: List<ComfyJob>): List<ComfyJob> =
        jobs.filter { it.status.isActive }.sortedByDescending { it.updatedAt }

    fun readyJobs(
        jobs: List<ComfyJob>,
        maxInFlight: Int,
        paused: Boolean = false,
    ): List<ComfyJob> {
        if (paused || maxInFlight <= 0) return emptyList()
        var slots = maxInFlight - jobs.count {
            it.status == ComfyJobStatus.Queued || it.status == ComfyJobStatus.Running
        }
        if (slots <= 0) return emptyList()
        val ready = mutableListOf<ComfyJob>()
        for (job in jobs.filter { it.status == ComfyJobStatus.LocalQueued }.sortedBy { it.createdAt }) {
            if (slots <= 0) break
            ready += job
            slots -= 1
        }
        return ready
    }
}
