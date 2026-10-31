package com.aico.mobile

import com.aico.mobile.util.BaseUrls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BaseUrlsTest {
    @Test
    fun adds_http_scheme_and_default_port() {
        assertEquals("http://192.168.1.5:4318", BaseUrls.normalize("192.168.1.5"))
    }

    @Test
    fun https_without_port_uses_443() {
        assertEquals("https://demo.trycloudflare.com:443", BaseUrls.normalize("https://demo.trycloudflare.com"))
    }

    @Test
    fun rejects_non_http() {
        assertNull(BaseUrls.normalize("ftp://host"))
        assertNull(BaseUrls.normalize(""))
    }
}
