package com.aico.mobile.ui.redesign.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.aico.mobile.ui.redesign.PreviewArt

@Composable
fun PreviewArtwork(
    art: PreviewArt,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        when (art) {
            PreviewArt.Studio -> drawStudio()
            PreviewArt.Mountains -> drawMountains()
            PreviewArt.Sunset -> drawSunset()
            PreviewArt.Bottle -> drawBottle()
        }
    }
}

private fun DrawScope.drawStudio() {
    drawRect(Color(0xFFB9A58D))
    drawRect(
        Color(0xFF54453A),
        topLeft = Offset(0f, size.height * 0.62f),
        size = Size(size.width, size.height * 0.38f),
    )
    drawCircle(
        Color(0xFFE9D8B7).copy(alpha = 0.82f),
        radius = size.minDimension * 0.13f,
        center = Offset(size.width * 0.78f, size.height * 0.2f),
    )
    drawRect(
        Color(0xFF7B6A58),
        topLeft = Offset(size.width * 0.14f, size.height * 0.28f),
        size = Size(size.width * 0.3f, size.height * 0.38f),
    )
    drawRect(
        Color(0xFFD8C7AA),
        topLeft = Offset(size.width * 0.17f, size.height * 0.31f),
        size = Size(size.width * 0.24f, size.height * 0.31f),
    )
    drawRect(
        Color(0xFF2E2925),
        topLeft = Offset(0f, size.height * 0.7f),
        size = Size(size.width, size.height * 0.08f),
    )
    drawRect(
        Color(0xFF36322E),
        topLeft = Offset(size.width * 0.6f, size.height * 0.32f),
        size = Size(size.width * 0.03f, size.height * 0.32f),
    )
    val lamp = Path().apply {
        moveTo(size.width * 0.52f, size.height * 0.34f)
        lineTo(size.width * 0.72f, size.height * 0.34f)
        lineTo(size.width * 0.66f, size.height * 0.2f)
        lineTo(size.width * 0.56f, size.height * 0.2f)
        close()
    }
    drawPath(lamp, Color(0xFFEDE0C5))
    val leaf = Path().apply {
        moveTo(size.width * 0.11f, size.height * 0.69f)
        cubicTo(
            size.width * 0.16f,
            size.height * 0.53f,
            size.width * 0.24f,
            size.height * 0.51f,
            size.width * 0.3f,
            size.height * 0.66f,
        )
        cubicTo(
            size.width * 0.22f,
            size.height * 0.62f,
            size.width * 0.17f,
            size.height * 0.65f,
            size.width * 0.11f,
            size.height * 0.69f,
        )
        close()
    }
    drawPath(leaf, Color(0xFF4F5D43))
}

private fun DrawScope.drawMountains() {
    drawRect(Color(0xFF172740))
    drawCircle(
        Color(0xFFB6CEE4),
        radius = size.minDimension * 0.12f,
        center = Offset(size.width * 0.74f, size.height * 0.23f),
    )
    val back = Path().apply {
        moveTo(0f, size.height * 0.7f)
        lineTo(size.width * 0.28f, size.height * 0.33f)
        lineTo(size.width * 0.46f, size.height * 0.56f)
        lineTo(size.width * 0.6f, size.height * 0.4f)
        lineTo(size.width, size.height * 0.8f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(back, Color(0xFF315675))
    val front = Path().apply {
        moveTo(0f, size.height * 0.8f)
        lineTo(size.width * 0.33f, size.height * 0.52f)
        lineTo(size.width * 0.5f, size.height * 0.7f)
        lineTo(size.width * 0.67f, size.height * 0.57f)
        lineTo(size.width, size.height * 0.84f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(front, Color(0xFF718DA2))
    drawRect(
        Color(0xFFD2D7D5),
        topLeft = Offset(0f, size.height * 0.89f),
        size = Size(size.width, size.height * 0.11f),
    )
}

private fun DrawScope.drawSunset() {
    drawRect(Color(0xFFD3673F))
    val hill = Path().apply {
        moveTo(0f, size.height * 0.76f)
        cubicTo(
            size.width * 0.3f,
            size.height * 0.25f,
            size.width * 0.62f,
            size.height * 0.2f,
            size.width,
            size.height * 0.46f,
        )
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(hill, Color(0xFFF0B06D))
    val front = Path().apply {
        moveTo(0f, size.height * 0.9f)
        cubicTo(
            size.width * 0.28f,
            size.height * 0.58f,
            size.width * 0.62f,
            size.height * 0.54f,
            size.width,
            size.height * 0.65f,
        )
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(front, Color(0xFF713C52))
    drawCircle(
        Color(0xFFF4D6A1),
        radius = size.minDimension * 0.14f,
        center = Offset(size.width * 0.25f, size.height * 0.28f),
    )
}

private fun DrawScope.drawBottle() {
    drawRect(Color(0xFF738475))
    drawRect(
        Color(0xFFC5BBA5),
        topLeft = Offset(0f, size.height * 0.69f),
        size = Size(size.width, size.height * 0.31f),
    )
    val bottle = Path().apply {
        moveTo(size.width * 0.38f, size.height * 0.29f)
        lineTo(size.width * 0.62f, size.height * 0.29f)
        lineTo(size.width * 0.66f, size.height * 0.76f)
        lineTo(size.width * 0.34f, size.height * 0.76f)
        close()
    }
    drawPath(bottle, Color(0xFFD9D1B8))
    drawRect(
        Color(0xFF3F4E45),
        topLeft = Offset(size.width * 0.41f, size.height * 0.19f),
        size = Size(size.width * 0.18f, size.height * 0.13f),
    )
    drawRect(
        Color(0xFFA6503F),
        topLeft = Offset(size.width * 0.38f, size.height * 0.44f),
        size = Size(size.width * 0.24f, size.height * 0.18f),
    )
}
