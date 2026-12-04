package com.cyberarabic.app

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal object IncidentReportFormatter {
    const val MAX_RAW_INPUT_CHARS = 100_000

    fun format(
        rawInput: String,
        analysis: String,
        includeRawInput: Boolean,
        generatedAtMillis: Long = System.currentTimeMillis(),
        redactSensitive: Boolean = false,
        includeIntegrityFooter: Boolean = true
    ): String {
        val safeAnalysis = if (redactSensitive) SensitiveDataRedactor.redact(analysis).text else analysis
        val boundedRawInput = rawInput.take(MAX_RAW_INPUT_CHARS)
        val rawRedaction = if (includeRawInput && redactSensitive) SensitiveDataRedactor.redact(boundedRawInput) else null
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val report = buildString {
            appendLine("# تقرير تحليل CyberArabic")
            appendLine()
            appendLine("وقت الإنشاء: " + formatter.format(Date(generatedAtMillis)))
            appendLine("طريقة التحليل: محلية داخل التطبيق؛ لا يتضمن هذا التقرير اتصالاً تلقائياً بخادم خارجي.")
            appendLine()
            appendLine("## ملخص التحليل")
            appendLine()
            appendLine(safeAnalysis.ifBlank { "لا توجد نتيجة تحليل محفوظة." })
            appendLine()
            appendLine("## النص الأصلي")
            appendLine()
            if (includeRawInput) {
                val sourceInput = rawRedaction?.text ?: boundedRawInput
                val truncated = rawInput.length > MAX_RAW_INPUT_CHARS
                val safeInput = sourceInput
                val tick = 96.toChar().toString()
                val fenceLength = maxOf(3, (Regex(tick + "+").findAll(safeInput).maxOfOrNull { it.value.length } ?: 0) + 1)
                val fence = tick.repeat(fenceLength)
                appendLine(fence)
                appendLine(safeInput)
                appendLine(fence)
                if (truncated) appendLine("ملاحظة: تم اقتطاع النص الأصلي عند " + MAX_RAW_INPUT_CHARS + " حرف.")
                if (rawRedaction != null) {
                    appendLine("إخفاء محلي: " + rawRedaction.redactionCount + " عنصر/عناصر ضمن الفئات: " +
                        rawRedaction.categories.joinToString("، ").ifBlank { "لا توجد مطابقات" } + ".")
                }
            } else {
                appendLine("لم يُضمّن النص الأصلي حفاظاً على الخصوصية. يمكن إعادة التصدير مع تضمينه إذا كان ذلك مناسباً.")
            }
            appendLine()
            appendLine("## حدود التقرير")
            appendLine()
            appendLine("- التحليل آلي أولي ولا يثبت وحده وقوع اختراق أو سلامة النظام.")
            appendLine("- تحقق من السجلات الأصلية والتوقيت ومصدر البيانات قبل اتخاذ قرار استجابة.")
            if (redactSensitive) {
                appendLine("- طُبّق إخفاء آلي محلي على أنماط شائعة من عناوين IPv4 والبريد ومفاتيح الوصول وكلمات المرور وبيانات اعتماد HTTP وMAC.")
                appendLine("- الإخفاء ليس ضماناً لإزالة كل المعلومات الحساسة؛ راجع التقرير يدوياً قبل مشاركته.")
            } else {
                appendLine("- لم يُفعّل الإخفاء الآلي؛ راجع التقرير قبل مشاركته بعناية فقد يحتوي على أسماء مستخدمين وعناوين IP ومسارات داخلية وأسرار.")
            }
        }
        return if (includeIntegrityFooter) {
            IncidentReportIntegrity.appendSha256Footer(report)
        } else {
            report
        }
    }
}
