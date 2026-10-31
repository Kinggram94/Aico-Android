package com.aico.mobile.ui.redesign

import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceModeTest {
    @Test
    fun `appearance cycles system light dark`() {
        assertEquals(AppearanceMode.Light, AppearanceMode.System.next())
        assertEquals(AppearanceMode.Dark, AppearanceMode.Light.next())
        assertEquals(AppearanceMode.System, AppearanceMode.Dark.next())
    }
}
