package com.cyberarabic.app

internal object NetworkOutputAnalyzer {
    fun analyze(text: String): String? =
        analyzeDns(text) ?: analyzeTraceroute(text) ?: analyzeWindowsIpConfig(text) ?: analyzeWindowsNetstat(text)

    private fun analyzeDns(text: String): String? {
        val dnsHeader = Regex("""(?im)^\s*(?:Server:|SERVER:|;;\s*SERVER:)""").containsMatchIn(text)
        val answerHeader = Regex("""(?im)^\s*;;\s*ANSWER SECTION:""").containsMatchIn(text)
        val nameMatch = Regex("""(?im)^\s*Name:\s*(\S+)""").find(text)
        val name = nameMatch?.groupValues?.get(1)
        val server = Regex("""(?im)^\s*(?:Server|;;\s*SERVER):\s*(\S+)""").find(text)?.groupValues?.get(1)
        val nxdomain = Regex("""(?i)\bNXDOMAIN\b|Non-existent domain""").containsMatchIn(text)
        val digAnswers = Regex("""(?im)^\s*([^\s;]+)\s+\d+\s+IN\s+(A|AAAA|CNAME|MX|NS|TXT)\s+(.+)$""")
            .findAll(text)
            .map { it.groupValues[1] + " " + it.groupValues[2] + " " + it.groupValues[3].trim() }
            .toList()
        val nslookupAnswers = nameMatch?.let { match ->
            Regex("""(?im)^\s*Address(?:es)?\s*:\s*([0-9a-fA-F:.]+)""")
                .findAll(text.substring(match.range.last + 1))
                .map { (name ?: "اسم") + " A/AAAA " + it.groupValues[1] }
                .toList()
        }.orEmpty()
        val answers = digAnswers + nslookupAnswers
        if (!dnsHeader && !answerHeader && name == null && !nxdomain && answers.isEmpty()) return null
        return buildString {
            append("تحليل استعلام DNS")
            if (server != null) append("\nالمحلّل المستخدم: " + server)
            if (name != null) append("\nالاسم المطلوب: " + name)
            if (nxdomain) {
                append("\nالنتيجة: NXDOMAIN؛ المحلّل أفاد أن الاسم غير موجود في DNS.")
            } else if (answers.isNotEmpty()) {
                append("\nالسجلات الظاهرة:")
                answers.forEach { append("\n• " + it) }
            } else {
                append("\nلم يظهر سجل إجابة في النص؛ تحقق من نوع السجل والمهلة واستجابة المحلّل.")
            }
            append("\nالتفسير: NXDOMAIN لا يثبت وحده أن الموقع متوقف؛ قد يكون الاسم مكتوباً خطأ أو لا يملك سجلاً أو أن نطاق البحث مختلفاً.")
            append("\nالخطوة التالية: قارن الاستعلام مع محلّل موثوق آخر وتحقق من A/AAAA/CNAME حسب الحاجة. لا تنشر أسماء النطاقات الداخلية أو عناوين DNS الخاصة.")
        }
    }

    private fun analyzeTraceroute(text: String): String? {
        val hasHeader = Regex("""(?im)^\s*(?:traceroute to|tracing route to)\s+""").containsMatchIn(text)
        if (!hasHeader) return null
        val hops = text.lineSequence().filter { Regex("""^\s*\d+\s+""").containsMatchIn(it) }.toList()
        val timedOut = hops.count {
            it.contains("*") || it.contains("Request timed out", ignoreCase = true) ||
                it.contains("Destination host unreachable", ignoreCase = true)
        }
        val responding = hops.size - timedOut
        val ipv4 = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""")
        val addresses = hops.flatMap { ipv4.findAll(it).map { match -> match.value }.toList() }.distinct()
        return buildString {
            append("تحليل مسار Traceroute / Tracert")
            append("\nالقفزات الظاهرة: " + hops.size + " | استجابت: " + responding + " | بها مهلة/لا استجابة: " + timedOut)
            if (addresses.isNotEmpty()) append("\nعناوين IPv4 الظاهرة على المسار: " + addresses.joinToString("، "))
            if (timedOut > 0) append("\nالنجوم أو المهلات لا تثبت انقطاع المسار؛ قد تكون رسائل TTL/ICMP محجوبة أو محدودة المعدل.")
            append("\nالتفسير: كل قفزة تمثل موجهاً أو عقدة وسيطة ظاهرة في القياس، وقد لا تكشف كل العقد.")
            append("\nالخطوة التالية: أعد القياس من نفس المصدر وقارن المسار والوجهة والوقت. لا تستنتج الموقع الجغرافي الدقيق من عنوان IP وحده.")
        }
    }

    private fun analyzeWindowsIpConfig(text: String): String? {
        val ipv4 = Regex("""(?im)^\s*IPv4 Address[^:]*:\s*([0-9.]+)""").find(text)?.groupValues?.get(1)
        val mask = Regex("""(?im)^\s*Subnet Mask[^:]*:\s*([0-9.]+)""").find(text)?.groupValues?.get(1)
        val gateway = Regex("""(?im)^\s*Default Gateway[^:]*:\s*([0-9.]+)""").find(text)?.groupValues?.get(1)
        val dns = Regex("""(?im)^\s*DNS Servers?[^:]*:\s*([0-9a-fA-F:.]+)""").find(text)?.groupValues?.get(1)
        val dhcp = Regex("""(?im)^\s*DHCP Enabled[^:]*:\s*(Yes|No)""").find(text)?.groupValues?.get(1)
        if (ipv4 == null && mask == null && gateway == null && dns == null && dhcp == null) return null
        return buildString {
            append("تحليل إعدادات ipconfig في Windows")
            if (ipv4 != null) append("\nعنوان IPv4: " + ipv4)
            if (mask != null) append("\nقناع الشبكة: " + mask)
            if (gateway != null) append("\nالبوابة الافتراضية: " + gateway)
            if (dns != null) append("\nخادم DNS الظاهر: " + dns)
            if (dhcp != null) append("\nDHCP: " + if (dhcp.equals("Yes", true)) "مفعّل" else "غير مفعّل")
            if (gateway == null) append("\nلم يظهر عنوان بوابة افتراضية في النص.")
            append("\nالتفسير: وجود عنوان IP لا يثبت وحده الوصول إلى الإنترنت؛ افحص البوابة وDNS والمسار.")
            append("\nالخطوة التالية: قارن الإعدادات مع سياسة الشبكة المعتمدة، واحجب عناوين IP الداخلية قبل مشاركة المخرجات.")
        }
    }

    private fun analyzeWindowsNetstat(text: String): String? {
        val rowPattern = Regex("""(?im)^\s*TCP\s+(\S+)\s+(\S+)\s+([A-Z_]+)\s+(\d+)\s*$""")
        val rows = rowPattern.findAll(text).map {
            listOf(it.groupValues[1], it.groupValues[2], it.groupValues[3], it.groupValues[4])
        }.toList()
        if (rows.isEmpty()) return null
        val listening = rows.filter { it[2].equals("LISTENING", true) }
        val established = rows.count { it[2].equals("ESTABLISHED", true) }
        return buildString {
            append("تحليل netstat -ano في Windows")
            append("\nاتصالات TCP الظاهرة: " + rows.size + " | LISTENING: " + listening.size + " | ESTABLISHED: " + established)
            listening.forEach { row ->
                val local = row[0]
                val scope = when {
                    local.startsWith("127.") || local.startsWith("[::1]") -> "محلي على loopback"
                    local.startsWith("0.0.0.0:") || local.startsWith("[::]:") -> "مرتبط بكل الواجهات المحلية"
                    else -> "مرتبط بعنوان محدد"
                }
                append("\n• " + local + " | PID " + row[3] + " — " + scope)
            }
            append("\nالتفسير: LISTENING يعني أن العملية تستمع محلياً؛ لا يثبت وحده أن المنفذ متاح من الإنترنت.")
            append("\nالخطوة التالية: اربط PID بالعملية المعروفة وتحقق من الحاجة إلى الخدمة والجدار الناري. لا توقف عملية قبل معرفة وظيفتها.")
        }
    }
}
