package com.cyberarabic.app

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal data class ScenarioChallenge(
    val id: String,
    val domain: String,
    val level: String,
    val title: String,
    val scenario: String,
    val question: String,
    val choices: List<String>,
    val correctIndex: Int,
    val hints: List<String>,
    val explanation: String,
    val practicalTask: String
)

internal object ScenarioTrainingCatalog {
    val domains = listOf("الشبكات والواي فاي", "أمن الويب", "Linux وأدوات الأمن", "أمن تطبيقات الهاتف")
    val levels = listOf("مبتدئ", "متوسط", "متقدم", "احترافي")

    val challenges = listOf(
        ScenarioChallenge("wifi-s1", domains[0], levels[0], "خريطة اتصالك المنزلي",
            "أنت متصل براوتر منزلي تملكه، وتريد فهم طريق خروج جهازك إلى الإنترنت.",
            "ما المعلومة التي تحدد الجهاز الذي يمرر حركة جهازك إلى الشبكات الأخرى؟",
            listOf("عنوان البوابة الافتراضية", "عنوان MAC لسماعة Bluetooth", "رقم منفذ HTTPS", "اسم شبكة Wi-Fi فقط"), 0,
            listOf("ابحث عن خانة Gateway أو Router في تفاصيل اتصال Wi-Fi.", "البوابة الافتراضية هي نقطة الخروج من الشبكة المحلية؛ وليست خادم DNS.", "ابحث في تفاصيل الشبكة عن Gateway أو Router، ثم قارن العنوان بعنوان IP الخاص بجهازك."),
            "البوابة الافتراضية هي عنوان واجهة الراوتر التي يرسل إليها جهازك الحزم خارج الشبكة المحلية. عنوان DNS يؤدي وظيفة مختلفة هي ترجمة أسماء النطاقات.",
            "افتح تفاصيل شبكة تملكها وسجّل عنوان IP والبوابة وDNS في ملاحظات خاصة، ولا تشارك بيانات الدخول."),
        ScenarioChallenge("wifi-s2", domains[0], levels[1], "تقوية إعدادات الراوتر",
            "راوتر منزلي تملكه يستخدم WPA2-AES وكلمة مرور قوية، لكن ميزة WPS مفعّلة ولا تحتاجها.",
            "ما التحسين الدفاعي الأنسب؟",
            listOf("تعطيل WPS غير الضروري وتحديث البرنامج الثابت", "إخفاء اسم الشبكة واعتباره كافياً", "إلغاء التشفير لتسريع الاتصال", "تقصير كلمة المرور"), 0,
            listOf("فكر في ميزة اقتران قديمة تزيد سطح الهجوم دون فائدة لك.", "WPS يسهل الاقتران لكنه قد يضيف سطح هجوم لا تحتاجه.", "عطّل WPS، ثم تحقق من تحديث البرنامج الثابت واستخدام WPA2-AES أو WPA3."),
            "تعطيل WPS عند عدم الحاجة، وتحديث الراوتر، واستخدام WPA2-AES أو WPA3 وكلمة مرور فريدة خطوات أفضل. إخفاء SSID ليس بديلاً عن التشفير.",
            "راجع صفحة إعدادات الأمان في راوتر تملكه، ولا تغيّر إعداداً لا تفهم أثره."),
        ScenarioChallenge("wifi-s3", domains[0], levels[2], "تشخيص تداخل القنوات",
            "الإنترنت الخارجي مستقر لكن اتصال Wi-Fi يتباطأ في غرفة معينة. تظهر شبكات كثيرة على القناة نفسها.",
            "ما أول إجراء تشخيصي منطقي؟",
            listOf("قياس RSSI والازدحام وعرض القناة قبل التغيير", "تعطيل التشفير", "إعادة ضبط المصنع فوراً", "إرسال deauthentication للشبكات المجاورة"), 0,
            listOf("افصل بين ضعف الإشارة والتداخل ومشكلة مزود الإنترنت.", "وجود شبكات كثيرة على القناة نفسها قد يسبب تنافساً لاسلكياً.", "قِس RSSI والازدحام وعرض القناة في نفس المكان والوقت قبل تغيير الإعدادات."),
            "قياس قوة الإشارة والازدحام وعرض القناة في المكان والوقت نفسيهما يساعد على تحديد السبب قبل تغيير القناة أو موضع الراوتر. لا تؤثر على شبكات الآخرين.",
            "قارن الإشارة في مكانين وبوقتين مختلفين وسجّل القناة وعرضها وقوة RSSI."),
        ScenarioChallenge("wifi-s4", domains[0], levels[3], "تصميم شبكة منزلية مقسّمة",
            "تدير شبكة فيها أجهزة شخصية وأجهزة IoT وزوار، وتريد الحد من انتقال المخاطر بين الفئات.",
            "ما التصميم الأقوى؟",
            listOf("شبكة ضيوف أو VLAN منفصلة مع قواعد تمنع الوصول غير الضروري", "شبكة واحدة بصلاحية كاملة للجميع", "إخفاء SSID فقط", "إيقاف جدار الحماية"), 0,
            listOf("ابحث عن مبدأ العزل وتقليل الثقة بين فئات الأجهزة.", "العزل يقلل قدرة جهاز مخترق على الوصول إلى بقية الأجهزة.", "استخدم شبكة ضيوف أو VLAN مع قواعد جدار ناري تمنع الاتصالات غير الضرورية بين القطاعات."),
            "تقسيم الشبكة مع قواعد جدار ناري محددة يقلل الحركة الجانبية. التقسيم وحده لا يكفي دون ضبط قواعد المرور والتحقق من العزل.",
            "ارسم مخططاً لشبكتك وحدد الاتصالات الضرورية فقط بين الأجهزة والقطاعات."),
        ScenarioChallenge("web-s1", domains[1], levels[0], "قراءة طلب HTTP",
            "تفتح موقعاً تجريبياً وتريد معرفة ما يرسله المتصفح إلى الخادم.",
            "أي جزء يحدد المورد والطريقة المطلوبة في بداية طلب HTTP؟",
            listOf("طريقة الطلب والمسار في Request Line", "عنوان MAC فقط", "كلمة مرور Wi-Fi", "رقم IMEI"), 0,
            listOf("ابحث عن سطر يبدأ عادةً بـ GET أو POST.", "Request Line يبدأ عادة بالطريقة ثم المسار وإصدار HTTP.", "ابحث عن GET أو POST متبوعاً بمسار مثل /login ثم إصدار البروتوكول."),
            "سطر الطلب يحتوي طريقة HTTP والمسار وإصدار البروتوكول، ثم تأتي الترويسات وربما جسم الطلب. الخادم يعيد رمز حالة وترويسات ومحتوى.",
            "افتح أدوات المطور في المتصفح على موقع تجريبي واقرأ طلباً عادياً دون تعديل بيانات."),
        ScenarioChallenge("web-s2", domains[1], levels[1], "حماية Cookies",
            "في تطبيق تملكه، لاحظت أن Cookie الجلسة لا تحتوي خصائص Secure وHttpOnly وSameSite.",
            "ما التحسين الصحيح؟",
            listOf("ضبط Secure وHttpOnly وSameSite بما يناسب تدفق التطبيق", "وضع كلمة المرور في URL", "إزالة المصادقة", "جعل Cookie متاحة لكل النطاقات"), 0,
            listOf("فكر في حماية النقل ومنع JavaScript من قراءة Cookie وتقليل إرسالها عبر المواقع.", "كل خاصية من خصائص Cookie تعالج خطراً مختلفاً.", "Secure يحصر الإرسال في HTTPS، وHttpOnly يمنع JavaScript من قراءتها، وSameSite يحد من بعض طلبات المواقع الأخرى."),
            "Secure يقصر الإرسال على HTTPS، وHttpOnly يمنع وصول JavaScript إليها، وSameSite يحد من بعض سيناريوهات CSRF. اختر السياسة وفق حاجة التطبيق.",
            "افحص خصائص Cookies في تطبيق محلي تملكه وسجل أي خاصية ناقصة."),
        ScenarioChallenge("web-s3", domains[1], levels[2], "إصلاح SQL Injection",
            "في مراجعة كود تطبيقك، وجدت أن مدخل المستخدم يدمج مباشرة داخل نص استعلام SQL.",
            "ما الإصلاح الجذري؟",
            listOf("استخدام Parameterized Queries", "إخفاء رسالة الخطأ فقط", "إضافة مسافة قبل المدخل", "تغيير اسم الجدول"), 0,
            listOf("المشكلة أن البيانات أصبحت جزءاً من بنية الاستعلام.", "لا تجعل مدخل المستخدم يغيّر بنية جملة SQL.", "استخدم placeholders واربط القيم كمعاملات منفصلة بدلاً من دمج النصوص."),
            "الاستعلامات المعلّمة تفصل البيانات عن بنية SQL، وهي الدفاع الأساسي. أضف التحقق من المدخلات وقلل صلاحيات حساب قاعدة البيانات كدفاعات مساندة.",
            "حوّل استعلاماً في مشروع محلي إلى استعلام معلّم، ثم أضف اختباراً يثبت أن المدخل يعامل كبيانات."),
        ScenarioChallenge("web-s4", domains[1], levels[3], "تخطيط اختبار ويب مصرح",
            "لديك تصريح مكتوب لاختبار نسخة staging من تطبيقك مع نطاق ووقت وحدود لمعدل الطلبات.",
            "ما الذي يجب تثبيته قبل تشغيل ماسح نشط؟",
            listOf("النطاق والأصول والوقت ومعدل الطلبات وجهة الاتصال وخطة الإيقاف", "فحص كل نطاقات المؤسسة", "بدء الاختبار بأعلى شدة", "اختبار قاعدة بيانات الإنتاج مباشرة"), 0,
            listOf("التصريح لا يعني أن كل أصل أو نشاط مسموح تلقائياً.", "التصريح يحدد حدود الاختبار ولا يبيح أصولاً أخرى.", "وثّق النطاق والاستثناءات والوقت ومعدل الطلبات وجهة الاتصال وخطة الإيقاف قبل الفحص."),
            "يجب توثيق Rules of Engagement: النطاق، الأصول المستثناة، الوقت، المعدل، حسابات الاختبار، جهة الاتصال، النسخ الاحتياطية وخطة الإيقاف.",
            "اكتب قواعد اختبار مختصرة لمختبر staging وهمي مع حدود واضحة ومؤشرات توقف."),
        ScenarioChallenge("linux-s1", domains[2], levels[0], "أول أوامر الطرفية",
            "فتحت Termux وتريد معرفة المجلد الذي تعمل داخله قبل تنفيذ أي أمر آخر.",
            "أي أمر يعرض مسار مجلد العمل الحالي؟",
            listOf("pwd", "whoami", "uname", "clear"), 0,
            listOf("اسم الأمر اختصار لعبارة Print Working Directory.", "الأمر لا يغير الملفات؛ يعرض فقط مكانك الحالي.", "نفّذ pwd ثم قارن المسار بالمجلد الذي تتوقع العمل داخله."),
            "pwd يعرض المسار الحالي. whoami يعرض اسم المستخدم، وuname يعرض معلومات النواة، وclear يمسح عرض الشاشة فقط.",
            "استخدم pwd في بيئتك واقرأ المسار قبل الانتقال إلى أي مجلد."),
        ScenarioChallenge("linux-s2", domains[2], levels[1], "قراءة الصلاحيات",
            "تحتاج قراءة ملف داخل مجلدك، لكن شرحاً عشوائياً يطلب منك تشغيل الطرفية بصلاحيات root.",
            "ما القرار المهني؟",
            listOf("فهم سبب الصلاحية واستخدام أقل صلاحية لازمة", "تشغيل كل الأوامر كـ root", "منح صلاحيات دائمة لكل التطبيقات", "تعطيل وسائل الحماية"), 0,
            listOf("فكر في مقدار الضرر الممكن إذا كان الأمر خاطئاً.", "صلاحية root توسع أثر أي خطأ في الأمر.", "ابدأ بصلاحيات المستخدم العادي، ولا ترفعها إلا عند وجود حاجة محددة ومفهومة."),
            "مبدأ أقل الصلاحيات يقلل أثر الخطأ أو الاختراق. لا تستخدم root لمجرد أن دليلاً ما طلب ذلك؛ تحقق من الحاجة الفعلية.",
            "افحص أذونات ملف تجريبي باستخدام ls -l واشرح المالك والمجموعة وبتات القراءة والكتابة والتنفيذ."),
        ScenarioChallenge("linux-s3", domains[2], levels[2], "تحليل سجل أمني",
            "سجل خادم تملكه يعرض محاولات دخول فاشلة متكررة، لكن لا يوجد دليل على نجاح تسجيل الدخول.",
            "كيف تكتب استنتاجاً دقيقاً؟",
            listOf("محاولات فاشلة تحتاج ربطاً زمنياً ومراجعة أحداث أخرى", "تم اختراق الخادم بالتأكيد", "احذف السجل", "انشر السجل كاملاً"), 0,
            listOf("ميّز بين المحاولة والدليل على نجاحها.", "محاولات الدخول الفاشلة لا تثبت نجاح الدخول.", "اربطها بأحداث نجاح المصادقة والجلسات وعناوين المصدر والتوقيت قبل صياغة الاستنتاج."),
            "السجل دليل على حدث محدد لا أكثر. اربط التوقيت والمصدر والنتيجة مع سجلات المصادقة والجلسات الأخرى، واحمِ السجلات من العبث.",
            "أنشئ خطاً زمنياً من سجل تجريبي مع إخفاء أي بيانات شخصية."),
        ScenarioChallenge("linux-s4", domains[2], levels[3], "خط أساس لتقوية خادم",
            "تجهز خادماً داخلياً قبل الإطلاق وتريد تقليل سطح الهجوم.",
            "أي خطة متكاملة هي الأفضل؟",
            listOf("تحديث النظام وإزالة الخدمات غير اللازمة وتقييد الجدار الناري ومراقبة السجلات والنسخ الاحتياطي", "فتح كل المنافذ", "استخدام كلمة مرور واحدة للجميع", "إيقاف التحديثات"), 0,
            listOf("اجمع بين تقليل الخدمات والتحكم بالوصول والاستعادة.", "التقوية ليست إعداداً واحداً؛ هي طبقات متكاملة.", "راجع التحديثات والخدمات المفتوحة والصلاحيات والجدار الناري والسجلات والنسخ الاحتياطية."),
            "خط الأساس يشمل التحديثات، أقل الصلاحيات، إزالة الخدمات غير الضرورية، قواعد جدار ناري محددة، مصادقة قوية، نسخاً احتياطية ومراقبة.",
            "أنشئ قائمة تحقق Hardening لخادم افتراضي، وصنّف كل بند إلى وصول أو تحديث أو مراقبة أو استعادة."),
        ScenarioChallenge("mobile-s1", domains[3], levels[0], "مراجعة أذونات Android",
            "تطبيق مصباح يطلب الوصول إلى جهات الاتصال والميكروفون والموقع.",
            "ما التصرف الأكثر أماناً؟",
            listOf("رفض الأذونات غير المرتبطة بوظيفة المصباح", "الموافقة على كل شيء", "تعطيل قفل الشاشة", "منح صلاحيات دائمة"), 0,
            listOf("اسأل: هل تحتاج وظيفة المصباح فعلاً إلى هذه البيانات؟", "اطلب من التطبيق فقط ما يحتاجه لتنفيذ وظيفته.", "إذا لم تكن جهات الاتصال أو الميكروفون أو الموقع جزءاً من وظيفة المصباح، فارفض الأذونات."),
            "يجب أن يطلب التطبيق أقل قدر من الصلاحيات اللازمة. ارفض غير الضروري وراجع الأذونات لاحقاً من إعدادات النظام.",
            "راجع أذونات تطبيق مثبت وحدد الأذونات التي لا تتناسب مع وظيفته."),
        ScenarioChallenge("mobile-s2", domains[3], levels[1], "حماية مفاتيح API",
            "اكتشفت مفتاح API ثابتاً داخل APK منشور لتطبيق تملكه.",
            "ما الاستجابة الصحيحة؟",
            listOf("إلغاء المفتاح وتدويره ونقل السر إلى خادم موثوق", "تغيير اسم المتغير فقط", "ترميز المفتاح بـ Base64", "اعتباره آمناً لأنه داخل APK"), 0,
            listOf("ملف APK يمكن فحصه واستخراج النصوص منه.", "أي قيمة ثابتة داخل APK يمكن استخراجها من التطبيق المنشور.", "ألغِ المفتاح المكشوف ودوّره، وانقل السر إلى خادم موثوق يفرض الصلاحيات وحدود الاستخدام."),
            "لا يمكن اعتبار الأسرار داخل تطبيق العميل سرية. ألغِ المفتاح المكشوف ودوّره، واجعل العمليات الحساسة تمر عبر خادم يطبق الصلاحيات والحدود.",
            "افحص مشروعاً تجريبياً بحثاً عن أسرار وهمية، ولا تضع مفاتيح حقيقية في المستودع."),
        ScenarioChallenge("mobile-s3", domains[3], levels[2], "مراجعة اتصال TLS",
            "تطبيق Android تجريبي يقبل كل شهادات TLS لتجاوز مشكلة اختبار قديمة.",
            "ما الذي يجب فعله قبل الإصدار؟",
            listOf("إزالة التجاوز والتحقق من سلسلة الشهادة واسم المضيف", "الإبقاء على Trust All", "تعطيل TLS", "تضمين كلمة المرور داخل التطبيق"), 0,
            listOf("قبول أي شهادة يلغي التحقق من هوية الخادم.", "قبول كل الشهادات يجعل الاتصال عرضة لانتحال هوية الخادم.", "أزل Trust All وتحقق من سلسلة الثقة واسم المضيف باستخدام شهادات موثوقة."),
            "يجب عدم تعطيل التحقق من الشهادة أو اسم المضيف في الإنتاج. استخدم شهادات موثوقة وإعداد Network Security Config صحيحاً.",
            "راجع إعدادات Network Security Config في مشروع تجريبي وابحث عن أي إعداد يسمح بكل الشهادات."),
        ScenarioChallenge("mobile-s4", domains[3], levels[3], "تقييم خصوصية تطبيق",
            "تطبيق داخلي يحتاج المدينة فقط، لكنه يطلب الموقع الدقيق باستمرار ويحتفظ بسجل طويل.",
            "ما التوصية الأفضل؟",
            listOf("تقليل البيانات إلى المدينة وطلب الإذن عند الحاجة وتحديد مدة الاحتفاظ", "جمع الموقع الدقيق دائماً", "إرسال الموقع للتحليلات دون إفصاح", "الاحتفاظ بالسجل بلا نهاية"), 0,
            listOf("طبّق مبدأ تقليل البيانات والغرض المحدد.", "ابدأ بالغرض: ما أقل دقة ومقدار بيانات يحقق الوظيفة؟", "استخدم المدينة بدلاً من الإحداثيات الدقيقة إن كانت كافية، وحدد مدة احتفاظ قصيرة وشفافة."),
            "اجمع أقل قدر لازم ولأقصر مدة لازمة، واطلب الصلاحية في السياق المناسب مع شفافية وتحكم للمستخدم.",
            "اكتب مراجعة خصوصية تحدد الغرض والبيانات والمدة والبديل الأقل حساسية.")
    )

    fun forDomain(domain: String) = challenges.filter { it.domain == domain }
}

internal object ScenarioTrainingProgress {
    private const val PREFS = "cyber_arabic_settings"
    private const val KEY = "scenario_training_completed"

    fun load(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY, emptySet()) ?: emptySet()
        return raw.toSet()
    }

    fun save(context: Context, completed: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY, completed.toSet()).apply()
    }
}

@Composable
fun ScenarioTrainingScreen(context: Context, modifier: Modifier = Modifier) {
    var completed by remember { mutableStateOf(ScenarioTrainingProgress.load(context)) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var selectedChoice by remember { mutableIntStateOf(-1) }
    var hintLevel by remember { mutableIntStateOf(0) }
    var checked by remember { mutableStateOf(false) }

    val selected = ScenarioTrainingCatalog.challenges.firstOrNull { it.id == selectedId }

    fun openChallenge(id: String) {
        selectedId = id
        selectedChoice = -1
        hintLevel = 0
        checked = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        if (selected == null) {
            Text("التدريب العملي التفاعلي", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("سيناريوهات محاكاة آمنة: اختر الإجابة، اطلب تلميحاً عند الحاجة، ثم اقرأ تفسير النتيجة ونفّذ المهمة يدوياً في بيئة تملكها.")
            Spacer(Modifier.height(8.dp))
            Card {
                Column(Modifier.padding(12.dp)) {
                    Text("تقدمك: ${completed.size} من ${ScenarioTrainingCatalog.challenges.size}", fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = { completed.size.toFloat() / ScenarioTrainingCatalog.challenges.size },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("لا يجري فحص شبكة أو موقع أو جهاز تلقائياً من هذا التدريب.")
                }
            }
            Spacer(Modifier.height(12.dp))
            ScenarioTrainingCatalog.domains.forEach { domain ->
                val lessons = ScenarioTrainingCatalog.forDomain(domain)
                val count = lessons.count { it.id in completed }
                Text(domain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("$count من ${lessons.size} سيناريوهات مكتملة")
                ScenarioTrainingCatalog.levels.forEach { level ->
                    lessons.filter { it.level == level }.forEach { challenge ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(
                                Modifier.fillMaxWidth().clickable { openChallenge(challenge.id) }.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("$level • ${challenge.title}", fontWeight = FontWeight.Bold)
                                    Text(challenge.scenario, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                }
                                Text(if (challenge.id in completed) "مكتمل ✓" else "ابدأ")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        } else {
            TextButton(onClick = { selectedId = null }) { Text("رجوع إلى مسارات التدريب") }
            Text(selected.domain, style = MaterialTheme.typography.labelLarge)
            Text("${selected.level} • ${selected.title}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Card {
                Column(Modifier.padding(12.dp)) {
                    Text("السيناريو", fontWeight = FontWeight.Bold)
                    Text(selected.scenario)
                    Spacer(Modifier.height(10.dp))
                    Text(selected.question, fontWeight = FontWeight.Bold)
                    selected.choices.forEachIndexed { index, choice ->
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = !checked) { selectedChoice = index }.padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedChoice == index, onClick = { if (!checked) selectedChoice = index }, enabled = !checked)
                            Text(choice, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { if (hintLevel < selected.hints.size) hintLevel++ },
                enabled = !checked && hintLevel < selected.hints.size
            ) {
                Text(if (hintLevel == 0) "أظهر التلميح الأول" else "تلميح ${hintLevel} من ${selected.hints.size}")
            }
            if (hintLevel > 0) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        selected.hints.take(hintLevel).forEachIndexed { index, hint ->
                            Text("التلميح ${index + 1}: $hint")
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (!checked) {
                Button(onClick = {
                    checked = true
                    if (selectedChoice == selected.correctIndex && selected.id !in completed) {
                        completed = completed + selected.id
                        ScenarioTrainingProgress.save(context, completed)
                    }
                }, enabled = selectedChoice in selected.choices.indices, modifier = Modifier.fillMaxWidth()) {
                    Text("تحقق من إجابتي")
                }
            } else {
                val correct = selectedChoice == selected.correctIndex
                Card(colors = CardDefaults.cardColors(containerColor = if (correct) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(if (correct) "إجابة صحيحة" else "ليست الإجابة الصحيحة", fontWeight = FontWeight.Bold)
                        Text("الإجابة: ${selected.choices[selected.correctIndex]}")
                        Spacer(Modifier.height(6.dp))
                        Text(selected.explanation)
                        Spacer(Modifier.height(8.dp))
                        Text("مهمتك العملية", fontWeight = FontWeight.Bold)
                        Text(selected.practicalTask)
                        if (!correct) {
                            TextButton(onClick = { checked = false; selectedChoice = -1 }) { Text("حاول مرة أخرى") }
                        }
                    }
                }
                val currentIndex = ScenarioTrainingCatalog.challenges.indexOfFirst { it.id == selected.id }
                val next = ScenarioTrainingCatalog.challenges.drop(currentIndex + 1).firstOrNull { it.domain == selected.domain }
                Button(onClick = { if (next != null) openChallenge(next.id) else selectedId = null }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (next == null) "العودة إلى المسارات" else "السيناريو التالي")
                }
            }
        }
    }
}
