package com.aico.mobile.util

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.aico.mobile.data.api.AicoClient
import com.aico.mobile.data.dto.Attachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Downloads an Aico attachment and inserts it into the system gallery. */
suspend fun saveToGallery(context: Context, client: AicoClient, attachment: Attachment): Uri {
    val bytes = client.downloadAttachment(attachment.id)
    val mime = attachment.mime.ifBlank {
        if (attachment.kind == "video") "video/mp4" else "image/png"
    }
    val name = attachment.name
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .ifBlank { "aico-${attachment.id}" }
    return saveBytesToGallery(
        context = context,
        bytes = bytes,
        name = name,
        mime = mime,
        isVideo = attachment.kind == "video",
    )
}

/** Saves an already-downloaded local file (ComfyUI result) into the gallery. */
suspend fun saveFileToGallery(context: Context, file: File, mime: String): Uri {
    require(file.exists()) { "文件不存在" }
    val bytes = withContext(Dispatchers.IO) { file.readBytes() }
    val resolvedMime = mime.ifBlank { mimeForName(file.name) }
    val name = file.name
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .ifBlank { "aico-${System.currentTimeMillis()}" }
    return saveBytesToGallery(
        context = context,
        bytes = bytes,
        name = name,
        mime = resolvedMime,
        isVideo = resolvedMime.startsWith("video/"),
    )
}

private suspend fun saveBytesToGallery(
    context: Context,
    bytes: ByteArray,
    name: String,
    mime: String,
    isVideo: Boolean,
): Uri = withContext(Dispatchers.IO) {
    val collection = if (isVideo) {
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    } else {
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    }
    if (Build.VERSION.SDK_INT >= 29) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                if (isVideo) "Movies/Aico" else "Pictures/Aico",
            )
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values) ?: error("无法创建媒体文件")
        try {
            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("无法写入媒体文件")
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (error: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
        return@withContext uri
    }
    val directory = File(
        Environment.getExternalStoragePublicDirectory(
            if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
        ),
        "Aico",
    ).apply { mkdirs() }
    val file = File(directory, name)
    file.writeBytes(bytes)
    MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mime), null)
    Uri.fromFile(file)
}

private fun mimeForName(name: String): String = when (name.substringAfterLast('.').lowercase()) {
    "png" -> "image/png"
    "jpg", "jpeg" -> "image/jpeg"
    "webp" -> "image/webp"
    "gif" -> "image/gif"
    "bmp" -> "image/bmp"
    "mp4" -> "video/mp4"
    "webm" -> "video/webm"
    else -> "image/png"
}
