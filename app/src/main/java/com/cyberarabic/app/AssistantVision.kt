package com.cyberarabic.app

import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal object AssistantVisionPayload {
    fun permitsEndpoint(
        protocol: String,
        host: String,
        userInfo: String? = null,
        query: String? = null,
        fragment: String? = null
    ): Boolean {
        if (host.isBlank() || !userInfo.isNullOrEmpty() || !query.isNullOrEmpty() || !fragment.isNullOrEmpty()) {
            return false
        }
        // Keep this allowlist aligned with res/xml/network_security_config.xml.
        val loopback = host.equals("127.0.0.1", ignoreCase = true) ||
            host.equals("localhost", ignoreCase = true)
        return protocol.equals("https", ignoreCase = true) ||
            (protocol.equals("http", ignoreCase = true) && loopback)
    }

    fun permitsImageTransfer(protocol: String, host: String): Boolean =
        permitsEndpoint(protocol, host)

    fun userContent(text: String, dataUrl: String?): Any {
        if (dataUrl.isNullOrBlank()) return text
        return JSONArray()
            .put(JSONObject().put("type", "text").put("text", text))
            .put(
                JSONObject()
                    .put("type", "image_url")
                    .put("image_url", JSONObject().put("url", dataUrl))
            )
    }

    fun dataUrl(base64: String): String = "data:image/jpeg;base64,$base64"
}

internal object AssistantImageStore {
    private const val MAX_INPUT_BYTES = 12L * 1024 * 1024
    private const val MAX_OUTPUT_BYTES = 1_500_000L
    private const val MAX_DIMENSION = 1600

    suspend fun importImage(context: Context, uri: Uri): String {
        val coroutineContext = currentCoroutineContext()
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        require(mime.startsWith("image/")) { "الملف المحدد ليس صورة." }

        val directory = File(context.filesDir, "assistant-images").apply {
            if (!exists()) check(mkdirs()) { "تعذر إنشاء مجلد الصور الخاص بالتطبيق." }
        }
        val temp = File(directory, "." + UUID.randomUUID().toString() + ".tmp")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: error("تعذر قراءة الصورة المحددة.")
            input.use { source ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var total = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = source.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_INPUT_BYTES) { "حجم الصورة الأصلية يتجاوز 12 ميجابايت." }
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
            require(temp.length() > 0L) { "ملف الصورة فارغ." }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temp.absolutePath, bounds)
            require(bounds.outWidth > 0 && bounds.outHeight > 0) { "صيغة الصورة غير مدعومة أو الملف تالف." }
            require(bounds.outWidth <= 12000 && bounds.outHeight <= 12000) { "أبعاد الصورة أكبر من الحد المدعوم." }

            var sample = 1
            while (bounds.outWidth / sample > MAX_DIMENSION * 2 || bounds.outHeight / sample > MAX_DIMENSION * 2) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeFile(
                temp.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.RGB_565 }
            ) ?: error("تعذر فك ترميز الصورة.")
            val scaled = scaleToLimit(decoded)
            if (scaled !== decoded) decoded.recycle()

            val destination = File(directory, UUID.randomUUID().toString() + ".jpg")
            try {
                var quality = 84
                do {
                    FileOutputStream(destination, false).use { output ->
                        check(scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)) { "تعذر ضغط الصورة." }
                        output.fd.sync()
                    }
                    if (destination.length() <= MAX_OUTPUT_BYTES) break
                    quality -= 8
                } while (quality >= 52)
                require(destination.length() in 1..MAX_OUTPUT_BYTES) { "تعذر ضغط الصورة إلى الحجم المسموح." }
                return destination.absolutePath
            } catch (error: Exception) {
                destination.delete()
                throw error
            } finally {
                if (!scaled.isRecycled) scaled.recycle()
            }
        } finally {
            temp.delete()
        }
    }

    private fun scaleToLimit(bitmap: Bitmap): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= MAX_DIMENSION) return bitmap
        val ratio = MAX_DIMENSION.toFloat() / maxSide.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    fun isManagedPath(context: Context, path: String): Boolean = runCatching {
        val directory = File(context.filesDir, "assistant-images").canonicalFile
        val candidate = File(path).canonicalFile
        candidate.parentFile == directory && candidate.extension.equals("jpg", ignoreCase = true)
    }.getOrDefault(false)

    fun delete(context: Context, path: String?) {
        if (path.isNullOrBlank() || !isManagedPath(context, path)) return
        runCatching { File(path).delete() }
    }

    fun cleanupUnused(context: Context, referencedPaths: Set<String>) {
        val directory = File(context.filesDir, "assistant-images")
        val keep = referencedPaths.filter { isManagedPath(context, it) }.mapNotNull { runCatching { File(it).canonicalPath }.getOrNull() }.toSet()
        directory.listFiles()?.filter { it.isFile && runCatching { it.canonicalPath }.getOrNull() !in keep }?.forEach { it.delete() }
    }

    fun readBase64(context: Context, path: String): String {
        require(isManagedPath(context, path)) { "مسار الصورة خارج مساحة التطبيق الخاصة." }
        val file = File(path)
        require(file.isFile && file.length() in 1..MAX_OUTPUT_BYTES) { "الصورة المرفقة غير موجودة أو تجاوزت الحجم المسموح." }
        return android.util.Base64.encodeToString(file.readBytes(), android.util.Base64.NO_WRAP)
    }
}
