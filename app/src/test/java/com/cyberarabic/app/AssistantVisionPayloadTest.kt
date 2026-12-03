package com.cyberarabic.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AssistantVisionPayloadTest {
    @Test fun textOnlyMessageKeepsOpenAiCompatibleStringContent() {
        val content = AssistantVisionPayload.userContent("اشرح النتيجة", null)
        assertTrue(content is String)
        assertEquals("اشرح النتيجة", content)
    }

    @Test fun imageMessageContainsTextAndImageUrlParts() {
        val dataUrl = AssistantVisionPayload.dataUrl("QUJD")
        val content = AssistantVisionPayload.userContent("حلل الصورة", dataUrl) as JSONArray

        assertEquals(2, content.length())
        val textPart = content.getJSONObject(0)
        assertEquals("text", textPart.getString("type"))
        assertEquals("حلل الصورة", textPart.getString("text"))

        val imagePart = content.getJSONObject(1)
        assertEquals("image_url", imagePart.getString("type"))
        val imageUrl = imagePart.getJSONObject("image_url").getString("url")
        assertEquals("data:image/jpeg;base64,QUJD", imageUrl)
    }

    @Test fun imageDataUrlUsesJpegMimeType() {
        assertTrue(AssistantVisionPayload.dataUrl("abc").startsWith("data:image/jpeg;base64,"))
    }
}
