package com.aico.mobile.ui.redesign

import org.junit.Assert.assertEquals
import org.junit.Test

class AicoNavigationLayoutTest {
    @Test
    fun `compact phones use the overlay drawer`() {
        assertEquals(NavigationLayout.Overlay, NavigationLayout.forWidth(360f))
        assertEquals(NavigationLayout.Overlay, NavigationLayout.forWidth(599f))
    }

    @Test
    fun `wide windows use the permanent drawer`() {
        assertEquals(NavigationLayout.Permanent, NavigationLayout.forWidth(600f))
        assertEquals(NavigationLayout.Permanent, NavigationLayout.forWidth(840f))
    }
}
