package com.aico.mobile.ui.scan

import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer

class QrAnalyzer(private val onResult: (String) -> Unit) : ImageAnalysis.Analyzer {
    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.TRY_HARDER to true,
            )
        )
    }
    private var lastAt = 0L

    override fun analyze(image: ImageProxy) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastAt < 200) {
            image.close()
            return
        }
        lastAt = now
        try {
            val plane = image.planes[0]
            val rowStride = plane.rowStride
            val data = ByteArray(image.width * image.height)
            var offset = 0
            for (row in 0 until image.height) {
                plane.buffer.position(row * rowStride)
                plane.buffer.get(data, offset, image.width)
                offset += image.width
            }
            val source = PlanarYUVLuminanceSource(
                data,
                image.width,
                image.height,
                0,
                0,
                image.width,
                image.height,
                false,
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            reader.decodeWithState(bitmap)?.text?.trim()?.takeIf { it.isNotEmpty() }?.let(onResult)
        } catch (_: Exception) {
            // 扫描帧失败不打断预览
        } finally {
            reader.reset()
            image.close()
        }
    }
}
