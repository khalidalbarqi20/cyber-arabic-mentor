package com.cyberarabic.app

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Bounds user-provided conversation context and remote response bodies before parsing.
 * These limits prevent accidental oversized requests and unbounded response allocation.
 */
internal object AssistantRequestLimits {
    const val MAX_MESSAGE_CHARS = 12_000
    const val MAX_CONTEXT_CHARS = 48_000
    const val MAX_RESPONSE_BYTES = 1_048_576

    fun validateMessages(messages: List<String>): String? {
        if (messages.any { it.length > MAX_MESSAGE_CHARS }) {
            return "الرسالة طويلة جداً؛ الحد الأقصى 12000 حرف. قسّم المحتوى إلى رسائل أصغر."
        }
        val total = messages.sumOf { it.length.toLong() }
        if (total > MAX_CONTEXT_CHARS) {
            return "سياق المحادثة طويل جداً؛ أرسل الجزء الضروري فقط (حتى 48000 حرف ضمن آخر 24 رسالة)."
        }
        return null
    }

    fun readBoundedUtf8(input: InputStream, maxBytes: Int = MAX_RESPONSE_BYTES): String {
        require(maxBytes > 0) { "حد القراءة غير صالح" }
        val output = ByteArrayOutputStream(minOf(maxBytes, 8192))
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            total += count
            require(total <= maxBytes) { "استجابة الخادم تجاوزت الحد المسموح وهو 1 ميجابايت" }
            output.write(buffer, 0, count)
        }
        return String(output.toByteArray(), Charsets.UTF_8)
    }
}
