package com.cyberarabic.app

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.json.JSONArray
import org.json.JSONObject

private data class IncidentTimelineEvent(
    val timestamp: Long,
    val source: String,
    val description: String,
    val indicators: Set<String>
)

internal object IncidentTimelineAnalyzer {
    internal const val MAX_INPUT_CHARS = 1_000_000
    internal const val MAX_EVENTS_PER_SOURCE = 1_000
    internal const val MAX_DISPLAYED_EVENTS = 100

    fun analyze(text: String): String? {
        val boundedText = text.take(MAX_INPUT_CHARS)
        val events = (
            windowsEvents(boundedText) + suricataEvents(boundedText) + auditdEvents(boundedText)
        ).sortedBy { it.timestamp }.takeLast(MAX_DISPLAYED_EVENTS)
        if (events.size < 2) return null
        val indicatorCounts = events.flatMap { it.indicators }.groupingBy { it }.eachCount()
        val repeatedIndicators = indicatorCounts.filterValues { it > 1 }.keys
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return buildString {
            append("خط زمني محلي للأحداث الأمنية")
            append("\nالأحداث المرتبة زمنياً: " + events.size)
            append("\nالأحداث المعروضة: " + events.size)
            append("\nحدود الحماية: معالجة أول 1,000,000 حرف كحد أقصى، وبحد أقصى 1,000 حدث لكل مصدر و100 حدث معروض.")
            if (text.length > MAX_INPUT_CHARS) {
                append("\nتنبيه: تم اقتطاع الإدخال بعد 1,000,000 حرف؛ قد لا تظهر الأحداث اللاحقة.")
            }
            append("\nمن: " + formatter.format(Date(events.first().timestamp)))
            append("\nإلى: " + formatter.format(Date(events.last().timestamp)))
            append("\nالمصادر: " + events.map { it.source }.distinct().joinToString("، "))
            events.forEach { event ->
                append("\n• " + formatter.format(Date(event.timestamp)) + " | " + event.source + " | " + event.description)
                if (event.indicators.isNotEmpty()) append(" | مؤشرات: " + event.indicators.joinToString(", "))
            }
            if (repeatedIndicators.isNotEmpty()) {
                append("\nمؤشرات مشتركة ظهرت في أكثر من سجل: " + repeatedIndicators.joinToString("، "))
            }
            append("\nالتفسير: ترتيب الأحداث أو اشتراكها في عنوان IP لا يثبت أنها جزء من حادث واحد أو أن أحدها سبب الآخر.")
            append("\nالخطوة التالية: تحقق من فرق التوقيت ومزامنة الساعات وهوية الأصل والمستخدم، ثم راجع السجلات الأصلية قبل بناء فرضية الحادث.")
            append("\nتنبيه خصوصية: قد يحتوي الخط الزمني على عناوين IP وأسماء أنظمة وتواقيع أمنية؛ احجبها قبل المشاركة.")
        }
    }

    private fun windowsEvents(text: String): List<IncidentTimelineEvent> {
        val blocks = Regex("""(?is)<Event\b.*?</Event>""").findAll(text).take(MAX_EVENTS_PER_SOURCE).map { it.value }.toList()
        val sysmonLabels = mapOf(
            "1" to "إنشاء عملية",
            "3" to "اتصال شبكة",
            "7" to "تحميل مكتبة",
            "8" to "إنشاء خيط بعيد",
            "10" to "الوصول إلى عملية",
            "11" to "إنشاء ملف",
            "22" to "استعلام DNS",
            "23" to "حذف ملف",
            "25" to "تلاعب بالعملية"
        )
        return blocks.mapNotNull { block ->
            val provider = Regex("""(?is)<Provider[^>]*Name=["']([^"']+)["']""")
                .find(block)?.groupValues?.get(1) ?: "Windows Event"
            val isSysmon = provider.contains("Sysmon", ignoreCase = true)
            val systemTimestamp = Regex("""(?is)<TimeCreated[^>]*SystemTime=["']([^"']+)["']""")
                .find(block)?.groupValues?.get(1)
            val utcTimestamp = if (isSysmon) {
                Regex("""(?is)<Data\s+Name=["']UtcTime["']>(.*?)</Data>""")
                    .find(block)?.groupValues?.get(1)?.trim()
            } else {
                null
            }
            val timestamp: Long = (
                systemTimestamp?.let { if (isSysmon) parseSysmonTimestamp(it) else parseIsoTimestamp(it) }
                    ?: if (isSysmon) utcTimestamp?.let(::parseSysmonTimestamp) else null
                ) ?: return@mapNotNull null
            val eventId = Regex("""(?is)<EventID>\s*(\d+)\s*</EventID>""")
                .find(block)?.groupValues?.get(1) ?: "غير معروف"
            val source = if (isSysmon) "Sysmon" else "Windows"
            val description = buildString {
                append("Event ID " + eventId)
                if (isSysmon) append(" (" + (sysmonLabels[eventId] ?: "Sysmon") + ")")
                else append(" (" + provider + ")")
                val image = Regex("""(?is)<Data\s+Name=["']Image["']>(.*?)</Data>""")
                    .find(block)?.groupValues?.get(1)?.trim()?.take(120)
                val parent = Regex("""(?is)<Data\s+Name=["']ParentImage["']>(.*?)</Data>""")
                    .find(block)?.groupValues?.get(1)?.trim()?.take(120)
                if (!image.isNullOrBlank()) append(" | Image: " + image)
                if (!parent.isNullOrBlank()) append(" | Parent: " + parent)
            }
            val indicators = Regex(
                """(?is)<Data\s+Name=["'](?:IpAddress|SourceIp|DestinationIp|Source Network Address|DestinationIp)["']>(.*?)</Data>"""
            ).findAll(block).map { it.groupValues[1].trim() }.filter { it.isNotBlank() && it != "-" }.toSet()
            IncidentTimelineEvent(timestamp, source, description, indicators)
        }
    }

    private fun suricataEvents(text: String): List<IncidentTimelineEvent> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        val objects = if (trimmed.startsWith("[")) {
            runCatching { JSONArray(trimmed) }.getOrNull()?.let { array ->
                (0 until minOf(array.length(), MAX_EVENTS_PER_SOURCE)).mapNotNull { array.optJSONObject(it) }
            }.orEmpty()
        } else {
            val jsonLines = trimmed.lineSequence().map { it.trim() }
                .filter { it.startsWith("{") && it.endsWith("}") }
                .take(MAX_EVENTS_PER_SOURCE)
                .toList()
            if (jsonLines.isNotEmpty()) {
                jsonLines.mapNotNull { runCatching { JSONObject(it) }.getOrNull() }
            } else {
                runCatching { JSONObject(trimmed) }.getOrNull()?.let { listOf(it) }.orEmpty()
            }
        }
        return objects.filter {
            it.optString("event_type") in setOf("alert", "dns", "http", "tls", "flow")
        }.mapNotNull { item ->
            val timestamp = parseIsoTimestamp(item.optString("timestamp")) ?: return@mapNotNull null
            val eventType = item.optString("event_type")
            val alert = item.optJSONObject("alert") ?: JSONObject()
            val dns = item.optJSONObject("dns") ?: JSONObject()
            val http = item.optJSONObject("http") ?: JSONObject()
            val tls = item.optJSONObject("tls") ?: JSONObject()
            val flow = item.optJSONObject("flow") ?: JSONObject()
            val source = safeField(item.optString("src_ip", ""), 64)
            val destination = safeField(item.optString("dest_ip", ""), 64)
            val protocol = safeField(item.optString("proto", ""), 16)
            val appProtocol = safeField(item.optString("app_proto", ""), 24)
            val sourcePort = validPort(item.opt("src_port"))
            val destinationPort = validPort(item.opt("dest_port"))
            val flowId = item.opt("flow_id")?.toString()?.takeIf { it.matches(Regex("""\d{1,20}""")) }
            val domain = when (eventType) {
                "dns" -> safeField(dns.optString("rrname", ""), 253)
                "http" -> safeField(http.optString("hostname", ""), 253)
                "tls" -> safeField(tls.optString("sni", ""), 253)
                else -> ""
            }
            val indicators = (listOf(source, destination, domain)
                .filter { it.isNotBlank() }).toSet()
            val description = buildString {
                when (eventType) {
                    "alert" -> {
                        val signature = safeField(alert.optString("signature", "تنبيه بلا توقيع"), 180)
                        val category = safeField(alert.optString("category", ""), 120)
                        val severity = alert.optInt("severity", 0).takeIf { it in 1..3 }
                        val action = safeField(alert.optString("action", ""), 40)
                        append("تنبيه " + signature)
                        severity?.let { append(" (severity " + it + ")") }
                        if (category.isNotBlank()) append(" | الفئة: " + category)
                        if (action.isNotBlank()) append(" | الإجراء: " + action)
                    }
                    "dns" -> {
                        append("استعلام DNS")
                        if (domain.isNotBlank()) append(": " + domain)
                        val recordType = safeField(dns.optString("rrtype", ""), 24)
                        val responseCode = safeField(dns.optString("rcode", ""), 24)
                        if (recordType.isNotBlank()) append(" | نوع السجل: " + recordType)
                        if (responseCode.isNotBlank()) append(" | رمز الاستجابة: " + responseCode)
                    }
                    "http" -> {
                        append("طلب HTTP")
                        if (domain.isNotBlank()) append(" إلى " + domain)
                        val method = safeField(http.optString("http_method", ""), 16)
                        val status = http.opt("status")?.toString()?.toIntOrNull()?.takeIf { it in 100..599 }
                        if (method.isNotBlank()) append(" | الطريقة: " + method)
                        status?.let { append(" | الحالة: " + it) }
                    }
                    "tls" -> {
                        append("جلسة TLS")
                        if (domain.isNotBlank()) append(" | SNI: " + domain)
                        val version = safeField(tls.optString("version", ""), 32)
                        if (version.isNotBlank()) append(" | الإصدار: " + version)
                    }
                    "flow" -> {
                        append("تدفق شبكة")
                        val state = safeField(flow.optString("state", ""), 32)
                        val reason = safeField(flow.optString("reason", ""), 48)
                        val packetsToServer = validCounter(flow.opt("pkts_toserver"))
                        val packetsToClient = validCounter(flow.opt("pkts_toclient"))
                        val bytesToServer = validCounter(flow.opt("bytes_toserver"))
                        val bytesToClient = validCounter(flow.opt("bytes_toclient"))
                        if (state.isNotBlank()) append(" | الحالة: " + state)
                        if (reason.isNotBlank()) append(" | سبب الإنهاء: " + reason)
                        packetsToServer?.let { append(" | حزم إلى الخادم: " + it) }
                        packetsToClient?.let { append(" | حزم إلى العميل: " + it) }
                        bytesToServer?.let { append(" | بايتات إلى الخادم: " + it) }
                        bytesToClient?.let { append(" | بايتات إلى العميل: " + it) }
                    }
                }
                if (protocol.isNotBlank()) append(" | البروتوكول: " + protocol)
                if (appProtocol.isNotBlank()) append(" | بروتوكول التطبيق: " + appProtocol)
                if (source.isNotBlank() || destination.isNotBlank()) {
                    append(" | المسار: " + source.ifBlank { "غير معروف" })
                    if (sourcePort != null) append(":" + sourcePort)
                    append(" → " + destination.ifBlank { "غير معروف" })
                    if (destinationPort != null) append(":" + destinationPort)
                }
                if (flowId != null) append(" | Flow ID: " + flowId)
            }
            IncidentTimelineEvent(timestamp, "Suricata", description, indicators)
        }
    }

    private fun auditdEvents(text: String): List<IncidentTimelineEvent> {
        val grouped = text.lineSequence().mapNotNull { line ->
            val match = Regex("""audit\((\d{10})(?:\.(\d+))?:(\d+)\)""").find(line) ?: return@mapNotNull null
            val seconds = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
            val fraction = match.groupValues[2].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
            val serial = match.groupValues[3]
            val type = Regex("""\btype=(\w+)""").find(line)?.groupValues?.get(1) ?: "AUDIT"
            val address = Regex("""\baddr=([0-9a-fA-F:.]+)""").find(line)?.groupValues?.get(1)
            Triple(seconds * 1000L + fraction, serial, type to address)
        }.take(MAX_EVENTS_PER_SOURCE * 5).groupBy { it.first to it.second }
        return grouped.entries.take(MAX_EVENTS_PER_SOURCE).map { (key, records) ->
            val types = records.map { it.third.first }.distinct()
            val indicators = records.mapNotNull { it.third.second }.toSet()
            IncidentTimelineEvent(key.first, "Linux auditd", "serial " + key.second + " — " + types.joinToString("/"), indicators)
        }
    }

    private fun safeField(value: String, maxLength: Int): String =
        value.filterNot { it.isISOControl() }.trim().take(maxLength)

    private fun validPort(value: Any?): Int? {
        val port = value?.toString()?.toIntOrNull() ?: return null
        return port.takeIf { it in 1..65535 }
    }

    private fun validCounter(value: Any?): Long? {
        val count = value?.toString()?.toLongOrNull() ?: return null
        return count.takeIf { it >= 0L }
    }

    private fun parseSysmonTimestamp(value: String): Long? {
        parseIsoTimestamp(value)?.let { return it }
        val patterns = listOf("yyyy-MM-dd HH:mm:ss.SSS", "yyyy-MM-dd HH:mm:ss")
        return patterns.firstNotNullOfOrNull { pattern ->
            runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }.parse(value.trim())?.time
            }.getOrNull()
        }
    }

    private fun parseIsoTimestamp(value: String): Long? {
        if (value.isBlank()) return null
        val normalized = value.replace(Regex("""\.(\d{3})\d+(?=Z|[+-]\d{2}:?\d{2}$)"""), ".$1")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ"
        )
        return patterns.firstNotNullOfOrNull { pattern ->
            runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }.parse(normalized)?.time
            }.getOrNull()
        }
    }
}
