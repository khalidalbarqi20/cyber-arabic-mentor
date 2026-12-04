package com.cyberarabic.app

import java.security.MessageDigest

internal object IncidentReportIntegrity {
    private const val FOOTER_HEADER = "## بصمة سلامة المحتوى (SHA-256)\n\n"
    private val digestLine = Regex("""(?m)^SHA-256: ([a-f0-9]{64})$""")

    fun appendSha256Footer(report: String): String {
        val normalized = report.trimEnd() + "\n\n"
        val digest = sha256Hex(normalized)
        return normalized + FOOTER_HEADER +
            "SHA-256: $digest\n" +
            "النطاق: جميع محتويات التقرير السابقة لهذا القسم.\n" +
            "تنبيه: البصمة تكشف التغيير العرضي عند مقارنتها بنسخة موثوقة؛ وليست توقيعاً رقمياً ولا تثبت هوية المصدر.\n"
    }

    fun verify(report: String): Boolean {
        val markerIndex = report.lastIndexOf(FOOTER_HEADER)
        if (markerIndex < 0) return false
        val content = report.substring(0, markerIndex)
        val footer = report.substring(markerIndex + FOOTER_HEADER.length)
        val declaredDigest = digestLine.find(footer)?.groupValues?.getOrNull(1) ?: return false
        return declaredDigest == sha256Hex(content)
    }

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }
}
