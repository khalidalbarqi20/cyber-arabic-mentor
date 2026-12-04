package com.cyberarabic.app

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class LearningSourcesFullRestore(
    val sources: List<LearningSource>,
    val links: Map<String, List<String>>,
    val importedSources: Int,
    val importedMedia: Int
)

/**
 * ZIP backup for the complete learning library. Media is streamed; no full video is
 * loaded into memory. Import is staged and validated before the database is changed.
 */
internal object LearningSourcesFullBackup {
    private const val FORMAT_VERSION = 1
    private const val MAX_SOURCES = 2000
    private const val MAX_LINKS = 20000
    private const val MAX_MANIFEST_BYTES = 10 * 1024 * 1024
    private const val MAX_IMAGE_BYTES = 25L * 1024 * 1024
    private const val MAX_VIDEO_BYTES = 250L * 1024 * 1024
    private const val MAX_TOTAL_MEDIA_BYTES = 500L * 1024 * 1024
    private const val MEDIA_ENTRY_PATTERN = "media/[A-Za-z0-9._-]{1,160}"

    suspend fun export(
        context: Context,
        sources: List<LearningSource>,
        links: Map<String, List<String>>,
        output: OutputStream
    ) {
        val coroutineContext = currentCoroutineContext()
        require(sources.size <= MAX_SOURCES) { "عدد المصادر يتجاوز 2000" }
        val sourceIds = sources.map { it.id }
        require(sourceIds.all(LearningSourceLinkRules::isValidSourceId) && sourceIds.toSet().size == sourceIds.size) {
            "معرّفات المصادر مفقودة أو مكررة أو أطول من المسموح"
        }
        require(links.values.sumOf { it.size } <= MAX_LINKS) { "عدد ارتباطات المصادر يتجاوز الحد المسموح" }
        require(links.all { (target, ids) ->
            LearningSourceLinkRules.isValidTargetKey(target) &&
                ids.all { LearningSourceLinkRules.isValidSourceId(it) && it in sourceIds }
        }) {
            "توجد ارتباطات تشير إلى مصدر غير موجود أو هدف غير صالح"
        }
        require(sources.all { source ->
            LearningSourcesFullBackupRules.hasValidTextFields(
                source.type, source.title, source.content, source.category, source.mimeType
            )
        }) { "بيانات أحد المصادر تتجاوز الحدود المسموحة؛ لم تُنشأ نسخة ناقصة" }
        val manifestSources = JSONArray()
        val zip = ZipOutputStream(output.buffered())
        var totalMediaBytes = 0L
        try {
            sources.forEach { source ->
                coroutineContext.ensureActive()
                val row = JSONObject().apply {
                    put("id", source.id)
                    put("type", source.type.name)
                    put("title", source.title)
                    put("content", if (source.type == LearningSourceType.TEXT || source.type == LearningSourceType.LINK) source.content else "")
                    put("category", source.category)
                    put("mimeType", source.mimeType)
                    put("addedAt", source.addedAt)
                    put("isFavorite", source.isFavorite)
                }
                if (source.type == LearningSourceType.IMAGE || source.type == LearningSourceType.VIDEO) {
                    require(source.uri.isNotBlank()) { "المرفق «${source.title}» لا يملك ملفاً صالحاً" }
                    require(if (source.type == LearningSourceType.IMAGE) source.mimeType.startsWith("image/") else source.mimeType.startsWith("video/")) { "نوع الملف غير مطابق للمرفق «${source.title}»" }
                    val entryName = "media/${UUID.randomUUID()}.${source.mimeType.substringAfter('/').substringBefore(';').filter { it.isLetterOrDigit() }.take(8).ifBlank { "bin" }}"
                    val digest = MessageDigest.getInstance("SHA-256")
                    var itemBytes = 0L
                    val maxItem = if (source.type == LearningSourceType.IMAGE) MAX_IMAGE_BYTES else MAX_VIDEO_BYTES
                    val input = context.contentResolver.openInputStream(Uri.parse(source.uri))
                        ?: error("تعذر قراءة المرفق «${source.title}»؛ لم تُنشأ نسخة ناقصة")
                    zip.putNextEntry(ZipEntry(entryName))
                    input.use { stream ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val count = stream.read(buffer)
                            if (count < 0) break
                            itemBytes += count
                            totalMediaBytes += count
                            require(itemBytes <= maxItem) { "المرفق «${source.title}» يتجاوز حد حجمه" }
                            require(totalMediaBytes <= MAX_TOTAL_MEDIA_BYTES) { "إجمالي المرفقات يتجاوز 500 ميجابايت" }
                            digest.update(buffer, 0, count)
                            zip.write(buffer, 0, count)
                        }
                    }
                    zip.closeEntry()
                    require(itemBytes > 0L) { "المرفق «${source.title}» فارغ" }
                    row.put("mediaEntry", entryName)
                    row.put("mediaBytes", itemBytes)
                    row.put("mediaSha256", digest.digest().toHex())
                }
                manifestSources.put(row)
            }

            val linkObject = JSONObject()
            links.forEach { (target, ids) ->
                if (target.isNotBlank() && ids.isNotEmpty()) linkObject.put(target, JSONArray(ids.distinct()))
            }
            val manifest = JSONObject().apply {
                put("formatVersion", FORMAT_VERSION)
                put("createdAt", System.currentTimeMillis())
                put("sourceCount", sources.size)
                put("mediaBytes", totalMediaBytes)
                put("sources", manifestSources)
                put("links", linkObject)
            }.toString().toByteArray(Charsets.UTF_8)
            require(manifest.size <= MAX_MANIFEST_BYTES) { "بيانات المكتبة الوصفية تتجاوز 10 ميجابايت" }
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest)
            zip.closeEntry()
            zip.finish()
        } finally {
            zip.close()
        }
    }

    suspend fun restore(
        context: Context,
        input: InputStream,
        existingSources: List<LearningSource>,
        existingLinks: Map<String, List<String>>
    ): LearningSourcesFullRestore {
        val coroutineContext = currentCoroutineContext()
        val staging = File(context.cacheDir, "learning-restore-${UUID.randomUUID()}").apply {
            check(mkdirs()) { "تعذر إنشاء مساحة مؤقتة للاستيراد" }
        }
        val stagedMedia = linkedMapOf<String, File>()
        val seenArchiveEntries = mutableSetOf<String>()
        var manifestBytes: ByteArray? = null
        var totalMediaBytes = 0L
        val copiedUris = mutableListOf<String>()
        try {
            ZipInputStream(input.buffered()).use { zip ->
                var entries = 0
                while (true) {
                    coroutineContext.ensureActive()
                    val entry = zip.nextEntry ?: break
                    entries++
                    require(entries <= MAX_SOURCES + 1) { "ملف النسخة يحتوي عناصر أكثر من المسموح" }
                    require(LearningSourcesFullBackupRules.registerUniqueArchiveEntry(entry.name, seenArchiveEntries)) { "ملف النسخة يحتوي عنصراً مكرراً" }
                    require(!entry.isDirectory) { "المجلدات غير مسموحة داخل النسخة" }
                    when {
                        entry.name == "manifest.json" -> {
                            require(manifestBytes == null) { "ملف النسخة يحتوي manifest مكرراً" }
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                coroutineContext.ensureActive()
                                val count = zip.read(buffer)
                                if (count < 0) break
                                require(output.size() + count <= MAX_MANIFEST_BYTES) { "ملف manifest أكبر من 10 ميجابايت" }
                                output.write(buffer, 0, count)
                            }
                            manifestBytes = output.toByteArray()
                        }
                        isSafeMediaEntryName(entry.name) -> {
                            require(!stagedMedia.containsKey(entry.name)) { "اسم مرفق مكرر داخل النسخة" }
                            val destination = File(staging, UUID.randomUUID().toString())
                            val digest = MessageDigest.getInstance("SHA-256")
                            var itemBytes = 0L
                            FileOutputStream(destination).use { output ->
                                val buffer = ByteArray(64 * 1024)
                                while (true) {
                                    coroutineContext.ensureActive()
                                    val count = zip.read(buffer)
                                    if (count < 0) break
                                    itemBytes += count
                                    totalMediaBytes += count
                                    require(LearningSourcesFullBackupRules.isWithinMediaLimits(itemBytes, totalMediaBytes)) {
                                        "تجاوزت ملفات الوسائط حد الملف 250 ميجابايت أو الحد الإجمالي 500 ميجابايت"
                                    }
                                    digest.update(buffer, 0, count)
                                    output.write(buffer, 0, count)
                                }
                            }
                            require(itemBytes > 0L) { "يوجد ملف وسائط فارغ" }
                            stagedMedia[entry.name] = destination
                        }
                        else -> error("عنصر غير معروف أو مسار غير آمن داخل النسخة: ${entry.name.take(80)}")
                    }
                    zip.closeEntry()
                }
            }

            val rawManifest = manifestBytes ?: error("ملف manifest.json غير موجود")
            val root = JSONObject(String(rawManifest, Charsets.UTF_8))
            require(root.optInt("formatVersion", -1) == FORMAT_VERSION) { "إصدار النسخة الاحتياطية غير مدعوم" }
            val rows = root.optJSONArray("sources") ?: error("قائمة المصادر غير موجودة")
            require(rows.length() <= MAX_SOURCES) { "عدد المصادر يتجاوز 2000" }
            require(root.optInt("sourceCount", -1) == rows.length()) { "عدد المصادر لا يطابق محتوى النسخة" }
            require(root.optLong("mediaBytes", -1L) == totalMediaBytes) { "حجم المرفقات لا يطابق بيانات النسخة" }

            val parsed = mutableListOf<LearningSource>()
            val mediaEntryBySource = linkedMapOf<String, String>()
            val seenIds = mutableSetOf<String>()
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: error("سجل مصدر غير صالح")
                val id = row.optString("id")
                require(LearningSourceLinkRules.isValidSourceId(id) && seenIds.add(id)) { "معرّف مصدر مفقود أو مكرر" }
                val type = runCatching { LearningSourceType.valueOf(row.optString("type")) }.getOrNull()
                    ?: error("نوع مصدر غير معروف")
                val rawTitle = row.optString("title")
                val rawContent = row.optString("content")
                val rawCategory = row.optString("category")
                val rawMime = row.optString("mimeType")
                require(LearningSourcesFullBackupRules.hasValidTextFields(type, rawTitle, rawContent, rawCategory, rawMime)) {
                    "بيانات المصدر تتجاوز الحدود أو تحتوي حقولاً غير صالحة"
                }
                val title = rawTitle.trim()
                val content = rawContent.trim()
                val category = rawCategory.trim()
                val mime = rawMime
                val mediaEntry = row.optString("mediaEntry").takeIf { it.isNotBlank() }
                when (type) {
                    LearningSourceType.TEXT, LearningSourceType.LINK ->
                        require(LearningSourceRules.validate(type, title, content) == null) { "محتوى غير صالح للمصدر «$title»" }
                    LearningSourceType.IMAGE, LearningSourceType.VIDEO -> {
                        require(if (type == LearningSourceType.IMAGE) mime.startsWith("image/") else mime.startsWith("video/")) { "نوع ملف غير مطابق للمرفق «$title»" }
                        require(mediaEntry != null && isSafeMediaEntryName(mediaEntry)) { "مرجع المرفق غير صالح للمصدر «$title»" }
                        val staged = stagedMedia[mediaEntry] ?: error("ملف المرفق غير موجود للمصدر «$title»")
                        val maxItem = if (type == LearningSourceType.IMAGE) MAX_IMAGE_BYTES else MAX_VIDEO_BYTES
                        require(staged.length() in 1..maxItem) { "حجم المرفق غير صالح للمصدر «$title»" }
                        val expectedHash = row.optString("mediaSha256")
                        require(expectedHash.matches(Regex("[a-fA-F0-9]{64}"))) { "بصمة المرفق غير صالحة" }
                        require(LearningSourcesFullBackupRules.digestMatches(expectedHash, staged.sha256())) { "فشل التحقق من سلامة المرفق «$title»" }
                        require(row.optLong("mediaBytes", -1L) == staged.length()) { "حجم المرفق لا يطابق بيانات النسخة" }
                        mediaEntryBySource[id] = mediaEntry
                    }
                }
                parsed += LearningSource(
                    id = id, type = type, title = title, content = content,
                    category = category, uri = "", mimeType = mime,
                    addedAt = row.optLong("addedAt", System.currentTimeMillis()),
                    isFavorite = row.optBoolean("isFavorite", false)
                )
            }
            require(mediaEntryBySource.values.size == stagedMedia.size && mediaEntryBySource.values.toSet().size == mediaEntryBySource.values.size) { "النسخة تحتوي مرفقات غير مرتبطة بمصدر أو مرفقات مكررة" }

            val linkJson = root.optJSONObject("links") ?: error("روابط المحتوى غير موجودة")
            require(LearningSourcesFullBackupRules.canMergeSourceCounts(existingSources.size, parsed.size)) {
                "الاستعادة ستتجاوز الحد الأقصى وهو 2000 مصدر؛ احذف مصادر حالية أو قلّل محتوى النسخة"
            }
            val idMap = linkedMapOf<String, String>()
            val existingIds = existingSources.map { it.id }.toMutableSet()
            parsed.forEach { source ->
                val newId = if (source.id in existingIds) UUID.randomUUID().toString() else source.id
                existingIds += newId
                idMap[source.id] = newId
            }

            val imported = mutableListOf<LearningSource>()
            parsed.forEach { source ->
                val newId = idMap.getValue(source.id)
                val entry = mediaEntryBySource[source.id]
                val newUri = if (entry != null) {
                    val staged = stagedMedia.getValue(entry)
                    LearningMediaFiles.copyFileIntoPrivateStorage(context, staged, source.mimeType).also { copiedUris += it }
                } else ""
                imported += source.copy(id = newId, uri = newUri)
            }

            var linkCount = 0
            val mergedLinks = existingLinks.mapValues { it.value.toMutableList() }.toMutableMap()
            val keys = linkJson.keys()
            while (keys.hasNext()) {
                val target = keys.next()
                require(LearningSourceLinkRules.isValidTargetKey(target)) { "هدف ارتباط غير صالح" }
                val ids = linkJson.optJSONArray(target) ?: error("قائمة ارتباطات غير صالحة")
                linkCount += ids.length()
                require(linkCount <= MAX_LINKS) { "عدد ارتباطات المصادر يتجاوز الحد المسموح" }
                val destination = mergedLinks.getOrPut(target) { mutableListOf() }
                val importedIds = (0 until ids.length()).map { index ->
                    val oldId = ids.optString(index)
                    require(oldId in idMap) { "ارتباط يشير إلى مصدر غير موجود داخل النسخة" }
                    idMap.getValue(oldId)
                }
                importedIds.distinct().forEach { mapped -> if (mapped !in destination) destination.add(mapped) }
            }

            val mergedSources = existingSources + imported
            val normalizedLinks = mergedLinks.mapValues { it.value.distinct() }.filterValues { it.isNotEmpty() }
            val mergedLinkCount = normalizedLinks.values.fold(0L) { total, ids -> total + ids.size }
            require(LearningSourcesFullBackupRules.isWithinLinkCount(mergedLinkCount)) {
                "الاستعادة ستتجاوز الحد الأقصى وهو 20000 ارتباط"
            }
            LocalLearningDatabase.get(context).saveSourcesAndLinks(context, mergedSources, normalizedLinks)
            return LearningSourcesFullRestore(mergedSources, normalizedLinks, imported.size, imported.count { it.type == LearningSourceType.IMAGE || it.type == LearningSourceType.VIDEO })
        } catch (error: Exception) {
            copiedUris.forEach { LearningMediaFiles.deleteManaged(context, it) }
            throw error
        } finally {
            staging.deleteRecursively()
        }
    }

    internal fun isSafeMediaEntryName(name: String): Boolean =
        LearningSourcesFullBackupRules.isSafeMediaEntryName(name)

    private fun File.sha256(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
