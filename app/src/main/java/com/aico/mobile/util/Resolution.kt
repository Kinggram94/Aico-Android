package com.aico.mobile.util

import kotlin.math.roundToInt
import kotlin.math.sqrt

data class AspectRatio(val label: String, val w: Int, val h: Int)

val AspectRatios = listOf(
    AspectRatio("1:1", 1, 1),
    AspectRatio("4:3", 4, 3),
    AspectRatio("3:2", 3, 2),
    AspectRatio("16:9", 16, 9),
    AspectRatio("9:16", 9, 16),
    AspectRatio("2:3", 2, 3),
    AspectRatio("3:4", 3, 4),
)

val MegapixelOptions = listOf(0.5, 1.0, 2.0)

fun computeSize(ratio: AspectRatio, megapixels: Double, multiple: Int): Pair<Int, Int> {
    val snap = multiple.coerceIn(1, 128)
    val pixels = megapixels * 1024.0 * 1024.0
    val scale = sqrt(pixels / (ratio.w.toDouble() * ratio.h.toDouble()))
    val width = maxOf(snap, (ratio.w * scale / snap).roundToInt() * snap)
    val height = maxOf(snap, (ratio.h * scale / snap).roundToInt() * snap)
    return width to height
}
