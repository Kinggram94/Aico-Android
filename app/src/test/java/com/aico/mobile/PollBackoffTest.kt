package com.aico.mobile

import com.aico.mobile.util.PollBackoff
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PollBackoffTest {
    @Test
    fun delay_table_is_1_2_4_8_then_final_wait() {
        assertEquals(0L, PollBackoff.delayMs(0))
        assertEquals(1_000L, PollBackoff.delayMs(1))
        assertEquals(2_000L, PollBackoff.delayMs(2))
        assertEquals(4_000L, PollBackoff.delayMs(3))
        assertEquals(8_000L, PollBackoff.delayMs(4))
        assertEquals(10_000L, PollBackoff.delayMs(5))
        assertEquals(10_000L, PollBackoff.delayMs(9))
    }

    @Test
    fun budget_is_spent_after_five_failed_attempts() {
        assertFalse(PollBackoff.exhausted(0))
        assertFalse(PollBackoff.exhausted(4))
        assertTrue(PollBackoff.exhausted(5))
        assertTrue(PollBackoff.exhausted(6))
    }
}
