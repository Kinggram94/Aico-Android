package com.aico.mobile.ui.comfyui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Quiet-geometry tab glyphs: 24dp grid, 20dp live area, round caps and joints.
 * Each tab has an outline glyph at rest and a heavier solid variant when selected.
 */
internal object ComfyNavIcons {
    val Spark: ImageVector = navIcon("ComfyTabSpark") {
        strokePath { sparkStar() }
        fillPath { microSpark() }
    }
    val SparkSolid: ImageVector = navIcon("ComfyTabSparkSolid") {
        fillPath {
            sparkStar()
            microSpark()
        }
    }

    val Flow: ImageVector = navIcon("ComfyTabFlow") {
        strokePath { flowSquares() }
        strokePath { flowConnector() }
    }
    val FlowSolid: ImageVector = navIcon("ComfyTabFlowSolid") {
        fillPath { flowSquares() }
        strokePath(1.9f) { flowConnector() }
    }

    val Layers: ImageVector = navIcon("ComfyTabLayers") {
        strokePath(1.6f) {
            layerTop()
            layerLower()
        }
    }
    val LayersSolid: ImageVector = navIcon("ComfyTabLayersSolid") {
        fillPath { layerTop() }
        strokePath(1.8f) { layerLower() }
    }

    val Sliders: ImageVector = navIcon("ComfyTabSliders") {
        strokePath {
            sliderTracks()
            sliderKnobs()
        }
    }
    val SlidersSolid: ImageVector = navIcon("ComfyTabSlidersSolid") {
        strokePath(1.9f) { sliderTracks() }
        fillPath { sliderKnobs() }
    }
}

private fun navIcon(name: String, build: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(build).build()

private fun ImageVector.Builder.strokePath(
    width: Float = 1.7f,
    block: PathBuilder.() -> Unit,
) {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
    )
}

private fun ImageVector.Builder.fillPath(block: PathBuilder.() -> Unit) {
    path(
        fill = SolidColor(Color.Black),
        pathBuilder = block,
    )
}

private fun PathBuilder.sparkStar() {
    moveTo(11f, 4.1f)
    curveTo(11.8f, 8.5f, 14f, 10.7f, 18.4f, 11.5f)
    curveTo(14f, 12.3f, 11.8f, 14.5f, 11f, 18.9f)
    curveTo(10.2f, 14.5f, 8f, 12.3f, 3.6f, 11.5f)
    curveTo(8f, 10.7f, 10.2f, 8.5f, 11f, 4.1f)
    close()
}

private fun PathBuilder.microSpark() {
    moveTo(18.4f, 2.6f)
    curveTo(18.65f, 3.8f, 19.45f, 4.6f, 20.65f, 4.85f)
    curveTo(19.45f, 5.1f, 18.65f, 5.9f, 18.4f, 7.1f)
    curveTo(18.15f, 5.9f, 17.35f, 5.1f, 16.15f, 4.85f)
    curveTo(17.35f, 4.6f, 18.15f, 3.8f, 18.4f, 2.6f)
    close()
}

private fun PathBuilder.flowSquares() {
    roundedSquare(left = 4.2f, top = 4.2f, size = 6.4f, radius = 1.9f)
    roundedSquare(left = 13.4f, top = 13.4f, size = 6.4f, radius = 1.9f)
}

private fun PathBuilder.flowConnector() {
    moveTo(10.6f, 7.4f)
    horizontalLineTo(12.2f)
    curveTo(14.63f, 7.4f, 16.6f, 9.37f, 16.6f, 11.8f)
    verticalLineTo(13.4f)
}

private fun PathBuilder.layerTop() {
    moveTo(12f, 3.6f)
    lineTo(20f, 7.8f)
    lineTo(12f, 12f)
    lineTo(4f, 7.8f)
    close()
}

private fun PathBuilder.layerLower() {
    moveTo(4f, 12.2f)
    lineTo(12f, 16.4f)
    lineTo(20f, 12.2f)
    moveTo(4f, 16.6f)
    lineTo(12f, 20.8f)
    lineTo(20f, 16.6f)
}

private fun PathBuilder.sliderTracks() {
    moveTo(4f, 8.3f)
    horizontalLineTo(12.2f)
    moveTo(17.8f, 8.3f)
    horizontalLineTo(20f)
    moveTo(4f, 15.7f)
    horizontalLineTo(6.2f)
    moveTo(11.8f, 15.7f)
    horizontalLineTo(20f)
}

private fun PathBuilder.sliderKnobs() {
    circle(15f, 8.3f, 2.6f)
    circle(9f, 15.7f, 2.6f)
}

private fun PathBuilder.roundedSquare(left: Float, top: Float, size: Float, radius: Float) {
    val right = left + size
    val bottom = top + size
    moveTo(left + radius, top)
    lineTo(right - radius, top)
    quadTo(right, top, right, top + radius)
    lineTo(right, bottom - radius)
    quadTo(right, bottom, right - radius, bottom)
    lineTo(left + radius, bottom)
    quadTo(left, bottom, left, bottom - radius)
    lineTo(left, top + radius)
    quadTo(left, top, left + radius, top)
    close()
}

private fun PathBuilder.circle(cx: Float, cy: Float, radius: Float) {
    val k = radius * 0.5522848f
    moveTo(cx, cy - radius)
    curveTo(cx + k, cy - radius, cx + radius, cy - k, cx + radius, cy)
    curveTo(cx + radius, cy + k, cx + k, cy + radius, cx, cy + radius)
    curveTo(cx - k, cy + radius, cx - radius, cy + k, cx - radius, cy)
    curveTo(cx - radius, cy - k, cx - k, cy - radius, cx, cy - radius)
    close()
}
