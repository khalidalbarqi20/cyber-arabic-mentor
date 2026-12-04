package com.cyberarabic.app

internal data class RedactionResult(
    val text: String,
    val redactionCount: Int,
    val categories: Set<String>
)

internal object SensitiveDataRedactor {
    private val rules = listOf(
        "بيانات اعتماد HTTP" to Regex("""(?i)\b(Bearer|Basic)\s+[A-Za-z0-9._~+/=-]+"""),
        "كلمات مرور ومفاتيح" to Regex(
            """(?i)(["']?(?:password|passwd|pwd|api[_-]?key|access[_-]?token|refresh[_-]?token|client[_-]?secret|secret|token)["']?\s*[:=]\s*["']?)[^"' \t\r\n,;&}]+"""
        ),
        "مفاتيح GitHub" to Regex("""\bgh[pousr]_[A-Za-z0-9_]{20,}\b"""),
        "مفاتيح AWS" to Regex("""\bAKIA[0-9A-Z]{16}\b"""),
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
        rules.forEach { (category, pattern) ->
            val matches = pattern.findAll(output).count()
            if (matches > 0) {
                output = pattern.replace(output) { match ->
                    when (category) {
                        "بيانات اعتماد HTTP" -> {
                            val scheme = match.value.substringBefore(' ')
                            "$scheme [REDACTED]"
                        }
                        "كلمات مرور ومفاتيح" -> {
                            val prefix = match.groupValues[1]
                            prefix + "[REDACTED]"
                        }
                        "بيانات دخول داخل URL" -> match.groupValues[1] + "[REDACTED]@"
                        else -> "[REDACTED]"
                    }
                }
                total += matches
                applied += category
            }
        }
        return RedactionResult(output, total, applied)
    }
}
