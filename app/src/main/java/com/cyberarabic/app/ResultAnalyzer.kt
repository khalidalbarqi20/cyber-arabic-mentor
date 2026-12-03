package com.cyberarabic.app

internal data class DiagnosticFinding(
    val title: String,
    val confidence: String,
    val explanation: String,
    val checks: String,
    val safeNextStep: String
)

internal object ResultAnalyzer {
    fun analyze(raw: String): String {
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
        if (findings.isEmpty()) {
            return "لم أتعرف على نمط خطأ معروف في النص.\n\nهذا لا يعني أن النتيجة سليمة. أرسل اسم الأمر كاملاً، وإصدار الأداة، والنص المحيط بالخطأ، ونظام التشغيل. احذف كلمات المرور والرموز السرية وعناوينك الخاصة قبل الإرسال."
        }
        return buildString {
            append("تم العثور على \${findings.size} مؤشر/مؤشرات محتملة.\n")
            findings.forEachIndexed { i, f ->
                append("\n\${i + 1}. \${f.title} (\${f.confidence})\n")
                append("التفسير: \${f.explanation}\n")
                append("ما الذي تتحقق منه: \${f.checks}\n")
                append("الخطوة الآمنة التالية: \${f.safeNextStep}\n")
            }
            append("\nملاحظة: التحليل قائم على مطابقة نصوص شائعة وليس تشخيصاً مؤكداً. قد يحتوي النص على أكثر من مشكلة أو سياق مختلف.")
        }
    }
}
