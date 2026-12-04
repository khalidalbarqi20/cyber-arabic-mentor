package com.cyberarabic.app

/** محلل تعليمي ساكن، لا يشغّل الأوامر ولا يقيّم توسعات shell. */
internal object CommandAnalyzer {
    fun explain(raw: String): String {
        val input = raw.trim()
        if (input.isEmpty()) return "اكتب أمراً لعرض تحليله."
        if (input.length > ShellCommandParser.MAX_INPUT_CHARS) {
            return "الأمر تجاوز حد التحليل البالغ 4096 حرفاً. اختصره إلى الأمر والخيارات الضرورية فقط."
        }
        val parsed = ShellCommandParser.parse(input)
        val sections = parsed.segments.mapIndexed { index, segment ->
            val previous = parsed.operators.getOrNull(index - 1)
            if (previous in setOf(">", ">>", ">|", ">&", "<", "<<", "<<<", "<&")) {
                "وجهة/مدخل إعادة توجيه بعد العامل $previous: ${segment.tokens.joinToString(" ")}"
            } else {
                analyze(segment, index + 1)
            }
        }.filter { it.isNotBlank() }
        return buildString {
            append(sections.joinToString("\n\n━━━━━━━━━━━━━━━━━━━━\n\n"))
            if (parsed.operators.isNotEmpty()) {
                append("\n\nعوامل الربط وإعادة التوجيه: ")
                append(parsed.operators.joinToString("، ") { if (it == "\n") "سطر جديد" else it })
            }
            if (parsed.warnings.isNotEmpty()) {
                append("\n\nتنبيهات التحليل المعجمي:")
                parsed.warnings.forEach { append("\n• $it") }
            }
            append("\n\nحدود التحليل: هذا تحليل معجمي تعليمي محافظ، وليس مفسّر Bash/POSIX كاملاً. لا ينفّذ الأوامر ولا يوسّع المتغيرات أو substitutions ولا يحسم جميع قواعد shell. راجع --help أو man قبل التنفيذ.")
        }
    }

    private fun analyze(segment: ShellCommandSegment, n: Int): String {
        val t = segment.tokens
        if (t.isEmpty()) return ""
        val cmd = t[0].substringAfterLast('/').lowercase()
        val args = t.drop(1)
        val meaning = when (cmd) {
            "pwd" -> "يعرض المسار الحالي."
            "ls" -> "يعرض محتويات المجلد."
            "cd" -> "يغيّر مجلد العمل في جلسة shell."
            "whoami" -> "يعرض المستخدم الفعّال."
            "id" -> "يعرض UID وGID والمجموعات."
            "ip" -> "يعرض أو يدير الشبكة؛ addr للعناوين وlink للواجهات وroute للمسارات."
            "ping" -> "يقيس الوصول وزمن استجابة ICMP؛ عدم الرد لا يثبت توقف الجهاز."
            "nmap" -> "يفحص المضيفين والمنافذ والخدمات؛ استخدمه على أهداف مصرح بها فقط."
            "curl" -> "ينقل البيانات عبر URL؛ انتبه للترويسات والبيانات السرية."
            "wget" -> "ينزّل محتوى من URL؛ تحقق من المصدر قبل تشغيل الملفات."
            "dig", "nslookup" -> "يستعلم عن DNS."
            "grep" -> "يبحث عن نمط نصي داخل مدخل أو ملفات."
            "find" -> "يبحث عن ملفات وفق المسار والشروط؛ بعض الخيارات تحذف البيانات."
            "cat" -> "يعرض محتوى الملفات النصية."
            "head" -> "يعرض بداية الملف."
            "tail" -> "يعرض نهاية الملف؛ -f يتابع الإضافات."
            "chmod" -> "يغيّر الصلاحيات؛ تجنب 777."
            "chown" -> "يغيّر مالك الملف أو مجموعته."
            "sudo" -> "يشغّل أمراً بصلاحيات مرتفعة؛ افهم الأمر أولاً."
            "ssh" -> "يفتح اتصالاً مشفراً؛ احمِ المفتاح الخاص وتحقق من بصمة المضيف."
            "apt", "pkg" -> "يدير حزم البرامج؛ تحقق من المصدر قبل التثبيت."
            "mkdir" -> "ينشئ مجلداً."
            "rm" -> "يحذف ملفات أو مجلدات؛ راجع المسار والخيارات."
            "cp" -> "ينسخ ملفات أو مجلدات."
            "mv" -> "ينقل الملفات أو يعيد تسميتها."
            "tar" -> "ينشئ أو يستخرج أرشيفات؛ راجع المسارات."
            "git" -> "يدير إصدارات المشروع؛ الأمر الفرعي يحدد العملية."
            "python", "python3" -> "يشغّل مفسّر Python أو ملفاً؛ راجع مصدر السكربت."
            else -> "لا توجد قاعدة مدمجة كافية لهذا الأمر."
        }
        val options = args.filter { it.startsWith("-") }
        val values = args.filterNot { it.startsWith("-") }
        val details = options.map { option -> "• $option: ${optionHelp(cmd, option)}" }
        return buildString {
            append("الجزء $n\nالأمر: $cmd\nالنص: ${segment.raw}\n\nالوظيفة: $meaning")
            if (details.isNotEmpty()) append("\n\nالخيارات:\n" + details.joinToString("\n"))
            if (values.isNotEmpty()) append("\n\nالقيم/المعاملات: " + values.joinToString("، "))
        }
    }

    private fun optionHelp(cmd: String, opt: String): String {
        val key = opt.substringBefore('=')
        return when (cmd) {
            "ls" -> when (key) { "-a" -> "إظهار المخفي."; "-l" -> "عرض تفصيلي."; "-h" -> "أحجام مقروءة."; "-R" -> "عرض متكرر."; else -> "راجع ls --help." }
            "ping" -> when (key) { "-c" -> "عدد المحاولات."; "-i" -> "الفاصل الزمني."; else -> "راجع ping --help." }
            "nmap" -> when (key) { "-sV" -> "تحديد إصدارات الخدمات."; "-sT" -> "فحص TCP connect."; "-sS" -> "فحص TCP SYN."; "-p" -> "تحديد المنافذ."; "-Pn" -> "تجاوز اكتشاف المضيف."; else -> "راجع nmap --help." }
            "curl" -> when (key) { "-I" -> "طلب الترويسات فقط."; "-L" -> "اتباع إعادة التوجيه."; "-o" -> "حفظ الناتج في ملف."; "-H" -> "إضافة ترويسة."; "-X" -> "تحديد طريقة HTTP."; else -> "راجع curl --help." }
            "grep" -> when (key) { "-i" -> "تجاهل حالة الأحرف."; "-n" -> "إظهار أرقام الأسطر."; "-r" -> "بحث متكرر."; "-v" -> "عرض غير المطابق."; else -> "راجع grep --help." }
            "find" -> when (key) { "-name" -> "مطابقة الاسم."; "-iname" -> "مطابقة دون حساسية للحالة."; "-type" -> "تحديد نوع العنصر."; "-delete" -> "يحذف النتائج؛ خيار خطير."; else -> "راجع find --help." }
            else -> "غير معروف في القاموس؛ راجع --help أو man."
        }
    }
}
