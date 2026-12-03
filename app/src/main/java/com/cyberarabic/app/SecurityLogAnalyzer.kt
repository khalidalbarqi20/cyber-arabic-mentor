package com.cyberarabic.app

import org.json.JSONArray
import org.json.JSONObject

internal object SecurityLogAnalyzer {
    fun analyze(text: String): String? =
        analyzeSuricataEve(text) ?: analyzeSysmon(text) ?: analyzeWindowsEvents(text) ?: analyzeLinuxAuditd(text) ?: analyzeLinuxAuthentication(text)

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

    private fun analyzeSysmon(text: String): String? {
        val known = mapOf(
            1 to "إنشاء عملية",
            3 to "اتصال شبكة",
            7 to "تحميل صورة/مكتبة",
            8 to "إنشاء خيط بعيد",
            10 to "الوصول إلى عملية",
            11 to "إنشاء ملف",
            22 to "استعلام DNS",
            23 to "حذف ملف",
            25 to "تلاعب بالعملية"
        )
        if (!text.contains("Sysmon", ignoreCase = true) && !text.contains("Microsoft-Windows-Sysmon", ignoreCase = true)) return null
        val ids = Regex("""(?im)<EventID>\s*(\d{1,4})\s*</EventID>""").findAll(text)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .toList()
        val counts = ids.groupingBy { it }.eachCount()
        fun values(field: String): List<String> {
            val xmlPattern = Regex(
                val xmlPattern = Regex("""(?is)<Data\s+Name\s*=\s*["]""" + Regex.escape(field) + """["]>(.*?)</Data>""")
            )
            val linePattern = Regex(
                val linePattern = Regex("""(?im)^\s*""" + Regex.escape(field) + """\s*[:=]\s*(.+)$""")
            )
            return (xmlPattern.findAll(text).map { it.groupValues[1].trim() } +
                linePattern.findAll(text).map { it.groupValues[1].trim() })
                .filter { it.isNotBlank() }
                .distinct()
                .take(3)
                .toList()
        }
        val image = values("Image")
        val commandLine = values("CommandLine")
        val parentImage = values("ParentImage")
        val destinationIp = values("DestinationIp")
        val destinationPort = values("DestinationPort")
        val queryName = values("QueryName")
        val targetFile = values("TargetFilename")
        if (ids.isEmpty() && image.isEmpty() && commandLine.isEmpty()) return null
        return buildString {
            append("تحليل Windows Sysmon")
            append("\nالأحداث المستخرجة: " + ids.size)
            known.filter { (counts[it.key] ?: 0) > 0 }.forEach { (id, label) ->
                append("\n• Event ID " + id + " — " + label + ": " + counts.getValue(id))
            }
            val other = counts.filterKeys { it !in known }
            if (other.isNotEmpty()) append("\nأحداث Sysmon أخرى: " + other.entries.joinToString("، ") { it.key.toString() + " (" + it.value + ")" })
            if (image.isNotEmpty()) append("\nImage: " + image.joinToString(" | "))
            if (parentImage.isNotEmpty()) append("\nParentImage: " + parentImage.joinToString(" | "))
            if (commandLine.isNotEmpty()) append("\nCommandLine: " + commandLine.joinToString(" | "))
            if (destinationIp.isNotEmpty()) append("\nDestinationIp: " + destinationIp.joinToString(" | "))
            if (destinationPort.isNotEmpty()) append("\nDestinationPort: " + destinationPort.joinToString(" | "))
            if (queryName.isNotEmpty()) append("\nQueryName: " + queryName.joinToString(" | "))
            if (targetFile.isNotEmpty()) append("\nTargetFilename: " + targetFile.joinToString(" | "))
            if ((counts[8] ?: 0) + (counts[10] ?: 0) + (counts[25] ?: 0) > 0) {
                append("\nأولوية مراجعة: أحداث التلاعب بالعملية أو الوصول إليها تستحق ربطها بالعملية المصدر والهدف والسياق.")
            }
            append("\nالتفسير: Sysmon يسجل نشاطاً نظامياً؛ إنشاء عملية أو اتصال شبكة أو تحميل مكتبة لا يعني وحده وجود سلوك خبيث.")
            append("\nالخطوة التالية: اربط العملية الأم والابنة والمستخدم والتوقيع الرقمي والوجهة والتوقيت مع خط الأساس المعتاد.")
            append("\nاحجب سطور CommandLine وأسماء الملفات وعناوين IP قبل مشاركة السجل.")
        }
    }

    private fun analyzeLinuxAuditd(text: String): String? {
        val relevant = text.lineSequence().filter {
            Regex("""\btype=(USER_AUTH|USER_LOGIN|EXECVE|SYSCALL|USER_CMD|AVC)\b""").containsMatchIn(it)
        }.toList()
        if (relevant.isEmpty()) return null
        val typeCounts = relevant.mapNotNull {
            Regex("""\btype=(USER_AUTH|USER_LOGIN|EXECVE|SYSCALL|USER_CMD|AVC)\b""").find(it)?.groupValues?.get(1)
        }.groupingBy { it }.eachCount()
        val failed = relevant.count {
            Regex("""\b(res=failed|success=no|res=no)\b""", RegexOption.IGNORE_CASE).containsMatchIn(it)
        }
        val successful = relevant.count {
            Regex("""\b(res=success|success=yes)\b""", RegexOption.IGNORE_CASE).containsMatchIn(it)
        }
        val sourceAddresses = Regex("""\baddr=([0-9a-fA-F:.]+)""")
            .findAll(relevant.joinToString("\n"))
            .map { it.groupValues[1] }
            .distinct()
            .toList()
        return buildString {
            append("تحليل سجلات Linux auditd")
            append("\nالسجلات ذات الصلة: " + relevant.size)
            typeCounts.forEach { (type, count) -> append("\n• " + type + ": " + count) }
            append("\nنتائج فشل/رفض ظاهرة: " + failed + " | نتائج نجاح ظاهرة: " + successful)
            if (sourceAddresses.isNotEmpty()) append("\nعناوين addr الظاهرة: " + sourceAddresses.joinToString("، "))
            if ((typeCounts["AVC"] ?: 0) > 0) append("\nملاحظة: سجلات AVC قد تشير إلى رفض SELinux؛ راجع سياق السياسة والمسار والعملية قبل تغيير أي إعداد.")
            if ((typeCounts["EXECVE"] ?: 0) > 0) append("\nملاحظة: EXECVE يسجل معاملات تنفيذ؛ تحقق من المستخدم والعملية والأمر والسياق، ولا تنفذ الأوامر الواردة في السجل.")
            append("\nالتفسير: سجل auditd يوثق أحداثاً ونتائج نظامية؛ الفشل أو الرفض لا يعني تلقائياً هجوماً.")
            append("\nالخطوة التالية: اربط سجلات USER_AUTH وUSER_LOGIN وSYSCALL وEXECVE باستخدام الوقت ومعرّفات العملية والمستخدم.")
            append("\nاحجب أسماء المستخدمين وعناوين IP وسطور الأوامر قبل مشاركة السجل.")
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
                val linePattern = Regex("""(?im)^\s*""" + Regex.escape(field) + """\s*[:=]\s*(.+)$""")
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
