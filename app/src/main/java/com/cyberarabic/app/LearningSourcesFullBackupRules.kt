package com.cyberarabic.app

import java.security.MessageDigest

/** Pure validation rules shared by ZIP import/export and JVM unit tests. */
internal object LearningSourcesFullBackupRules {
    private const val MAX_SOURCES = 2000
    private const val MAX_LINKS = 20000
    private const val MAX_TITLE_CHARS = 120
    private const val MAX_CATEGORY_CHARS = 60
    private const val MAX_TEXT_CHARS = 20000
    private const val MAX_LINK_CHARS = 2048
    private const val MAX_MIME_CHARS = 120
    private const val MAX_VIDEO_BYTES = 250L * 1024 * 1024
    private const val MAX_TOTAL_MEDIA_BYTES = 500L * 1024 * 1024
    private const val MEDIA_ENTRY_PATTERN = "media/[A-Za-z0-9._-]{1,160}"

    fun isSafeMediaEntryName(name: String): Boolean {
        if (!name.matches(Regex(MEDIA_ENTRY_PATTERN))) return false
        val leaf = name.substringAfter("media/")
        return leaf != "." && leaf != ".."
    }

    fun registerUniqueArchiveEntry(name: String, seen: MutableSet<String>): Boolean =
        seen.add(name)

    fun canMergeSourceCounts(existingCount: Int, importedCount: Int): Boolean =
        existingCount >= 0 && importedCount >= 0 &&
            existingCount <= MAX_SOURCES && importedCount <= MAX_SOURCES - existingCount

    fun isWithinLinkCount(totalLinks: Long): Boolean = totalLinks in 0L..MAX_LINKS.toLong()

    fun isWithinMediaLimits(itemBytes: Long, totalBytes: Long): Boolean =
        itemBytes in 1..MAX_VIDEO_BYTES && totalBytes in 1..MAX_TOTAL_MEDIA_BYTES

    fun hasValidTextFields(
        type: LearningSourceType,
        title: String,
        content: String,
        category: String,
        mimeType: String
    ): Boolean {
        if (title.isBlank() || title.length > MAX_TITLE_CHARS ||
            category.length > MAX_CATEGORY_CHARS || mimeType.length > MAX_MIME_CHARS
        ) return false
        return when (type) {
            LearningSourceType.TEXT -> content.isNotBlank() && content.length <= MAX_TEXT_CHARS
            LearningSourceType.LINK -> content.length <= MAX_LINK_CHARS &&
                LearningSourceRules.isValidWebLink(content.trim())
            LearningSourceType.IMAGE -> mimeType.startsWith("image/")
            LearningSourceType.VIDEO -> mimeType.startsWith("video/")
        }
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    fun digestMatches(expected: String, actual: String): Boolean =
        expected.matches(Regex("[a-fA-F0-9]{64}")) && expected.equals(actual, ignoreCase = true)
}
