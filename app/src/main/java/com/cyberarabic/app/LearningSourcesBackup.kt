package com.cyberarabic.app

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class LearningSourcesImport(
    val sources: List<LearningSource>,
    val skippedAttachments: Int
)

internal object LearningSourcesBackup {
    private const val FORMAT_VERSION = 1
    private const val MAX_ITEMS = 2000
    private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024

    fun encode(sources: List<LearningSource>): String {
        require(sources.size <= MAX_ITEMS) { "عدد المصادر يتجاوز الحد المسموح للنسخ الاحتياطي" }
        val portable = sources.filter {
            it.type == LearningSourceType.TEXT || it.type == LearningSourceType.LINK
        }
        val array = JSONArray()
        portable.forEach { source ->
            array.put(JSONObject().apply {
                put("id", source.id)
                put("type", source.type.name)
                put("title", source.title)
                put("content", source.content)
                put("category", source.category)
                put("addedAt", source.addedAt)
                put("isFavorite", source.isFavorite)
            })
        }
        val encoded = JSONObject().apply {
            put("formatVersion", FORMAT_VERSION)
            put("createdAt", System.currentTimeMillis())
            put("sourceCount", portable.size)
            put("skippedAttachmentCount", sources.size - portable.size)
            put("sources", array)
        }.toString(2)
        require(encoded.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) { "حجم النسخة الاحتياطية يتجاوز 5 ميجابايت" }
        return encoded
    }

    fun decode(raw: String): LearningSourcesImport {
        require(raw.isNotBlank()) { "ملف النسخة الاحتياطية فارغ" }
        require(raw.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) { "حجم النسخة الاحتياطية يتجاوز 5 ميجابايت" }
        val root = JSONObject(raw)
        require(root.optInt("formatVersion", -1) == FORMAT_VERSION) { "إصدار النسخة الاحتياطية غير مدعوم" }
        val array = root.optJSONArray("sources") ?: error("قائمة المصادر غير موجودة")
        require(array.length() <= MAX_ITEMS) { "عدد المصادر يتجاوز الحد المسموح" }
        val imported = mutableListOf<LearningSource>()
        var skipped = root.optInt("skippedAttachmentCount", 0).coerceAtLeast(0)
        val seenIds = mutableSetOf<String>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val type = runCatching { LearningSourceType.valueOf(item.optString("type")) }.getOrNull()
            if (type == LearningSourceType.IMAGE || type == LearningSourceType.VIDEO) {
                skipped++
                continue
            }
            if (type != LearningSourceType.TEXT && type != LearningSourceType.LINK) continue
            val title = item.optString("title").take(120)
            val content = item.optString("content").take(if (type == LearningSourceType.TEXT) 20000 else 2048)
            if (LearningSourceRules.validate(type, title, content) != null) continue
            val candidateId = item.optString("id").take(100)
            val id = if (candidateId.isBlank() || !seenIds.add(candidateId)) {
                UUID.randomUUID().toString().also { seenIds.add(it) }
            } else candidateId
            imported += LearningSource(
                id = id,
                type = type,
                title = title.trim(),
                content = content.trim(),
                category = item.optString("category").take(60).trim(),
                addedAt = item.optLong("addedAt", System.currentTimeMillis()),
                isFavorite = item.optBoolean("isFavorite", false)
            )
        }
        return LearningSourcesImport(imported, skipped)
    }
}
