package com.cyberarabic.app

internal data class RedactionResult(
    val text: String,
    val redactionCount: Int,
    val categories: Set<String>,
    val categoryCounts: Map<String, Int> = emptyMap()
)

internal data class RedactionPreview(
    val redactedText: String,
    val redactionCount: Int,
    val categoryCounts: Map<String, Int>,
    val rawInputTruncated: Boolean
)

internal object SensitiveDataRedactor {
    private val rules = listOf(
        "بيانات اعتماد HTTP" to Regex("""(?i)\b(Bearer|Basic)\s+[A-Za-z0-9._~+/=-]+"""),
        "كلمات مرور ومفاتيح" to Regex(
            """(?i)(["']?(?:password|passwd|pwd|api[_-]?key|access[_-]?token|refresh[_-]?token|client[_-]?secret|secret|token)["']?\\s*[:=]\\s*)(?:"(?:\\\\.|[^"])*"|'(?:\\\\.|[^'])*'|[^,\\s;&}]+)"""
        ),
        "مفاتيح GitHub" to Regex("""\bgh[pousr]_[A-Za-z0-9_]{20,}\b"""),
        "مفاتيح AWS" to Regex("""\bAKIA[0-9A-Z]{16}\b"""),
        "رموز JWT" to Regex("""(?<![A-Za-z0-9_-])[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}(?![A-Za-z0-9_-])"""),
        "مفاتيح تشفير خاصة" to Regex("""(?s)-----BEGIN ([A-Z0-9 ]*PRIVATE KEY)-----.*?-----END \1-----"""),
        "عناوين IPv6" to Regex("""(?i)(?<![0-9a-f:])(?:(?:[0-9a-f]{1,4}:){7}[0-9a-f]{1,4}|(?=[0-9a-f:]*::)(?:[0-9a-f]{0,4}:){2,7}[0-9a-f]{0,4})(?![0-9a-f:])"""),
        "بيانات دخول داخل URL" to Regex("""(?i)\b(https?://)[^/\s:@]+:[^/\s@]+@"""),
        "عناوين بريد" to Regex("""(?i)\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b"""),
        "عناوين IPv4" to Regex(
            """(?<![\w.])(?:25[0-5]|2[0-4]\d|1?\d?\d)(?:\.(?:25[0-5]|2[0-4]\d|1?\d?\d)){3}(?![\w.])"""
        ),
        "عناوين MAC" to Regex("""(?i)\b(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}\b""")
    )

    fun redact(input: String): RedactionResult {
        var output = input
        var total = 0
        val applied = linkedSetOf<String>()
        val categoryCounts = linkedMapOf<String, Int>()
        rules.forEach { (category, pattern) ->
            val matches = pattern.findAll(output).count()
            if (matches > 0) {
                categoryCounts[category] = matches
                output = pattern.replace(output) { match ->
                    when (category) {
                        "بيانات اعتماد HTTP" -> {
                            val scheme = match.value.substringBefore(' ')
                            "$scheme [REDACTED]"
                        }
                        "كلمات مرور ومفاتيح" -> {
                            val prefix = match.groupValues[1]
                            prefix + "\"[REDACTED]\""
                        }
                        "بيانات دخول داخل URL" -> match.groupValues[1] + "[REDACTED]@"
                        else -> "[REDACTED]"
                    }
                }
                total += matches
                applied += category
            }
        }
        return RedactionResult(output, total, applied, categoryCounts)
    }

    fun preview(rawInput: String, analysis: String, includeRawInput: Boolean): RedactionPreview {
        val safeAnalysis = redact(analysis)
        val boundedRaw = rawInput.take(IncidentReportFormatter.MAX_RAW_INPUT_CHARS)
        val safeRaw = if (includeRawInput) redact(boundedRaw) else null
        val counts = linkedMapOf<String, Int>()
        safeAnalysis.categoryCounts.forEach { (category, count) -> counts[category] = (counts[category] ?: 0) + count }
        safeRaw?.categoryCounts?.forEach { (category, count) -> counts[category] = (counts[category] ?: 0) + count }
        val analysisSample = safeAnalysis.text.take(400)
        val rawSample = safeRaw?.text?.take(800)
        val previewText = buildString {
            append("ملخص التحليل بعد الإخفاء:\n")
            append(analysisSample.ifBlank { "لا توجد نتيجة تحليل." })
            if (safeAnalysis.text.length > analysisSample.length) append("\n[عينة مختصرة من ملخص التحليل]")
            if (safeRaw != null) {
                append("\n\nالنص الأصلي بعد الإخفاء:\n")
                append(rawSample.orEmpty())
                if (safeRaw.text.length > rawSample.orEmpty().length) append("\n[عينة مختصرة من النص المنقح]")
                if (rawInput.length > IncidentReportFormatter.MAX_RAW_INPUT_CHARS) {
                    append("\n[تم اقتطاع المعالجة عند 100,000 حرف]")
                }
            } else {
                append("\n\nلم يتم تضمين النص الأصلي في المعاينة.")
            }
        }
        return RedactionPreview(
            redactedText = previewText,
            redactionCount = counts.values.sum(),
            categoryCounts = counts,
            rawInputTruncated = includeRawInput && rawInput.length > IncidentReportFormatter.MAX_RAW_INPUT_CHARS
        )
    }
}
