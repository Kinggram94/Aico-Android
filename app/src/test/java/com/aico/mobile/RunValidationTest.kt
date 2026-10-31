package com.aico.mobile

import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.data.dto.MediaTargetInfo
import com.aico.mobile.data.dto.WorkflowInfo
import com.aico.mobile.ui.comfy.validateRun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RunValidationTest {
    private fun workflow(targets: List<MediaTargetInfo>) = WorkflowInfo(
        filename = "a.json",
        name = "A",
        requiresMedia = targets.isNotEmpty(),
        mediaTargets = targets,
        runnable = true,
    )

    private val imageTarget = MediaTargetInfo(nodeId = "3", title = "参考图", kind = "image", label = "参考图 #3")
    private val videoTarget = MediaTargetInfo(nodeId = "4", title = "参考视频", kind = "video", label = "参考视频 #4")

    @Test
    fun reports_missing_image_slot() {
        assertEquals(
            "还需要选择：参考图",
            validateRun(workflow(listOf(imageTarget)), emptyMap()),
        )
    }

    @Test
    fun blocks_video_slots() {
        assertEquals(
            "该工作流需要视频素材，请在桌面端运行",
            validateRun(workflow(listOf(videoTarget)), mapOf("4" to Attachment(id = "a1", kind = "video"))),
        )
    }

    @Test
    fun accepts_filled_image_slot() {
        assertNull(
            validateRun(
                workflow(listOf(imageTarget)),
                mapOf("3" to Attachment(id = "a1", kind = "image")),
            )
        )
    }
}
