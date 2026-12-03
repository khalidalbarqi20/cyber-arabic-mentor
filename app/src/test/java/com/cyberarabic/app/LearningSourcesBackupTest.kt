package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class LearningSourcesBackupTest {
    @Test fun roundTripsTextAndLinksWithoutLosingFavorites() {
        val input = listOf(
            LearningSource("n1", LearningSourceType.TEXT, "ملاحظة", "شرح DNS", "شبكات", isFavorite = true),
            LearningSource("l1", LearningSourceType.LINK, "مرجع", "https://example.com", "ويب")
        )
        val decoded = LearningSourcesBackup.decode(LearningSourcesBackup.encode(input))
        assertEquals(2, decoded.sources.size)
        assertEquals("شرح DNS", decoded.sources[0].content)
        assertTrue(decoded.sources[0].isFavorite)
        assertEquals("https://example.com", decoded.sources[1].content)
        assertEquals(0, decoded.skippedAttachments)
    }

    @Test fun attachmentRecordsAreExplicitlySkippedOnImport() {
        val input = listOf(
            LearningSource("n1", LearningSourceType.TEXT, "ملاحظة", "نص"),
            LearningSource("i1", LearningSourceType.IMAGE, "صورة", uri = "content://media/1", mimeType = "image/png")
        )
        val decoded = LearningSourcesBackup.decode(LearningSourcesBackup.encode(input))
        assertEquals(1, decoded.sources.size)
        assertEquals(1, decoded.skippedAttachments)
    }

    @Test fun rejectsUnknownBackupVersionAndOversizedSourceList() {
        assertThrows(IllegalArgumentException::class.java) {
            LearningSourcesBackup.decode("""{"formatVersion":99,"sources":[]}""")
        }
        val many = org.json.JSONArray()
        repeat(2001) { many.put(org.json.JSONObject()) }
        val raw = org.json.JSONObject().put("formatVersion", 1).put("sources", many).toString()
        assertThrows(IllegalArgumentException::class.java) { LearningSourcesBackup.decode(raw) }
    }

    @Test fun ignoresInvalidLinksAndBlankNotes() {
        val array = org.json.JSONArray()
            .put(org.json.JSONObject().put("type", "LINK").put("title", "خطر").put("content", "javascript:alert(1)"))
            .put(org.json.JSONObject().put("type", "TEXT").put("title", "فارغ").put("content", " "))
        val raw = org.json.JSONObject().put("formatVersion", 1).put("sources", array).toString()
        assertTrue(LearningSourcesBackup.decode(raw).sources.isEmpty())
    }
}
