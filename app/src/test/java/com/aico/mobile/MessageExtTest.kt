package com.aico.mobile

import com.aico.mobile.data.dto.Message
import com.aico.mobile.data.dto.attachments
import com.aico.mobile.data.dto.promptCards
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageExtTest {
    @Test
    fun parses_attachments_from_metadata() {
        val message = Message(
            id = "m1",
            metadata = buildJsonObject {
                put(
                    "attachments",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("id", "a1")
                                put("kind", "image")
                                put("name", "x.png")
                            }
                        )
                    },
                )
            },
        )
        assertEquals("a1", message.attachments().single().id)
    }

    @Test
    fun parses_prompt_cards_from_metadata() {
        val message = Message(
            id = "m1",
            metadata = buildJsonObject {
                put(
                    "promptCards",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("title", "海边黄昏")
                                put("model", "Krea2")
                                put("prompt", "a boat on the sea")
                                put("negative", "blurry")
                                put("aspect_ratio", "3:4")
                                put("resolution", "1152x1728")
                            }
                        )
                    },
                )
            },
        )
        val card = message.promptCards().single()
        assertEquals("海边黄昏", card.title)
        assertEquals("a boat on the sea", card.prompt)
        assertEquals("3:4", card.aspectRatio)
        assertEquals("1152x1728", card.resolution)
    }

    @Test
    fun missing_metadata_is_empty() {
        assertTrue(Message(id = "m1").attachments().isEmpty())
    }
}
