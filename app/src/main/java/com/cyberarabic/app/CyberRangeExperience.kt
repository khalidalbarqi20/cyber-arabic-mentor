package com.cyberarabic.app

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val RangeMint = Color(0xFF54E0B0)
private val RangeCyan = Color(0xFF56C7E8)
private val RangeViolet = Color(0xFFAE91FF)
private val RangeAmber = Color(0xFFFFC66D)
private val RangeSurface = Color(0xFF121C2B)
private val RangeSurface2 = Color(0xFF1B293B)

internal fun cyberRangeDarkColorScheme() = darkColorScheme(
    primary = RangeMint, onPrimary = Color(0xFF06251C),
    secondary = RangeCyan, onSecondary = Color(0xFF06202A),
    tertiary = RangeViolet, background = Color(0xFF080D17),
    onBackground = Color(0xFFEAF1FA), surface = RangeSurface,
    onSurface = Color(0xFFEAF1FA), surfaceVariant = RangeSurface2,
    onSurfaceVariant = Color(0xFFB7C5D8), outline = Color(0xFF40516A),
    error = Color(0xFFFF7B83)
)

private data class RangeTrack(val title: String, val detail: String, val icon: ImageVector, val color: Color, val destination: Int)

@Composable
internal fun CyberRangeHomeScreen(context: Context, onNavigate: (Int) -> Unit, onOpenMission: () -> Unit, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_settings", Context.MODE_PRIVATE) }
    val completed = remember { prefs.getStringSet("range_mission_completed", emptySet())?.size ?: 0 }
    var showMore by remember { mutableStateOf(false) }
    val tracks = listOf(
        RangeTrack("الشبكات", "واجهات ومسارات وتشخيص", Icons.Default.Lan, RangeCyan, 17),
        RangeTrack("أمن الويب", "HTTP والجلسات والثغرات", Icons.Default.Language, RangeViolet, 13),
        RangeTrack("Linux وTerminal", "أوامر وصلاحيات حقيقية", Icons.Default.Terminal, RangeMint, 4),
        RangeTrack("SOC والتحليل", "سجلات وتنبيهات وتحقيق", Icons.Default.Security, RangeAmber, 19),
        RangeTrack("أمن Android", "تطبيقات وأذونات", Icons.Default.PhoneAndroid, RangeCyan, 22),
        RangeTrack("الأدلة الجنائية", "آثار رقمية وخط زمني", Icons.Default.FindInPage, RangeViolet, 20)
    )
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("CYBER ARABIC", color = RangeMint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
                Text("ميدان التدريب السيبراني", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("تعلّم بالتنفيذ، لا بالمشاهدة فقط", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Surface(shape = MaterialTheme.shapes.large, color = Color(0xFF12352F)) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Shield, tint = RangeMint, contentDescription = null)
                    Text("LAB", color = RangeMint, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF142C32)), shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("المهمة العملية التالية", color = RangeMint, fontWeight = FontWeight.Bold)
                    Text("VIRTUAL LAB", color = RangeMint, style = MaterialTheme.typography.labelSmall)
                }
                Text("الملف الاحتياطي المكشوف", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("اكتشف ملفاً احتياطياً في مشروع وهمي، حلل الدليل، أثبت الأثر محاكاةً، ثم أصلح المشكلة وتحقق من الإصلاح. لا يحتاج Termux أو اتصالاً بالإنترنت.", color = Color(0xFFC6D9D9))
                Text("6 مراحل • اكتشاف وتحليل وإصلاح وتحقق", color = Color.White, style = MaterialTheme.typography.labelMedium)
                Button(onClick = onOpenMission, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = RangeMint, contentColor = Color(0xFF06251C))) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("دخول المختبر", fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("مسارات التدريب", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("اختر مجالاً", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = when {
                maxWidth >= 900.dp -> 3
                maxWidth >= 600.dp -> 2
                else -> 1
            }
            tracks.chunked(columns).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { track ->
                        Card(Modifier.weight(1f).heightIn(min = 132.dp).clickable { onNavigate(track.destination) }, colors = CardDefaults.cardColors(containerColor = RangeSurface), shape = MaterialTheme.shapes.large) {
                            Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(track.icon, contentDescription = null, tint = track.color)
                                Text(track.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(track.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("فتح المسار ←", color = track.color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    repeat(columns - pair.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Text("وصول سريع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickRangeAction("المحطة الطرفية", Icons.Default.Terminal, Modifier.weight(1f)) { onNavigate(4) }
            QuickRangeAction("المعلّم", Icons.Default.SmartToy, Modifier.weight(1f)) { onNavigate(0) }
            QuickRangeAction("مصادري", Icons.Default.CollectionsBookmark, Modifier.weight(1f)) { onNavigate(15) }
        }
        OutlinedButton(onClick = { showMore = !showMore }, modifier = Modifier.fillMaxWidth()) {
            Icon(if (showMore) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (showMore) "إخفاء بقية الأقسام" else "استعراض بقية الأقسام والوظائف")
        }
        if (showMore) {
            val more = listOf(
                RangeTrack("الأكاديمية", "دروس ومهارات", Icons.Default.School, RangeCyan, 1),
                RangeTrack("مكتبة الأدوات", "الأدوات وطرق الاستخدام", Icons.Default.Build, RangeViolet, 2),
                RangeTrack("تحليل النتائج", "فسّر مخرجات الأوامر", Icons.Default.Analytics, RangeMint, 3),
                RangeTrack("الإعدادات", "الاتصال والخصوصية", Icons.Default.Settings, RangeAmber, 5),
                RangeTrack("التقييمات", "اختبارات مستوى", Icons.Default.Assessment, RangeCyan, 6),
                RangeTrack("المراجعة", "تثبيت المعرفة", Icons.Default.Replay, RangeViolet, 7),
                RangeTrack("التقدم", "إنجازاتك ومستواك", Icons.Default.Insights, RangeMint, 8),
                RangeTrack("سيناريوهات", "تدريب تفاعلي", Icons.Default.SportsEsports, RangeAmber, 9),
                RangeTrack("الثغرات", "الفهم والمعالجة", Icons.Default.BugReport, RangeCyan, 10),
                RangeTrack("تقنيات متقدمة", "مفاهيم وتكتيكات", Icons.Default.Lightbulb, RangeViolet, 11),
                RangeTrack("الألغاز", "تحديات وتحقيق", Icons.Default.Extension, RangeMint, 12),
                RangeTrack("المسارات", "خطط تعلم منظمة", Icons.Default.Route, RangeAmber, 14),
                RangeTrack("المشاريع الختامية", "تطبيق المهارات", Icons.Default.Assignment, RangeCyan, 16),
                RangeTrack("Windows وActive Directory", "بيئات المؤسسات", Icons.Default.Computer, RangeViolet, 18),
                RangeTrack("إدارة الثغرات", "الأولوية والمعالجة", Icons.Default.Security, RangeMint, 21),
                RangeTrack("مخطط الدراسة", "جدولة التعلم", Icons.Default.DateRange, RangeAmber, 23),
                RangeTrack("أمن السحابة", "Cloud وContainers", Icons.Default.Cloud, RangeCyan, 24)
            )
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val columns = when {
                    maxWidth >= 900.dp -> 3
                    maxWidth >= 600.dp -> 2
                    else -> 1
                }
                more.chunked(columns).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { track ->
                            OutlinedCard(Modifier.weight(1f).clickable { onNavigate(track.destination) }) {
                                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(track.icon, tint = track.color, contentDescription = null)
                                    Column(Modifier.weight(1f)) {
                                        Text(track.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(track.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        repeat(columns - pair.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Text("المهام الافتراضية تعمل داخل عالم معزول. التنفيذ الحقيقي عبر Termux مسار اختياري منفصل.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun QuickRangeAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 54.dp), contentPadding = PaddingValues(6.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

private data class RangeMissionStep(val id: String, val title: String, val command: String, val why: String, val explain: String, val expected: String)
private val rangeMissionSteps = listOf(
    RangeMissionStep("pwd", "حدد موقع عملك", "pwd", "قبل الاختبار، اعرف المجلد الذي تعمل داخله لتجنب تنفيذ الأوامر في مكان خاطئ.", "يعرض المسار المطلق لمجلد العمل الحالي ولا يغيّر الملفات.", "تظهر عادةً home الخاصة بتطبيق Termux."),
    RangeMissionStep("whoami", "اعرف هوية المستخدم", "whoami", "الصلاحيات مرتبطة بالحساب الذي ينفذ الأمر.", "يعرض اسم مستخدم العملية. Termux يعمل عادةً بحساب تطبيق معزول وليس root.", "تظهر هوية مستخدم Termux؛ لا تفترض امتلاك صلاحيات root."),
    RangeMissionStep("uname", "اجمع بصمة النظام", "uname -a", "حدد النواة والمعمارية قبل اختيار الأدوات المتوافقة.", "يعرض اسم النواة وإصدارها واسم الجهاز والمعمارية.", "ابحث عن Linux ومعمارية مثل aarch64 إن ظهرت."),
    RangeMissionStep("date", "تحقق من وقت النظام", "date", "توقيت الجهاز مهم عند قراءة السجلات وربط الأحداث زمنياً.", "يعرض التاريخ والوقت المحليين دون تعديل إعدادات الساعة.", "قارن الوقت المعروض بوقت هاتفك، وانتبه للمنطقة الزمنية."),
    RangeMissionStep("storage", "افحص مساحة التخزين", "df -h", "تحتاج أدوات المختبرات إلى مساحة كافية، ونقصها قد يسبب فشل التثبيت أو الحفظ.", "يعرض المساحة المستخدمة والمتاحة لأنظمة الملفات بصيغة مقروءة.", "ابحث عن مساحة متاحة كافية في مسار Termux."),
    RangeMissionStep("files", "استعرض مجلد العمل", "ls -la", "تعرف على الملفات المخفية والأذونات قبل العمل على ملفات المختبر.", "يعرض أسماء الملفات والأذونات والملكية في مجلد العمل دون تعديلها.", "راجع الأذونات والمالك والأسماء؛ لا تحذف أو تعدل شيئاً في هذه الخطوة.")
)

@Composable
internal fun CyberRangeMissionScreen(context: Context, onRunCommand: (String) -> Unit, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_settings", Context.MODE_PRIVATE) }
    var completed by remember { mutableStateOf(prefs.getStringSet("range_mission_completed", emptySet())?.toSet() ?: emptySet()) }
    val step = rangeMissionSteps.firstOrNull { it.id !in completed }
    val clipboard = LocalClipboardManager.current
    val lastCommand = prefs.getString("termux_last_command", "").orEmpty()
    val lastResult = prefs.getString("termux_last_result", "").orEmpty()
    val requestedAt = prefs.getLong("termux_command_requested_at", 0L)
    val resultAt = prefs.getLong("termux_last_result_at", 0L)
    val resultMatches = step != null && lastCommand == step.command && resultAt >= requestedAt && resultAt > 0 && lastResult.contains("رمز الخروج: 0")
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = { onRunCommand("") }) { Text("← العودة للرئيسية") }
        Text("MISSION 01 / LINUX", color = RangeMint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text("فحص بيئة Termux المحلية", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("مهمة عملية على جهازك — أوامر حقيقية عبر Termux، وليست نتائج محاكاة.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        LinearProgressIndicator(progress = { completed.size.toFloat() / rangeMissionSteps.size.toFloat() }, Modifier.fillMaxWidth(), color = RangeMint)
        Text(completed.size.toString() + " من " + rangeMissionSteps.size + " خطوات مكتملة", color = RangeMint, style = MaterialTheme.typography.labelMedium)
        if (step == null) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF12352F))) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.EmojiEvents, tint = RangeMint, contentDescription = null)
                    Text("اكتملت المهمة", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("جمعت معلومات أساسية عن بيئة Termux والنظام المحلي.", color = Color.White)
                }
            }
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = RangeSurface), shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الخطوة " + (completed.size + 1) + " من " + rangeMissionSteps.size, color = RangeMint)
                    Text(step.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("لماذا ننفذها؟", fontWeight = FontWeight.Bold)
                    Text(step.why, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("الأمر الجاهز", fontWeight = FontWeight.Bold)
                    Surface(color = Color(0xFF050A12), shape = MaterialTheme.shapes.medium) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(step.command, Modifier.weight(1f), color = RangeMint)
                            IconButton(onClick = { clipboard.setText(AnnotatedString(step.command)) }) {
                                Icon(Icons.Default.ContentCopy, tint = RangeCyan, contentDescription = "نسخ الأمر")
                            }
                        }
                    }
                    Button(onClick = { onRunCommand(step.command) }, Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Terminal, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("شرح الأمر وخيارات المتابعة")
                    }
                    Text("النسخ والشرح يعملان دون Termux. إذا رغبت بالتنفيذ المباشر، فعّله اختيارياً من مختبر الأوامر؛ وإلا نفّذ الأمر يدوياً في Termux ثم راجع النتيجة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (lastCommand == step.command && lastResult.isNotBlank()) {
                Card(colors = CardDefaults.cardColors(containerColor = RangeSurface2)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("نتيجة Termux الأخيرة", color = RangeCyan, fontWeight = FontWeight.Bold)
                        Text(lastResult.take(2400), style = MaterialTheme.typography.bodySmall)
                        Text("كيف تقرأ النتيجة؟", fontWeight = FontWeight.Bold)
                        Text(step.explain)
                        Text("معيار النجاح", fontWeight = FontWeight.Bold)
                        Text(step.expected, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (resultMatches) {
                            Button(onClick = {
                                completed = completed + step.id
                                prefs.edit().putStringSet("range_mission_completed", completed).apply()
                            }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = RangeMint, contentColor = Color(0xFF06251C))) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("اعتماد الخطوة والانتقال")
                            }
                        } else {
                            Text("لم تثبت نتيجة ناجحة لهذه الخطوة بعد. تحقق من رمز الخروج ثم أعد التنفيذ.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = RangeSurface2)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("شرح ما ستتعلمه", fontWeight = FontWeight.Bold)
                        Text(step.explain)
                        Text("ما الذي تبحث عنه؟", fontWeight = FontWeight.Bold)
                        Text(step.expected, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Text("النطاق: جهازك المحلي وواجهاته فقط. لا يتضمن فحص أجهزة أو شبكات خارج تصريحك.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal object CyberRangeCatalog {
    val missionCommands = rangeMissionSteps.map { it.command }
    val missionIds = rangeMissionSteps.map { it.id }
}
