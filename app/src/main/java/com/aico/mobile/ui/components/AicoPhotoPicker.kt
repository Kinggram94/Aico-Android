package com.aico.mobile.ui.components

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import com.aico.mobile.ui.theme.AicoContentBorder
import com.aico.mobile.ui.theme.AicoContentField
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoOnPrimary
import com.aico.mobile.ui.theme.AicoShapePill
import com.aico.mobile.ui.theme.AicoText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * In-app glass photo picker. Aico never hands the user off to the system
 * photo picker; if media access is missing the sheet asks for it in place.
 */
@Composable
fun AicoPhotoPickerSheet(
    remainingSlots: Int,
    onPicked: (List<Uri>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val limit = remainingSlots.coerceAtLeast(1)
    var permissionGranted by remember { mutableStateOf(hasImagePermission(context)) }
    var selected by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var images by remember { mutableStateOf<List<Uri>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var denied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        permissionGranted = hasImagePermission(context)
        denied = !permissionGranted
        reload += 1
    }

    LaunchedEffect(permissionGranted, reload) {
        if (!permissionGranted) {
            images = emptyList()
            return@LaunchedEffect
        }
        images = null
        images = withContext(Dispatchers.IO) { recentImages(context) }
    }

    AicoCenterDialog(
        onDismissRequest = onDismiss,
        title = "选择图片",
        subtitle = if (remainingSlots > 0) {
            "最多还能添加 $remainingSlots 张"
        } else {
            "最多添加 4 张图片"
        },
    ) {
        if (!permissionGranted) {
            PermissionPanel(
                denied = denied,
                onRequest = { permissionLauncher.launch(imagePermissions()) },
            )
        } else {
            when {
                images == null -> Box(
                    Modifier.fillMaxWidth().heightIn(min = 220.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = AicoText, strokeWidth = 2.dp)
                }

                images.orEmpty().isEmpty() -> Column(
                    Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "相册里还没有照片",
                        color = AicoText,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "把照片保存到系统相册后会显示在这里。",
                        color = AicoMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(images.orEmpty(), key = { it.toString() }) { uri ->
                            val isSelected = uri in selected
                            val shape = RoundedCornerShape(12.dp)
                            Box(
                                Modifier
                                    .aspectRatio(1f)
                                    .clip(shape)
                                    .border(
                                        if (isSelected) 2.dp else 1.dp,
                                        if (isSelected) AicoText else AicoContentBorder,
                                        shape,
                                    )
                                    .clickable {
                                        selected = if (isSelected) {
                                            selected - uri
                                        } else if (selected.size < limit) {
                                            selected + uri
                                        } else {
                                            selected
                                        }
                                    },
                            ) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (isSelected) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.16f)),
                                    )
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(5.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(AicoText)
                                            .border(1.dp, AicoOnPrimary, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = "已选择",
                                            tint = AicoOnPrimary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        if (selected.size >= limit) "已达到数量上限" else "点按图片选择，可多选",
                        color = AicoMuted,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                    Button(
                        onClick = { onPicked(selected.toList()) },
                        enabled = selected.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        shape = AicoShapePill,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AicoText,
                            contentColor = AicoOnPrimary,
                            disabledContainerColor = AicoContentField,
                            disabledContentColor = AicoMuted,
                        ),
                    ) {
                        Text(if (selected.isEmpty()) "添加图片" else "添加 ${selected.size} 张")
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionPanel(
    denied: Boolean,
    onRequest: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(AicoContentField)
            .border(1.dp, AicoContentBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.PhotoLibrary,
            contentDescription = null,
            tint = AicoText,
            modifier = Modifier.size(28.dp),
        )
        Text(
            if (denied) "还没有相册权限" else "允许访问相册",
            color = AicoText,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            "应用内选图需要读取照片权限。",
            color = AicoMuted,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
        Button(
            onClick = onRequest,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            shape = AicoShapePill,
            colors = ButtonDefaults.buttonColors(
                containerColor = AicoText,
                contentColor = AicoOnPrimary,
            ),
        ) {
            Text(if (denied) "重新授权" else "允许访问相册")
        }
    }
}

private fun hasImagePermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= 34) {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_IMAGES,
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        ) == PackageManager.PERMISSION_GRANTED
    }
    if (Build.VERSION.SDK_INT >= 33) {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_IMAGES,
        ) == PackageManager.PERMISSION_GRANTED
    }
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_EXTERNAL_STORAGE,
    ) == PackageManager.PERMISSION_GRANTED
}

private fun imagePermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun recentImages(context: Context): List<Uri> {
    val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(MediaStore.Images.Media._ID)
    val sort = "${MediaStore.Images.Media.DATE_ADDED} DESC"
    return runCatching {
        context.contentResolver.query(uri, projection, null, null, sort)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            buildList {
                while (cursor.moveToNext() && size < 120) {
                    add(ContentUris.withAppendedId(uri, cursor.getLong(idColumn)))
                }
            }
        }.orEmpty()
    }.getOrDefault(emptyList())
}
