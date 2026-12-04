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

    @Test fun rejectsInvalidSkippedAttachmentCounts() {
        val negative = org.json.JSONObject().put("formatVersion", 1)
            .put("skippedAttachmentCount", -1).put("sources", org.json.JSONArray()).toString()
        assertThrows(IllegalArgumentException::class.java) { LearningSourcesBackup.decode(negative) }

        val excessive = org.json.JSONObject().put("formatVersion", 1)
            .put("skippedAttachmentCount", 2001).put("sources", org.json.JSONArray()).toString()
        assertThrows(IllegalArgumentException::class.java) { LearningSourcesBackup.decode(excessive) }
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

    @Test fun rejectsInvalidLinksAndBlankNotesInsteadOfSilentlyDroppingThem() {
        val invalidLink = org.json.JSONObject()
            .put("type", "LINK").put("title", "خطر").put("content", "javascript:alert(1)")
        val rawLink = org.json.JSONObject().put("formatVersion", 1)
            .put("sources", org.json.JSONArray().put(invalidLink)).toString()
        assertThrows(IllegalArgumentException::class.java) { LearningSourcesBackup.decode(rawLink) }

        val blankNote = org.json.JSONObject()
            .put("type", "TEXT").put("title", "فارغ").put("content", " ")
        val rawText = org.json.JSONObject().put("formatVersion", 1)
            .put("sources", org.json.JSONArray().put(blankNote)).toString()
        assertThrows(IllegalArgumentException::class.java) { LearningSourcesBackup.decode(rawText) }
    }

    @Test fun rejectsOversizedFieldsWithoutTruncatingImportedContent() {
        val oversized = org.json.JSONObject()
            .put("id", "x1").put("type", "TEXT").put("title", "عنوان")
            .put("content", "م".repeat(20001)).put("category", "شبكات")
        val raw = org.json.JSONObject().put("formatVersion", 1)
            .put("sources", org.json.JSONArray().put(oversized)).toString()
        assertThrows(IllegalArgumentException::class.java) { LearningSourcesBackup.decode(raw) }
    }

    @Test fun rejectsMalformedRecordsAndUnknownSourceTypes() {
        val malformed = org.json.JSONObject().put("formatVersion", 1)
            .put("sources", org.json.JSONArray().put("not-an-object")).toString()
        assertThrows(IllegalArgumentException::class.java) { LearningSourcesBackup.decode(malformed) }

        val unknown = org.json.JSONObject().put("formatVersion", 1)
            .put("sources", org.json.JSONArray().put(org.json.JSONObject().put("type", "UNKNOWN"))).toString()
        assertThrows(IllegalArgumentException::class.java) { LearningSourcesBackup.decode(unknown) }
    }
}
