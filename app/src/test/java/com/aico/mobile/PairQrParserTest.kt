package com.aico.mobile

import com.aico.mobile.data.comfyui.ComfyUrls
import com.aico.mobile.util.PairQrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PairQrParserTest {
    @Test
    fun parses_protocol_two_payload() {
        val payload = PairQrParser.parse(
            "http://192.168.1.5:4318/?token=ABCD2345&v=2&cap=chat,comfy&name=%E4%B9%A6%E6%88%BF"
        )!!
        assertEquals("http://192.168.1.5:4318", payload.baseUrl)
        assertEquals("ABCD2345", payload.token)
        assertEquals(2, payload.protocol)
        assertEquals(setOf("chat", "comfy"), payload.capabilities)
        assertEquals("书房", payload.name)
    }

    @Test
    fun aico_lan_code_maps_to_comfyui_address() {
        val payload = PairQrParser.parse(
            "http://192.168.1.5:4318/?token=ABCD2345&v=2&cap=chat,comfy&name=%E4%B9%A6%E6%88%BF"
        )!!
        assertEquals("http://192.168.1.5:8188", ComfyUrls.fromAicoPairing(payload.baseUrl))
    }

    @Test
    fun treats_missing_version_as_legacy_chat_only() {
        val payload = PairQrParser.parse("http://10.0.0.8:4318/?token=ABCD2345")!!
        assertEquals(1, payload.protocol)
        assertEquals(emptySet<String>(), payload.capabilities)
        assertNull(payload.name)
    }

    @Test
    fun https_uses_default_port_when_omitted() {
        val payload = PairQrParser.parse("https://example.trycloudflare.com/?token=ABCD2345&v=2")!!
        assertEquals("https://example.trycloudflare.com:443", payload.baseUrl)
    }

    @Test
    fun parses_public_comfy_url() {
        val payload = PairQrParser.parse(
            "https://aico.trycloudflare.com/?token=ABCD2345&v=2&cap=chat,comfy&" +
                "comfy=https%3A%2F%2Fcomfy.trycloudflare.com"
        )!!
        assertEquals("https://comfy.trycloudflare.com", payload.comfyUrl)
    }

    @Test
    fun rejects_non_http_and_missing_token() {
        assertNull(PairQrParser.parse("ftp://host/?token=ABCD2345"))
        assertNull(PairQrParser.parse("http://host:4318/?v=2"))
        assertNull(PairQrParser.parse("not a url"))
    }
}
