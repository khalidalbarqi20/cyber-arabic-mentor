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
        generatedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return buildString {
            appendLine("# تقرير تحليل CyberArabic")
            appendLine()
            appendLine("وقت الإنشاء: " + formatter.format(Date(generatedAtMillis)))
            appendLine("طريقة التحليل: محلية داخل التطبيق؛ لا يتضمن هذا التقرير اتصالاً تلقائياً بخادم خارجي.")
            appendLine()
            appendLine("## ملخص التحليل")
            appendLine()
            appendLine(analysis.ifBlank { "لا توجد نتيجة تحليل محفوظة." })
            appendLine()
            appendLine("## النص الأصلي")
            appendLine()
            if (includeRawInput) {
                val truncated = rawInput.length > MAX_RAW_INPUT_CHARS
                val safeInput = rawInput.take(MAX_RAW_INPUT_CHARS)
                val tick = 96.toChar().toString()
                val fenceLength = maxOf(3, (Regex(tick + "+").findAll(safeInput).maxOfOrNull { it.value.length } ?: 0) + 1)
                val fence = tick.repeat(fenceLength)
                appendLine(fence)
                appendLine(safeInput)
                appendLine(fence)
                if (truncated) appendLine("ملاحظة: تم اقتطاع النص الأصلي عند " + MAX_RAW_INPUT_CHARS + " حرف.")
            } else {
                appendLine("لم يُضمّن النص الأصلي حفاظاً على الخصوصية. يمكن إعادة التصدير مع تضمينه إذا كان ذلك مناسباً.")
            }
            appendLine()
            appendLine("## حدود التقرير")
            appendLine()
            appendLine("- التحليل آلي أولي ولا يثبت وحده وقوع اختراق أو سلامة النظام.")
            appendLine("- تحقق من السجلات الأصلية والتوقيت ومصدر البيانات قبل اتخاذ قرار استجابة.")
            appendLine("- راجع التقرير قبل مشاركته؛ قد يحتوي النص الأصلي على أسماء مستخدمين وعناوين IP ومسارات داخلية وأسرار.")
        }
    }
}
