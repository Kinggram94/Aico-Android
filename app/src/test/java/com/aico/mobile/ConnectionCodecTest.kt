package com.aico.mobile

import com.aico.mobile.data.store.ConnectionCodec
import com.aico.mobile.data.store.SavedConnection
import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectionCodecTest {
    @Test
    fun upsert_replaces_same_base_url_and_limits_to_five() {
        var list = emptyList<SavedConnection>()
        for (index in 1..6) {
            list = ConnectionCodec.upsert(
                list,
                SavedConnection(
                    id = "http://host:$index",
                    name = "PC $index",
                    baseUrl = "http://host:$index",
                    mode = "lan",
                    lastUsedAt = index.toLong(),
                ),
            )
        }
        assertEquals(5, list.size)
        assertEquals("PC 6", list.first().name)
        assertEquals("PC 2", list.last().name)

        val replaced = ConnectionCodec.upsert(
            list,
            SavedConnection("http://host:6", "改名", "http://host:6", "lan", 99),
        )
        assertEquals(5, replaced.size)
        assertEquals("改名", replaced.first().name)
    }

    @Test
    fun decode_ignores_corruption() {
        assertEquals(emptyList<SavedConnection>(), ConnectionCodec.decode("not json"))
        assertEquals(emptyList<SavedConnection>(), ConnectionCodec.decode(null))
    }
}
