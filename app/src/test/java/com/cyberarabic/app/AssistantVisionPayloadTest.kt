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

    @Test fun assistantEndpointRequiresHttpsOrLoopbackHttp() {
        assertTrue(AssistantVisionPayload.permitsEndpoint("https", "assistant.example.com"))
        assertTrue(AssistantVisionPayload.permitsEndpoint("http", "127.0.0.1"))
        assertTrue(AssistantVisionPayload.permitsEndpoint("http", "localhost"))
        assertFalse(AssistantVisionPayload.permitsEndpoint("http", "::1"))
        assertFalse(AssistantVisionPayload.permitsEndpoint("http", "[::1]"))
        assertFalse(AssistantVisionPayload.permitsEndpoint("http", "192.168.1.20"))
        assertFalse(AssistantVisionPayload.permitsEndpoint("http", "assistant.example.com"))
        assertFalse(AssistantVisionPayload.permitsEndpoint("ftp", "localhost"))
    }

    @Test fun assistantEndpointRejectsCredentialsQueryAndFragment() {
        assertFalse(AssistantVisionPayload.permitsEndpoint("https", "assistant.example.com", userInfo = "user:secret"))
        assertFalse(AssistantVisionPayload.permitsEndpoint("https", "assistant.example.com", query = "token=secret"))
        assertFalse(AssistantVisionPayload.permitsEndpoint("https", "assistant.example.com", fragment = "private"))
        assertFalse(AssistantVisionPayload.permitsEndpoint("https", ""))
    }

    @Test fun remoteImageTransferRequiresHttpsButAllowsLoopbackHttp() {
        assertTrue(AssistantVisionPayload.permitsImageTransfer("https", "vision.example.com"))
        assertTrue(AssistantVisionPayload.permitsImageTransfer("http", "127.0.0.1"))
        assertFalse(AssistantVisionPayload.permitsImageTransfer("http", "192.168.1.20"))
    }

    @Test fun imageDataUrlUsesJpegMimeType() {
        assertTrue(AssistantVisionPayload.dataUrl("abc").startsWith("data:image/jpeg;base64,"))
    }
}
