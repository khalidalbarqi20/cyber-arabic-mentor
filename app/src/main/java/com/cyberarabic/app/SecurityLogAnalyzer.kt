package com.cyberarabic.app

import org.json.JSONArray
import org.json.JSONObject

internal object SecurityLogAnalyzer {
    fun analyze(text: String): String? =
        analyzeSuricataEve(text) ?: analyzeWindowsEvents(text) ?: analyzeLinuxAuthentication(text)

    private fun jsonObjects(text: String): List<JSONObject> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        val nonBlankLines = trimmed.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (nonBlankLines.size > 1 && nonBlankLines.all { it.startsWith("{") && it.endsWith("}") }) {
            return nonBlankLines.mapNotNull { line -> runCatching { JSONObject(line) }.getOrNull() }
        }
        if (trimmed.startsWith("[")) {
            runCatching { JSONArray(trimmed) }.getOrNull()?.let { array ->
                return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
            }
        }
        runCatching { JSONObject(trimmed) }.getOrNull()?.let { return listOf(it) }
        return nonBlankLines.mapNotNull { line ->
            runCatching { JSONObject(line) }.getOrNull()
        }
    }

    private fun analyzeSuricataEve(text: String): String? {
        val alerts = jsonObjects(text).filter { it.optString("event_type") == "alert" }
        if (alerts.isEmpty()) return null
        val severityCounts = alerts.groupingBy { it.optJSONObject("alert")?.optInt("severity", 0) ?: 0 }.eachCount()
        val signatures = alerts.mapNotNull { it.optJSONObject("alert")?.optString("signature")?.takeIf { value -> value.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
        return buildString {
            append("تحليل تنبيهات Suricata EVE")
            append("\nعدد التنبيهات: " + alerts.size)
            append("\nالخطورة حسب قيمة Suricata: عالية (1): " + (severityCounts[1] ?: 0) +
                " | متوسطة (2): " + (severityCounts[2] ?: 0) + " | منخفضة (3): " + (severityCounts[3] ?: 0))
            if (signatures.isNotEmpty()) {
                append("\nأكثر التواقيع تكراراً:")
                signatures.forEach { append("\n• " + it.key + " — " + it.value + " مرة") }
            }
            alerts.take(5).forEach { item ->
                val alert = item.optJSONObject("alert") ?: JSONObject()
                val source = item.optString("src_ip", "?")
                val destination = item.optString("dest_ip", "?")
                val port = item.optString("dest_port", "")
                val protocol = item.optString("proto", "")
                append("\n• " + source + " → " + destination +
                    (if (port.isNotBlank()) ":$port" else "") +
                    (if (protocol.isNotBlank()) " (" + protocol + ")" else "") +
                    " | " + alert.optString("signature", "تنبيه بلا توقيع"))
            }
            append("\nالتفسير: التنبيه يعني أن قاعدة كشف تطابقت مع حركة أو حدث؛ لا يثبت وحده نجاح اختراق أو إصابة الجهاز.")
            append("\nالخطوة التالية: تحقق من التوقيت والاتجاه والأصل والوجهة وسياق الأصل، ثم اربط التنبيه بسجلات أخرى قبل التصعيد.")
            append("\nتنبيه خصوصية: قد تحتوي السجلات على عناوين داخلية وأسماء أنظمة؛ احجبها قبل مشاركتها.")
        }
    }

    private fun analyzeWindowsEvents(text: String): String? {
        val ids = mutableListOf<Int>()
        val plainEvents = Regex("""(?im)\bEvent\s*ID\s*[:=]\s*(\d{3,6})""").findAll(text).toList()
        val eventMatches = if (plainEvents.isNotEmpty()) plainEvents else {
            Regex("""(?im)<EventID>\s*(\d{3,6})\s*</EventID>""").findAll(text).toList()
        }
        eventMatches.forEach { match -> match.groupValues[1].toIntOrNull()?.let { ids += it } }
        if (ids.isEmpty()) return null
        val counts = ids.groupingBy { it }.eachCount()
        val known = listOf(4624, 4625, 4648, 4688, 4720, 4740, 1102)
        val sourceIps = Regex("""(?im)^\s*(?:Source Network Address|IpAddress|Source Address)\s*[:=]\s*([0-9a-fA-F:.]+)""")
            .findAll(text)
            .map { it.groupValues[1] }
            .distinct()
            .toList()
        val labels = mapOf(
            4624 to "تسجيل دخول ناجح",
            4625 to "محاولة تسجيل دخول فاشلة",
            4648 to "استخدام بيانات اعتماد صريحة",
            4688 to "إنشاء عملية",
            4720 to "إنشاء حساب مستخدم",
            4740 to "قفل حساب مستخدم",
            1102 to "مسح سجل تدقيق الأمان"
        )
        return buildString {
            append("تحليل Windows Security Event Logs")
            append("\nالأحداث المستخرجة: " + ids.size)
            known.filter { (counts[it] ?: 0) > 0 }.forEach { id ->
                append("\n• Event ID " + id + " — " + labels[id] + ": " + counts.getValue(id))
            }
            val other = counts.filterKeys { it !in known }
            if (other.isNotEmpty()) append("\nأحداث أخرى غير مصنفة: " + other.entries.joinToString("، ") { it.key.toString() + " (" + it.value + ")" })
            if (sourceIps.isNotEmpty()) append("\nعناوين مصدر ظاهرة: " + sourceIps.joinToString("، "))
            if ((counts[1102] ?: 0) > 0) append("\nأولوية مراجعة: حدث 1102 لمسح سجل التدقيق؛ تحقق من السبب وتوقيت الحدث وصلاحيات المنفذ.")
            if ((counts[4625] ?: 0) > 0) append("\nمراجعة: قارن محاولات الدخول الفاشلة مع الحسابات والمصادر والأوقات المعتادة.")
            if ((counts[4720] ?: 0) > 0 || (counts[4740] ?: 0) > 0) append("\nمراجعة: تحقق من أن إنشاء الحساب أو قفله كان تغييراً معتمداً.")
            append("\nالتفسير: Event ID يصف نوع الحدث فقط؛ لا يكفي منفرداً لإثبات اختراق أو سلوك خبيث.")
            append("\nالخطوة التالية: اربط الحدث بالمستخدم وLogon Type وعنوان المصدر والتوقيت وسجلات النظام المجاورة.")
            if (sourceIps.isNotEmpty()) append("\nاحجب عناوين IP وأسماء الحسابات قبل مشاركة السجل.")
        }
    }

    private fun analyzeLinuxAuthentication(text: String): String? {
        val lines = text.lineSequence().filter { line ->
            val lower = line.lowercase()
            lower.contains("sshd") || lower.contains("sudo") || lower.contains("pam_unix")
        }.toList()
        if (lines.isEmpty()) return null
        val failed = lines.count { line ->
            val lower = line.lowercase()
            lower.contains("failed password") || lower.contains("invalid user") || lower.contains("authentication failure")
        }
        val accepted = lines.count { line ->
            val lower = line.lowercase()
            lower.contains("accepted password") || lower.contains("accepted publickey")
        }
        val sudo = lines.count { it.contains("sudo", ignoreCase = true) }
        if (failed == 0 && accepted == 0 && sudo == 0) return null
        val sourceIps = Regex("""\bfrom\s+((?:\d{1,3}\.){3}\d{1,3})""", RegexOption.IGNORE_CASE)
            .findAll(lines.joinToString("\n"))
            .map { it.groupValues[1] }
            .distinct()
            .toList()
        return buildString {
            append("تحليل سجلات المصادقة في Linux")
            append("\nمحاولات SSH الفاشلة/المرفوضة: " + failed)
            append("\nعمليات SSH المقبولة: " + accepted)
            append("\nأسطر sudo: " + sudo)
            if (sourceIps.isNotEmpty()) append("\nعناوين المصدر الظاهرة: " + sourceIps.joinToString("، "))
            if (failed > 0 && accepted > 0) append("\nيوجد في العينة نجاح وفشل؛ اربط التوقيت والحساب والمصدر قبل الحكم.")
            else if (failed > 0) append("\nظهور محاولات فاشلة لا يثبت نجاح دخول؛ راجع التكرار والمصادر وسياسة الوصول.")
            if (sudo > 0) append("\nسجلات sudo لا تعني تلقائياً إساءة استخدام؛ تحقق من المستخدم والأمر والوقت.")
            append("\nالخطوة التالية: راجع المصادقة متعددة العوامل ومفاتيح SSH وسجلات الجلسات، ولا تحظر عنواناً قبل التحقق من أنه غير موثوق.")
            append("\nاحجب أسماء المستخدمين وعناوين IP قبل نشر السجلات.")
        }
    }
}
