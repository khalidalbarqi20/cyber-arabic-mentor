package com.cyberarabic.app

import org.json.JSONArray
import org.json.JSONObject

/** Pure parser for the pre-0.23 SharedPreferences JSON payloads. */
internal object LegacyLearningDataParser {
    fun parseSources(raw: String): List<LearningSource> {
        val array = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val type = runCatching { LearningSourceType.valueOf(item.optString("type")) }.getOrNull() ?: continue
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                add(
                    LearningSource(
                        id = id,
                        type = type,
                        title = item.optString("title"),
                        content = item.optString("content"),
                        category = item.optString("category"),
                        uri = item.optString("uri"),
                        mimeType = item.optString("mimeType"),
                        addedAt = item.optLong("addedAt"),
                        isFavorite = item.optBoolean("isFavorite", false)
                    )
                )
            }
        }
    }

    fun parseLinks(raw: String): Map<String, List<String>> {
        val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
        return buildMap {
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val ids = json.optJSONArray(key) ?: JSONArray()
                val values = (0 until ids.length()).map { ids.optString(it) }.filter { it.isNotBlank() }.distinct()
                if (values.isNotEmpty()) put(key, values)
            }
        }
    }
}
