package com.aico.mobile.ui.redesign

enum class PreviewArt {
    Studio,
    Mountains,
    Sunset,
    Bottle,
}

data class PreviewMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val art: PreviewArt? = null,
)

data class PreviewConversation(
    val id: String,
    val title: String,
    val preview: String,
)

data class PreviewWorkflow(
    val id: String,
    val title: String,
    val subtitle: String,
    val art: PreviewArt,
)

data class PreviewJob(
    val id: String,
    val title: String,
    val status: String,
    val progress: Float,
    val art: PreviewArt,
    val done: Boolean = false,
)

data class PreviewGalleryItem(
    val id: String,
    val art: PreviewArt,
    val favorite: Boolean = false,
    val video: Boolean = false,
)

data class PreviewPrompt(
    val id: String,
    val title: String,
    val body: String,
    val category: String,
    val uses: Int,
)

object PreviewData {
    val chat = listOf(
        PreviewMessage(
            "u1",
            true,
            "帮我把工作台整理得更安静，但保留创作氛围。",
        ),
        PreviewMessage(
            "a1",
            false,
            "可以从三个地方入手：\n\n收拢视觉焦点。把台灯、笔记本和相机放在同一条视线里，减少无关物件。\n\n留出真正的空白。桌面只保留今天会使用的东西，其余收进抽屉。\n\n统一色温。让木色、米白和一点暖光成为主要色彩。",
        ),
        PreviewMessage(
            "u2",
            true,
            "生成一张暖光下的极简工作台，木桌、相机、留白。",
        ),
        PreviewMessage(
            "a2",
            false,
            "已按你的描述生成，保留了木材质感和右侧留白。",
            PreviewArt.Studio,
        ),
    )

    val conversations = listOf(
        PreviewConversation("c1", "安静的创意工作台", "让工作台安静下来的三个小调整"),
        PreviewConversation("c2", "周末的散步路线", "沿着河边走到旧书店，再绕回来"),
        PreviewConversation("c3", "产品首页的文案", "保留克制，但让主操作更明确"),
        PreviewConversation("c4", "图生图的光线调整", "降低硬光，保留木材纹理"),
        PreviewConversation("c5", "视频工作流参数", "49 帧，24 fps，轻推镜"),
    )

    val workflows = listOf(
        PreviewWorkflow("w1", "星野写实 v3", "图片 · 12 个可调参数", PreviewArt.Studio),
        PreviewWorkflow("w2", "图生图 · 光线重构", "图片 · 参考图 + LoRA", PreviewArt.Mountains),
        PreviewWorkflow("w3", "产品海报 · 极简", "图片 · 批量生成", PreviewArt.Sunset),
        PreviewWorkflow("w4", "VHS 镜头动画", "视频 · 帧率与合成参数", PreviewArt.Bottle),
    )

    val jobs = listOf(
        PreviewJob("j1", "暖光工作台", "采样中 · 18 / 28 步", 0.64f, PreviewArt.Studio),
        PreviewJob("j2", "雾山晨光", "排队中 · 第 1 位", 0.08f, PreviewArt.Mountains),
        PreviewJob("j3", "产品静物 · 3 张", "上传参考图 · 2.4 / 8 MB", 0.30f, PreviewArt.Bottle),
        PreviewJob("j4", "镜头动画", "合成完成 · 正在下载", 0.88f, PreviewArt.Sunset),
    )

    val gallery = listOf(
        PreviewGalleryItem("g1", PreviewArt.Studio),
        PreviewGalleryItem("g2", PreviewArt.Mountains),
        PreviewGalleryItem("g3", PreviewArt.Sunset),
        PreviewGalleryItem("g4", PreviewArt.Bottle),
        PreviewGalleryItem("g5", PreviewArt.Mountains, favorite = true),
        PreviewGalleryItem("g6", PreviewArt.Studio, video = true),
        PreviewGalleryItem("g7", PreviewArt.Sunset),
        PreviewGalleryItem("g8", PreviewArt.Bottle),
        PreviewGalleryItem("g9", PreviewArt.Mountains),
        PreviewGalleryItem("g10", PreviewArt.Studio),
        PreviewGalleryItem("g11", PreviewArt.Bottle, favorite = true),
        PreviewGalleryItem("g12", PreviewArt.Sunset, video = true),
    )

    val prompts = listOf(
        PreviewPrompt(
            "p1",
            "暖光极简工作台",
            "暖光、木桌、相机、笔记本、自然材质、右侧留白、柔和阴影、安静创作氛围",
            "场景",
            12,
        ),
        PreviewPrompt(
            "p2",
            "雾山晨光",
            "层叠远山、晨雾、冷蓝与银白、柔和逆光、极简风景、细腻空气感",
            "场景",
            8,
        ),
        PreviewPrompt(
            "p3",
            "静物产品摄影",
            "单主体、低饱和背景、柔光箱、真实接触阴影、材质细节、商业静物构图",
            "产品",
            6,
        ),
        PreviewPrompt(
            "p4",
            "自然光人像",
            "窗边自然光、浅景深、真实皮肤纹理、轻松姿态、低调色彩、纪实人像",
            "人像",
            4,
        ),
    )
}
