package com.aico.mobile.util

/** Outcome shared by screen polling loops. */
sealed interface PollResult {
    data object Ok : PollResult

    /** 401: pairing is no longer valid; polling must stop. */
    data object Expired : PollResult

    /** Non-retryable HTTP 4xx: polling again will not help. */
    data object Terminal : PollResult

    /** Transport/5xx failure that may be retried within the backoff budget. */
    data class Failed(val error: Exception) : PollResult
}
