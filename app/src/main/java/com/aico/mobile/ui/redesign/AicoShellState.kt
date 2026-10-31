package com.aico.mobile.ui.redesign

enum class AppSpace {
    Aico,
    Comfy,
}

enum class AppDestination(val space: AppSpace) {
    Chat(AppSpace.Aico),
    AicoGallery(AppSpace.Aico),
    Connection(AppSpace.Aico),
    ComfyWorkflows(AppSpace.Comfy),
    ComfyWorkflowEditor(AppSpace.Comfy),
    ComfyServers(AppSpace.Comfy),
    ComfyQueue(AppSpace.Comfy),
    ComfyGallery(AppSpace.Comfy),
    PromptLibrary(AppSpace.Comfy),
    Settings(AppSpace.Aico),
}

data class AicoShellState(
    val space: AppSpace = AppSpace.Aico,
    val aicoDestination: AppDestination = AppDestination.Chat,
    val comfyDestination: AppDestination = AppDestination.ComfyWorkflows,
    val drawerOpen: Boolean = false,
) {
    val destination: AppDestination
        get() = when (space) {
            AppSpace.Aico -> aicoDestination
            AppSpace.Comfy -> comfyDestination
        }

    fun openSpace(space: AppSpace): AicoShellState = copy(
        space = space,
        drawerOpen = false,
    )

    fun navigate(destination: AppDestination): AicoShellState = when (destination.space) {
        AppSpace.Aico -> copy(aicoDestination = destination, drawerOpen = false)
        AppSpace.Comfy -> copy(comfyDestination = destination, drawerOpen = false)
    }

    fun openDrawer(): AicoShellState = copy(drawerOpen = true)

    fun closeDrawer(): AicoShellState = copy(drawerOpen = false)
}

enum class NavigationLayout {
    Overlay,
    Permanent,
    ;

    companion object {
        fun forWidth(widthDp: Float): NavigationLayout =
            if (widthDp >= 600f) Permanent else Overlay
    }
}

enum class AppearanceMode {
    System,
    Light,
    Dark,
    ;

    fun next(): AppearanceMode = when (this) {
        System -> Light
        Light -> Dark
        Dark -> System
    }
}
