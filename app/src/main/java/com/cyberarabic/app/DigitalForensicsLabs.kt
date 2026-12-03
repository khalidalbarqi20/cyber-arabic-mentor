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

internal data class ForensicsChallenge(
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

internal object DigitalForensicsCatalog {
    val modules = listOf("الاستحواذ وسلامة الأدلة", "آثار الملفات وأنظمة التشغيل", "الذاكرة وحركة الشبكة", "فرز البرمجيات المشبوهة", "التقرير والحوكمة")
    val levels = listOf("مبتدئ", "متوسط", "متقدم", "احترافي")
    val challenges = listOf(
        ForensicsChallenge("for-1", modules[0], levels[0], "اختيار طريقة الاستحواذ", "تحتاج إلى فحص قرص افتراضي دون تغيير محتوياته الأصلية.", "ما المبدأ الأفضل؟", listOf("العمل مباشرة على الأصل", "إنشاء صورة جنائية باستخدام إجراء موثق ووسيلة منع كتابة مناسبة", "فتح الملفات وتعديلها قبل النسخ"), 1, "احمِ الأصل من التغيير قبل التحليل.", "استخدم إجراء استحواذ موثقاً ووسيلة منع كتابة مناسبة، واعمل على نسخة جنائية مع الحفاظ على الأصل."),
        ForensicsChallenge("for-2", modules[0], levels[1], "التحقق ببصمة SHA-256", "أنشأت صورة جنائية وتريد التحقق من سلامتها أثناء النقل.", "ما الاستخدام الصحيح لبصمة SHA-256؟", listOf("إثبات هوية مالك الملف", "مقارنة البصمة قبل النقل وبعده لكشف التغيير", "تشفير محتوى الصورة"), 1, "البصمة تقيس سلامة المحتوى لا هوية صاحبه.", "تطابق البصمة قبل النقل وبعده يدعم سلامة النسخة، لكنه لا يثبت وحده مصدر الدليل أو صحته التاريخية."),
        ForensicsChallenge("for-3", modules[0], levels[2], "منع الكتابة", "جهاز تخزين أصلي قد يحتوي آثاراً قابلة للتغيير بمجرد تركيبه.", "ما وظيفة Write Blocker؟", listOf("منع أو تقليل أوامر الكتابة إلى الوسيط أثناء الاستحواذ", "تسريع نسخ الملفات", "إصلاح نظام الملفات"), 0, "الغرض حماية الدليل الأصلي من التغيير.", "وسيلة منع الكتابة تساعد على منع التغييرات على وسيط الدليل أثناء الفحص، مع توثيق الأداة والإجراء والقيود."),
        ForensicsChallenge("for-4", modules[0], levels[3], "سلسلة حيازة الدليل", "انتقل قرص جنائي بين فريق الاستجابة والمختبر ومراجع قانوني.", "ما الذي يجب توثيقه؟", listOf("اسم الملف فقط", "المعرّف والبصمة والتوقيت والجامع والمستلم والغرض ومكان التخزين", "استنتاج المحلل النهائي فقط"), 1, "يجب أن يمكن تتبع كل انتقال للدليل.", "سلسلة الحيازة توثق هوية الدليل وسلامته وكل من تعامل معه وتوقيت وغرض التسليم ومكان الحفظ."),
        ForensicsChallenge("for-5", modules[1], levels[0], "فهم الطوابع الزمنية", "ملف يظهر أوقات إنشاء وتعديل ووصول مختلفة.", "ما الحذر الأساسي عند تفسيرها؟", listOf("اعتبار كل وقت دليلاً قطعياً", "فهم معنى كل حقل والمنطقة الزمنية وسلوك النظام وإمكانية التغيير", "استخدام وقت التعديل فقط دائماً"), 1, "التوقيت قد يتأثر بالمنطقة الزمنية والنظام.", "افهم دلالات الطوابع الزمنية وسياق نظام الملفات والمنطقة الزمنية، ولا تعتمد على حقل واحد لإثبات التسلسل."),
        ForensicsChallenge("for-6", modules[1], levels[1], "تحليل Prefetch", "ظهر أثر Prefetch لتطبيق على جهاز Windows.", "ما الاستنتاج المنضبط؟", listOf("قد يدعم وجود تشغيل سابق للتطبيق ضمن سياق النظام لكنه لا يثبت وحده من شغله أو سبب التشغيل", "يثبت اختراقاً مؤكداً", "يثبت أن التطبيق آمن"), 0, "الأثر قرينة تحتاج إلى الربط مع أدلة أخرى.", "قد يساعد Prefetch في فهم نشاط تشغيل تطبيقات، لكن يجب ربطه بالسجلات والتوقيت والحساب وباقي الآثار."),
        ForensicsChallenge("for-7", modules[1], levels[2], "ربط آثار المتصفح", "توجد زيارة URL في سجل متصفح محاكى مع احتمال مزامنة الحساب بين أجهزة.", "ما الذي يجب التحقق منه؟", listOf("الجزم بأن الجهاز المحلي هو مصدر الزيارة", "مصدر السجل والتوقيت والمزامنة والحساب والجهاز قبل نسبة النشاط", "حذف سجل المتصفح"), 1, "قد تتزامن السجلات بين أكثر من جهاز.", "تحقق من مصدر الأثر وسياق المزامنة والمنطقة الزمنية والحساب قبل نسبة النشاط إلى جهاز بعينه."),
        ForensicsChallenge("for-8", modules[1], levels[3], "تفسير سجل USN", "تظهر تغييرات في سجل USN الخاص بوحدة NTFS.", "ما الوصف الأدق؟", listOf("سجل تغييرات نظام ملفات يمكن أن يساعد في بناء تسلسل أحداث ضمن حدود الاحتفاظ", "نسخة كاملة من كل محتوى الملفات", "دليل قطعي على هوية المستخدم"), 0, "السجل يوثق تغييرات وبيانات وصفية لا محتوى كل ملف.", "USN Journal يساعد في تتبع تغييرات نظام الملفات، لكنه محدود بالاحتفاظ ولا يقدم وحده محتوى الملفات أو هوية الفاعل."),
        ForensicsChallenge("for-9", modules[2], levels[0], "أهمية الذاكرة المتطايرة", "جهاز مشتبه به ما زال يعمل وقد يحتوي جلسات وعمليات نشطة.", "ما المبدأ الصحيح؟", listOf("إطفاؤه فوراً دائماً", "اتباع إجراء معتمد لتقييم جمع الأدلة المتطايرة قبل إيقاف التشغيل", "تشغيل برامج عشوائية عليه"), 1, "بعض الأدلة تزول عند إيقاف التشغيل.", "الذاكرة والعمليات والجلسات قد تكون متطايرة؛ اتبع خطة الاستجابة المعتمدة لتقييم جمعها مع توثيق الأثر والقيود."),
        ForensicsChallenge("for-10", modules[2], levels[1], "قراءة PCAP", "ملف PCAP تدريبي منقح يعرض اتصالات DNS وTLS.", "ما الذي يمكن استنتاجه بأمان؟", listOf("يمكن رؤية بعض بيانات الاتصال والبيانات الوصفية، لكن محتوى TLS مشفر غالباً", "يمكن قراءة كل محتوى TLS دائماً", "PCAP يثبت هوية المستخدم وحده"), 0, "فرّق بين metadata ومحتوى الجلسة المشفر.", "قد يكشف PCAP عناوين وتوقيتات وأحجاماً وبيانات تفاوض، بينما يبقى محتوى TLS محمياً بالتشفير ما لم تتوفر أدلة إضافية مشروعة."),
        ForensicsChallenge("for-11", modules[2], levels[2], "تحليل شجرة العمليات", "سجل محاكى يظهر عملية فرعية غير معتادة انطلقت من تطبيق مكتبي.", "ما التحليل الأنسب؟", listOf("مراجعة العملية الأب والابن والمسار والتوقيع والتوقيت والسياق", "اعتبار كل عملية فرعية ضارة", "حذف العملية من السجل"), 0, "السياق وعلاقة parent-child مهمان.", "حلل شجرة العمليات والمسار والتوقيع والمستخدم والتوقيت وسلوك العملية، ولا تصنفها ضارة من علاقة واحدة فقط."),
        ForensicsChallenge("for-12", modules[2], levels[3], "دمج أدلة الذاكرة والشبكة", "توجد عملية غير مألوفة وطلب DNS واتصال خارجي في الفترة نفسها.", "ما الاستنتاج المهني؟", listOf("ربط الخط الزمني والعمليات والاتصالات مع تحديد الثقة والبدائل", "الجزم بالسبب من عنوان الوجهة فقط", "تجاهل فروق التوقيت"), 0, "اجمع الأدلة المستقلة في خط زمني واحد.", "الربط بين العملية والاتصال وDNS والتوقيت يقوي التحليل، لكن يجب توثيق الفرضيات والبدائل ومستوى الثقة."),
        ForensicsChallenge("for-13", modules[3], levels[0], "الفرز الساكن", "استلمت ملفاً مشبوهاً ضمن حزمة أدلة ولا تريد تشغيله.", "ما البداية الأكثر أماناً؟", listOf("تشغيله على جهاز العمل", "جمع البصمة والبيانات الوصفية والتوقيع ومصدر الملف دون تشغيله", "إرساله إلى جميع الزملاء"), 1, "ابدأ بالتحليل غير التنفيذي.", "الفرز الساكن يبدأ بالبصمة والبيانات الوصفية والتوقيع والسمعة والسياق، مع عدم تشغيل العينة على جهاز العمل."),
        ForensicsChallenge("for-14", modules[3], levels[1], "تفسير نتيجة السمعة", "أداة سمعة تعرض hash لملف على أنه غير معروف.", "ما معنى Unknown؟", listOf("الملف آمن بالتأكيد", "لا تتوفر معلومات كافية؛ تابع التحليل ضمن بيئة معزولة ومصرح بها", "الملف خبيث بالتأكيد"), 1, "غياب السمعة ليس دليلاً على السلامة.", "Unknown تعني نقص المعلومات، لا السلامة ولا الخبث. استمر بفرز آمن وجمع قرائن مستقلة."),
        ForensicsChallenge("for-15", modules[3], levels[2], "عزل بيئة التحليل", "تحتاج إلى تحليل سلوكي لعينة تدريبية معتمدة.", "ما شروط البيئة المناسبة؟", listOf("Sandbox معزولة ومحدودة الشبكة ولقطات استعادة ومراقبة", "جهاز شخصي متصل بحسابات حقيقية", "شبكة الإنتاج"), 0, "اعزل البيئة واحمِ بيانات الاعتماد.", "استخدم بيئة معزولة مخصصة، وامنع الوصول إلى بيانات الاعتماد والشبكة الإنتاجية، وحدد قواعد التعامل مع العينات."),
        ForensicsChallenge("for-16", modules[3], levels[3], "تفسير نتائج التحليل", "أظهرت بيئة معزولة سلوكاً غير معتاد، لكن العينة قد تغير سلوكها حسب البيئة.", "ما الصياغة المهنية؟", listOf("العينة آمنة لأن السلوك لم يظهر دائماً", "وثّق السلوك الذي تمت ملاحظته وظروف البيئة والقيود وما لم يتم اختباره", "عمّم النتيجة على كل الإصدارات"), 1, "النتيجة مرتبطة بظروف الاختبار.", "التقرير يحدد البيئة والإعدادات والسلوك المرصود والقيود؛ غياب السلوك في اختبار واحد لا يثبت السلامة."),
        ForensicsChallenge("for-17", modules[4], levels[0], "تحديد نطاق الفحص", "طلب إداري يطلب فحص جهاز موظف دون تحديد نطاق أو تفويض.", "ما الخطوة الأولى؟", listOf("بدء الفحص فوراً", "تأكيد التفويض والنطاق والغرض والبيانات المسموح جمعها", "نسخ كل بيانات الموظف الشخصية"), 1, "التفويض والخصوصية يسبقان جمع الأدلة.", "حدد التفويض والنطاق والغرض والاحتفاظ والوصول قبل الجمع، واجمع أقل قدر لازم وفق السياسة والقانون."),
        ForensicsChallenge("for-18", modules[4], levels[1], "كتابة خط زمني", "جمعت سجلات من مصادر مختلفة وبعضها يفتقد المنطقة الزمنية.", "ما المخرج الصحيح؟", listOf("خط زمني موحد مع مصدر كل حدث وتوقيت أصلي ومحاذاة موثقة", "دمج الأوقات دون توثيق", "حذف الأحداث المتعارضة"), 0, "احتفظ بالتوقيت الأصلي ووضح التحويل.", "التقرير يحفظ التوقيت الأصلي ويبين التحويل إلى UTC ومصدر الحدث ومستوى الثقة والتعارضات."),
        ForensicsChallenge("for-19", modules[4], levels[2], "تمييز الحقيقة والفرضية", "أدلة متعددة تدعم احتمال تسرب ملف، لكن لا تثبت الشخص الذي قام به.", "كيف تكتب النتيجة؟", listOf("نسبة الفعل إلى شخص محدد دون دليل", "عرض الوقائع والفرضيات والقيود وما يلزم للتحقق الإضافي", "إخفاء الأدلة غير المتوافقة"), 1, "لا تتجاوز قوة الاستنتاج قوة الدليل.", "افصل الملاحظة عن الاستنتاج، واذكر البدائل والقيود والفجوات وما يمكن تأكيده وما لا يمكن تأكيده."),
        ForensicsChallenge("for-20", modules[4], levels[3], "تقرير جنائي رقمي", "انتهى الفحص ويحتاج الفريق إلى تقرير قابل للمراجعة.", "ما مكونات التقرير الأساسية؟", listOf("النطاق والمنهج والأدلة والبصمات والخط الزمني والنتائج والقيود وسلسلة الحيازة", "رأي مختصر دون مراجع", "لقطات شاشة فقط"), 0, "اجعل كل نتيجة قابلة للتتبع إلى دليل.", "التقرير يوضح التفويض والنطاق والمنهج والأدوات والإصدارات والأدلة والبصمات والنتائج والقيود وسلسلة الحيازة.")
    )

    fun hasValidStructure(): Boolean {
        val ids = challenges.map { it.id }
        return challenges.size == 20 && ids.size == ids.toSet().size &&
            modules.size == 5 && modules.all { module -> challenges.count { it.module == module } == 4 } &&
            challenges.all { it.choices.size >= 2 && it.correctIndex in it.choices.indices && it.level in levels }
    }
}

@Composable
fun DigitalForensicsLabsScreen(context: Context, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_digital_forensics", Context.MODE_PRIVATE) }
    val completed = remember {
        mutableStateListOf<String>().apply { addAll(prefs.getStringSet("completed_ids", emptySet()) ?: emptySet()) }
    }
    var score by remember { mutableIntStateOf(prefs.getInt("score", 0)) }
    var selectedModule by remember { mutableStateOf(DigitalForensicsCatalog.modules.first()) }
    var taskIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }

    val moduleTasks = DigitalForensicsCatalog.challenges.filter { it.module == selectedModule }
    val task = moduleTasks[taskIndex]
    val total = DigitalForensicsCatalog.challenges.size
    val progress = completed.size.coerceAtMost(total).toFloat() / total.toFloat()

    LaunchedEffect(selectedModule, task.id) {
        selectedAnswer = if (task.id in completed) task.correctIndex else -1
        submitted = task.id in completed
        showHint = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("مختبر الأدلة الجنائية الرقمية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تدريب على الاستحواذ وسلامة الأدلة وآثار الأنظمة والذاكرة وفرز الملفات والتقارير. لا يشغّل عينات ولا يفتح ملفات حقيقية.")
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
            DigitalForensicsCatalog.modules.forEach { module ->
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
        Text("سلامة المختبر", fontWeight = FontWeight.Bold)
        Text("لا تشغّل ملفات مشبوهة على جهازك أو على شبكة الإنتاج. استخدم فقط أدلة تدريبية منقحة وبيئات معزولة ومصرحاً بها، واتبع إجراءات الخصوصية وسلسلة الحيازة.")
    }
}
