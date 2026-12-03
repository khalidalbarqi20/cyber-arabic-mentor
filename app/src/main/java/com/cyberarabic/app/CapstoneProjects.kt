package com.cyberarabic.app

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class CapstoneTask(
    val id: String,
    val title: String,
    val scenario: String,
    val question: String,
    val choices: List<String>,
    val correctIndex: Int,
    val hint: String,
    val explanation: String,
    val deliverable: String
)

internal data class CapstoneProject(
    val id: String,
    val title: String,
    val domain: String,
    val level: String,
    val objective: String,
    val scope: String,
    val tasks: List<CapstoneTask>
)

internal object CapstoneCatalog {
    val projects = listOf(
        CapstoneProject(
            "network-defense", "تقييم دفاع الشبكة اللاسلكية", "الشبكات وWi-Fi", "متقدم",
            "تحليل أدلة شبكة افتراضية وتقديم خطة دفاع دون الاتصال بنقطة وصول حقيقية.",
            "بيئة محاكاة: سجلات DHCP وDNS وقائمة نقاط وصول اصطناعية. لا يوجد مسح أو اتصال لاسلكي فعلي.",
            listOf(
                CapstoneTask("net-1", "تمييز نقطة الوصول المشبوهة", "سجل المحاكاة يعرض نقطتي وصول بالاسم نفسه، لكن إحداهما تستخدم تشفيراً أضعف ومُعرّف BSSID غير معروف.", "ما أول إجراء دفاعي صحيح؟", listOf("الاتصال بالنقطة الأقوى إشارة فوراً", "مقارنة BSSID وسياسة التشفير مع سجل الأصول المعتمد", "تعطيل التشفير لتسهيل المقارنة"), 1, "قوة الإشارة لا تثبت هوية نقطة الوصول.", "يجب التحقق من هوية نقطة الوصول وإعدادات الحماية عبر سجل موثوق قبل اتخاذ إجراء. لا تعتمد على اسم الشبكة وحده.", "سجل مقارنة يوضح BSSID المتوقع والتشفير المعتمد والانحراف."),
                CapstoneTask("net-2", "تحليل تسرب DNS", "تظهر سجلات DNS الافتراضية طلبات إلى محلل غير معتمد من جهاز داخل شبكة الموظفين.", "ما أفضل خطوة أولى؟", listOf("تجاهل الطلبات لأنها DNS فقط", "تحديد الجهاز والوجهة والزمن ومقارنة السياسة المعتمدة", "حظر جميع منافذ الشبكة دون تحليل"), 1, "اربط الحدث بالجهاز والوجهة والسياسة.", "التحليل يبدأ بتحديد المصدر والوجهة والتوقيت، ثم مقارنة ذلك بسياسة DNS. الحظر الشامل قد يقطع خدمات مشروعة ويطمس الأدلة.", "ملخص حادثة DNS مع الجهاز والوجهة والتوقيت وقرار المعالجة."),
                CapstoneTask("net-3", "تقييم تقسيم الشبكة", "جهاز ضيوف افتراضي يستطيع الوصول إلى خدمة إدارة داخل شبكة الموظفين وفق جدول التدفقات.", "ما الخلل الأوضح؟", listOf("عدم وجود عزل كافٍ بين شبكات الضيوف والإدارة", "عدد الأجهزة قليل", "استخدام DHCP"), 0, "قارن مسار الضيف مع مبدأ أقل صلاحية.", "يجب عزل شبكة الضيوف عن أنظمة الإدارة والسماح فقط بالتدفقات الضرورية. وجود DHCP ليس بحد ذاته خللاً.", "قاعدة تقسيم مقترحة مع التدفقات المسموح بها والمرفوضة."),
                CapstoneTask("net-4", "اختيار إجراء احتواء", "تؤكد الأدلة الافتراضية وجود جهاز غير مُدار ضمن شبكة حساسة.", "ما الإجراء المتوازن؟", listOf("حذف كل سجلات الشبكة", "عزل الجهاز وفق إجراء الاستجابة مع حفظ السجلات والأدلة", "مشاركة كلمة مرور الشبكة مع الفريق"), 1, "الاحتواء يجب ألا يتلف الأدلة.", "اعزل الجهاز عبر آلية معتمدة، واحتفظ بالسجلات والطوابع الزمنية وسلسلة الحيازة. لا تحذف الأدلة.", "خطة احتواء وتوثيق للأدلة."),
                CapstoneTask("net-5", "كتابة توصية نهائية", "انتهى التحليل الافتراضي وحددت ثلاثة انحرافات في التشفير وDNS والتقسيم.", "ما أفضل شكل للتقرير؟", listOf("قائمة أسماء الأجهزة فقط", "ملخص تنفيذي، أدلة، مخاطر، أولويات، مالك الإجراء وموعده", "لقطات شاشة بلا تفسير"), 1, "التقرير الجيد يربط الدليل بالمخاطر والإجراء.", "التقرير المهني يميز الوقائع عن الافتراضات، ويحدد الأولوية والمالك والموعد وطريقة التحقق من الإغلاق.", "تقرير دفاع شبكي قابل للمراجعة.")
            )
        ),
        CapstoneProject(
            "web-review", "مراجعة أمان تطبيق ويب", "أمن الويب", "متقدم",
            "مراجعة تصميم تطبيق ويب افتراضي واكتشاف فجوات المصادقة والتحقق من المدخلات والجلسات.",
            "شفرة توضيحية وسيناريوهات محلية ثابتة فقط؛ لا توجد أهداف ويب حقيقية أو استغلال مباشر.",
            listOf(
                CapstoneTask("web-1", "التحقق من المدخلات", "نموذج بحث افتراضي يدمج نص المستخدم مباشرة في استعلام قاعدة البيانات.", "ما الإصلاح الأساسي؟", listOf("استخدام استعلامات مُعلّمة/مُعلمة بالمعاملات والتحقق من المدخلات", "إخفاء رسالة الخطأ فقط", "تغيير اسم حقل البحث"), 0, "افصل البيانات عن بنية الاستعلام.", "الاستعلامات المُحضّرة تفصل قيم المستخدم عن بنية SQL، مع تحقق سياقي من المدخلات. إخفاء الأخطاء وحده لا يمنع الحقن.", "ملاحظة مراجعة مع مثال آمن لاستعلام مُحضّر."),
                CapstoneTask("web-2", "منع الوصول غير المصرح", "واجهة تعرض بيانات حساب بناءً على accountId يرسله العميل دون فحص ملكية المورد.", "ما الضابط الصحيح؟", listOf("إخفاء accountId في الواجهة", "التحقق من التفويض على الخادم لكل مورد وطلب", "استخدام معرف أطول"), 1, "المعرّف ليس إثبات صلاحية.", "التفويض يجب أن يتم في الخادم لكل طلب ولكل مورد. إخفاء أو تعقيد المعرف لا يحل خلل التحكم بالوصول.", "حالة اختبار تفويض إيجابية وسلبية."),
                CapstoneTask("web-3", "حماية الجلسة", "التطبيق يستخدم جلسة دخول في Cookie دون HttpOnly أو Secure أو SameSite.", "ما التوصية الأفضل؟", listOf("إضافة خصائص Cookie المناسبة مع HTTPS وإدارة جلسة سليمة", "وضع الجلسة في عنوان URL", "زيادة مدة الجلسة إلى أجل غير محدود"), 0, "فكر في سرقة الجلسة وإرسالها عبر القنوات.", "استخدم HTTPS وخصائص Secure وHttpOnly وSameSite المناسبة، مع تدوير المعرّف بعد الدخول وانتهاء صلاحية معقولة.", "قائمة ضبط Cookie وسياسة دورة حياة الجلسة."),
                CapstoneTask("web-4", "تقليل مخاطر XSS", "تعرض صفحة تعليقات نص المستخدم كـ HTML خام.", "ما الإصلاح الصحيح؟", listOf("ترميز المخرجات حسب سياقها وتجنب إدخال HTML غير موثوق", "إزالة كلمة script فقط", "زيادة طول كلمة المرور"), 0, "المعالجة يجب أن تكون عند إخراج البيانات وبحسب السياق.", "ترميز المخرجات سياقياً هو الأساس، ويمكن استخدام تنقية HTML موثوقة عند الحاجة إلى محتوى منسق. قوائم الحظر الجزئية غير كافية.", "توصية معالجة XSS واختبار تحقق."),
                CapstoneTask("web-5", "تحديد أولوية الإصلاح", "وجدت مراجعة افتراضية خللاً في التفويض وآخر في ترويسة غير حرجة.", "كيف ترتب الإصلاح؟", listOf("حسب سهولة التعديل", "حسب الأثر وقابلية الاستغلال ونطاق البيانات المتأثرة", "حسب ترتيب ظهورها في التقرير"), 1, "الأولوية تُبنى على المخاطر لا ترتيب الاكتشاف.", "رتب الثغرات بناءً على الأثر والاحتمال ونطاق التعرض، ثم تحقق من الإصلاح بإعادة اختبار مضبوط.", "سجل مخاطر مرتب وخطة إعادة اختبار.")
            )
        ),
        CapstoneProject(
            "linux-hardening", "تقوية خادم Linux", "Linux والأنظمة", "متقدم",
            "تقييم إعدادات خادم افتراضي ووضع خطة تقوية قابلة للتحقق.",
            "جميع الإعدادات وسجلات النظام بيانات تعليمية محاكية؛ لا تُنفذ أوامر على جهازك.",
            listOf(
                CapstoneTask("linux-1", "مراجعة صلاحيات الملفات", "ملف إعداد يحوي سر خدمة وصلاحياته تسمح لكل المستخدمين بالقراءة.", "ما المعالجة الأفضل؟", listOf("تقييد المالك والمجموعة والصلاحيات وفق الحاجة وتدوير السر إن انكشف", "إخفاء الملف باسم غير واضح", "نسخ السر إلى مجلد عام"), 0, "تغيير الاسم لا يغير صلاحيات الوصول.", "قلل الوصول إلى أقل مجموعة لازمة، وغيّر السر إذا كان قد تعرض، ثم راجع سجلات الوصول.", "خطة صلاحيات واحتواء سر مكشوف."),
                CapstoneTask("linux-2", "إدارة الخدمات", "الخادم الافتراضي يشغّل خدمة قديمة غير مستخدمة بصلاحيات مرتفعة.", "ما الخطوة الآمنة؟", listOf("تعطيل كل الخدمات دفعة واحدة", "تحديد مالك الخدمة والاعتماديات ثم إيقافها عبر تغيير معتمد", "منحها صلاحيات root دائمة"), 1, "تحقق من الاعتماديات قبل الإيقاف.", "راجع مالك الخدمة والاعتماديات والأثر، ثم نفّذ تغييراً مضبوطاً مع خطة رجوع.", "سجل خدمة ومخاطر وتغيير معتمد."),
                CapstoneTask("linux-3", "تفسير سجلات الدخول", "سجل محاكى يظهر محاولات دخول فاشلة كثيرة تليها جلسة ناجحة لحساب إداري.", "ما الاستنتاج المهني؟", listOf("اختراق مؤكد بلا حاجة لمزيد من الأدلة", "مؤشر يستحق التحقق من مصدر الجلسة وسياقها ومراجعة نشاط الحساب", "حدث طبيعي دائماً"), 1, "السجل مؤشر وليس إثباتاً منفرداً.", "اربط مصدر الاتصال والتوقيت ونمط الدخول والأوامر اللاحقة. لا تصف الحادثة مؤكدة قبل اكتمال الأدلة.", "تحليل أولي يميز المؤشر من الاستنتاج."),
                CapstoneTask("linux-4", "تطبيق أقل صلاحية", "تطبيق يحتاج قراءة مجلد بيانات واحد لكنه يعمل بحساب إداري شامل.", "ما التحسين الأفضل؟", listOf("حساب خدمة مخصص وصلاحيات محدودة على المسار المطلوب", "مشاركة حساب المدير بين الخدمات", "تعطيل تسجيل الأحداث"), 0, "قصر الهوية والصلاحيات على المهمة.", "حساب خدمة مستقل وصلاحيات دقيقة تقلل أثر اختراق التطبيق وتسهّل تتبع النشاط.", "مصفوفة حسابات خدمة وصلاحيات."),
                CapstoneTask("linux-5", "خطة تقوية نهائية", "لديك نتائج حول التصحيحات والصلاحيات والخدمات والتسجيل.", "ما الذي يجعل الخطة قابلة للتحقق؟", listOf("بنود عامة مثل اجعل النظام آمناً", "خطوات محددة ومالك وموعد ودليل تحقق وخطة رجوع", "حذف كل السجلات القديمة"), 1, "كل إجراء يحتاج معيار إغلاق.", "الخطة القابلة للتنفيذ تربط كل إجراء بمالك وموعد ومقياس تحقق وخطة رجوع، مع حفظ السجلات.", "خطة تقوية مرحلية ومعايير قبول.")
            )
        ),
        CapstoneProject(
            "api-security", "تقييم أمن API", "أمن التطبيقات وواجهات API", "متقدم",
            "مراجعة واجهة API افتراضية من حيث التفويض والتحقق وإدارة الرموز ومعدلات الطلب.",
            "طلبات وبيانات JSON محاكية فقط؛ لا تتصل بواجهات عامة أو حقيقية.",
            listOf(
                CapstoneTask("api-1", "المصادقة والتفويض", "API يتحقق من صحة JWT لكنه لا يتحقق من صلاحية المستخدم على مورد الطلب.", "ما الخلل؟", listOf("خلل تفويض رغم نجاح المصادقة", "مشكلة DNS", "انتهاء صلاحية TLS"), 0, "إثبات الهوية لا يساوي السماح بالعملية.", "المصادقة تثبت هوية العميل، أما التفويض فيحدد ما يحق له فعله على المورد المحدد.", "جدول صلاحيات لكل دور ومورد."),
                CapstoneTask("api-2", "التحقق من مخطط البيانات", "نقطة نهاية تقبل حقولاً غير معروفة وتخزنها دون قيود.", "ما الضابط المناسب؟", listOf("مخطط إدخال صارم والتحقق من النوع والطول والقيم المسموحة", "قبول كل شيء ثم تجاهله", "إخفاء وثائق API"), 0, "تحقق من بنية البيانات قبل استخدامها.", "استخدم schema validation وقوائم حقول مسموحة وحدوداً للأحجام، ثم ارفض المدخلات غير المطابقة.", "مخطط طلب واستجابات رفض متوقعة."),
                CapstoneTask("api-3", "حماية الرموز", "تطبيق عميل يحفظ access token في سجل نصي قابل للمشاركة.", "ما التصحيح؟", listOf("تخزين آمن مناسب للمنصة وتدوير/إبطال الرمز عند التسرب", "إطالة الرمز", "إضافة الرمز إلى URL"), 0, "عامل الرمز ككلمة مرور مؤقتة.", "لا تضع الرموز في السجلات أو عناوين URL. استخدم تخزيناً آمناً، ومدة قصيرة، وآلية إبطال وتدوير.", "سياسة تخزين وتدوير الرموز."),
                CapstoneTask("api-4", "الحد من الإساءة", "نقطة نهاية تسجيل الدخول لا تضع حدوداً للطلبات أو مراقبة لمحاولات الإساءة.", "ما التصميم المناسب؟", listOf("Rate limiting متدرج ومراقبة وتنبيهات دون كشف بيانات حساسة", "حظر كل المستخدمين", "إزالة المصادقة"), 0, "وازن بين منع الإساءة وعدم تعطيل المستخدمين الشرعيين.", "استخدم حدوداً مناسبة للسياق، ومراقبة، ورسائل عامة لا تكشف وجود الحساب أو تفاصيل حساسة.", "سياسة حدود وتنبيه وقياس أثر."),
                CapstoneTask("api-5", "توثيق عقد API", "المطورون يختلفون حول رموز الحالة وبنية الأخطاء.", "ما المخرج المهني؟", listOf("عقد API موثق يتضمن المخططات والحالات والصلاحيات والأمثلة", "رسالة شفوية", "نسخ بيانات الإنتاج إلى الاختبار"), 0, "العقد يوضح السلوك المتوقع للمستهلك والخادم.", "وثق المسارات والطرق والمخططات والمصادقة والتفويض ورموز الحالة وحدود الطلب وأمثلة آمنة.", "وثيقة عقد API ومجموعة اختبارات قبول.")
            )
        ),
        CapstoneProject(
            "incident-response", "الاستجابة لحادث أمني", "الاستجابة للحوادث وSOC", "احترافي",
            "إدارة حادث افتراضي من الفرز الأولي حتى التقرير والدروس المستفادة.",
            "كل المؤشرات والأحداث مختلقة للتدريب. لا تتضمن تشغيل برمجيات ضارة أو استهداف أنظمة.",
            listOf(
                CapstoneTask("ir-1", "فرز التنبيه", "نظام SIEM افتراضي يطلق تنبيهاً عن تسجيل دخول غير معتاد لحساب حساس.", "ما أول قرار؟", listOf("إغلاق التنبيه تلقائياً", "التحقق من صحة التنبيه وربطه بالسياق والأصول والهوية", "إعلان اختراق شامل"), 1, "ابدأ بتأكيد السياق والبيانات.", "الفرز يقيّم المصداقية والأثر والأصل والحساب قبل تصعيد الحادث أو إغلاقه.", "مذكرة فرز توضح الوقائع والاحتمالات."),
                CapstoneTask("ir-2", "حفظ الأدلة", "هناك سجلات قد تُستبدل تلقائياً بعد فترة قصيرة.", "ما الأولوية؟", listOf("حفظ نسخة موثقة مع التوقيت وسلسلة الحيازة", "تعديل السجلات لتسهيل القراءة", "مشاركة السجلات في محادثة عامة"), 0, "سلامة الدليل وتوثيق من تعامل معه أمران أساسيان.", "احفظ الأدلة بطريقة موثقة مع مصدرها وتوقيتها وبصمتها ومن تعامل معها، وقلل الوصول غير الضروري.", "سجل أدلة وسلسلة حيازة."),
                CapstoneTask("ir-3", "الاحتواء", "تؤكد الأدلة الافتراضية أن حساباً تعرض للاستيلاء.", "ما الإجراء المتوازن؟", listOf("إبطال الجلسات والرموز المتأثرة وتقييد الحساب وفق خطة الاستجابة", "حذف الحسابات كلها", "تجاهل النشاط حتى نهاية اليوم"), 0, "احتوِ الحساب المتأثر مع الحفاظ على الأدلة.", "أبطل الجلسات والرموز، وقيّد الحساب المتأثر، واحفظ الأدلة ونسق مع مالك الخدمة.", "خطة احتواء للحساب والرموز."),
                CapstoneTask("ir-4", "تحديد النطاق", "توجد سجلات دخول مرتبطة بخدمات متعددة خلال فترة زمنية محددة.", "كيف تحدد النطاق؟", listOf("تتبع الهوية والأصول والتوقيت والعلاقات بين الأحداث", "افتراض أن كل الشبكة مخترقة", "الاعتماد على حدث واحد فقط"), 0, "اربط الأحداث ضمن خط زمني.", "حدد النطاق عبر ربط الأحداث زمنياً وبالهويات والأصول والأنشطة ذات الصلة، وميز المؤكد من المحتمل.", "خط زمني ونطاق متأثر موثق."),
                CapstoneTask("ir-5", "إغلاق الحادث", "تم الاحتواء والتعافي، ويطلب المدير تقريراً نهائياً.", "ما التقرير الأفضل؟", listOf("ملخص وأثر وتسلسل وأدلة وإجراءات وثغرات متبقية ودروس مستفادة", "قائمة أسماء الموظفين", "حذف كل التنبيهات"), 0, "التقرير يجب أن يدعم القرار والتحسين.", "التقرير النهائي يوضح الأثر والسبب الجذري بقدر ما تسمح الأدلة والإجراءات وفعالية الاحتواء وما يجب تحسينه.", "تقرير حادث وخطة تحسين.")
            )
        ),
        CapstoneProject(
            "cloud-iam", "مراجعة IAM والسحابة", "أمن السحابة والهوية", "احترافي",
            "تقييم أدوار وهوية سحابية افتراضية وتقديم تحسينات أقل صلاحية.",
            "بيانات أدوار وسياسات محاكية؛ لا يتصل المشروع بحسابات سحابية فعلية.",
            listOf(
                CapstoneTask("cloud-1", "تطبيق أقل صلاحية", "دور خدمة افتراضي يمتلك صلاحية إدارة جميع الموارد رغم حاجته لقراءة حاوية واحدة.", "ما التعديل الصحيح؟", listOf("تضييق الدور إلى قراءة المورد المحدد والعمليات الضرورية", "منح صلاحيات مالك الحساب", "مشاركة مفتاح المدير"), 0, "ابدأ من المهمة المطلوبة لا من الدور الواسع.", "صمم سياسة بأقل مجموعة إجراءات وموارد لازمة، واختبرها قبل اعتمادها.", "سياسة IAM ضيقة مع حالات تحقق."),
                CapstoneTask("cloud-2", "إدارة الأسرار", "مفتاح وصول طويل الأجل موجود داخل مستودع شيفرة افتراضي.", "ما الإجراء؟", listOf("إزالة المفتاح من الشيفرة وتدويره وتخزينه في مدير أسرار", "تغيير اسم الملف", "إخفاء المستودع فقط"), 0, "اعتبر المفتاح مكشوفاً حتى يثبت العكس.", "أبطل المفتاح ودوّره، واستخدم مدير أسرار، وافحص السجلات والمستودع عن نسخ أخرى.", "خطة تدوير سر وإثبات إزالة الاعتماد."),
                CapstoneTask("cloud-3", "مراجعة المصادقة متعددة العوامل", "حساب إداري حساس لا يتطلب MFA.", "ما التوصية؟", listOf("فرض MFA مقاوم للتصيد للحسابات الحساسة مع آلية استرداد آمنة", "تعطيل كلمات المرور لكل الحسابات فوراً دون خطة", "إرسال رمز MFA عبر البريد العام"), 0, "الحسابات ذات الامتياز العالي تحتاج حماية أقوى.", "فرض MFA مناسب ومقاوم للتصيد للحسابات الحساسة، مع حماية مسارات الاسترداد والحسابات الطارئة.", "خطة MFA للحسابات ذات الامتياز."),
                CapstoneTask("cloud-4", "تفعيل السجلات", "حساب تخزين افتراضي لا يسجل تغييرات السياسات أو عمليات الوصول الحساسة.", "ما الذي يجب تفعيله؟", listOf("سجلات تدقيق مركزية مع احتفاظ وحماية من العبث وتنبيهات", "إيقاف التسجيل لتقليل التكلفة", "حفظ السجلات على نفس الحساب دون حماية"), 0, "يجب حماية السجل من العبث والحذف.", "اجمع سجلات التدقيق مركزياً، وحدد الاحتفاظ، وقيد الوصول، ونبّه عن التغييرات الحساسة.", "تصميم تسجيل وتنبيه واحتفاظ."),
                CapstoneTask("cloud-5", "تقرير مراجعة IAM", "لديك نتائج عن أدوار واسعة وأسرار ومصادقة وتسجيل.", "ما المخرج النهائي؟", listOf("قائمة صلاحيات فقط بلا سياق", "سجل مخاطر وإجراءات ومالكين ومواعيد واختبارات تحقق", "لقطة شاشة واحدة"), 1, "اجعل الإصلاح قابلاً للقياس والمتابعة.", "اربط كل فجوة بخطر وإجراء ومالك وموعد واختبار قبول، ثم أعد تقييم الصلاحيات دورياً.", "تقرير مراجعة IAM وخطة معالجة.")
            )
        )
    )

    fun hasValidStructure(): Boolean {
        val projectIds = projects.map { it.id }
        val taskIds = projects.flatMap { project -> project.tasks.map { it.id } }
        return projectIds.size == projectIds.toSet().size &&
            taskIds.size == taskIds.toSet().size &&
            projects.all { project ->
                project.tasks.size == 5 && project.tasks.all { task ->
                    task.choices.size >= 2 && task.correctIndex in task.choices.indices &&
                        task.title.isNotBlank() && task.question.isNotBlank() && task.explanation.isNotBlank()
                }
            }
    }
}

@Composable
fun CapstoneProjectsScreen(context: Context, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_capstones", Context.MODE_PRIVATE) }
    val completed = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("completed_task_ids", emptySet()) ?: emptySet())
        }
    }
    var score by remember { mutableIntStateOf(prefs.getInt("score", 0)) }
    var selectedProjectId by remember { mutableStateOf(CapstoneCatalog.projects.first().id) }
    var taskIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    var exportMessage by remember { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val markdown = CapstonePortfolioStore.exportMarkdown(context)
                        context.contentResolver.openOutputStream(uri)?.use { output ->
                            output.write(markdown.toByteArray(Charsets.UTF_8))
                            output.flush()
                        } ?: error("تعذر فتح ملف التصدير")
                    }
                }
                exportMessage = if (result.isSuccess) "تم تصدير ملف الإنجاز." else "تعذر التصدير: ${result.exceptionOrNull()?.message ?: "خطأ غير معروف"}"
            }
        }
    }

    val project = CapstoneCatalog.projects.firstOrNull { it.id == selectedProjectId } ?: CapstoneCatalog.projects.first()
    val task = project.tasks[taskIndex]
    val savedPortfolio = remember(task.id) { CapstonePortfolioStore.load(context, task.id) }
    var portfolioResponse by remember(task.id) { mutableStateOf(savedPortfolio.response) }
    var portfolioCriteria by remember(task.id) { mutableStateOf(savedPortfolio.checkedCriteria) }
    var portfolioSaved by remember(task.id) { mutableStateOf(savedPortfolio.updatedAtMillis > 0L) }
    val portfolioReady = CapstonePortfolioRules.isReadyForReview(
        CapstonePortfolioEntry(task.id, portfolioResponse, portfolioCriteria, savedPortfolio.updatedAtMillis)
    )
    val totalTasks = CapstoneCatalog.projects.sumOf { it.tasks.size }
    val completedCount = completed.size.coerceAtMost(totalTasks)
    val progress = completedCount.toFloat() / totalTasks.toFloat()
    val projectCompleted = project.tasks.all { it.id in completed }

    LaunchedEffect(project.id, task.id) {
        selectedAnswer = if (task.id in completed) task.correctIndex else -1
        submitted = task.id in completed
        showHint = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("المشاريع الختامية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("اختبارات تطبيقية محاكية تقيس قدرتك على التحليل واتخاذ القرار وكتابة مخرجات مهنية. لا تنفذ فحوصاً على أهداف حقيقية.")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { exportLauncher.launch("CyberArabic-Capstone-Portfolio.md") }) { Text("تصدير ملف الإنجاز") }
            Text("مخرجاتك محفوظة محلياً", style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterVertically))
        }
        if (exportMessage.isNotBlank()) Text(exportMessage, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("تقدمك الإجمالي", fontWeight = FontWeight.Bold)
                    Text("$completedCount / $totalTasks")
                }
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text("النقاط: $score  •  المشاريع المكتملة: ${CapstoneCatalog.projects.count { p -> p.tasks.all { it.id in completed } }} / ${CapstoneCatalog.projects.size}")
                Text("يُحفظ تقدمك محلياً على هذا الجهاز.", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("اختر مشروعاً", fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CapstoneCatalog.projects.forEach { item ->
                FilterChip(
                    selected = selectedProjectId == item.id,
                    onClick = { selectedProjectId = item.id; taskIndex = 0 },
                    label = { Text(if (item.tasks.all { it.id in completed }) "✓ ${item.title}" else item.title) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(project.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                    AssistChip(onClick = {}, label = { Text(project.level) })
                }
                Text(project.domain, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(6.dp))
                Text(project.objective)
                Spacer(Modifier.height(6.dp))
                Text("نطاق العمل", fontWeight = FontWeight.Bold)
                Text(project.scope)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("المهمة ${taskIndex + 1} من ${project.tasks.size}", fontWeight = FontWeight.Bold)
                    Text("${project.tasks.count { it.id in completed }} / ${project.tasks.size} مكتملة")
                }
                LinearProgressIndicator(
                    progress = { project.tasks.count { it.id in completed }.toFloat() / project.tasks.size.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text(task.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(task.scenario)
                Spacer(Modifier.height(8.dp))
                Text(task.question, fontWeight = FontWeight.Bold)
                task.choices.forEachIndexed { index, choice ->
                    OutlinedButton(
                        onClick = { selectedAnswer = index },
                        enabled = !submitted,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedAnswer == index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        )
                    ) { Text("${index + 1}. $choice", modifier = Modifier.fillMaxWidth()) }
                }
                if (!submitted) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showHint = !showHint }) { Text(if (showHint) "إخفاء التلميح" else "تلميح") }
                        Button(
                            onClick = {
                                if (selectedAnswer >= 0) {
                                    submitted = true
                                    if (selectedAnswer == task.correctIndex && task.id !in completed) {
                                        completed.add(task.id)
                                        score += 10
                                        prefs.edit()
                                            .putStringSet("completed_task_ids", completed.toSet())
                                            .putInt("score", score)
                                            .apply()
                                    }
                                }
                            },
                            enabled = selectedAnswer >= 0
                        ) { Text("تحقق") }
                    }
                    if (showHint) Text("تلميح: ${task.hint}", color = MaterialTheme.colorScheme.tertiary)
                } else {
                    val correct = selectedAnswer == task.correctIndex
                    Text(
                        if (correct) "إجابة صحيحة" else "إجابة غير صحيحة",
                        color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                    Text("التفسير: ${task.explanation}")
                    if (correct) {
                        Text("المخرج المطلوب: ${task.deliverable}")
                        Spacer(Modifier.height(8.dp))
                        Text("ملف إنجاز المهمة", fontWeight = FontWeight.Bold)
                        Text("اكتب مخرجك الفعلي، مثل ملخص تحليل أو خطة معالجة أو سجل أدلة. هذه المساحة لا تُقيّم آلياً.")
                        Text("تنبيه خصوصية: لا تكتب كلمات مرور أو مفاتيح أو بيانات حقيقية حساسة. التخزين داخل مساحة التطبيق الخاصة محلياً، لكنه ليس خزنة مشفرة مستقلة؛ وملف Markdown المُصدّر نص عادي.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        OutlinedTextField(
                            value = portfolioResponse,
                            onValueChange = { portfolioResponse = it.take(12000); portfolioSaved = false },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4,
                            maxLines = 8,
                            label = { Text("مخرجك أو ملاحظاتك") }
                        )
                        Text("مراجعة ذاتية للمخرج", fontWeight = FontWeight.Bold)
                        CapstonePortfolioRules.criteria.forEach { criterion ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(
                                    checked = criterion in portfolioCriteria,
                                    onCheckedChange = { checked ->
                                        portfolioCriteria = if (checked) portfolioCriteria + criterion else portfolioCriteria - criterion
                                        portfolioSaved = false
                                    }
                                )
                                Text(criterion)
                            }
                        }
                        Button(
                            onClick = {
                                CapstonePortfolioStore.save(context, task.id, portfolioResponse, portfolioCriteria)
                                portfolioSaved = true
                            },
                            enabled = portfolioResponse.trim().isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("حفظ مخرج المهمة") }
                        if (portfolioSaved) Text("تم حفظ المخرج محلياً.", color = MaterialTheme.colorScheme.primary)
                        if (portfolioReady) Text("اكتملت عناصر المراجعة الذاتية الأربعة.", color = MaterialTheme.colorScheme.primary)
                        if (projectCompleted) Text("اكتمل المشروع. راجع مخرجاتك وتأكد من إمكانية شرح قراراتك.")
                    } else {
                        OutlinedButton(onClick = { submitted = false; selectedAnswer = -1; showHint = false }) { Text("أعد المحاولة") }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(onClick = { taskIndex = (taskIndex - 1).coerceAtLeast(0) }, enabled = taskIndex > 0) { Text("السابق") }
                    Button(
                        onClick = { taskIndex = (taskIndex + 1).coerceAtMost(project.tasks.lastIndex) },
                        enabled = taskIndex < project.tasks.lastIndex && task.id in completed
                    ) { Text("المهمة التالية") }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("معيار الاجتياز", fontWeight = FontWeight.Bold)
        Text("كل مهمة صحيحة تمنح 10 نقاط. إكمال المشروع يتطلب اجتياز المهام الخمس. هذا تقييم تعليمي محاكى وليس اعتماداً مهنياً أو إثبات خبرة ميدانية.")
        TextButton(onClick = {
            completed.clear()
            score = 0
            prefs.edit().remove("completed_task_ids").putInt("score", 0).apply()
            taskIndex = 0
            selectedAnswer = -1
            submitted = false
            showHint = false
        }) { Text("إعادة ضبط نتائج الاختبارات (لا يحذف ملف الإنجاز)") }
    }
}
