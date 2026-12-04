package com.cyberarabic.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class LegacyLearningDataParserTest {
    @Test fun migratesAllSourceFieldsIncludingFavoritesAndMediaReferences() {
        val rows = JSONArray()
            .put(JSONObject()
                .put("id", "note-1").put("type", "TEXT").put("title", "ملاحظة")
                .put("content", "شرح DNS").put("category", "شبكات")
                .put("addedAt", 123456L).put("isFavorite", true))
            .put(JSONObject()
                .put("id", "video-1").put("type", "VIDEO").put("title", "شرح")
                .put("uri", "content://old/provider/video").put("mimeType", "video/mp4"))
        val parsed = LegacyLearningDataParser.parseSources(rows.toString())
        assertEquals(2, parsed.size)
        assertEquals("شرح DNS", parsed[0].content)
        assertTrue(parsed[0].isFavorite)
        assertEquals("content://old/provider/video", parsed[1].uri)
        assertEquals("video/mp4", parsed[1].mimeType)
    }

    @Test fun migratesAssociationsAndRemovesBlankOrDuplicateIds() {
        val json = JSONObject()
            .put("lesson:1", JSONArray().put("source-a").put("source-a").put(""))
            .put("labstep:2", JSONArray().put("source-b"))
        val parsed = LegacyLearningDataParser.parseLinks(json.toString())
        assertEquals(listOf("source-a"), parsed["lesson:1"])
        assertEquals(listOf("source-b"), parsed["labstep:2"])
    }

    @Test fun filtersInvalidLegacyIdsAndOrphanedOrMalformedLinks() {
        val raw = JSONObject()
            .put("lesson:valid", JSONArray().put("source-a").put("missing"))
            .put(" lesson:bad ", JSONArray().put("source-a"))
            .put("lesson:control\nkey", JSONArray().put("source-a"))
        val parsed = LegacyLearningDataParser.parseLinks(raw.toString(), setOf("source-a"))
        assertEquals(mapOf("lesson:valid" to listOf("source-a")), parsed)

        val rows = JSONArray()
            .put(JSONObject().put("id", " source-padded ").put("type", "TEXT").put("title", "عنوان").put("content", "نص"))
            .put(JSONObject().put("id", "source-valid").put("type", "TEXT").put("title", "عنوان").put("content", "نص"))
        assertEquals(listOf("source-valid"), LegacyLearningDataParser.parseSources(rows.toString()).map { it.id })
    }

    @Test fun malformedLegacyPayloadsDoNotCrashMigration() {
        assertTrue(LegacyLearningDataParser.parseSources("{broken").isEmpty())
        assertTrue(LegacyLearningDataParser.parseLinks("{broken").isEmpty())
    }
}
