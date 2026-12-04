package com.cyberarabic.app

internal data class DiagnosticFinding(
    val title: String,
    val confidence: String,
    val explanation: String,
    val checks: String,
    val safeNextStep: String
)

private data class NmapPortRow(val port: String, val protocol: String, val state: String, val service: String, val version: String)

internal object ResultAnalyzer {
    fun analyze(raw: String): String {
        if (raw.length > IncidentTimelineAnalyzer.MAX_INPUT_CHARS) {
            return "المخرجات تتجاوز حد التحليل البالغ 1,000,000 حرف. قسّم السجل إلى أجزاء أصغر ثم حلّل كل جزء على حدة."
        }
        val text = raw.trim()
        if (text.isEmpty()) return "الصق مخرجات الطرفية أو رسالة الخطأ هنا."
        val findings = mutableListOf<DiagnosticFinding>()
        fun add(pattern: Regex, finding: DiagnosticFinding) {
            if (pattern.containsMatchIn(text)) findings += finding
        }
        add(Regex("command not found|not found", RegexOption.IGNORE_CASE),
            DiagnosticFinding("الأمر أو البرنامج غير موجود", "احتمال مرتفع", "قد لا تكون الأداة مثبتة، أو أن اسمها مكتوب خطأ، أو أن مسارها غير موجود في PATH.", "تحقق من تهجئة الأمر، ثم which اسم_الأداة و echo \$PATH، وافحص مدير الحزم.", "ثبت الحزمة من مستودع موثوق أو استخدم المسار الصحيح."))
        add(Regex("permission denied|operation not permitted", RegexOption.IGNORE_CASE),
            DiagnosticFinding("رفض الصلاحية", "احتمال مرتفع", "المستخدم الحالي لا يملك الإذن المطلوب، أو أن Android يمنع العملية على مستوى النظام.", "افحص ls -l للملف و id وهوية المستخدم. ميّز بين صلاحيات Unix وقيود Android.", "لا تستخدم sudo أو chmod 777 عشوائياً؛ امنح أقل صلاحية لازمة أو اختر طريقة مدعومة."))
        add(Regex("no such file or directory|cannot access .*no such", RegexOption.IGNORE_CASE),
            DiagnosticFinding("المسار أو الملف غير موجود", "احتمال مرتفع", "المسار قد يكون خاطئاً أو أن الملف نُقل أو لم يُنشأ بعد.", "نفّذ pwd ثم ls للمجلد الأب، وتحقق من حالة الأحرف والمسافات.", "استخدم مساراً مطلقاً صحيحاً أو أنشئ الملف المقصود بعد التأكد."))
        add(Regex("connection refused|actively refused", RegexOption.IGNORE_CASE),
            DiagnosticFinding("رفض الاتصال", "احتمال متوسط إلى مرتفع", "وصلت محاولة الاتصال إلى الوجهة لكن لا توجد خدمة تستقبل على المنفذ، أو أن جداراً نُشط بالرفض.", "تحقق من عنوان IP والمنفذ، ومن تشغيل الخدمة واستماعها، وافحص إعدادات الجدار الناري.", "شغّل الخدمة الصحيحة أو صحح المنفذ؛ لا تغيّر الجدار الناري قبل فهم السياسة."))
        add(Regex("timed out|timeout|connection timed out", RegexOption.IGNORE_CASE),
            DiagnosticFinding("انتهاء مهلة الاتصال", "احتمال متوسط", "قد يكون المسار غير متاح أو الحزم محجوبة أو الخادم بطيئاً أو المهلة قصيرة.", "اختبر DNS ثم الوصول العام، وقارن منفذاً آخر مصرحاً به، وافحص حالة الخدمة.", "أعد المحاولة بعد التحقق، وعدّل المهلة فقط إذا كان ذلك مناسباً؛ لا تستنتج أن الجهاز متوقف."))
        add(Regex("could not resolve|temporary failure in name resolution|name or service not known|dns.*fail", RegexOption.IGNORE_CASE),
            DiagnosticFinding("فشل تحليل اسم النطاق", "احتمال مرتفع", "قد يكون اسم النطاق غير صحيح أو محلل DNS غير متاح أو إعداد DNS معطلاً.", "قارن ping بعنوان IP مع dig اسم_النطاق، وافحص إعداد DNS والاتصال.", "صحح النطاق أو إعداد DNS؛ لا تغيّر DNS إلى خادم مجهول."))
        add(Regex("network is unreachable|no route to host", RegexOption.IGNORE_CASE),
            DiagnosticFinding("لا يوجد مسار شبكي", "احتمال مرتفع", "قد تكون الواجهة غير متصلة أو البوابة الافتراضية أو جدول التوجيه غير صحيح.", "افحص ip addr و ip route وحالة Wi-Fi/البيانات والبوابة.", "أعد الاتصال بالشبكة أو صحح إعداد المسار بإرشاد مسؤول الشبكة."))
        add(Regex("address already in use|bind.*failed", RegexOption.IGNORE_CASE),
            DiagnosticFinding("المنفذ مستخدم بالفعل", "احتمال مرتفع", "هناك عملية أخرى تستمع على عنوان/منفذ مطلوب.", "افحص ss -lntup أو أداة عرض المنافذ المتاحة في نظامك.", "اختر منفذاً غير مستخدم أو أوقف الخدمة التي تملكها بعد التحقق من هويتها."))
        add(Regex("certificate verify failed|self.signed certificate|ssl certificate problem", RegexOption.IGNORE_CASE),
            DiagnosticFinding("مشكلة في شهادة TLS", "احتمال متوسط", "قد تكون الشهادة ذاتية التوقيع أو منتهية أو سلسلة الثقة ناقصة أو ساعة الجهاز غير صحيحة.", "تحقق من التاريخ والوقت واسم النطاق وسلسلة الشهادة ومصدرها.", "استخدم شهادة موثوقة وصحيحة. لا تعطل التحقق من الشهادة كحل دائم."))
        add(Regex("unable to locate package|package .* not found|no packages found", RegexOption.IGNORE_CASE),
            DiagnosticFinding("الحزمة غير موجودة في الفهارس", "احتمال مرتفع", "قد يكون اسم الحزمة غير صحيح أو مستودع الحزم غير محدث أو الحزمة غير متاحة لمعمارية جهازك.", "راجع اسم الحزمة ومصدرها، وحدّث الفهارس عبر pkg update أو apt update.", "استخدم اسم الحزمة الصحيح والمستودع الرسمي المتوافق مع نظامك."))
        add(Regex("could not get lock|unable to acquire.*lock|dpkg.*lock", RegexOption.IGNORE_CASE),
            DiagnosticFinding("مدير الحزم مقفل", "احتمال مرتفع", "قد توجد عملية تثبيت أو تحديث أخرى تعمل حالياً.", "تحقق من وجود عملية apt أو dpkg أخرى وانتظر اكتمالها.", "لا تحذف ملفات lock يدوياً قبل التأكد أن لا توجد عملية حزم تعمل."))
        add(Regex("host seems down|0 hosts up", RegexOption.IGNORE_CASE),
            DiagnosticFinding("أداة الفحص لم تتلق استجابة اكتشاف", "احتمال متوسط", "قد يكون الهدف غير متاح أو أن رسائل اكتشاف المضيف محجوبة؛ لا يعني ذلك بالضرورة أن الجهاز متوقف.", "تحقق من عنوان الهدف وتصريح الفحص وإمكانية الوصول بوسيلة مسموحة.", "استخدم إعدادات اكتشاف مناسبة داخل مختبرك فقط، ولا تتجاوز ضوابط شبكة لا تملكها."))
        add(Regex("filtered", RegexOption.IGNORE_CASE),
            DiagnosticFinding("المنفذ مفلتر", "احتمال متوسط", "لم تستطع الأداة تحديد ما إذا كان المنفذ مفتوحاً أو مغلقاً بسبب ترشيح أو عدم استجابة.", "راجع الجدار الناري وسياسة الشبكة ونوع الفحص والوقت.", "اعتبر النتيجة غير حاسمة؛ لا تصنف المنفذ مفتوحاً أو مغلقاً."))
        add(Regex("syntax error|unexpected token|invalid argument|unknown option", RegexOption.IGNORE_CASE),
            DiagnosticFinding("خطأ في صياغة الأمر أو الخيار", "احتمال مرتفع", "قد يكون الخيار غير مدعوم في إصدار الأداة أو ترتيب المعاملات غير صحيح.", "اعرض إصدار الأداة ثم راجع --help أو man، وقارن الصياغة بمثال موثوق.", "صحح الصياغة تدريجياً ولا تنسخ أمراً غير مفهوم."))
        val structured = IncidentTimelineAnalyzer.analyze(text) ?: analyzeStructuredOutput(text)
        if (structured != null) {
            return buildString {
                append(structured)
                if (findings.isNotEmpty()) {
                    append("\n\nمؤشرات إضافية في النص:")
                    findings.forEach { finding ->
                        append("\n• " + finding.title + " — " + finding.confidence + ": " + finding.explanation)
                        append("\n  تحقق: " + finding.checks)
                        append("\n  الخطوة الآمنة: " + finding.safeNextStep)
                    }
                }
                append("\n\nتنبيه: التحليل آلي أولي للنص، وليس تشخيصاً مؤكداً. لا يكشف كل حالات الشبكة ولا يثبت وجود ثغرة.")
            }
        }
        if (findings.isEmpty()) {
            return "لم أتعرف على نمط خطأ معروف في النص.\n\nهذا لا يعني أن النتيجة سليمة. أرسل اسم الأمر كاملاً، وإصدار الأداة، والنص المحيط بالخطأ، ونظام التشغيل. احذف كلمات المرور والرموز السرية وعناوينك الخاصة قبل الإرسال."
        }
        return buildString {
            append("تم العثور على ${findings.size} مؤشر/مؤشرات محتملة.\n")
            findings.forEachIndexed { i, f ->
                append("\n${i + 1}. ${f.title} (${f.confidence})\n")
                append("التفسير: ${f.explanation}\n")
                append("ما الذي تتحقق منه: ${f.checks}\n")
                append("الخطوة الآمنة التالية: ${f.safeNextStep}\n")
            }
            append("\nملاحظة: التحليل قائم على مطابقة نصوص شائعة وليس تشخيصاً مؤكداً. قد يحتوي النص على أكثر من مشكلة أو سياق مختلف.")
        }
    }

    private fun analyzeStructuredOutput(text: String): String? =
        analyzeNmap(text) ?: analyzePing(text) ?: analyzeIpAddress(text) ?: analyzeHttpStatus(text) ?: analyzeListeningSockets(text) ?: NetworkOutputAnalyzer.analyze(text) ?: SecurityLogAnalyzer.analyze(text)

    private fun analyzeNmap(text: String): String? {
        val rowPattern = Regex("""^\s*(\d+)/(tcp|udp)\s+(open|closed|filtered|open\|filtered)\s+(\S+)(?:\s+(.*))?$""", RegexOption.IGNORE_CASE)
        val rows = text.lineSequence().mapNotNull { line ->
            val match = rowPattern.find(line) ?: return@mapNotNull null
            NmapPortRow(
                match.groupValues[1],
                match.groupValues[2].lowercase(),
                match.groupValues[3].lowercase(),
                match.groupValues[4],
                match.groupValues[5]
            )
        }.toList()
        val hasHeader = Regex("""(?im)^\s*PORT\s+STATE\s+SERVICE""").containsMatchIn(text)
        val report = Regex("""(?im)^Nmap scan report for\s+(.+)$""").find(text)?.groupValues?.get(1)?.trim()
        if (!hasHeader && rows.isEmpty() && report == null) return null

        val open = rows.filter { it.state == "open" }
        val closed = rows.count { it.state == "closed" }
        val filtered = rows.count { it.state == "filtered" || it.state == "open|filtered" }
        return buildString {
            append("تحليل مخرجات Nmap")
            if (!report.isNullOrBlank()) append("\nالهدف الظاهر في التقرير: " + report)
            append("\nالمنافذ المدرجة: " + rows.size)
            append("\nمفتوحة: " + open.size + " | مغلقة: " + closed + " | مفلترة/غير محسومة: " + filtered)
            if (open.isNotEmpty()) {
                append("\nتفاصيل المنافذ المفتوحة:")
                open.forEach { row ->
                    append("\n• " + row.port + "/" + row.protocol + " — " + row.service)
                    if (row.version.isNotBlank()) append(" (" + row.version + ")")
                }
            }
            if (rows.isEmpty()) append("\nلم تُدرج صفوف منافذ في النص؛ لا تستنتج أن جميع المنافذ مغلقة.")
            append("\nالتفسير: open يعني أن الخدمة استجابت على المنفذ وقت الفحص؛ filtered يعني أن نتيجة الحالة غير محسومة بسبب الترشيح أو غياب الاستجابة.")
            append("\nالخطوة التالية: طابق الخدمة مع مالكها والغرض منها وإصدارها وسياسة الجدار الناري. المنفذ المفتوح وحده لا يثبت وجود ثغرة.")
            append("\nتنبيه: افحص فقط الأنظمة التي تملكها أو لديك تصريح صريح لفحصها.")
        }
    }

    private fun analyzePing(text: String): String? {
        val linux = Regex(
            """(\d+)\s+packets transmitted,\s*(\d+)\s+(?:packets\s+)?received,\s*([\d.]+)%\s*packet loss""",
            RegexOption.IGNORE_CASE
        ).find(text)
        val windows = Regex(
            """Packets:\s*Sent\s*=\s*(\d+),\s*Received\s*=\s*(\d+),\s*Lost\s*=\s*(\d+)\s*\(([\d.]+)%\s*loss\)""",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (linux == null && windows == null) return null
        val sent = (linux?.groupValues?.get(1) ?: windows!!.groupValues[1]).toIntOrNull() ?: return null
        val received = (linux?.groupValues?.get(2) ?: windows!!.groupValues[2]).toIntOrNull() ?: return null
        val loss = (linux?.groupValues?.get(3) ?: windows!!.groupValues[4]).toDoubleOrNull()
        val rtt = Regex(
            """(?:rtt|round-trip)\s+min/avg/max/(?:mdev|stddev)\s*=\s*([\d.]+)/([\d.]+)/([\d.]+)""",
            RegexOption.IGNORE_CASE
        ).find(text)
        val windowsAvg = Regex("""Average\s*=\s*([\d.]+)\s*ms""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)
        return buildString {
            append("تحليل نتيجة Ping")
            append("\nالحزم المرسلة: " + sent + " | المستلمة: " + received)
            if (loss != null) append("\nفقد الحزم: " + loss + "%")
            when {
                received == 0 -> append("\nلم تصل أي استجابة في هذه العينة؛ هذا لا يثبت أن الجهاز متوقف، فقد تكون ICMP محجوبة.")
                loss != null && loss > 0.0 -> append("\nلوحظ فقد حزم في العينة. كرر الاختبار وقارن بين الشبكة المحلية والوجهة البعيدة قبل تحديد السبب.")
                else -> append("\nلم يظهر فقد حزم في هذه العينة القصيرة؛ لا يضمن ذلك استقرار الاتصال دائماً.")
            }
            if (rtt != null) {
                append("\nزمن RTT الأدنى/المتوسط/الأقصى: " + rtt.groupValues[1] + " / " + rtt.groupValues[2] + " / " + rtt.groupValues[3] + " ms")
            } else if (windowsAvg != null) {
                append("\nمتوسط RTT: " + windowsAvg + " ms")
            }
            append("\nالتفسير: زمن RTT يتأثر بالمسافة والازدحام والوجهة ونوع الاتصال. لا يوجد حد واحد يصلح لكل الألعاب أو الخدمات.")
            append("\nالخطوة التالية: أعد القياس لعدد أكبر من الحزم، ثم قارن البوابة المحلية والوجهة المطلوبة مع تثبيت نفس الظروف.")
        }
    }

    private fun analyzeIpAddress(text: String): String? {
        val interfaces = mutableListOf<String>()
        val addresses = mutableListOf<String>()
        var currentInterface = ""
        val interfacePattern = Regex("""^\s*\d+:\s+([^:]+):\s*(.*)$""")
        val addressPattern = Regex("""^\s+inet6?\s+([0-9a-fA-F:.]+/\d+)""")
        val defaultRoute = Regex("""(?m)^default(?:\s+via\s+(\S+))?.*?\bdev\s+(\S+)""").find(text)
        text.lineSequence().forEach { line ->
            val iface = interfacePattern.find(line)
            if (iface != null) {
                currentInterface = iface.groupValues[1].substringBefore('@')
                val state = Regex("""\bstate\s+([A-Z]+)""").find(iface.groupValues[2])?.groupValues?.get(1)
                interfaces += currentInterface + (if (state != null) " (" + state + ")" else "")
            }
            val address = addressPattern.find(line)
            if (address != null && currentInterface.isNotBlank()) {
                addresses += currentInterface + ": " + address.groupValues[1]
            }
        }
        if (interfaces.isEmpty() || (addresses.isEmpty() && defaultRoute == null)) return null
        return buildString {
            append("تحليل عناوين وواجهات IP")
            append("\nالواجهات المكتشفة: " + interfaces.distinct().joinToString("، "))
            if (addresses.isNotEmpty()) append("\nالعناوين: " + addresses.joinToString(" | "))
            if (defaultRoute != null) {
                val gateway = defaultRoute.groupValues[1].ifBlank { "غير ظاهر" }
                append("\nالمسار الافتراضي: البوابة " + gateway + " عبر " + defaultRoute.groupValues[2])
            } else {
                append("\nلم يظهر مسار افتراضي في النص المرسل.")
            }
            append("\nالتفسير: وجود عنوان على الواجهة لا يثبت وحده وجود اتصال بالإنترنت؛ يلزم فحص المسار وDNS والوصول.")
            append("\nالخطوة التالية: قارن حالة الواجهة والعنوان والبوابة مع إعدادات الراوتر. احجب عناوين IP وMAC الخاصة قبل مشاركة التقرير علناً.")
        }
    }

    private fun analyzeHttpStatus(text: String): String? {
        val statuses = Regex("""(?im)^\s*HTTP/\S+\s+(\d{3})(?:\s+(.+))?$""")
            .findAll(text)
            .map { it.groupValues[1].toInt() to it.groupValues[2].trim() }
            .toList()
        if (statuses.isEmpty()) return null
        return buildString {
            append("تحليل استجابة HTTP")
            statuses.forEach { (code, reason) ->
                val category = when (code) {
                    in 200..299 -> "نجاح على مستوى HTTP"
                    in 300..399 -> "إعادة توجيه"
                    in 400..499 -> "مشكلة في الطلب أو الصلاحية أو المورد"
                    in 500..599 -> "خطأ من جهة الخادم"
                    else -> "رمز غير معتاد"
                }
                append("\n• " + code + (if (reason.isNotBlank()) " " + reason else "") + " — " + category)
            }
            append("\nالتفسير: رمز HTTP يصف استجابة البروتوكول ولا يضمن أن محتوى التطبيق صحيح أو آمن.")
            append("\nالخطوة التالية: راجع طريقة الطلب والمسار والترويسات وسجل الخادم، ولا تشارك Authorization أو Set-Cookie.")
        }
    }

    private fun analyzeListeningSockets(text: String): String? {
        val rowPattern = Regex("""^\s*(tcp|udp)\s+LISTEN\s+\d+\s+\d+\s+(\S+)""", RegexOption.IGNORE_CASE)
        val listeners = text.lineSequence().mapNotNull { line ->
            val match = rowPattern.find(line) ?: return@mapNotNull null
            match.groupValues[1].lowercase() to match.groupValues[2]
        }.filter { it.first == "tcp" }.distinct().toList()
        if (listeners.isEmpty()) return null
        return buildString {
            append("تحليل مقابس الاستماع (ss)")
            append("\nعدد مقابس TCP المستمعة الظاهرة: " + listeners.size)
            listeners.forEach { (protocol, address) ->
                val scope = when {
                    address.startsWith("127.") || address.startsWith("[::1]") -> "محلي على loopback"
                    address.startsWith("0.0.0.0:") || address.startsWith("[::]:") || address.startsWith("*:") -> "مرتبط بكل الواجهات المحلية"
                    else -> "مرتبط بعنوان محدد"
                }
                append("\n• " + protocol + " " + address + " — " + scope)
            }
            append("\nالتفسير: LISTEN يعني أن العملية تستمع محلياً؛ لا يثبت وحده أن المنفذ قابل للوصول من الإنترنت، فذلك يتأثر بالجدار الناري وNAT والتوجيه.")
            append("\nالخطوة التالية: اربط كل منفذ بالعملية المالكة، وأغلق فقط الخدمات غير المطلوبة وفق سياسة الجهاز.")
        }
    }

}
