package com.cyberarabic.app

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal object LearningMediaFiles {
    private const val AUTHORITY = "com.cyberarabic.app.files"
    private const val MAX_IMAGE_BYTES = 25L * 1024 * 1024
    private const val MAX_VIDEO_BYTES = 250L * 1024 * 1024
    private const val MAX_TOTAL_BYTES = 500L * 1024 * 1024
    private val storageMutex = Mutex()

    fun isManaged(uriString: String): Boolean =
        runCatching { Uri.parse(uriString).authority == AUTHORITY }.getOrDefault(false)

    suspend fun copyIntoPrivateStorage(context: Context, source: Uri, mimeType: String): String {
        val coroutineContext = currentCoroutineContext()
        return storageMutex.withLock {
            val isImage = mimeType.startsWith("image/")
            require(isImage || mimeType.startsWith("video/")) { "نوع وسائط غير مدعوم" }
            val limit = if (isImage) MAX_IMAGE_BYTES else MAX_VIDEO_BYTES
            val extension = mimeType.substringAfter('/').substringBefore(';').lowercase()
                .filter { it.isLetterOrDigit() }.take(8).ifBlank { if (isImage) "img" else "vid" }
            val directory = File(context.filesDir, "learning-media").apply { if (!exists()) check(mkdirs()) }
            val existingBytes = directory.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
            require(existingBytes < MAX_TOTAL_BYTES) { "وصلت مكتبة الوسائط إلى حد 500 ميجابايت؛ احذف مرفقات غير مستخدمة أولاً" }
            val destination = File(directory, "${UUID.randomUUID()}.$extension")
            try {
                val input = context.contentResolver.openInputStream(source) ?: error("تعذر قراءة الملف المحدد")
                input.use { stream ->
                    FileOutputStream(destination).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var total = 0L
                        while (true) {
                            coroutineContext.ensureActive()
                            val count = stream.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= limit) { if (isImage) "حجم الصورة يتجاوز 25 ميجابايت" else "حجم الفيديو يتجاوز 250 ميجابايت" }
                            require(existingBytes + total <= MAX_TOTAL_BYTES) { "إجمالي مساحة المرفقات سيتجاوز 500 ميجابايت" }
                            output.write(buffer, 0, count)
                        }
                        output.fd.sync()
                    }
                }
                require(destination.length() > 0L) { "الملف المحدد فارغ" }
                FileProvider.getUriForFile(context, AUTHORITY, destination).toString()
            } catch (error: Exception) {
                destination.delete()
                throw error
            }
        }
    }

    suspend fun copyFileIntoPrivateStorage(context: Context, source: File, mimeType: String): String {
        val coroutineContext = currentCoroutineContext()
        return storageMutex.withLock {
            val isImage = mimeType.startsWith("image/")
            require(isImage || mimeType.startsWith("video/")) { "نوع مرفق غير مدعوم" }
            val limit = if (isImage) MAX_IMAGE_BYTES else MAX_VIDEO_BYTES
            require(source.isFile && source.length() in 1..limit) { "حجم أو حالة الملف المرفق غير صالحة" }
            val extension = mimeType.substringAfter('/').substringBefore(';').lowercase()
                .filter { it.isLetterOrDigit() }.take(8).ifBlank { if (isImage) "img" else "vid" }
            val directory = File(context.filesDir, "learning-media").apply { if (!exists()) check(mkdirs()) }
            val existingBytes = directory.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
            require(existingBytes + source.length() <= MAX_TOTAL_BYTES) { "إجمالي مساحة المرفقات سيتجاوز 500 ميجابايت" }
            val destination = File(directory, "${UUID.randomUUID()}.$extension")
            try {
                source.inputStream().use { input ->
                    FileOutputStream(destination).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var copied = 0L
                        while (true) {
                            coroutineContext.ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            copied += count
                            require(copied <= limit && copied + existingBytes <= MAX_TOTAL_BYTES) { "تجاوز الملف حدود التخزين" }
                            output.write(buffer, 0, count)
                        }
                        output.fd.sync()
                    }
                }
                require(destination.length() == source.length()) { "لم تكتمل كتابة المرفق" }
                FileProvider.getUriForFile(context, AUTHORITY, destination).toString()
            } catch (error: Exception) {
                destination.delete()
                throw error
            }
        }
    }

    fun usedBytes(context: Context): Long =
        File(context.filesDir, "learning-media").listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun deleteManaged(context: Context, uriString: String) {
        if (!isManaged(uriString)) return
        val name = Uri.parse(uriString).lastPathSegment ?: return
        if (name.contains('/') || name.contains('\\')) return
        val directory = File(context.filesDir, "learning-media").canonicalFile
        val file = File(directory, name).canonicalFile
        if (file.parentFile == directory) file.delete()
    }
}
