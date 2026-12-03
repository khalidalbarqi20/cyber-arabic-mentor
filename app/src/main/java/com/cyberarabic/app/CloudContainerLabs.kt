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

internal data class CloudContainerChallenge(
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

internal object CloudContainerCatalog {
    val modules = listOf("IAM والهوية السحابية", "تخزين الشبكة والخدمات", "الأسرار والتشفير", "أمن الحاويات وKubernetes", "المراقبة والاستجابة")
    val levels = listOf("مبتدئ", "متوسط", "متقدم", "احترافي")
    val challenges = listOf(
        CloudContainerChallenge("cloudsec-1", modules[0], levels[0], "مبدأ أقل صلاحية", "دور تطبيق سحابي افتراضي يستطيع حذف كل الموارد، بينما يحتاج فقط إلى قراءة سجل واحد.", "ما التحسين؟", listOf("تقييد الدور إلى قراءة السجل المحدد والعمليات الضرورية", "الإبقاء على صلاحيات المالك", "مشاركة حساب الجذر"), 0, "ابدأ من المهمة الفعلية التي يحتاجها التطبيق.", "صمم سياسة IAM ضيقة على المورد والإجراء المطلوبين، واختبرها دورياً بدلاً من منح صلاحيات واسعة."),
        CloudContainerChallenge("cloudsec-2", modules[0], levels[1], "هوية حمل العمل", "خدمة تعمل على منصة سحابية تستخدم مفتاح وصول طويل الأجل محفوظاً في إعدادات التطبيق.", "ما التصميم الأفضل؟", listOf("هوية حمل عمل أو دور مؤقت قصير العمر", "نسخ المفتاح إلى كل خادم", "إرسال المفتاح في URL"), 0, "تجنب الأسرار الثابتة متى توفرت هوية مُدارة.", "استخدم هوية حمل العمل أو دوراً مؤقتاً يحدده مزود السحابة، مع نطاق صلاحيات ضيق وتدوير تلقائي عند الحاجة."),
        CloudContainerChallenge("cloudsec-3", modules[0], levels[2], "مراجعة سياسة IAM", "سياسة افتراضية تستخدم wildcard على كل الإجراءات والموارد.", "ما الخطر؟", listOf("توسيع الصلاحيات أكثر من الحاجة وصعوبة تحديد أثرها", "تحسين الرصد", "تشفير البيانات تلقائياً"), 0, "راجع نطاق Action وResource وCondition.", "استخدم إجراءات وموارد وشروطاً محددة، وراجع السياسات الموروثة والروابط بين الأدوار والحسابات."),
        CloudContainerChallenge("cloudsec-4", modules[0], levels[3], "الثقة بين الحسابات", "حساب خارجي يستطيع افتراض دور داخلي دون قيود كافية على الجهة الطالبة.", "ما الضابط المناسب؟", listOf("تحديد Principal موثوق وشروط سياقية ومراجعة دورية للثقة", "السماح لكل الحسابات", "تعطيل التسجيل"), 0, "الثقة المتبادلة يجب أن تكون محددة.", "قيد الجهات التي تستطيع افتراض الدور، واستخدم شروطاً وسياقاً موثوقاً وسجلات تدقيق ومراجعات دورية."),
        CloudContainerChallenge("cloudsec-5", modules[1], levels[0], "منع التخزين العام", "حاوية تخزين افتراضية تحتوي ملفات داخلية ويمكن الوصول إليها دون مصادقة.", "ما الإجراء الأول؟", listOf("إغلاق الوصول العام والتحقق من السجلات ونطاق البيانات", "تغيير اسم الحاوية فقط", "تركها إذا كان الرابط صعب التخمين"), 0, "الرابط غير المتوقع ليس وسيلة تحكم بالوصول.", "امنع الوصول العام افتراضياً، وراجع من وصل إلى البيانات، وصنف المحتوى، ثم طبّق مشاركة صريحة محدودة."),
        CloudContainerChallenge("cloudsec-6", modules[1], levels[1], "تشفير البيانات المخزنة", "خدمة تخزين تحتوي بيانات حساسة ولا توجد سياسة واضحة للتشفير.", "ما التصميم الأفضل؟", listOf("تشفير at-rest مع إدارة مفاتيح وصلاحيات وصول ومراجعة", "الاعتماد على اسم ملف غير واضح", "إيقاف النسخ الاحتياطي"), 0, "التشفير يحتاج إدارة مفاتيح لا مجرد تفعيل زر.", "فعّل التشفير أثناء التخزين، وحدد ملكية المفاتيح وتدويرها والوصول إليها وسجلات استخدامها."),
        CloudContainerChallenge("cloudsec-7", modules[1], levels[2], "تقسيم الشبكة السحابية", "خدمة قاعدة بيانات لا تحتاج اتصالاً مباشراً من الإنترنت العام.", "ما التصميم المناسب؟", listOf("شبكة خاصة وقواعد وصول من خدمات محددة فقط", "عنوان عام مع كلمة مرور قوية فقط", "فتح كل المنافذ"), 0, "قلل مسارات الوصول إلى الخدمة.", "ضع قاعدة البيانات في شبكة خاصة، واسمح من مصادر وخدمات محددة، واستخدم اتصالاً مشفراً ومراقبة."),
        CloudContainerChallenge("cloudsec-8", modules[1], levels[3], "قواعد الخروج", "خدمة داخلية تحتاج الاتصال بواجهات API محددة لكنها تملك خروجاً غير مقيد.", "ما التحسين؟", listOf("تقييد egress إلى الوجهات والخدمات المعتمدة مع مراقبة", "السماح بكل الوجهات", "إيقاف سجلات الشبكة"), 0, "الحركة الصادرة جزء من سطح الهجوم.", "حدد الوجهات والبوابات المطلوبة، وراقب الاستثناءات، واحتفظ بخطة لتحديث القواعد عند تغير الاعتماديات."),
        CloudContainerChallenge("cloudsec-9", modules[2], levels[0], "حماية الأسرار", "كلمة مرور قاعدة بيانات موجودة في مستودع شيفرة.", "ما الإجراء؟", listOf("إلغاؤها وتدويرها ثم نقل السر إلى مدير أسرار", "تغيير اسم الملف", "تشفيرها بترميز Base64"), 0, "اعتبر السر مكشوفاً بمجرد دخوله للمستودع.", "أبطل السر ودوّره، وافحص السجل والإصدارات السابقة، واستخدم مدير أسرار وصلاحيات وصول محدودة."),
        CloudContainerChallenge("cloudsec-10", modules[2], levels[1], "تدوير المفاتيح", "مفتاح تشفير قديم يستخدمه عدد من الخدمات.", "ما خطة التدوير السليمة؟", listOf("تدوير مفاجئ دون فحص الاعتماديات", "تحديد المستهلكين ودعم فترة انتقال واختبار الاسترجاع ثم إبطال القديم", "مشاركة المفتاح الجديد بالبريد العام"), 1, "التدوير عملية انتقال وإبطال وليست استبدال قيمة فقط.", "احصر المستهلكين، وأنشئ انتقالاً آمناً، واختبر فك التشفير والاستعادة، ثم ألغِ المفتاح القديم وفق خطة موثقة."),
        CloudContainerChallenge("cloudsec-11", modules[2], levels[2], "تحديد مسؤولية KMS", "تحتاج الخدمة إلى تشفير بيانات لكن فريق التطبيق لا ينبغي أن يقرأ مفتاح التشفير مباشرة.", "ما النموذج الأفضل؟", listOf("استخدام خدمة إدارة مفاتيح وسياسات وصول دقيقة وعمليات تشفير عبر API", "وضع المفتاح في التطبيق", "تعطيل سجلات استخدام المفتاح"), 0, "افصل إدارة المفتاح عن بيانات التطبيق.", "استخدم KMS مع صلاحيات تشفير وفك محددة، وسجلات تدقيق وتدوير وفصل مهام مناسب."),
        CloudContainerChallenge("cloudsec-12", modules[2], levels[3], "النسخ الاحتياطي للمفاتيح", "تريد المؤسسة حماية مفاتيحها من الفقد مع منع استخدامها غير المصرح.", "ما التوازن الصحيح؟", listOf("نسخ المفتاح إلى ملف عام", "خطة استعادة محمية ومقيدة ومختبرة مع فصل الصلاحيات", "عدم وجود أي خطة استعادة"), 1, "التوفر والحماية مطلبان معاً.", "حدد آلية استعادة معتمدة ومحمية، وفصل صلاحيات، وتدقيقاً واختباراً دورياً دون كشف المفاتيح."),
        CloudContainerChallenge("cloudsec-13", modules[3], levels[0], "تقليل حجم صورة الحاوية", "صورة حاوية تضم أدوات بناء ومترجمات لا يحتاجها التطبيق وقت التشغيل.", "ما التحسين؟", listOf("استخدام صورة تشغيل minimal وmulti-stage build", "إضافة أدوات أكثر", "تشغيل الحاوية كـ root"), 0, "قلل الحزم والبرامج الموجودة في الصورة النهائية.", "استخدم بناء متعدد المراحل وصورة تشغيل صغيرة لتقليل سطح الهجوم والحزم غير اللازمة."),
        CloudContainerChallenge("cloudsec-14", modules[3], levels[1], "تشغيل الحاوية دون Root", "خدمة لا تحتاج امتيازات النظام لكنها تعمل داخل الحاوية كـ root.", "ما التوصية؟", listOf("تشغيلها بمستخدم غير مميز مع أقل قدر من capabilities", "منح privileged mode", "مشاركة socket المضيف بلا حاجة"), 0, "قلل امتيازات العملية وواجهات المضيف.", "شغّل الحاوية كمستخدم غير root، وأسقط القدرات غير اللازمة، وتجنب privileged mode ومشاركة موارد المضيف بلا ضرورة."),
        CloudContainerChallenge("cloudsec-15", modules[3], levels[2], "حماية سلسلة توريد الصور", "صورة حاوية من مصدر خارجي لا تحتوي على معلومات منشأ أو فحص مكونات.", "ما الممارسة الأفضل؟", listOf("التحقق من المصدر والتوقيع وSBOM وفحص الثغرات وتثبيت digest", "استخدام latest دائماً", "تعطيل فحص الاعتماديات"), 0, "اعرف ما الذي بنيت منه الصورة ومن أين جاءت.", "تحقق من المصدر والتوقيع، واحتفظ بـSBOM، وافحص المكونات، وثبّت digest لتقليل تغيّر المحتوى غير المتوقع."),
        CloudContainerChallenge("cloudsec-16", modules[3], levels[3], "RBAC في Kubernetes", "حساب خدمة داخل namespace يحتاج قراءة ConfigMap واحدة لكنه يملك cluster-admin.", "ما التعديل؟", listOf("Role وRoleBinding محدودان بالـnamespace والموارد المطلوبة", "الإبقاء على cluster-admin", "مشاركة حساب مسؤول العنقود"), 0, "لا تمنح صلاحية على مستوى العنقود إذا كانت المهمة محلية.", "استخدم Role وRoleBinding بأقل صلاحية في النطاق المطلوب، وراجع حسابات الخدمة والرموز."),
        CloudContainerChallenge("cloudsec-17", modules[4], levels[0], "تفعيل سجلات التدقيق", "تغيرت سياسة IAM دون معرفة المنفذ أو التوقيت.", "ما المطلوب؟", listOf("تفعيل سجلات تدقيق مركزية محمية للتغييرات الحساسة", "إيقاف السجلات", "الاعتماد على الذاكرة"), 0, "يجب أن تعرف من غيّر ماذا ومتى.", "اجمع سجلات الإدارة والهوية مركزياً، واحمها من العبث، وحدد الاحتفاظ والتنبيهات على التغييرات الحساسة."),
        CloudContainerChallenge("cloudsec-18", modules[4], levels[1], "تنبيه على التخزين العام", "تريد اكتشاف أي حاوية تخزين تتحول إلى عامة.", "ما الضابط المناسب؟", listOf("فحص وضعية الإعداد باستمرار مع تنبيه ومالك ومعالجة", "مراجعة يدوية مرة كل عدة سنوات", "إخفاء اسم الحاوية"), 0, "التهيئة السحابية تتغير باستمرار.", "استخدم مراقبة وضعية مستمرة وسياسات تمنع الإعدادات العامة غير المعتمدة، مع تنبيه ومالك للإصلاح."),
        CloudContainerChallenge("cloudsec-19", modules[4], levels[2], "الاستجابة لتسرب سر", "تأكد تسرب مفتاح سحابي إلى مستودع عام.", "ما التسلسل الأولي؟", listOf("إبطال المفتاح وتدويره وتحديد الاستخدام من السجلات ثم تقليل الأثر", "حذف المستودع فقط", "انتظار انتهاء المفتاح"), 0, "إزالة النص لا تلغي المفتاح الذي تسرب.", "أبطل المفتاح فوراً، ودوّره، وافحص سجلات الاستخدام والموارد المتأثرة، ثم راجع سبب التسرب وضوابط منع التكرار."),
        CloudContainerChallenge("cloudsec-20", modules[4], levels[3], "مراجعة وضعية السحابة", "تريد بناء لوحة قياس أمان للخدمات السحابية والحاويات.", "ما المؤشرات المفيدة؟", listOf("تغطية الأصول، الانحرافات، الصلاحيات الواسعة، الأسرار المكشوفة، الثغرات وزمن المعالجة", "عدد الموارد فقط", "حجم التخزين فقط"), 0, "اجمع الرؤية والامتثال والاستجابة.", "المؤشرات الجيدة تقيس التغطية والانحرافات والصلاحيات والأسرار والثغرات وزمن المعالجة مع ملاك واضحين وخطة تحسين.")
    )

    fun hasValidStructure(): Boolean {
        val ids = challenges.map { it.id }
        return challenges.size == 20 && ids.size == ids.toSet().size &&
            modules.size == 5 && modules.all { module -> challenges.count { it.module == module } == 4 } &&
            challenges.all { it.choices.size >= 2 && it.correctIndex in it.choices.indices && it.level in levels }
    }
}

@Composable
fun CloudContainerLabsScreen(context: Context, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_cloud_container", Context.MODE_PRIVATE) }
    val completed = remember {
        mutableStateListOf<String>().apply { addAll(prefs.getStringSet("completed_ids", emptySet()) ?: emptySet()) }
    }
    var score by remember { mutableIntStateOf(prefs.getInt("score", 0)) }
    var selectedModule by remember { mutableStateOf(CloudContainerCatalog.modules.first()) }
    var taskIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }

    val moduleTasks = CloudContainerCatalog.challenges.filter { it.module == selectedModule }
    val task = moduleTasks[taskIndex]
    val total = CloudContainerCatalog.challenges.size
    val progress = completed.size.coerceAtMost(total).toFloat() / total.toFloat()

    LaunchedEffect(selectedModule, task.id) {
        selectedAnswer = if (task.id in completed) task.correctIndex else -1
        submitted = task.id in completed
        showHint = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("مختبر أمن السحابة والحاويات", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تدريب على IAM والتخزين والشبكات والأسرار والحاويات وKubernetes. جميع الحالات محاكاة ولا تتصل بحساب سحابي أو عنقود حقيقي.")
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
            CloudContainerCatalog.modules.forEach { module ->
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
        Text("مبادئ الحماية", fontWeight = FontWeight.Bold)
        Text("لا تستخدم صلاحيات واسعة أو أسراراً ثابتة، ولا تشغّل الحاويات كـ root دون ضرورة. تحقق من المصدر والتوقيع وSBOM، وطبّق أقل صلاحية ومراقبة مركزية.")
    }
}
