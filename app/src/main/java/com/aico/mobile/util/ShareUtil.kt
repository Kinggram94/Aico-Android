package com.aico.mobile.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.aico.mobile.data.api.AicoClient
import com.aico.mobile.data.dto.Attachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Downloads an Aico attachment, stages it in the FileProvider cache and builds a share intent. */
suspend fun shareAttachment(context: Context, client: AicoClient, attachment: Attachment): Intent {
    val bytes = client.downloadAttachment(attachment.id)
    val safeName = attachment.name
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .ifBlank { attachment.id }
    val mime = attachment.mime.ifBlank { if (attachment.kind == "video") "video/*" else "image/*" }
    return stageSharedFile(context, bytes, safeName, mime)
}

/** Shares an already-downloaded local file (ComfyUI result) through the FileProvider. */
suspend fun shareFile(context: Context, file: File, mime: String): Intent {
    require(file.exists()) { "文件不存在" }
    val bytes = withContext(Dispatchers.IO) { file.readBytes() }
    val safeName = file.name
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .ifBlank { "aico-${System.currentTimeMillis()}.png" }
    return stageSharedFile(context, bytes, safeName, mime.ifBlank { "image/*" })
}

private suspend fun stageSharedFile(
    context: Context,
    bytes: ByteArray,
    name: String,
    mime: String,
): Intent = withContext(Dispatchers.IO) {
    val directory = File(context.cacheDir, "shared").apply { mkdirs() }
    val file = File(directory, name)
    file.writeBytes(bytes)
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
    Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
