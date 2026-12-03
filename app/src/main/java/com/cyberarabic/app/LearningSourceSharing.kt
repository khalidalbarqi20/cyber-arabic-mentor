package com.cyberarabic.app

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri

internal object LearningSourceSharing {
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
