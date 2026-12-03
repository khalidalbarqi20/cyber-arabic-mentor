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

internal data class SubnetInfo(
    val network: String,
    val broadcast: String,
    val firstHost: String?,
    val lastHost: String?,
    val usableHosts: Long
)

internal object SubnetCalculator {
    fun calculate(cidr: String): SubnetInfo? {
        val parts = cidr.trim().split('/')
        if (parts.size != 2) return null
        val octets = parts[0].split('.')
        if (octets.size != 4) return null
        val bytes = octets.map { it.toIntOrNull()?.takeIf { n -> n in 0..255 } ?: return null }
        val prefix = parts[1].toIntOrNull()?.takeIf { it in 0..32 } ?: return null
        val ip = bytes.fold(0L) { acc, byte -> (acc shl 8) or byte.toLong() }
        val mask = if (prefix == 0) 0L else (0xFFFF_FFFFL shl (32 - prefix)) and 0xFFFF_FFFFL
        val network = ip and mask
        val broadcast = network or (0xFFFF_FFFFL xor mask)
        val hostCount = when {
            prefix >= 31 -> 0L
            else -> (broadcast - network - 1L).coerceAtLeast(0L)
        }
        val first = if (hostCount > 0) network + 1 else null
        val last = if (hostCount > 0) broadcast - 1 else null
        return SubnetInfo(
            network = toIpv4(network),
            broadcast = toIpv4(broadcast),
            firstHost = first?.let(::toIpv4),
            lastHost = last?.let(::toIpv4),
            usableHosts = hostCount
        )
    }

    private fun toIpv4(value: Long): String =
        listOf(24, 16, 8, 0).joinToString(".") { shift -> ((value shr shift) and 255L).toString() }
}

internal data class NetworkChallenge(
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

internal object AdvancedNetworkCatalog {
    val modules = listOf("العنونة وتقسيم الشبكات", "VLAN والتقسيم", "الجدران النارية والتوجيه", "DNS وVPN", "دفاع Wi-Fi وتحليل الحزم")
    val levels = listOf("مبتدئ", "متوسط", "متقدم", "احترافي")
    val challenges = listOf(
        NetworkChallenge("subnet-1", modules[0], levels[0], "تحديد Network ID", "العنوان 192.168.10.34/27 ضمن شبكة تدريبية.", "ما عنوان الشبكة؟", listOf("192.168.10.0", "192.168.10.32", "192.168.10.64"), 1, "حجم الكتلة في الأوكتت الأخير 32.", "القناع /27 يترك 5 بتات للمضيف، وحجم الكتلة 32؛ العنوان 34 يقع في المجال 32–63، لذلك عنوان الشبكة .32."),
        NetworkChallenge("subnet-2", modules[0], levels[1], "حساب Broadcast", "العنوان 10.0.5.200/26 ضمن شبكة محاكاة.", "ما عنوان البث؟", listOf("10.0.5.191", "10.0.5.255", "10.0.5.192"), 1, "حجم الكتلة في الأوكتت الأخير 64.", "شبكة /26 تبدأ عند .192 وتنتهي عند .255؛ عنوان البث هو آخر عنوان في الكتلة."),
        NetworkChallenge("subnet-3", modules[0], levels[2], "عدد العناوين القابلة للاستخدام", "الشبكة 172.16.8.0/23 مخصصة لمعمل افتراضي.", "كم عنوان مضيف تقليدي قابل للاستخدام؟", listOf("254", "510", "512"), 1, "عدد بتات المضيف 9، ثم استثنِ عنوان الشبكة والبث.", "يتبقى 9 بتات للمضيف: 2^9 = 512 عنواناً إجمالياً، وباستثناء الشبكة والبث يكون العدد 510."),
        NetworkChallenge("subnet-4", modules[0], levels[3], "اختيار قناع VLSM", "تحتاج شبكة افتراضية إلى 50 عنوان مضيف، مع حجز عنوان الشبكة والبث.", "ما أصغر بادئة IPv4 تقليدية تستوعب العدد؟", listOf("/27", "/26", "/28"), 1, "قارن 30 و62 عنواناً قابلاً للاستخدام.", "/27 يوفر 30 مضيفاً فقط، بينما /26 يوفر 62؛ لذلك /26 هو أصغر شبكة مناسبة لـ50 مضيفاً."),
        NetworkChallenge("vlan-1", modules[1], levels[0], "عزل شبكة الضيوف", "أجهزة الضيوف لا تحتاج إلا إلى الإنترنت، لكن VLAN الضيوف تصل إلى خادم الملفات الداخلي.", "ما القرار الدفاعي؟", listOf("السماح بالوصول الكامل", "منع الوصول الداخلي افتراضياً والسماح بالإنترنت الضروري فقط", "نقل الخادم إلى شبكة الضيوف"), 1, "طبّق أقل صلاحية بين المناطق.", "اعزل الضيوف عن الشبكات الداخلية، واسمح فقط بالتدفقات المطلوبة مثل DNS والبوابة والإنترنت وفق السياسة."),
        NetworkChallenge("vlan-2", modules[1], levels[1], "حماية شبكة الإدارة", "واجهة إدارة المحول متاحة من شبكة المستخدمين العامة.", "ما التصميم الأفضل؟", listOf("إبقاؤها عامة مع كلمة مرور طويلة", "نقل الإدارة إلى VLAN مخصصة وقصر الوصول على أجهزة الإدارة", "فتح الإدارة عبر Wi-Fi الضيوف"), 1, "افصل مستوى الإدارة عن حركة المستخدمين.", "شبكة إدارة مخصصة مع ACL ومصادقة قوية وتسجيل تقلل سطح الهجوم."),
        NetworkChallenge("vlan-3", modules[1], levels[2], "تقييد Trunk", "وصلة trunk تسمح بمرور جميع VLANs رغم حاجة الطرفين إلى ثلاث شبكات فقط.", "ما التحسين؟", listOf("السماح بكل VLAN لتجنب الأعطال", "قصر allowed VLAN list على الشبكات المطلوبة وضبط native VLAN", "تعطيل التوثيق"), 1, "قلل الشبكات المسموح بمرورها على الوصلة.", "قائمة VLAN محددة تقلل الحركة غير الضرورية، مع ضبط native VLAN غير مستخدمة ومراجعة إعداد الطرفين."),
        NetworkChallenge("vlan-4", modules[1], levels[3], "سياسة Inter-VLAN", "تحتاج VLAN التطبيقات إلى قاعدة بيانات على منفذ خدمة واحد، ولا تحتاج إلى شبكة الإدارة.", "ما السياسة الأنسب؟", listOf("السماح بين جميع الشبكات", "السماح بالتدفق المحدد للتطبيق إلى قاعدة البيانات ومنع الباقي", "السماح من قاعدة البيانات إلى كل VLAN"), 1, "حدد المصدر والوجهة والمنفذ والاتجاه بدقة.", "قواعد بين VLANs يجب أن تسمح بالحد الأدنى من التدفقات الضرورية وتمنع الاتصالات الأخرى افتراضياً."),
        NetworkChallenge("fw-1", modules[2], levels[0], "ترتيب قواعد الجدار الناري", "قائمة القواعد تحتوي سماحاً عاماً قبل قاعدة منع خدمة خطرة.", "ما المشكلة؟", listOf("قد تطابق القاعدة العامة أولاً وتتجاوز المنع", "القواعد لا تُرتب", "الجدار الناري لا يقرأ المنافذ"), 0, "راجع مبدأ first-match في كثير من قوائم ACL.", "في أنظمة تعتمد أول تطابق، يجب وضع القواعد الأكثر تحديداً قبل القواعد العامة مع سياسة افتراضية واضحة."),
        NetworkChallenge("fw-2", modules[2], levels[1], "سياسة الخروج", "خادم تطبيق لا يحتاج إلا إلى DNS وHTTPS إلى وجهات معتمدة، لكن الخروج مفتوح بالكامل.", "ما التحسين؟", listOf("تقييد egress إلى الوجهات والخدمات اللازمة وتسجيل الاستثناءات", "فتح كل المنافذ", "حظر DNS وHTTPS"), 0, "لا تركز على الدخول فقط؛ الخروج مهم أيضاً.", "تقييد حركة الخروج يقلل تسرب البيانات والاتصالات غير المتوقعة، مع استثناءات موثقة ومراقبة."),
        NetworkChallenge("fw-3", modules[2], levels[2], "Stateful مقابل Stateless", "تحتاج سياسة تسمح بردود الاتصالات التي بدأها العميل دون فتح منافذ عشوائية من الخارج.", "أي خاصية تساعد؟", listOf("تتبع حالة الاتصال والسماح بحركة الرد المرتبطة", "السماح بكل حركة واردة", "تعطيل قواعد الخروج"), 0, "فكر في جدول حالة الجلسة.", "الجدار الناري stateful يتتبع حالة الاتصالات ويمكنه السماح بحركة الرد المرتبطة بجلسة مسموحة."),
        NetworkChallenge("fw-4", modules[2], levels[3], "تسجيل الرفض", "تحتاج إلى اكتشاف محاولات الوصول غير المصرح دون إغراق منصة السجلات.", "ما التصميم الأفضل؟", listOf("تسجيل كل حزمة بلا حدود", "تسجيل الرفض المهم مع rate limiting وتجميع وتنبيهات سياقية", "تعطيل التسجيل"), 1, "وازن بين الرؤية وحجم السجلات.", "استخدم تسجيلًا انتقائياً ومحدود المعدل مع سياق المصدر والوجهة والقاعدة، وراقب الأنماط لا الضجيج فقط."),
        NetworkChallenge("dns-1", modules[3], levels[0], "وظيفة DNSSEC", "فريق يعتقد أن DNSSEC يشفر كل استعلام DNS.", "ما التصحيح؟", listOf("DNSSEC يضيف تحققاً من أصالة وسلامة بيانات DNS ولا يشفر النقل بحد ذاته", "DNSSEC يخفي عنوان IP", "DNSSEC بديل عن VPN"), 0, "فرّق بين التوقيع والتشفير.", "DNSSEC يتيح التحقق من أصالة بيانات DNS وسلامتها؛ لا يوفر سرية الاستعلامات بمفرده."),
        NetworkChallenge("dns-2", modules[3], levels[1], "فهم DoH", "الأجهزة تستخدم DNS over HTTPS إلى محلل محدد.", "ما الذي يقدمه DoH أساساً؟", listOf("تشفير نقل استعلام DNS بين العميل والمحلل", "إخفاء جميع حركة الإنترنت", "تشفير محتوى كل التطبيقات"), 0, "الحماية تخص قناة DNS إلى المحلل.", "DoH يحمي استعلام DNS أثناء النقل إلى المحلل، لكنه لا يخفي كل حركة الشبكة ولا يمنع المحلل من رؤية الاستعلام."),
        NetworkChallenge("dns-3", modules[3], levels[2], "تقييم Split Tunneling", "موظفون عن بعد يستخدمون VPN مقسماً؛ بعض الوجهات تمر عبر النفق والبقية عبر الإنترنت المحلي.", "ما أهم نقطة مراجعة؟", listOf("التحقق من الوجهات المستثناة ومخاطر التسرب والسياسة", "اعتبار كل Split Tunnel غير آمن تلقائياً", "إلغاء المصادقة"), 0, "راجع المسارات التي لا تمر عبر VPN.", "Split tunneling قد يحسن الأداء لكنه يتطلب تحديد الوجهات والمخاطر ومراقبة DNS وسياسة حماية الجهاز."),
        NetworkChallenge("dns-4", modules[3], levels[3], "اختيار محلل DNS", "مؤسسة تحتاج سياسة DNS داخلية مع تسجيل ومقاومة العبث.", "ما القرار المناسب؟", listOf("استخدام أي محلل عام دون مراجعة", "اعتماد محللات موثوقة وسياسة واضحة وتسجيل محمي ومراجعة DNSSEC عند الملاءمة", "تعطيل التحقق من الشهادات"), 1, "اجمع الثقة والسياسة والرصد.", "يجب اختيار محلل موثوق وفق متطلبات المؤسسة، وحماية سجلاته، وتطبيق التحقق من أصالة البيانات حيث يدعم ذلك."),
        NetworkChallenge("wifi-1", modules[4], levels[0], "اختيار حماية Wi-Fi", "شبكة مؤسسة صغيرة تريد حماية حديثة وتجنب الإعدادات الضعيفة.", "ما الخيار الأفضل عند توفر دعم الأجهزة؟", listOf("WEP", "WPA3 مع إعداد مناسب، أو WPA2-AES عند تعذر التوافق", "شبكة مفتوحة مع إخفاء SSID"), 1, "إخفاء اسم الشبكة ليس بديلاً عن التشفير.", "استخدم WPA3 حيث يتوفر، أو WPA2-AES عند الحاجة للتوافق. تجنب WEP والشبكات المفتوحة، ولا تعتمد على إخفاء SSID."),
        NetworkChallenge("wifi-2", modules[4], levels[1], "كشف نقطة وصول غير معتمدة", "سجل أصول لاسلكية يقارن BSSID والقناة ونوع الحماية، وظهرت نقطة غير معروفة باسم SSID مشابه.", "ما الدليل الأقوى للفرز؟", listOf("اسم SSID وحده", "مقارنة BSSID وموقع الرصد وإعدادات الحماية مع الأصول المعتمدة", "قوة الإشارة فقط"), 1, "اسم SSID قابل للتقليد.", "اسم الشبكة وقوة الإشارة لا يثبتان الهوية. قارن BSSID وسياق الرصد والإعدادات بسجل الأصول ثم صعّد وفق الإجراء."),
        NetworkChallenge("wifi-3", modules[4], levels[2], "تحليل Deauthentication", "ملف PCAP تدريبي منقح يظهر إطارات deauthentication متكررة.", "ما الاستنتاج الصحيح؟", listOf("هذا وحده يثبت هجوماً ناجحاً", "مؤشر يحتاج ربطاً بالتوقيت ومصدر الإطارات وسجلات العميل قبل الاستنتاج", "لا علاقة له باتصال Wi-Fi"), 1, "إطار واحد أو نمط واحد لا يثبت الأثر وحده.", "إطارات deauthentication قد تكون مؤشراً على اضطراب أو نشاط غير مشروع، لكن يجب ربطها بمصدرها وسياقها وأثرها على العملاء."),
        NetworkChallenge("wifi-4", modules[4], levels[3], "تقرير تحليل PCAP", "حللت ملفاً تدريبياً منقحاً ولاحظت DNS غير معتاد وإعادة اتصال متكررة.", "ما أفضل تقرير؟", listOf("ذكر عدد الحزم فقط", "خط زمني، تدفقات ذات صلة، مؤشرات، حدود التحليل، وفرضيات تحتاج تحققاً", "الجزم بوجود اختراق دون قرائن"), 1, "وثّق الحدود وما لم تستطع إثباته.", "التقرير الجيد يفصل الملاحظة عن الفرضية، ويحدد التدفقات والتوقيت والحدود والبيانات الإضافية المطلوبة.")
    )

    fun hasValidStructure(): Boolean {
        val ids = challenges.map { it.id }
        return challenges.size == 20 && ids.size == ids.toSet().size &&
            modules.size == 5 && modules.all { module -> challenges.count { it.module == module } == 4 } &&
            challenges.all { it.choices.size >= 2 && it.correctIndex in it.choices.indices && it.level in levels }
    }
}

@Composable
fun AdvancedNetworkLabsScreen(context: Context, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_advanced_network", Context.MODE_PRIVATE) }
    val completed = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("completed_ids", emptySet()) ?: emptySet())
        }
    }
    var score by remember { mutableIntStateOf(prefs.getInt("score", 0)) }
    var selectedModule by remember { mutableStateOf(AdvancedNetworkCatalog.modules.first()) }
    var taskIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    var cidrInput by remember { mutableStateOf("192.168.10.34/27") }
    var subnetResult by remember { mutableStateOf(SubnetCalculator.calculate(cidrInput)) }

    val moduleTasks = AdvancedNetworkCatalog.challenges.filter { it.module == selectedModule }
    val task = moduleTasks[taskIndex]
    val total = AdvancedNetworkCatalog.challenges.size
    val progress = completed.size.coerceAtMost(total).toFloat() / total.toFloat()

    LaunchedEffect(selectedModule, task.id) {
        selectedAnswer = if (task.id in completed) task.correctIndex else -1
        submitted = task.id in completed
        showHint = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("مختبر الشبكات المتقدم", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تدريب في العنونة وVLAN والجدران النارية وDNS وVPN ودفاع Wi-Fi. كل السيناريوهات محاكاة ولا تنفذ مسحاً أو اتصالاً بالشبكات.")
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
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("حاسبة IPv4 وCIDR", fontWeight = FontWeight.Bold)
                Text("أدخل عنواناً بصيغة IPv4/Prefix مثل 192.168.10.34/27")
                OutlinedTextField(value = cidrInput, onValueChange = { cidrInput = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("IPv4/CIDR") })
                Button(onClick = { subnetResult = SubnetCalculator.calculate(cidrInput) }) { Text("احسب الشبكة") }
                if (subnetResult == null) {
                    Text("صيغة غير صحيحة. تحقق من الأوكتتات والبادئة من /0 إلى /32.", color = MaterialTheme.colorScheme.error)
                } else {
                    Text("عنوان الشبكة: ${subnetResult?.network}")
                    Text("عنوان البث: ${subnetResult?.broadcast}")
                    Text("أول مضيف: ${subnetResult?.firstHost ?: "لا يوجد نطاق مضيف تقليدي"}")
                    Text("آخر مضيف: ${subnetResult?.lastHost ?: "لا يوجد نطاق مضيف تقليدي"}")
                    Text("عدد المضيفين التقليدي القابل للاستخدام: ${subnetResult?.usableHosts}")
                    Text("ملاحظة: /31 له استخدام خاص لوصلات point-to-point وفق RFC 3021؛ الحاسبة تعرض عدد المضيفين وفق التقسيم التقليدي.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("اختر المجال", fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AdvancedNetworkCatalog.modules.forEach { module ->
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
        Text("مصادر التعلم", fontWeight = FontWeight.Bold)
        Text("اربط مراجع الدروس والمختبرات من قسم مصادر التعلم. لا تستخدم هذه المحاكاة بديلاً عن مختبر مصرح ومعزول.")
    }
}
