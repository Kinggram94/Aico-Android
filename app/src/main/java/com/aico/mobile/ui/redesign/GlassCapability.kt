package com.aico.mobile.ui.redesign

enum class GlassTier {
    Full,
    Limited,
    Static,
    ;

    companion object {
        fun forSdk(sdk: Int): GlassTier = when {
            sdk >= 33 -> Full
            sdk >= 31 -> Limited
            else -> Static
        }
    }
}
