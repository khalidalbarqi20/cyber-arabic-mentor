package com.cyberarabic.app

/** محلل تعليمي ساكن، لا يشغّل الأوامر. */
internal object CommandAnalyzer {
    fun explain(raw: String): String {
        val input = raw.trim()
        if (input.isEmpty()) return "اكتب أمراً لعرض تحليله."
        return split(input).mapIndexed { index, part ->
            if (part.startsWith("↳")) part else analyze(part, index + 1)
        }.joinToString("\n\n━━━━━━━━━━━━━━━━━━━━\n\n") +
            "\n\nحدود التحليل: لا ينفّذ الأوامر ولا يتحقق من إصدار الأدوات أو بيئتك. راجع --help أو man قبل التنفيذ."
    }
    private fun split(s: String): List<String> {
        val out = mutableListOf<String>(); val b = StringBuilder()
        var quote: Char? = null; var i = 0
        while (i < s.length) {
            val c = s[i]
            if (quote != null) { b.append(c); if (c == quote) quote = null; i++; continue }
            if (c == '\'' || c == '"') { quote = c; b.append(c); i++; continue }
            val op = listOf("&&", "||", "|", ";", ">>", ">", "<").firstOrNull { s.startsWith(it, i) }
            if (op != null || c == '\n') {
                if (b.isNotBlank()) out += b.toString().trim()
                b.clear()
                if (op != null) { out += "↳ عامل ربط/إعادة توجيه: $op"; i += op.length } else i++
            } else { b.append(c); i++ }
        }
        if (b.isNotBlank()) out += b.toString().trim()
        return out
    }
    private fun analyze(s: String, n: Int): String {
        val t = s.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (t.isEmpty()) return "لا يوجد أمر."
        val cmd = t[0].substringAfterLast('/'); val args = t.drop(1)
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
        val details = options.map { option -> "• " + option + ": " + optionHelp(cmd, option) }
        return buildString {
            append("الجزء $n\nالأمر: $cmd\nالنص: $s\n\nالوظيفة: $meaning")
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
