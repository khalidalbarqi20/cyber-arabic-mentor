package com.cyberarabic.app

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri

internal object LearningSourceSharing {
    fun fromSharedText(rawText: String?, rawSubject: String?): LearningSource? {
        if (rawText == null || rawText.length > 20000) return null
        val text = rawText.trim()
        if (text.isBlank()) return null
        val looksLikeLink = text.startsWith("http://", ignoreCase = true) ||
            text.startsWith("https://", ignoreCase = true)
        if (looksLikeLink && text.length > 2048) return null
        val isLink = LearningSourceRules.isValidWebLink(text)
        if (looksLikeLink && !isLink) return null
        val type = if (isLink) LearningSourceType.LINK else LearningSourceType.TEXT
        val maxLength = if (type == LearningSourceType.LINK) 2048 else 20000
        if (text.length > maxLength) return null
        val title = rawSubject?.take(121)?.trim().orEmpty().ifBlank { if (isLink) "رابط وارد" else "مشاركة واردة" }.take(120)
        return LearningSource(
            id = java.util.UUID.randomUUID().toString(),
            type = type,
            title = title,
            content = text
        )
    }

    fun mediaTypeForMime(mimeType: String): LearningSourceType? {
        if (mimeType.isBlank() || mimeType.length > 120) return null
        return when {
            mimeType.lowercase().startsWith("image/") -> LearningSourceType.IMAGE
            mimeType.lowercase().startsWith("video/") -> LearningSourceType.VIDEO
            else -> null
        }
    }

    fun share(context: Context, source: LearningSource) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            when (source.type) {
                LearningSourceType.TEXT -> {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, source.content)
                    putExtra(Intent.EXTRA_SUBJECT, source.title)
                }
                LearningSourceType.LINK -> {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, source.content)
                    putExtra(Intent.EXTRA_SUBJECT, source.title)
                }
                LearningSourceType.IMAGE, LearningSourceType.VIDEO -> {
                    val uri = Uri.parse(source.uri)
                    type = source.mimeType.ifBlank { if (source.type == LearningSourceType.IMAGE) "image/*" else "video/*" }
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = ClipData.newUri(context.contentResolver, source.title, uri)
                }
            }
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة المصدر"))
    }
}
