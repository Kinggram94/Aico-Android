package com.aico.mobile.util

import com.aico.mobile.data.api.ApiException
import com.aico.mobile.data.api.UnauthorizedException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Translates client exceptions into short Chinese UI text.
 *
 * Server-provided Chinese messages (for example ComfyUI configuration errors) and
 * local validation messages are shown as-is; opaque English/IO details never reach
 * the user. Network failures get the three-step self-check from the spec.
 */
object ErrorMessages {
    const val EXPIRED = "连接已过期，请重新扫码"

    const val UNREACHABLE =
        "无法连接到电脑上的 Aico。请检查：① 手机与电脑在同一个 Wi-Fi；" +
            "② 电脑端 Aico 已开启远程访问；③ 公网隧道仍在运行。"

    const val GENERIC = "操作失败，请重试。"

    fun messageFor(error: Throwable): String = when {
        error is UnauthorizedException -> EXPIRED
        error is ApiException -> apiMessage(error)
        error.isConnectionFailure() -> UNREACHABLE
        else -> error.message?.takeIf { it.isNotBlank() && it.hasCjk() } ?: GENERIC
    }

    private fun apiMessage(error: ApiException): String {
        val message = error.message?.trim().orEmpty()
        return if (message.isNotBlank() && message.hasCjk()) message
        else "Aico 返回错误（HTTP ${error.status}）"
    }

    private fun Throwable.isConnectionFailure(): Boolean {
        var current: Throwable? = this
        var depth = 0
        while (current != null && depth < 8) {
            if (current is ConnectException ||
                current is SocketTimeoutException ||
                current is UnknownHostException ||
                current is SocketException ||
                current is InterruptedIOException
            ) {
                return true
            }
            current = current.cause
            depth += 1
        }
        return false
    }

    private fun String.hasCjk(): Boolean = any { character ->
        when (Character.UnicodeBlock.of(character)) {
            Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS,
            Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A,
            Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS,
            Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION,
            Character.UnicodeBlock.HALFWIDTH_AND_FULLWIDTH_FORMS,
            -> true
            else -> false
        }
    }
}
