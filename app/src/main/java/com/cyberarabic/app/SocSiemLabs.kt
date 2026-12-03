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

internal data class SocChallenge(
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

internal object SocSiemCatalog {
    val modules = listOf("تجميع السجلات وتطبيعها", "فرز التنبيهات والربط", "Threat Hunting والتحقق", "الاحتواء وحفظ الأدلة", "هندسة الكشف والتقارير")
    val levels = listOf("مبتدئ", "متوسط", "متقدم", "احترافي")
    val challenges = listOf(
        SocChallenge("soc-1", modules[0], levels[0], "توحيد التوقيت", "وصلت سجلات من Windows وخادم ويب، بعضها بتوقيت محلي وبعضها UTC.", "ما أول خطوة قبل ربط الأحداث زمنياً؟", listOf("توحيد التوقيت وتوثيق المنطقة الزمنية ومصدر الساعة", "ترتيب السجلات أبجدياً", "حذف السجلات القديمة"), 0, "لا يمكن بناء خط زمني موثوق بتوقيتات غير متوافقة.", "وحّد التوقيت إلى معيار معروف مثل UTC مع الاحتفاظ بالتوقيت الأصلي والمنطقة ومصدر الساعة لتجنب استنتاجات زمنية خاطئة."),
        SocChallenge("soc-2", modules[0], levels[1], "تطبيع الحقول", "مصادر مختلفة تسمي عنوان المصدر src_ip وclientAddress وsource.", "ما الفائدة من التطبيع؟", listOf("توحيد الحقول والمعاني لتسهيل الاستعلام والربط", "إخفاء اسم المصدر", "حذف عنوان IP"), 0, "اجعل المعنى موحداً حتى لو اختلف اسم الحقل الأصلي.", "التطبيع يضع الحقول في مخطط مشترك مع الاحتفاظ بالمصدر الأصلي، ما يحسن البحث والربط ويقلل أخطاء التحليل."),
        SocChallenge("soc-3", modules[0], levels[2], "تقييم جودة السجل", "أحداث الدخول لا تحتوي على اسم الجهاز أو عنوان المصدر بسبب إعداد ناقص.", "ما القرار الأفضل؟", listOf("تجاهل النقص", "تحديد فجوة الرؤية وإصلاح مصدر البيانات مع توثيق أثرها", "استنتاج هوية الجهاز من اسم المستخدم"), 1, "غياب الحقل ليس دليلاً على عدم وقوع الحدث.", "وثّق نقص الرؤية، وحدد المصدر والإعداد المطلوب، وقيّم أثره على التنبيهات والتحقيق قبل الاعتماد على السجل."),
        SocChallenge("soc-4", modules[0], levels[3], "سياسة الاحتفاظ", "حجم السجلات يرتفع وتحتاج المؤسسة إلى تقليل التكلفة دون فقد أدلة مهمة.", "ما النهج المناسب؟", listOf("حذف كل السجلات بعد أسبوع", "تصنيف البيانات حسب الحساسية والقيمة والمتطلبات ثم تحديد احتفاظ وطبقات تخزين", "إيقاف مصادر السجلات"), 1, "وازن التكلفة مع التحقيق والامتثال.", "صمم سياسة احتفاظ حسب المصدر والحساسية والاحتياج التشغيلي والمتطلبات القانونية، مع حماية السجلات من العبث."),
        SocChallenge("soc-5", modules[1], levels[0], "تقييم تنبيه", "أطلق SIEM تنبيهاً عن عدة محاولات دخول فاشلة لحساب واحد.", "ما الخطوة الأولى؟", listOf("اعتبار الاختراق مؤكداً", "التحقق من الحساب والمصدر والتوقيت والسياق وربط الأحداث", "إغلاق التنبيه فوراً"), 1, "التنبيه بداية للتحقق وليس حكماً نهائياً.", "ابدأ بالفرز: صحة الحدث، الأصل والحساب، المصدر، التسلسل الزمني، وخط أساس الاستخدام قبل التصعيد."),
        SocChallenge("soc-6", modules[1], levels[1], "الربط بين أحداث الدخول", "تظهر محاولات فاشلة كثيرة ثم نجاح دخول من المصدر نفسه خلال نافذة زمنية قصيرة.", "ما الذي يجعل الحالة أقوى؟", listOf("ربط 4625 المتكرر بحدث 4624 وسياق الحساب والجهاز", "حدث فشل واحد من أي مصدر", "اسم مستخدم شائع فقط"), 0, "اجمع تسلسلاً مترابطاً لا مؤشراً منفرداً.", "الربط الزمني بين الفشل والنجاح مع هوية المصدر والحساب والجهاز يعطي سياقاً أقوى، لكنه يحتاج تحققاً من شرعية النشاط."),
        SocChallenge("soc-7", modules[1], levels[2], "تحديد شدة الحادث", "تنبيه عالي الثقة يتعلق بحساب إداري على نظام حرج، وآخر منخفض الثقة على جهاز اختبار.", "كيف تحدد الأولوية؟", listOf("حسب عدد التنبيهات فقط", "حسب الأثر المحتمل وحساسية الأصل والثقة والانتشار", "حسب اسم قاعدة الكشف"), 1, "الشدة ليست هي الثقة وحدها.", "الأولوية تجمع الأثر وحساسية الأصل والثقة ونطاق الانتشار والقدرة على الاحتواء، لا عدد التنبيهات فقط."),
        SocChallenge("soc-8", modules[1], levels[3], "تقليل الضجيج", "قاعدة كشف تطلق آلاف التنبيهات بسبب مهمة نسخ احتياطي مجدولة.", "ما التعديل الصحيح؟", listOf("تعطيل القاعدة نهائياً", "تحليل خط الأساس وإضافة استثناء ضيق موثق مع مراقبة عدم إخفاء سلوك ضار", "إخفاء كل التنبيهات"), 1, "الاستثناء يجب أن يكون محدداً وقابلاً للمراجعة.", "استخدم سياقاً موثوقاً واستثناءً محدوداً بمالك ومدة ومراجعة، واختبر ألا يخفي نشاطاً ضاراً."),
        SocChallenge("soc-9", modules[2], levels[0], "صياغة فرضية صيد", "تريد البحث عن نشاط غير معتاد في حسابات الخدمة.", "ما صياغة الفرضية الأفضل؟", listOf("كل حساب خدمة مخترق", "قد يظهر استخدام حساب خدمة خارج أجهزته أو أوقاته المعتادة؛ سأختبر ذلك بسجلات الهوية", "ابحث عن أي حدث"), 1, "الفرضية الجيدة قابلة للاختبار والنفي.", "صغ فرضية محددة مع بيانات مطلوبة ونطاق زمني ومعيار يدعمها أو ينفيها، ولا تبدأ باستنتاج مسبق."),
        SocChallenge("soc-10", modules[2], levels[1], "فهم IOC", "تم العثور على عنوان IP في قائمة تهديدات قديمة.", "ما الذي يجب فعله قبل اعتباره مؤشراً نشطاً؟", listOf("استخدامه وحده لإثبات اختراق", "التحقق من المصدر والعمر والسياق والسمعة الحالية وربطه بأحداث محلية", "حظره في كل الأنظمة فوراً"), 1, "المؤشر قد يكون قديماً أو مشتركاً أو غير دقيق.", "قيّم المصدر والحداثة والثقة والسياق، ثم اربطه بأدلة محلية قبل إصدار قرار أو حظر واسع."),
        SocChallenge("soc-11", modules[2], levels[2], "تحليل DNS غير معتاد", "جهاز يطلب نطاقاً نادراً، لكن لا توجد أدلة أخرى حتى الآن.", "ما الاستنتاج المهني؟", listOf("تأكيد البرمجية الخبيثة", "مؤشر يستحق جمع السياق: العملية والمالك والتوقيت والتكرار والوجهة", "إغلاق الحادث"), 1, "النطاق النادر ليس دليلاً كافياً وحده.", "اربط DNS بالعملية والجهاز والمستخدم والتوقيت والسلوك اللاحق، ثم قارن بخط الأساس ومصادر السمعة."),
        SocChallenge("soc-12", modules[2], levels[3], "تمييز Tactic وTechnique", "يكتب المحلل تقريراً ويريد تصنيف سلوك رُصد ضمن إطار MITRE ATT&CK.", "ما الفرق العام؟", listOf("Tactic تصف الهدف المرحلي، وTechnique تصف طريقة تحقيقه", "كلاهما اسم منتج", "Technique تعني عنوان IP"), 0, "الأحد يصف لماذا، والآخر كيف.", "التكتيك يصف الهدف الذي يسعى إليه الفاعل في مرحلة، والتقنية تصف الطريقة المستخدمة لتحقيقه. اربط التصنيف بالدليل لا بالتخمين."),
        SocChallenge("soc-13", modules[3], levels[0], "أولويات الاحتواء", "تأكدت حادثة على حساب مستخدم عادي مع جلسة نشطة.", "ما الإجراء الأولي المناسب وفق playbook؟", listOf("إبطال الجلسة والرموز المتأثرة وتقييد الحساب مع حفظ الأدلة", "حذف السجلات", "إيقاف كل خدمات المؤسسة"), 0, "احتوِ الهوية المتأثرة مع المحافظة على الأدلة.", "اتبع خطة الاستجابة: أبطل الجلسات والرموز المتأثرة، وقيّد الحساب، ووثق الأثر واحفظ الأدلة قبل التنظيف."),
        SocChallenge("soc-14", modules[3], levels[1], "سلسلة حيازة الأدلة", "نُسخت سجلات إلى مساحة التحقيق وتداولها أكثر من محلل.", "ما الذي يجب توثيقه؟", listOf("اسم الملف فقط", "المصدر والتوقيت والبصمة ومن جمعها ومن استلمها وأي تغيير", "رأي المحلل فقط"), 1, "يجب إثبات سلامة الدليل ومسار التعامل معه.", "وثّق المصدر والوقت والبصمة والتسليم والاستلام والصلاحيات وأي تحويلات، واحفظ الأصل للقراءة فقط."),
        SocChallenge("soc-15", modules[3], levels[2], "حدود الاحتواء", "توجد أدلة غير مكتملة على خادم إنتاج حرج.", "ما القرار المتوازن؟", listOf("إطفاء الخادم فوراً دائماً", "التنسيق مع مالك الخدمة والاستجابة لتحديد احتواء يقلل الضرر ويحفظ الأدلة", "حذف الحسابات"), 1, "الاحتواء قرار تشغيلي له آثار جانبية.", "وازن بين استمرار الخدمة وانتشار الخطر وحفظ الأدلة، وصعّد للمالك وفريق الاستجابة وفق مصفوفة القرار."),
        SocChallenge("soc-16", modules[3], levels[3], "التعافي والتحقق", "تم عزل أصل وإزالة السبب الظاهر، ويطلب الفريق إعادته للخدمة.", "ما الذي يسبق الإعادة؟", listOf("إعادته فوراً", "التحقق من إزالة السبب وتحديث الضوابط ومراقبة مكثفة وخطة رجوع", "حذف كل التنبيهات"), 1, "التعافي يتضمن تحققاً لا مجرد إعادة التشغيل.", "تأكد من إزالة السبب وتحديث الأنظمة والاعتمادات، واختبر الضوابط وراقب الأصل مع خطة رجوع معتمدة."),
        SocChallenge("soc-17", modules[4], levels[0], "قياس MTTD", "تريد الإدارة قياس متوسط الزمن من بداية نشاط ضار إلى اكتشافه.", "أي مقياس مناسب؟", listOf("MTTD", "MTTR فقط", "عدد الموظفين"), 0, "Detection تعني الاكتشاف.", "MTTD هو متوسط زمن الاكتشاف؛ أما MTTR فيستخدم عادة لقياس زمن الاستجابة أو الاستعادة وفق تعريف المؤسسة."),
        SocChallenge("soc-18", modules[4], levels[1], "اختبار قاعدة كشف", "أنشأت قاعدة SIEM جديدة وتريد التأكد من أنها تعمل دون نشاط ضار.", "ما الاختبار الأفضل؟", listOf("إطلاق هجوم على شبكة حقيقية", "استخدام أحداث اختبار آمنة ومصرح بها مع حالات إيجابية وسلبية", "تعطيل التسجيل"), 1, "تحقق من الكشف ومن عدم الإفراط في التنبيه.", "استخدم بيانات اختبار أو محاكاة معتمدة تشمل حالات ينبغي كشفها وحالات سليمة للتأكد من الدقة والضجيج."),
        SocChallenge("soc-19", modules[4], levels[2], "تحسين جودة الكشف", "قاعدة تنبيه ذات معدل false positive مرتفع.", "ما المسار الصحيح للتحسين؟", listOf("إضافة استثناءات عشوائية", "تحليل أسباب الإيجابيات الكاذبة وتعديل السياق ثم اختبار regression", "حذف القاعدة دون بديل"), 1, "حافظ على تغطية الكشف بعد كل تعديل.", "حلل الحالات، وأضف سياقاً موثوقاً، واختبر عينات سليمة وضارة، ووثق أثر التعديل حتى لا تنخفض التغطية."),
        SocChallenge("soc-20", modules[4], levels[3], "التقرير التنفيذي", "انتهى حادث وطلبت الإدارة تقريراً لاتخاذ قرارات تحسين.", "ما المحتوى الأفضل؟", listOf("أسماء التنبيهات فقط", "الأثر والخط الزمني والأدلة والقرارات والقيود والدروس وملاك الإجراءات", "عدد الحزم فقط"), 1, "التقرير يجب أن يربط الوقائع بالقرارات والتحسين.", "التقرير التنفيذي يوضح الأثر والوقائع والفرضيات والقرارات والقيود والدروس والإجراءات والمالكين والمواعيد.")
    )

    fun hasValidStructure(): Boolean {
        val ids = challenges.map { it.id }
        return challenges.size == 20 && ids.size == ids.toSet().size &&
            modules.size == 5 && modules.all { module -> challenges.count { it.module == module } == 4 } &&
            challenges.all { it.choices.size >= 2 && it.correctIndex in it.choices.indices && it.level in levels }
    }
}

@Composable
fun SocSiemLabsScreen(context: Context, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_soc_siem", Context.MODE_PRIVATE) }
    val completed = remember {
        mutableStateListOf<String>().apply { addAll(prefs.getStringSet("completed_ids", emptySet()) ?: emptySet()) }
    }
    var score by remember { mutableIntStateOf(prefs.getInt("score", 0)) }
    var selectedModule by remember { mutableStateOf(SocSiemCatalog.modules.first()) }
    var taskIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }

    val moduleTasks = SocSiemCatalog.challenges.filter { it.module == selectedModule }
    val task = moduleTasks[taskIndex]
    val total = SocSiemCatalog.challenges.size
    val progress = completed.size.coerceAtMost(total).toFloat() / total.toFloat()

    LaunchedEffect(selectedModule, task.id) {
        selectedAnswer = if (task.id in completed) task.correctIndex else -1
        submitted = task.id in completed
        showHint = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("مختبر SOC وSIEM", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تدريب على تطبيع السجلات وفرز التنبيهات والصيد والتحقيق وهندسة الكشف. البيانات محاكية ولا يوجد اتصال بمنصة SIEM حقيقية.")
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
            SocSiemCatalog.modules.forEach { module ->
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
        Text("تنبيه تحليلي", fontWeight = FontWeight.Bold)
        Text("لا تعتبر IOC أو حدثاً واحداً دليلاً قاطعاً. اربط المصدر والتوقيت والهوية والسياق، وميّز الوقائع عن الفرضيات، واحفظ الأدلة وفق سياسة المؤسسة.")
    }
}
