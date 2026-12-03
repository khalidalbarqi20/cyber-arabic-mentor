package com.cyberarabic.app

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal data class MobileSecurityChallenge(
    val id: String,
    val module: String,
    val level: String,
    val title: String,
    val scenario: String,
    val question: String,
    val choices: List<String>,
    val correctIndex: Int,
    val hint: String,
    val explanation: String
)

internal object MobileSecurityCatalog {
    val modules = listOf("Android Components وPermissions", "التخزين والأسرار والخصوصية", "الشبكة وTLS", "WebView وDeep Links", "الاختبار والإصدار الآمن")
    val levels = listOf("مبتدئ", "متوسط", "متقدم", "احترافي")
    val challenges = listOf(
        MobileSecurityChallenge("mob-1", modules[0], levels[0], "صلاحيات التطبيق", "تطبيق ملاحظات بسيط يطلب صلاحية الموقع وجهات الاتصال والميكروفون دون وظيفة تحتاجها.", "ما المبدأ الصحيح؟", listOf("طلب كل الصلاحيات لتسهيل التطوير", "تقليل الصلاحيات إلى الحد الأدنى المطلوب وطلبها عند الحاجة", "إخفاء سبب طلب الصلاحية"), 1, "اربط كل صلاحية بوظيفة محددة.", "اطلب أقل صلاحية لازمة، ووضح السبب، واطلب الصلاحيات الخطرة وقت الحاجة مع التعامل مع الرفض."),
        MobileSecurityChallenge("mob-2", modules[0], levels[1], "المكونات المصدّرة", "Activity داخلية لا تحتاجها تطبيقات أخرى لكنها معرفة exported=true.", "ما الخطر المحتمل؟", listOf("قد تصبح قابلة للاستدعاء من تطبيقات أخرى دون داعٍ", "تحسن تشفير البيانات", "تمنع تثبيت التطبيق"), 0, "راجع سطح الوصول بين التطبيقات.", "اجعل المكونات غير المخصصة للتفاعل الخارجي غير مصدّرة، واستخدم صلاحيات مناسبة للمكونات التي يجب مشاركتها."),
        MobileSecurityChallenge("mob-3", modules[0], levels[2], "حماية ContentProvider", "يوفر ContentProvider بيانات خاصة ولا يقيّد صلاحيات القراءة والكتابة.", "ما التوصية؟", listOf("تقييد الوصول وفرض صلاحيات URI المناسبة وعدم كشف بيانات أكثر من اللازم", "فتح provider لكل التطبيقات", "إرجاع قاعدة البيانات كاملة دائماً"), 0, "فكر في أقل صلاحية ونطاق البيانات.", "قيّد provider بالصلاحيات المناسبة، وامنح URI مؤقتاً عند الحاجة، وقلل البيانات المكشوفة إلى الحد الضروري."),
        MobileSecurityChallenge("mob-4", modules[0], levels[3], "Intent غير موثوق", "تستقبل Activity بيانات من Intent خارجي وتستخدمها للوصول إلى ملف محلي.", "ما الضابط؟", listOf("الثقة بكل extras", "التحقق من المصدر والنوع والنطاق والصلاحيات قبل استخدام البيانات", "تنفيذ كل URI مباشرة"), 1, "تعامل مع المدخلات الخارجية كبيانات غير موثوقة.", "تحقق من نوع البيانات وقيمها والموارد المسموحة، واستخدم URI permissions بطريقة محدودة ولا تمنح وصولاً عاماً."),
        MobileSecurityChallenge("mob-5", modules[1], levels[0], "تخزين الأسرار", "تطبيق يخزن access token داخل ملف نصي واضح.", "ما التحسين؟", listOf("استخدام تخزين محمي مناسب مثل Android Keystore لتغليف المفاتيح وحماية الأسرار", "تغيير اسم الملف", "وضع الرمز داخل قاعدة بيانات عامة"), 0, "احمِ المفاتيح ولا تضع الأسرار في ملفات مكشوفة.", "استخدم Android Keystore لحماية مفاتيح التشفير، وقلل مدة الرموز وامنع ظهورها في السجلات أو النسخ الاحتياطية غير المناسبة."),
        MobileSecurityChallenge("mob-6", modules[1], levels[1], "حماية النسخ الاحتياطي", "تطبيق يحتوي بيانات حساسة ويستخدم Android Auto Backup دون مراجعة.", "ما الذي يجب فعله؟", listOf("مراجعة قواعد النسخ والاستبعاد والتشفير والموافقة وفق تصنيف البيانات", "السماح بنسخ كل شيء افتراضياً", "تعطيل كل التحقق"), 0, "النسخ الاحتياطي قناة تخزين إضافية.", "راجع ما يدخل في نسخ النظام، واستبعد الأسرار أو البيانات التي لا ينبغي نقلها، ووثق سياسة الاستعادة."),
        MobileSecurityChallenge("mob-7", modules[1], levels[2], "منع تسرب السجلات", "التطبيق يكتب رقم هاتف ورمز جلسة إلى Logcat أثناء معالجة خطأ.", "ما المعالجة؟", listOf("حذف أو تنقيح البيانات الحساسة من السجلات وتقييد التشخيص", "إبقاء السجلات لأنها محلية دائماً", "إرسال السجلات إلى الجميع"), 0, "السجلات قد تُجمع أو تُشارك.", "لا تسجل أسراراً أو بيانات شخصية غير لازمة. استخدم رسائل تشخيص منقحة مع وصول محدود ومدة احتفاظ مناسبة."),
        MobileSecurityChallenge("mob-8", modules[1], levels[3], "تقليل البيانات", "ميزة جديدة تجمع الموقع وجهات الاتصال رغم عدم الحاجة لها.", "ما قرار الخصوصية؟", listOf("جمع البيانات تحسباً لحاجة مستقبلية", "إلغاء الجمع غير الضروري وتحديد الغرض والاحتفاظ والموافقة", "الاحتفاظ بها للأبد"), 1, "البيانات التي لا تجمعها لا تحتاج إلى حمايتها لاحقاً.", "طبّق تقليل البيانات وحدد الغرض والأساس والموافقة والاحتفاظ والحذف، واجمع فقط ما تحتاجه الوظيفة."),
        MobileSecurityChallenge("mob-9", modules[2], levels[0], "HTTPS", "تطبيق يرسل بيانات تسجيل الدخول عبر HTTP عادي.", "ما الخطر؟", listOf("يمكن اعتراض البيانات أو تعديلها أثناء النقل", "يزيد عمر البطارية فقط", "يمنع DNS"), 0, "HTTP لا يوفر تشفير النقل أو مصادقة الخادم.", "استخدم HTTPS مع التحقق الصحيح من شهادة الخادم، ولا تسمح بالاتصال الصريح للبيانات الحساسة."),
        MobileSecurityChallenge("mob-10", modules[2], levels[1], "رفض الشهادات غير الموثوقة", "مطور يضيف TrustManager يقبل أي شهادة لتجاوز خطأ TLS.", "لماذا هذا خطير؟", listOf("يعطل التحقق من هوية الخادم ويسمح بهجمات الوسيط", "يحسن التشفير", "يمنع كل الاتصالات"), 0, "لا تتجاوز تحقق الشهادة لمعالجة خطأ إعداد.", "قبول كل الشهادات يزيل ضمان هوية الخادم. أصلح سلسلة الثقة والشهادة والوقت بدلاً من تعطيل التحقق."),
        MobileSecurityChallenge("mob-11", modules[2], levels[2], "فهم Certificate Pinning", "تطبيق حساس يفكر في تثبيت بصمة شهادة خادم.", "ما الوصف الأدق؟", listOf("طبقة دفاع إضافية تحتاج خطة تدوير ومفاتيح احتياطية", "بديل عن التحقق من الشهادة", "ضمان مطلق ضد كل هجمات الشبكة"), 0, "فكر في تدوير الشهادات وفشل التحديث.", "Pinning قد يقلل بعض مخاطر الثقة، لكنه يزيد مخاطر الانقطاع عند التدوير؛ يجب أن يكون له تصميم تشغيلي وخطة تحديث."),
        MobileSecurityChallenge("mob-12", modules[2], levels[3], "سياسة Network Security Config", "تطبيق إنتاجي لا يحتاج HTTP صريحاً، لكن cleartext traffic مسموح.", "ما الإعداد الأنسب؟", listOf("السماح العام بكل cleartext", "تعطيل cleartext افتراضياً والسماح باستثناءات تطويرية محدودة عند الضرورة", "إلغاء TLS"), 1, "اجعل الإعداد الآمن هو الافتراضي.", "عطّل cleartext في الإنتاج، واستخدم استثناءات محدودة للبيئات التطويرية فقط مع عدم شحنها إلى الإصدار النهائي."),
        MobileSecurityChallenge("mob-13", modules[3], levels[0], "التحقق من Deep Link", "Deep Link يستقبل URL ويعرض محتوى داخل التطبيق.", "ما الممارسة الآمنة؟", listOf("التحقق من scheme وhost والمسار والمعاملات قبل التوجيه", "فتح أي URL دون فحص", "تمرير الرابط إلى WebView مع صلاحيات واسعة"), 0, "الرابط الوارد مدخل خارجي.", "تحقق من النطاق والمسار والمعاملات، واسمح بقائمة وجهات متوقعة ولا تمرر أسراراً ضمن الرابط."),
        MobileSecurityChallenge("mob-14", modules[3], levels[1], "JavaScript Bridge", "WebView يتيح JavaScript interface لصفحات خارجية غير موثوقة.", "ما الخطر؟", listOf("قد تستدعي الصفحة وظائف محلية بصلاحيات التطبيق", "يحسن حماية TLS", "يمنع الوصول للملفات تلقائياً"), 0, "الجسر يربط الويب بوظائف التطبيق.", "لا تعرض JavaScript bridge لمحتوى غير موثوق، وقيّد النطاق والوظائف، وعطّل JavaScript عند عدم الحاجة."),
        MobileSecurityChallenge("mob-15", modules[3], levels[2], "حماية WebView", "WebView يفتح محتوى خارجي مع file access وmixed content مفعّلين.", "ما التوصية؟", listOf("تعطيل الوصول غير الضروري للملفات والمحتوى المختلط وقصر النطاقات", "السماح بكل المحتوى", "تخزين رموز الدخول في URL"), 0, "قلل قدرات WebView إلى المطلوب.", "قيد تحميل المحتوى والنطاقات، وعطّل file access وmixed content عندما لا تحتاجها، ولا تضع أسراراً في URL."),
        MobileSecurityChallenge("mob-16", modules[3], levels[3], "منح URI مؤقتاً", "تطبيق يشارك صورة مع تطبيق آخر عبر FileProvider.", "ما الأسلوب الأفضل؟", listOf("منح صلاحية قراءة URI محددة ومؤقتة عبر Intent وClipData", "جعل المجلد كله متاحاً للعامة", "إرسال مسار ملف خاص مباشر"), 0, "شارك URI محدداً بدلاً من فتح مجلد كامل.", "استخدم FileProvider مع مسارات ضيقة وFLAG_GRANT_READ_URI_PERMISSION وClipData، ولا تصدّر مساحة التخزين الخاصة."),
        MobileSecurityChallenge("mob-17", modules[4], levels[0], "وظيفة SAST في تطبيق Android", "تريد مراجعة أنماط ضعف في الشيفرة قبل تشغيل التطبيق.", "ما الأداة المناسبة؟", listOf("SAST", "DAST فقط", "اختبار سرعة"), 0, "تحليل ساكن للشيفرة.", "SAST يحلل الشيفرة أو البايت كود بحثاً عن أنماط ضعف دون الحاجة إلى تشغيل التطبيق."),
        MobileSecurityChallenge("mob-18", modules[4], levels[1], "اختبار التطبيق العامل", "تريد اختبار سلوك التطبيق أثناء التشغيل ضمن جهاز مختبر.", "ما الذي يصف DAST؟", listOf("تحليل تطبيق يعمل من الخارج", "تحليل قائمة المكونات فقط", "فحص تصميم الشعار"), 0, "Dynamic يعني الاختبار أثناء التشغيل.", "DAST يختبر التطبيق العامل من منظور خارجي، ويكمل SAST ولا يستبدل مراجعة الشيفرة."),
        MobileSecurityChallenge("mob-19", modules[4], levels[2], "استخدام OWASP MASVS", "الفريق يحتاج إلى مرجع منظم لمتطلبات أمان تطبيقات الجوال.", "ما دور MASVS؟", listOf("معيار تحقق أمني لتطبيقات الجوال", "مكتبة تشفير واحدة", "بديل عن سياسة الخصوصية"), 0, "هو معيار متطلبات واختبار.", "OWASP MASVS يوفر متطلبات تحقق لأمن تطبيقات الجوال، ويمكن استخدامه لتخطيط الاختبارات وقياس التغطية."),
        MobileSecurityChallenge("mob-20", modules[4], levels[3], "حماية مفتاح توقيع التطبيق", "مفتاح توقيع إصدار Android محفوظ في مستودع الشيفرة.", "ما الإجراء الصحيح؟", listOf("إبقاؤه في المستودع الخاص", "نقله إلى تخزين أسرار محمي بصلاحيات محدودة وخطة نسخ واستعادة وتدوير مناسبة", "مشاركته مع جميع المطورين"), 1, "مفتاح التوقيع يثبت هوية تحديثات التطبيق.", "احمِ مفتاح التوقيع خارج المستودع، وقلل من يستطيع الوصول إليه، واحتفظ بنسخة آمنة وخطة استعادة معتمدة.")
    )

    fun hasValidStructure(): Boolean {
        val ids = challenges.map { it.id }
        return challenges.size == 20 && ids.size == ids.toSet().size &&
            modules.size == 5 && modules.all { module -> challenges.count { it.module == module } == 4 } &&
            challenges.all { it.choices.size >= 2 && it.correctIndex in it.choices.indices && it.level in levels }
    }
}

@Composable
fun MobileSecurityLabsScreen(context: Context, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_mobile_security", Context.MODE_PRIVATE) }
    val completed = remember {
        mutableStateListOf<String>().apply { addAll(prefs.getStringSet("completed_ids", emptySet()) ?: emptySet()) }
    }
    var score by remember { mutableIntStateOf(prefs.getInt("score", 0)) }
    var selectedModule by remember { mutableStateOf(MobileSecurityCatalog.modules.first()) }
    var taskIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }

    val moduleTasks = MobileSecurityCatalog.challenges.filter { it.module == selectedModule }
    val task = moduleTasks[taskIndex]
    val total = MobileSecurityCatalog.challenges.size
    val progress = completed.size.coerceAtMost(total).toFloat() / total.toFloat()

    LaunchedEffect(selectedModule, task.id) {
        selectedAnswer = if (task.id in completed) task.correctIndex else -1
        submitted = task.id in completed
        showHint = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("مختبر أمن تطبيقات Android", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تدريب دفاعي على المكونات والصلاحيات والتخزين والشبكة وWebView والاختبار. جميع الحالات محاكاة ولا تفحص تطبيقات حقيقية.")
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("التقدم", fontWeight = FontWeight.Bold)
                    Text("${completed.size.coerceAtMost(total)} / $total")
                }
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text("النقاط: $score")
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("اختر المحور", fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MobileSecurityCatalog.modules.forEach { module ->
                FilterChip(selected = selectedModule == module, onClick = { selectedModule = module; taskIndex = 0 }, label = { Text(module) })
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(task.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    AssistChip(onClick = {}, label = { Text(task.level) })
                }
                Text("المهمة ${taskIndex + 1} من ${moduleTasks.size}", style = MaterialTheme.typography.labelMedium)
                Text(task.scenario)
                Text(task.question, fontWeight = FontWeight.Bold)
                task.choices.forEachIndexed { index, choice ->
                    OutlinedButton(
                        onClick = { selectedAnswer = index },
                        enabled = !submitted,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selectedAnswer == index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                    ) { Text("${index + 1}. $choice", modifier = Modifier.fillMaxWidth()) }
                }
                if (!submitted) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showHint = !showHint }) { Text(if (showHint) "إخفاء التلميح" else "تلميح") }
                        Button(onClick = {
                            if (selectedAnswer >= 0) {
                                submitted = true
                                if (selectedAnswer == task.correctIndex && task.id !in completed) {
                                    completed.add(task.id)
                                    score += 10
                                    prefs.edit().putStringSet("completed_ids", completed.toSet()).putInt("score", score).apply()
                                }
                            }
                        }, enabled = selectedAnswer >= 0) { Text("تحقق") }
                    }
                    if (showHint) Text("تلميح: ${task.hint}", color = MaterialTheme.colorScheme.tertiary)
                } else {
                    val correct = selectedAnswer == task.correctIndex
                    Text(if (correct) "إجابة صحيحة" else "إجابة غير صحيحة", color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    Text(task.explanation)
                    if (!correct) OutlinedButton(onClick = { submitted = false; selectedAnswer = -1; showHint = false }) { Text("أعد المحاولة") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(onClick = { taskIndex = (taskIndex - 1).coerceAtLeast(0) }, enabled = taskIndex > 0) { Text("السابق") }
                    Button(onClick = { taskIndex = (taskIndex + 1).coerceAtMost(moduleTasks.lastIndex) }, enabled = taskIndex < moduleTasks.lastIndex && task.id in completed) { Text("التالي") }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("مبادئ التحقق", fontWeight = FontWeight.Bold)
        Text("استخدم Android Keystore للأسرار، وقلل الصلاحيات، وتحقق من الشهادات والروابط الواردة، ولا تعتبر Root Detection أو Pinning وحدهما ضماناً كاملاً للأمان.")
    }
}
