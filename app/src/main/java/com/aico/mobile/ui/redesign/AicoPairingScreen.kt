package com.aico.mobile.ui.redesign

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.aico.mobile.LinkState
import com.aico.mobile.ui.scan.QrAnalyzer
import com.aico.mobile.ui.redesign.components.MutedLabel
import com.aico.mobile.util.PairQrParser
import com.aico.mobile.util.BaseUrls
import java.util.concurrent.Executors
import com.kyant.backdrop.Backdrop

@Composable
fun AicoPairingScreen(
    backdrop: Backdrop?,
    linkState: LinkState,
    error: String?,
    onPairQr: (String) -> Unit,
    onPairManual: (String, String) -> Unit,
    onNotice: (String) -> Unit,
    onMenu: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted = it }
    var scanned by remember { mutableStateOf<String?>(null) }
    val payload = scanned?.let { PairQrParser.parse(it) }
    var manualUrl by remember { mutableStateOf("") }
    var manualToken by remember { mutableStateOf("") }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { analyzerExecutor.shutdown() }
    }

    LaunchedEffect(Unit) {
        if (!granted) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Column(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = AicoSpacing.screen),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            com.aico.mobile.ui.redesign.components.DrawerGlyphButton(
                backdrop = backdrop,
                onClick = onMenu,
            )
            Text(
                "连接设备",
                modifier = Modifier.weight(1f),
                color = colors.text,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.size(48.dp))
        }

        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = AicoSpacing.screen, vertical = 8.dp)
                .height(330.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(colors.surface),
        ) {
            if (granted) {
                AndroidView(
                    factory = { previewContext ->
                        PreviewView(previewContext).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                    },
                    update = { previewView ->
                        val providerFuture = ProcessCameraProvider.getInstance(previewView.context)
                        providerFuture.addListener({
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also {
                                    it.setAnalyzer(analyzerExecutor, QrAnalyzer { value ->
                                        if (scanned != value) scanned = value
                                    })
                                }
                            runCatching {
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis,
                                )
                            }
                        }, ContextCompat.getMainExecutor(previewView.context))
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.Outlined.QrCodeScanner,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(52.dp),
                    )
                    Text(
                        "需要相机权限来扫描连接码",
                        modifier = Modifier.padding(top = 12.dp),
                        color = colors.secondary,
                        fontSize = 13.sp,
                    )
                    Text(
                        "允许相机",
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                            .clickable { permissionLauncher.launch(Manifest.permission.CAMERA) }
                            .padding(horizontal = 17.dp, vertical = 9.dp),
                        color = Color.White,
                        fontSize = 13.sp,
                    )
                }
            }
            ScannerCorners(Modifier.fillMaxSize())
        }

        Text(
            "扫描 Aico 桌面端或 ComfyUI 连接码\n自动识别连接类型",
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            color = colors.secondary,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
        )

        payload?.let { value ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AicoSpacing.screen)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .padding(15.dp),
            ) {
                Text(
                    value.name?.ifBlank { "Aico 设备" } ?: "Aico 设备",
                    color = colors.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    value.baseUrl,
                    modifier = Modifier.padding(top = 4.dp),
                    color = colors.secondary,
                    fontSize = 12.sp,
                )
                if (value.comfyUrl != null) {
                    Text(
                        value.comfyUrl,
                        color = colors.secondary,
                        fontSize = 12.sp,
                    )
                }
                Text(
                    "识别到 ${value.capabilities.size} 项能力 · 协议 v${value.protocol}",
                    modifier = Modifier.padding(top = 9.dp),
                    color = colors.secondary,
                    fontSize = 11.sp,
                )
                PairButton("连接此设备") { onPairQr(scanned.orEmpty()) }
            }
        }

        if (error != null) {
            Text(
                error,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AicoSpacing.screen, vertical = 10.dp),
                color = colors.text,
                fontSize = 12.sp,
                lineHeight = 18.sp,
            )
        }

        MutedLabel("手动连接", Modifier.padding(start = AicoSpacing.screen, top = 18.dp))
        ManualField("http://192.168.1.26:4318", manualUrl) { manualUrl = it }
        ManualField("配对码 / Token", manualToken) { manualToken = it }
        PairButton(
            "连接手动地址",
            Modifier.padding(horizontal = AicoSpacing.screen, vertical = 12.dp),
            enabled = manualUrl.isNotBlank() && manualToken.isNotBlank(),
        ) {
            onPairManual(manualUrl, manualToken)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = AicoSpacing.screen)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .clickable {
                        onNotice("局域网发现将在后续版本接入")
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    Icons.Outlined.Dns,
                    null,
                    tint = colors.text,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(19.dp),
                )
                Text("发现局域网设备", color = colors.text, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun ScannerCorners(modifier: Modifier) {
    Canvas(modifier.padding(28.dp)) {
        val color = Color.White.copy(alpha = 0.82f)
        val inset = size.minDimension * 0.16f
        val corner = size.minDimension * 0.1f
        val stroke = 2.5.dp.toPx()
        drawLine(color, Offset(inset, inset + corner), Offset(inset, inset), stroke, StrokeCap.Round)
        drawLine(color, Offset(inset, inset), Offset(inset + corner, inset), stroke, StrokeCap.Round)
        drawLine(
            color,
            Offset(size.width - inset - corner, inset),
            Offset(size.width - inset, inset),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width - inset, inset),
            Offset(size.width - inset, inset + corner),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(inset, size.height - inset - corner),
            Offset(inset, size.height - inset),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(inset, size.height - inset),
            Offset(inset + corner, size.height - inset),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width - inset - corner, size.height - inset),
            Offset(size.width - inset, size.height - inset),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width - inset, size.height - inset),
            Offset(size.width - inset, size.height - inset - corner),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            Color(0xFF6E98FF),
            Offset(inset + 8.dp.toPx(), size.height / 2f),
            Offset(size.width - inset - 8.dp.toPx(), size.height / 2f),
            1.dp.toPx(),
            StrokeCap.Round,
        )
    }
}

@Composable
private fun ManualField(
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = AicoSpacing.screen, vertical = 7.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.field)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = colors.secondary, fontSize = 13.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = colors.text, fontSize = 13.sp),
            cursorBrush = SolidColor(colors.accent),
            singleLine = true,
        )
    }
}

@Composable
private fun PairButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Text(
        label,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) colors.accent else colors.raised)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        color = if (enabled) Color.White else colors.secondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
    )
}
