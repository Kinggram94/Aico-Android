package com.aico.mobile.ui.redesign

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassCapabilityTest {
    @Test
    fun `api 33 and newer use full glass`() {
        assertEquals(GlassTier.Full, GlassTier.forSdk(33))
        assertEquals(GlassTier.Full, GlassTier.forSdk(35))
    }

    @Test
    fun `api 31 and 32 use limited glass`() {
        assertEquals(GlassTier.Limited, GlassTier.forSdk(31))
        assertEquals(GlassTier.Limited, GlassTier.forSdk(32))
    }

    @Test
    fun `api 26 through 30 use static fallback`() {
        assertEquals(GlassTier.Static, GlassTier.forSdk(26))
        assertEquals(GlassTier.Static, GlassTier.forSdk(30))
    }

    @Test
    fun `unsupported old api still gets static fallback`() {
        assertEquals(GlassTier.Static, GlassTier.forSdk(21))
    }
}
