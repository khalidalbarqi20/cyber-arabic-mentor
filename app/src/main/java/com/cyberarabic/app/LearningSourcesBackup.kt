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
        require(portable.all { source ->
            source.id.isNotBlank() && source.id.length <= 100 &&
                source.category.length <= 60 &&
                LearningSourceRules.validate(source.type, source.title, source.content) == null
        }) { "توجد مصادر نصية أو روابط غير صالحة؛ لم تُنشأ نسخة ناقصة" }
        require(portable.map { it.id }.toSet().size == portable.size) { "معرّفات المصادر مكررة" }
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
        val array = root.optJSONArray("sources") ?: throw IllegalArgumentException("قائمة المصادر غير موجودة")
        require(array.length() <= MAX_ITEMS) { "عدد المصادر يتجاوز الحد المسموح" }
        val imported = mutableListOf<LearningSource>()
        var skipped = root.optInt("skippedAttachmentCount", 0)
        require(skipped in 0..MAX_ITEMS) { "عدد المرفقات المستثناة غير صالح" }
        if (root.has("sourceCount")) {
            require(root.optInt("sourceCount", -1) == array.length()) { "عدد المصادر لا يطابق محتوى النسخة" }
        }
        val seenIds = mutableSetOf<String>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: throw IllegalArgumentException("سجل مصدر غير صالح عند العنصر ${index + 1}")
            val type = runCatching { LearningSourceType.valueOf(item.optString("type")) }.getOrNull()
                ?: throw IllegalArgumentException("نوع مصدر غير معروف عند العنصر ${index + 1}")
            if (type == LearningSourceType.IMAGE || type == LearningSourceType.VIDEO) {
                skipped++
                require(skipped <= MAX_ITEMS) { "عدد المرفقات المستثناة يتجاوز الحد المسموح" }
                continue
            }
            require(type == LearningSourceType.TEXT || type == LearningSourceType.LINK) {
                "نوع مصدر غير مدعوم عند العنصر ${index + 1}"
            }
            val rawTitle = item.optString("title")
            val rawContent = item.optString("content")
            val rawCategory = item.optString("category")
            val candidateId = item.optString("id")
            require(rawTitle.length <= 120 && rawContent.length <= if (type == LearningSourceType.TEXT) 20000 else 2048) {
                "حقول المصدر تتجاوز الحدود؛ أُوقف الاستيراد بدلاً من قص البيانات"
            }
            require(rawCategory.length <= 60 && candidateId.length <= 100) {
                "تصنيف المصدر أو معرّفه يتجاوز الحد المسموح"
            }
            val title = rawTitle.trim()
            val content = rawContent.trim()
            require(LearningSourceRules.validate(type, title, content) == null) {
                "محتوى غير صالح للمصدر عند العنصر ${index + 1}"
            }
            val id = if (candidateId.isBlank() || !seenIds.add(candidateId)) {
                UUID.randomUUID().toString().also { seenIds.add(it) }
            } else candidateId
            imported += LearningSource(
                id = id,
                type = type,
                title = title,
                content = content,
                category = rawCategory.trim(),
                addedAt = item.optLong("addedAt", System.currentTimeMillis()),
                isFavorite = item.optBoolean("isFavorite", false)
            )
        }
        return LearningSourcesImport(imported, skipped)
    }
}
