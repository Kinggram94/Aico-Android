package com.aico.mobile

import com.aico.mobile.data.comfyui.ComfyJob
import com.aico.mobile.data.comfyui.ComfyJobStatus
import com.aico.mobile.data.comfyui.ComfyResult
import com.aico.mobile.ui.comfyui.fieldText
import com.aico.mobile.ui.comfyui.galleryImages
import com.aico.mobile.ui.comfyui.workflowImportError
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class ComfyUiLogicTest {

    @Test
    fun fieldTextStripsJsonStringQuotes() {
        assertEquals("赛博朋克城市", JsonPrimitive("赛博朋克城市").fieldText())
    }

    @Test
    fun fieldTextKeepsNumericAndBooleanLiterals() {
        assertEquals("42", JsonPrimitive(42).fieldText())
        assertEquals("true", JsonPrimitive(true).fieldText())
        assertEquals("7.5", JsonPrimitive(7.5).fieldText())
    }

    @Test
    fun uiFormatMessageBecomesExportApiHint() {
        assertEquals(
            "请在 ComfyUI 导出 API 格式工作流（界面格式无法直接运行）",
            workflowImportError("请在 ComfyUI 里导出 API 格式工作流（界面格式的工作流无法直接运行）"),
        )
    }

    @Test
    fun wrappedUiFormatMessageStillMaps() {
        assertEquals(
            "请在 ComfyUI 导出 API 格式工作流（界面格式无法直接运行）",
            workflowImportError("解析失败：请在 ComfyUI 里导出 API 格式工作流"),
        )
    }

    @Test
    fun emptyApiWorkflowMessageIsPreserved() {
        assertEquals(
            "工作流为空，或不是 ComfyUI API 格式",
            workflowImportError("工作流为空，或不是 ComfyUI API 格式"),
        )
    }

    @Test
    fun unrelatedImportErrorIsPreserved() {
        assertEquals("工作流不是有效的 JSON", workflowImportError("工作流不是有效的 JSON"))
    }

    @Test
    fun blankImportErrorGetsFallback() {
        assertEquals("导入失败，请检查文件", workflowImportError(null))
        assertEquals("导入失败，请检查文件", workflowImportError("   "))
    }

    @Test
    fun galleryImagesKeepDownloadedImagesAndSkipVideo() {
        val job = ComfyJob(
            id = "job",
            promptId = "prompt",
            workflowId = "w",
            workflowName = "工作流",
            status = ComfyJobStatus.Done,
            createdAt = 1L,
            updatedAt = 2L,
            results = listOf(
                ComfyResult(filename = "a.png", localPath = "/tmp/a.png", mime = "image/png"),
                ComfyResult(filename = "b.mp4", localPath = "/tmp/b.mp4", mime = "video/mp4"),
                ComfyResult(filename = "c.png", localPath = "", mime = "image/png"),
            ),
        )

        val images = galleryImages(listOf(job))

        assertEquals(1, images.size)
        assertEquals("a.png", images.first().result.filename)
    }
}
