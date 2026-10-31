package com.aico.mobile.util

/**
 * Shared retry budget for screen polling (messages, conversations, run events).
 *
 * A poll may fail five times with 1/2/4/8 s backoff; after the fifth failure the
 * screen waits 10 s (giving a network change a chance to arrive) and then marks
 * the link offline instead of retrying forever.
 */
object PollBackoff {
    const val MAX_ATTEMPTS = 5
    const val FINAL_WAIT_MS = 10_000L

    private val retryDelaysMs = longArrayOf(1_000L, 2_000L, 4_000L, 8_000L)

    /** Delay after [failures] consecutive failed attempts before the next one. */
    fun delayMs(failures: Int): Long = when {
        failures <= 0 -> 0L
        failures >= MAX_ATTEMPTS -> FINAL_WAIT_MS
        else -> retryDelaysMs[failures - 1]
    }

    /** True once the failure budget is spent and the caller should stop polling. */
    fun exhausted(failures: Int): Boolean = failures >= MAX_ATTEMPTS
}
