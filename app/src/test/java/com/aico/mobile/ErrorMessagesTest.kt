package com.aico.mobile

import com.aico.mobile.data.api.ApiException
import com.aico.mobile.data.api.UnauthorizedException
import com.aico.mobile.util.ErrorMessages
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ErrorMessagesTest {
    @Test
    fun unauthorized_asks_to_rescan() {
        assertEquals(
            ErrorMessages.EXPIRED,
            ErrorMessages.messageFor(UnauthorizedException("session expired")),
        )
    }

    @Test
    fun api_error_keeps_server_chinese_message() {
        assertEquals(
            "ComfyUI 未配置",
            ErrorMessages.messageFor(ApiException(503, "ComfyUI 未配置")),
        )
    }

    @Test
    fun api_error_with_ascii_message_uses_http_status() {
        assertEquals(
            "Aico 返回错误（HTTP 502）",
            ErrorMessages.messageFor(ApiException(502, "Bad Gateway")),
        )
    }

    @Test
    fun api_error_with_blank_message_uses_http_status() {
        assertEquals(
            "Aico 返回错误（HTTP 500）",
            ErrorMessages.messageFor(ApiException(500, "")),
        )
    }

    @Test
    fun connection_failures_use_three_step_guidance() {
        assertEquals(
            ErrorMessages.UNREACHABLE,
            ErrorMessages.messageFor(ConnectException("Failed to connect to /10.0.2.2:4399")),
        )
        assertEquals(
            ErrorMessages.UNREACHABLE,
            ErrorMessages.messageFor(SocketTimeoutException("timeout")),
        )
        assertEquals(
            ErrorMessages.UNREACHABLE,
            ErrorMessages.messageFor(UnknownHostException("unknown")),
        )
    }

    @Test
    fun wrapped_connection_failure_uses_guidance() {
        assertEquals(
            ErrorMessages.UNREACHABLE,
            ErrorMessages.messageFor(IOException("request failed", ConnectException("refused"))),
        )
    }

    @Test
    fun unknown_errors_use_generic_text() {
        assertEquals(ErrorMessages.GENERIC, ErrorMessages.messageFor(IllegalStateException("boom")))
        assertEquals(
            ErrorMessages.GENERIC,
            ErrorMessages.messageFor(IOException("unexpected end of stream")),
        )
    }

    @Test
    fun local_chinese_validation_message_is_kept() {
        assertEquals(
            "图片不能超过 20MB",
            ErrorMessages.messageFor(IllegalArgumentException("图片不能超过 20MB")),
        )
    }
}
