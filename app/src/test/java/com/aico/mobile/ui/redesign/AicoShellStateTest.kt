package com.aico.mobile.ui.redesign

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AicoShellStateTest {
    @Test
    fun `starts in Aico chat with the drawer closed`() {
        val state = AicoShellState()

        assertEquals(AppSpace.Aico, state.space)
        assertEquals(AppDestination.Chat, state.destination)
        assertFalse(state.drawerOpen)
    }

    @Test
    fun `opening Comfy starts at workflows and closes the drawer`() {
        val state = AicoShellState(drawerOpen = true).openSpace(AppSpace.Comfy)

        assertEquals(AppSpace.Comfy, state.space)
        assertEquals(AppDestination.ComfyWorkflows, state.destination)
        assertFalse(state.drawerOpen)
    }

    @Test
    fun `switching workspaces preserves each workspace destination`() {
        val comfy = AicoShellState()
            .navigate(AppDestination.ComfyGallery)
            .openSpace(AppSpace.Aico)
        val backInComfy = comfy.openSpace(AppSpace.Comfy)

        assertEquals(AppDestination.Chat, comfy.destination)
        assertEquals(AppDestination.ComfyGallery, backInComfy.destination)
    }

    @Test
    fun `navigation within both spaces closes the drawer`() {
        val aico = AicoShellState(drawerOpen = true).navigate(AppDestination.AicoGallery)
        val comfy = AicoShellState()
            .openSpace(AppSpace.Comfy)
            .openDrawer()
            .navigate(AppDestination.ComfyQueue)

        assertEquals(AppDestination.AicoGallery, aico.destination)
        assertFalse(aico.drawerOpen)
        assertEquals(AppDestination.ComfyQueue, comfy.destination)
        assertFalse(comfy.drawerOpen)
    }

    @Test
    fun `switching from Aico drawer to Comfy is a mode switch`() {
        val state = AicoShellState()
            .navigate(AppDestination.AicoGallery)
            .openDrawer()
            .openSpace(AppSpace.Comfy)

        assertTrue(state.drawerOpen.not())
        assertEquals(AppSpace.Comfy, state.space)
    }
}
