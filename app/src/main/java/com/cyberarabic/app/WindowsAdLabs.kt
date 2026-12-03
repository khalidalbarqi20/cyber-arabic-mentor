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

internal data class WindowsAdChallenge(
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

internal object WindowsAdCatalog {
    val modules = listOf("هوية Active Directory وKerberos", "Group Policy وأقل صلاحية", "سجلات Windows والاستجابة", "تقوية الأجهزة الطرفية", "الامتيازات والاستعادة")
    val levels = listOf("مبتدئ", "متوسط", "متقدم", "احترافي")
    val challenges = listOf(
        WindowsAdChallenge("ad-1", modules[0], levels[0], "تمييز أدوار Kerberos", "مستخدم سجّل الدخول إلى نطاق Windows افتراضي ويريد الوصول إلى خدمة ملفات.", "ما وظيفة TGT بصورة عامة؟", listOf("إثبات أولي للهوية يمكّن العميل من طلب تذاكر خدمات", "تشفير القرص الصلب", "تعيين عنوان IP"), 0, "هي تذكرة أولية وليست تذكرة الخدمة النهائية.", "يحصل العميل بعد المصادقة على Ticket Granting Ticket ويستخدمها لطلب تذاكر خدمات محددة دون إعادة إرسال كلمة المرور لكل خدمة."),
        WindowsAdChallenge("ad-2", modules[0], levels[1], "فهم Service Principal Name", "خدمة داخل النطاق تعمل بهوية خدمة، ويجب أن يتمكن Kerberos من ربط الخدمة بحسابها.", "ما الغرض من SPN؟", listOf("ربط اسم الخدمة بحساب Active Directory الذي يشغلها", "تخزين نسخة احتياطية من قاعدة AD", "تغيير عنوان MAC"), 0, "يربط اسم الخدمة بهوية الحساب.", "SPN يعرّف الخدمة المرتبطة بحساب في Active Directory، ويجب أن يكون صحيحاً وفريداً لتجنب أخطاء المصادقة."),
        WindowsAdChallenge("ad-3", modules[0], levels[2], "اختيار هوية خدمة", "تعمل خدمة تطبيق بحساب مستخدم عادي وكلمة مرور ثابتة مشتركة بين بيئات متعددة.", "ما التحسين الأفضل؟", listOf("استخدام gMSA حيثما أمكن مع صلاحيات محدودة", "منح الحساب Domain Admin", "إعادة استخدام كلمة مرور مسؤول النطاق"), 0, "قلل إدارة الأسرار اليدوية وصلاحيات الحساب.", "الحساب المُدار gMSA يدعم إدارة كلمات المرور تلقائياً للخدمات المتوافقة، مع تقييد الأجهزة المخولة باستخدامه."),
        WindowsAdChallenge("ad-4", modules[0], levels[3], "مراجعة عضوية المجموعات", "تقرير دوري يكشف مستخدمين غير معروفين ضمن مجموعة امتيازات عالية.", "ما الإجراء الصحيح؟", listOf("إزالة الجميع دون مراجعة", "التحقق من المالك والغرض والموافقة ثم إزالة العضويات غير المبررة وتوثيقها", "تجاهل العضويات القديمة"), 1, "كل عضوية امتياز يجب أن يكون لها مالك وسبب.", "راجع العضويات وفق تذكرة وموافقة ومالك واضح، واحتفظ بأثر التغيير مع تطبيق أقل صلاحية."),
        WindowsAdChallenge("ad-5", modules[1], levels[0], "وظيفة Group Policy", "تحتاج المؤسسة إلى تطبيق إعداد قفل شاشة موحد على أجهزة موظفيها.", "ما الأداة الملائمة؟", listOf("Group Policy ضمن نطاق OU المناسب", "تعديل كل جهاز يدوياً دون تتبع", "تغيير DNS العام"), 0, "فكر في إدارة إعدادات Windows مركزياً.", "Group Policy تسمح بإدارة إعدادات المستخدمين والأجهزة مركزياً وفق نطاق الربط والترشيح."),
        WindowsAdChallenge("ad-6", modules[1], levels[1], "تحديد نطاق GPO", "سياسة خاصة بأجهزة المختبر تُطبق بالخطأ على أجهزة الإدارة.", "ما أول ما تراجعه؟", listOf("ترتيب OU والروابط وSecurity Filtering وWMI Filtering", "لون اسم السياسة", "سرعة الإنترنت"), 0, "راجع نطاق التطبيق لا محتوى الإعداد فقط.", "نطاق GPO يتأثر بموقع OU والروابط والوراثة والترشيح الأمني وWMI؛ راجعها قبل تغيير السياسة."),
        WindowsAdChallenge("ad-7", modules[1], levels[2], "معالجة تعارض السياسات", "إعدادان متعارضان يطبقان على جهاز واحد من روابط GPO مختلفة.", "ما المنهج الأفضل؟", listOf("فحص Resultant Set of Policy وفهم precedence ثم تعديل التصميم", "تعطيل كل السياسات", "منح كل المستخدمين صلاحية الإدارة"), 0, "اعرف الإعداد الفعلي الذي وصل إلى الجهاز.", "حل التعارض يبدأ بفحص النتيجة الفعلية وأولوية الروابط والوراثة، ثم توحيد مصدر الإعداد."),
        WindowsAdChallenge("ad-8", modules[1], levels[3], "تقليل صلاحيات المستخدم", "موظف يحتاج تثبيت برنامج معتمد مرة واحدة، لكنه عضو دائم في Local Administrators.", "ما التصميم الأنسب؟", listOf("الإبقاء على الإدارة الدائمة", "استخدام آلية رفع صلاحية مؤقتة ومراقبة مع حساب يومي عادي", "مشاركة حساب مسؤول النطاق"), 1, "افصل حساب العمل اليومي عن المهام الإدارية.", "استخدم إدارة امتيازات مؤقتة وموافقات وتسجيل، ولا تمنح صلاحية إدارية دائمة لمستخدم يومي."),
        WindowsAdChallenge("ad-9", modules[2], levels[0], "قراءة سجل الدخول", "سجل Security يعرض الحدث 4625.", "إلى ماذا يشير الحدث؟", listOf("محاولة تسجيل دخول فاشلة", "إنشاء حساب جديد", "إضافة عضو إلى مجموعة"), 0, "قارن الحدث 4625 مع 4624.", "الحدث 4625 يسجل فشل تسجيل الدخول؛ اربطه بالحساب والمصدر والوقت قبل تفسيره."),
        WindowsAdChallenge("ad-10", modules[2], levels[1], "تتبع إنشاء حساب", "ظهر الحدث 4720 في سجل Security على Domain Controller.", "ما الذي يسجله؟", listOf("إنشاء حساب مستخدم", "نجاح تسجيل الدخول", "تغيير إعداد DNS"), 0, "الرقم 4720 مرتبط بدورة حياة الحساب.", "الحدث 4720 يشير إلى إنشاء حساب مستخدم؛ تحقق من المنفذ والجهة الطالبة والموافقة."),
        WindowsAdChallenge("ad-11", modules[2], levels[2], "مراجعة إضافة امتياز", "ظهر الحدث 4728 بعد إضافة حساب إلى مجموعة أمان عالمية.", "ما الذي يجب التحقق منه؟", listOf("المنفذ والعضو والمجموعة والتذكرة المعتمدة", "حجم القرص فقط", "قوة إشارة Wi-Fi"), 0, "هذا الحدث يتعلق بتغيير عضوية مجموعة.", "الحدث 4728 يسجل إضافة عضو إلى مجموعة أمان عالمية؛ اربطه بطلب تغيير معتمد وتحقق من الامتياز المكتسب."),
        WindowsAdChallenge("ad-12", modules[2], levels[3], "تحليل نشاط عملية", "تحتاج إلى معرفة العمليات التي بدأت على جهاز Windows أثناء حادثة.", "أي سجل قد يوفر أحداث إنشاء العمليات عند تفعيل التدقيق؟", listOf("Security Event 4688", "System Event 6005 فقط", "سجل DNS فقط"), 0, "راجع سياسة Audit Process Creation.", "الحدث 4688 يسجل إنشاء عملية عند تفعيل سياسة التدقيق المناسبة؛ قد تحتاج أيضاً إلى إعدادات command-line auditing مع مراعاة الخصوصية."),
        WindowsAdChallenge("ad-13", modules[3], levels[0], "تقوية RDP", "خادم إداري يسمح باتصالات RDP من نطاق واسع دون Network Level Authentication.", "ما التحسين؟", listOf("تقييد مصادر الوصول وتفعيل NLA وMFA عبر بوابة مناسبة", "فتح RDP للإنترنت", "إيقاف تحديثات النظام"), 0, "قلل سطح الوصول قبل الاعتماد على كلمة المرور فقط.", "قيد مصادر RDP، واستخدم NLA ومصادقة متعددة العوامل عبر حل وصول آمن، وسجل الجلسات."),
        WindowsAdChallenge("ad-14", modules[3], levels[1], "حماية PowerShell", "تحتاج SOC إلى رؤية أفضل للأنشطة النصية في PowerShell.", "أي إعداد يساعد على التسجيل التفصيلي؟", listOf("PowerShell Script Block Logging مع حماية السجلات", "تعطيل سجلات Windows", "إيقاف Windows Defender"), 0, "هناك سجل تشغيلي مخصص لـPowerShell.", "Script Block Logging يمكن أن يسجل محتوى كتل PowerShell في قناة Operational، ويجب ضبطه وحماية السجلات ومراعاة البيانات الحساسة."),
        WindowsAdChallenge("ad-15", modules[3], levels[2], "تقليل سطح الهجوم", "جهاز موظف يشغل بروتوكول SMBv1 القديم دون حاجة تشغيلية.", "ما التوصية؟", listOf("تعطيل SMBv1 بعد التحقق من الاعتماديات وتطبيق خطة تغيير", "إتاحته لكل الشبكات", "تعطيل المصادقة"), 0, "أزل البروتوكولات القديمة بعد فحص الاعتماديات.", "عطّل SMBv1 بعد تحديد الأنظمة التي تعتمد عليه واختبار التوافق، واستخدم بروتوكولات حديثة وإعدادات آمنة."),
        WindowsAdChallenge("ad-16", modules[3], levels[3], "اختيار ضوابط Endpoint", "تحتاج المؤسسة إلى تقليل أثر الملفات والعمليات المشبوهة.", "ما التصميم الأفضل؟", listOf("Defender مع تحديثات وASR وقواعد تقليل سطح الهجوم ومراقبة مركزية", "الاعتماد على اسم ملف فقط", "إيقاف الحماية لتقليل التنبيهات"), 0, "اجمع الوقاية والتحديث والرصد والاستجابة.", "استخدم حماية طرفية محدثة وقواعد ASR ملائمة ومراقبة مركزية واختبارات توافق قبل التعميم."),
        WindowsAdChallenge("ad-17", modules[4], levels[0], "منع استخدام Domain Admin يومياً", "مسؤول يستخدم حساب Domain Admin لتصفح البريد والعمل المكتبي.", "ما التوصية؟", listOf("حساب يومي عادي وحساب إداري منفصل للمهام المصرح بها", "مشاركة حساب Domain Admin", "تعطيل تسجيل الدخول"), 0, "افصل المهام اليومية عن الامتيازات الحساسة.", "استخدم حسابات منفصلة وإدارة طبقية، ولا تستخدم حسابات Tier 0 على أجهزة منخفضة الثقة."),
        WindowsAdChallenge("ad-18", modules[4], levels[1], "وظيفة Windows LAPS", "تحتاج المؤسسة إلى كلمات مرور محلية فريدة ومدارة لكل جهاز.", "ما فائدة Windows LAPS؟", listOf("إدارة وتدوير كلمة مرور المسؤول المحلي وتخزينها وفق صلاحيات", "توحيد كلمة المرور على كل الأجهزة", "استبدال Kerberos"), 0, "المقصود إزالة كلمات المرور المحلية المشتركة.", "Windows LAPS يدير كلمات مرور حساب المسؤول المحلي ويدورها، مع تقييد من يستطيع قراءتها."),
        WindowsAdChallenge("ad-19", modules[4], levels[2], "خطة استعادة Active Directory", "تعرض Domain Controller لخلل واسع، وتحتاج المؤسسة إلى خطة تعافٍ.", "ما الذي يجب أن يكون جاهزاً مسبقاً؟", listOf("نسخ System State موثوقة واختبارات استعادة موثقة وخطة عزل", "نسخة ملفات عشوائية فقط", "مشاركة كلمة مرور المسؤول"), 0, "النسخ الاحتياطي لا يكفي دون اختبار الاستعادة.", "خطط System State وعمليات استعادة AD يجب أن تكون موثقة ومختبرة ومعزولة، مع حماية النسخ الاحتياطية."),
        WindowsAdChallenge("ad-20", modules[4], levels[3], "تصميم Tiered Administration", "بيئة نطاق تضم Domain Controllers وخوادم تطبيق وأجهزة مستخدمين.", "ما المبدأ الصحيح؟", listOf("استخدام حسابات وأجهزة إدارية منفصلة لكل مستوى ثقة", "السماح لحساب Tier 0 بتسجيل الدخول على كل الأجهزة", "إلغاء فصل الامتيازات"), 0, "افصل مستوى التحكم الأعلى عن الأجهزة الأقل ثقة.", "نموذج الإدارة الطبقية يعزل حسابات وأجهزة الإدارة الحساسة ويقلل انتقال الامتيازات من محطات المستخدمين إلى Domain Controllers.")
    )

    fun hasValidStructure(): Boolean {
        val ids = challenges.map { it.id }
        return challenges.size == 20 && ids.size == ids.toSet().size &&
            modules.size == 5 && modules.all { module -> challenges.count { it.module == module } == 4 } &&
            challenges.all { it.choices.size >= 2 && it.correctIndex in it.choices.indices && it.level in levels }
    }
}

@Composable
fun WindowsAdLabsScreen(context: Context, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_windows_ad", Context.MODE_PRIVATE) }
    val completed = remember {
        mutableStateListOf<String>().apply { addAll(prefs.getStringSet("completed_ids", emptySet()) ?: emptySet()) }
    }
    var score by remember { mutableIntStateOf(prefs.getInt("score", 0)) }
    var selectedModule by remember { mutableStateOf(WindowsAdCatalog.modules.first()) }
    var taskIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }

    val moduleTasks = WindowsAdCatalog.challenges.filter { it.module == selectedModule }
    val task = moduleTasks[taskIndex]
    val total = WindowsAdCatalog.challenges.size
    val progress = completed.size.coerceAtMost(total).toFloat() / total.toFloat()

    LaunchedEffect(selectedModule, task.id) {
        selectedAnswer = if (task.id in completed) task.correctIndex else -1
        submitted = task.id in completed
        showHint = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("مختبر Windows وActive Directory", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تدريب دفاعي في هوية النطاق والسياسات والسجلات وتقوية الأجهزة والاستعادة. جميع الحالات محاكاة ولا تنفذ أوامر أو تغييرات على أجهزة حقيقية.")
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
            WindowsAdCatalog.modules.forEach { module ->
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
        Text("ضوابط المختبر", fontWeight = FontWeight.Bold)
        Text("الأحداث مثل 4624 و4625 و4720 و4728 و4688 مؤشرات ضمن سياقها وليست دليلاً منفرداً على اختراق. راجع سياسات التدقيق وإعدادات جمع السجلات قبل الاعتماد على توفر الحدث.")
    }
}
