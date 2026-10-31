package com.aico.mobile

import com.aico.mobile.util.AspectRatios
import com.aico.mobile.util.computeSize
import org.junit.Assert.assertEquals
import org.junit.Test

class ResolutionTest {
    private val ratio1x1 = AspectRatios.first { it.label == "1:1" }
    private val ratio16x9 = AspectRatios.first { it.label == "16:9" }

    @Test
    fun square_one_megapixel_is_1024() {
        assertEquals(1024 to 1024, computeSize(ratio1x1, 1.0, 64))
    }

    @Test
    fun widescreen_snaps_to_multiple() {
        assertEquals(1344 to 768, computeSize(ratio16x9, 1.0, 64))
    }

    @Test
    fun weird_multiple_is_clamped() {
        val (w, h) = computeSize(ratio1x1, 1.0, 0)
        assertEquals(1024, w)
        assertEquals(1024, h)
    }
}
