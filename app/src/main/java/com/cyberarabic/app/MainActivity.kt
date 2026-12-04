package com.cyberarabic.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

private const val PREFS = "cyber_arabic_settings"
private const val DEFAULT_ENDPOINT = ""

data class ChatLine(val fromUser: Boolean, val text: String, val imagePath: String? = null)

class MainActivity : ComponentActivity() {
    private val incomingShare = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incomingShare.value = intent.takeIf { it.action == Intent.ACTION_SEND || it.action == Intent.ACTION_SEND_MULTIPLE }
        setContent {
            CyberArabicApp(this, incomingShare.value) { incomingShare.value = null }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingShare.value = intent.takeIf { it.action == Intent.ACTION_SEND || it.action == Intent.ACTION_SEND_MULTIPLE }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CyberArabicApp(context: Context, incomingShare: Intent? = null, onShareConsumed: () -> Unit = {}) {
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var tab by remember { mutableIntStateOf(25) }
    BackHandler(enabled = tab != 25) { tab = 25 }
    var sectionMenuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(incomingShare) { if (incomingShare != null) tab = 15 }
    var endpoint by remember {
        mutableStateOf(
            prefs.getString("endpoint", DEFAULT_ENDPOINT)
                ?.takeUnless { it == "http://127.0.0.1:8080/v1/chat/completions" }
                ?: DEFAULT_ENDPOINT
        )
    }
    var modelName by remember { mutableStateOf(prefs.getString("model_name", "local-model") ?: "local-model") }
    var input by remember { mutableStateOf("") }
    var pendingImagePath by remember { mutableStateOf<String?>(null) }
    var imageStorageReady by remember { mutableStateOf(false) }
    var draftCommand by remember { mutableStateOf("pwd") }
    var diagnosticInput by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(ChatStore.load(context)) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("لم يتم إعداد خادم المعلّم بعد. افتح الإعدادات وأدخل عنوان خادم متوافقاً مع OpenAI Chat Completions.") }
    var visionStatus by remember { mutableStateOf("لم يتم اختبار دعم الصور بعد.") }
    val scope = rememberCoroutineScope()
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                status = "جارٍ تجهيز الصورة محلياً..."
                val imported = withContext(Dispatchers.IO) {
                    runCatching { AssistantImageStore.importImage(context, uri) }
                }
                imported.onSuccess { newPath ->
                    AssistantImageStore.delete(context, pendingImagePath)
                    pendingImagePath = newPath
                    status = "تم تجهيز الصورة. لن تُرسل إلى الخادم إلا عند الضغط على إرسال."
                }.onFailure { error ->
                    status = "تعذر تجهيز الصورة: ${error.message ?: error.javaClass.simpleName}"
                }
                busy = false
            }
        }
    }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            AssistantImageStore.cleanupUnused(context, messages.mapNotNull { it.imagePath }.toSet())
        }
        imageStorageReady = true
    }
    val tabs = listOf("المعلّم", "الأكاديمية", "الأدوات", "تحليل النتائج", "مختبر الأوامر", "الإعدادات", "الاختبارات", "المراجعة", "التقدم", "التدريب", "الثغرات", "الحيل", "الألغاز", "المختبرات", "المسارات", "مصادر التعلم", "المشاريع الختامية", "الشبكات المتقدمة", "Windows وAD", "SOC وSIEM", "الأدلة الجنائية", "إدارة الثغرات", "أمن Android", "مخطط الدراسة", "أمن السحابة")

    MaterialTheme(colorScheme = cyberRangeDarkColorScheme()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("سايبر عربي", fontWeight = FontWeight.Bold)
                            Text("معلّم الأمن السيبراني", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    navigationIcon = {
                        if (tab != 25) {
                            IconButton(onClick = { tab = 25 }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "رجوع")
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { tab = 25 }) {
                            Icon(Icons.Default.Home, contentDescription = "الرئيسية")
                        }
                        Box {
                            IconButton(onClick = { sectionMenuExpanded = true }) {
                                Icon(Icons.Default.Menu, contentDescription = "الأقسام")
                            }
                            DropdownMenu(
                                expanded = sectionMenuExpanded,
                                onDismissRequest = { sectionMenuExpanded = false }
                            ) {
                                Column(
                                    Modifier.heightIn(max = 560.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("الرئيسية") },
                                        onClick = { tab = 25; sectionMenuExpanded = false },
                                        leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) }
                                    )
                                    listOf(
                                        "المعلّم الذكي" to 0,
                                        "التدريب العملي" to 26,
                                        "مختبرات الشبكات" to 17,
                                        "أمن الويب والمختبرات" to 13,
                                        "SOC والتحليل" to 19,
                                        "مصادر التعلم" to 15,
                                        "الإعدادات" to 5
                                    ).forEach { item ->
                                        DropdownMenuItem(
                                            text = { Text(item.first) },
                                            onClick = { tab = item.second; sectionMenuExpanded = false }
                                        )
                                    }
                                }
                            }
                        }
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.padding(16.dp))
                    }
                )
            }
        ) { padding ->
            when (tab) {
                25 -> CyberRangeHomeScreen(
                    context = context,
                    onNavigate = { tab = it },
                    onOpenMission = { tab = 27 },
                    modifier = Modifier.padding(padding)
                )
                26 -> CyberRangeMissionScreen(
                    context = context,
                    onRunCommand = { command ->
                        if (command.isBlank()) tab = 25 else { draftCommand = command; tab = 4 }
                    },
                    modifier = Modifier.padding(padding)
                )
                27 -> MissionEngineScreen(
                    context = context,
                    onBack = { tab = 25 },
                    modifier = Modifier.padding(padding)
                )
                0 -> AssistantScreen(
                    messages, input, { input = it }, busy, status, pendingImagePath, imageStorageReady,
                    onPickImage = { imagePicker.launch("image/*") },
                    onClearImage = {
                        AssistantImageStore.delete(context, pendingImagePath)
                        pendingImagePath = null
                    },
                    onSend = {
                        val q = input.trim()
                        val imagePath = pendingImagePath
                        if (q.length > AssistantRequestLimits.MAX_MESSAGE_CHARS) {
                            status = "الرسالة طويلة جداً؛ الحد الأقصى 12000 حرف. قسّم المحتوى إلى رسائل أصغر."
                        } else if ((q.isNotEmpty() || imagePath != null) && !busy) {
                            val prompt = q.ifBlank { "حلل الصورة المرفقة، واشرح ما يظهر فيها وما يمكن استنتاجه وحدود الاستنتاج." }
                            val conversation = AssistantHistoryLimits.retainRecent(messages + ChatLine(true, prompt, imagePath))
                            messages = conversation
                            ChatStore.save(context, conversation)
                            input = ""
                            pendingImagePath = null
                            busy = true
                            scope.launch {
                                val result = CyberAssistant.answer(conversation, endpoint, modelName, context)
                                val completedConversation = AssistantHistoryLimits.retainRecent(conversation + ChatLine(false, result))
                                messages = completedConversation
                                ChatStore.save(context, completedConversation)
                                status = if (result.startsWith("تعذر") || result.startsWith("الخادم رفض") || result.startsWith("تم إيقاف إرسال الصورة")) "تعذر الرد؛ راجع تفاصيل الرسالة" else "اكتمل الرد"
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.padding(padding)
                )
                1 -> AcademyScreen(context, Modifier.padding(padding))
                2 -> ToolLibraryScreen(Modifier.padding(padding))
                3 -> ResultAnalysisScreen(diagnosticInput, { diagnosticInput = it }, Modifier.padding(padding))
                4 -> CommandLabScreen(draftCommand, { draftCommand = it }, Modifier.padding(padding))
                5 -> SettingsScreen(
                    endpoint,
                    modelName,
                    onEndpoint = { endpoint = it },
                    onModelName = { modelName = it },
                    onSave = {
                        prefs.edit()
                            .putString("endpoint", endpoint.trim())
                            .putString("model_name", modelName.trim().ifBlank { "local-model" })
                            .apply()
                        status = "تم حفظ إعدادات الخادم والنموذج على الجهاز"
                    },
                    onTest = {
                        scope.launch {
                            status = CyberAssistant.testEndpoint(endpoint)
                        }
                    },
                    onTestVision = {
                        scope.launch {
                            visionStatus = "جارٍ إرسال صورة اختبار اصطناعية..."
                            visionStatus = CyberAssistant.testVision(endpoint, modelName)
                        }
                    },
                    status = status,
                    visionStatus = visionStatus,
                    modifier = Modifier.padding(padding)
                )
                6 -> AssessmentHubScreen(context, Modifier.padding(padding))
                7 -> AdaptiveReviewScreen(context, Modifier.padding(padding))
                8 -> ProgressDashboardScreen(context, Modifier.padding(padding))
                9 -> ScenarioTrainingScreen(context, Modifier.padding(padding))
                10 -> VulnerabilitiesScreen(context, Modifier.padding(padding))
                11 -> ProTechniquesScreen(Modifier.padding(padding))
                12 -> RealWorldPuzzlesScreen(context, Modifier.padding(padding))
                13 -> PracticalLabsScreen(context, Modifier.padding(padding))
                14 -> LearningPathwaysScreen(context, onOpenAcademy = { tab = 1 }, modifier = Modifier.padding(padding))
                15 -> LearningSourcesScreen(context, Modifier.padding(padding), incomingShare, onShareConsumed)
                16 -> CapstoneProjectsScreen(context, Modifier.padding(padding))
                17 -> AdvancedNetworkLabsScreen(context, Modifier.padding(padding))
                18 -> WindowsAdLabsScreen(context, Modifier.padding(padding))
                19 -> SocSiemLabsScreen(context, Modifier.padding(padding))
                20 -> DigitalForensicsLabsScreen(context, Modifier.padding(padding))
                21 -> VulnerabilityManagementLabsScreen(context, Modifier.padding(padding))
                22 -> MobileSecurityLabsScreen(context, Modifier.padding(padding))
                23 -> StudyPlannerScreen(context, Modifier.padding(padding))
                24 -> CloudContainerLabsScreen(context, Modifier.padding(padding))
            }
        }
    }
}

@Composable
fun HomeDashboardScreen(
    sections: List<String>,
    onNavigate: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("الرئيسية", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "مرحباً بك في سايبر عربي. اختر القسم الذي تريد التعلم أو التدريب فيه. يمكنك فتح القائمة من أعلى الشاشة في أي وقت.",
            style = MaterialTheme.typography.bodyLarge
        )
        Card {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("المعلّم الذكي", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("المعلّم يحتاج إلى إعداد خادم متوافق من قسم الإعدادات قبل أن يتمكن من الرد.")
                Button(onClick = { onNavigate(5) }) { Text("إعداد اتصال المعلّم") }
                OutlinedButton(onClick = { onNavigate(0) }) { Text("فتح المحادثة") }
            }
        }
        Text("الأقسام", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        sections.forEachIndexed { index, title ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onNavigate(index) }
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text("فتح", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun AssistantScreen(
    messages: List<ChatLine>,
    input: String,
    onInput: (String) -> Unit,
    busy: Boolean,
    status: String,
    pendingImagePath: String?,
    imageStorageReady: Boolean,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().padding(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(12.dp)) {
                Text("المعلّم الذكي", fontWeight = FontWeight.Bold)
                Text("اسأل بالعربية، أو أرسل أمراً أو نتيجة فحص أو صورة. تحليل الصور يتطلب نموذجاً متعدد الوسائط يدعمه الخادم.")
                Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f), reverseLayout = false) {
            items(messages) { msg ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.Start else Arrangement.End
                ) {
                    Card(
                        Modifier.fillMaxWidth(0.94f).padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (msg.fromUser) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!msg.imagePath.isNullOrBlank()) AssistantImagePreview(msg.imagePath)
                            Text(msg.text)
                        }
                    }
                }
            }
            if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }
        if (pendingImagePath != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AssistantImagePreview(pendingImagePath, Modifier.weight(1f).heightIn(max = 100.dp))
                Text("صورة جاهزة للإرسال", style = MaterialTheme.typography.labelSmall)
                IconButton(onClick = onClearImage, enabled = !busy) {
                    Icon(Icons.Default.Close, contentDescription = "إزالة الصورة")
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPickImage, enabled = !busy && imageStorageReady) {
                Icon(Icons.Default.AttachFile, contentDescription = "إرفاق صورة")
            }
            OutlinedTextField(
                value = input,
                onValueChange = onInput,
                modifier = Modifier.weight(1f),
                placeholder = { Text("اسأل أو الصق نتيجة أمر…") },
                maxLines = 4
            )
            IconButton(onClick = onSend, enabled = !busy && (input.isNotBlank() || pendingImagePath != null)) {
                Icon(Icons.Default.Send, contentDescription = "إرسال")
            }
        }
    }
}

@Composable
private fun AssistantImagePreview(path: String, modifier: Modifier = Modifier) {
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember(path) { mutableStateOf(false) }
    LaunchedEffect(path) {
        val decoded = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(path) }
        if (decoded == null) loadFailed = true else bitmap = decoded
    }
    DisposableEffect(bitmap) {
        onDispose {
            bitmap?.let { if (!it.isRecycled) it.recycle() }
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = "صورة مرفقة",
            modifier = modifier.fillMaxWidth().heightIn(max = 180.dp),
            contentScale = ContentScale.Fit
        )
    } else {
        Text(
            if (loadFailed) "تعذر عرض الصورة أو أن الملف لم يعد متاحاً." else "جارٍ تحميل معاينة الصورة...",
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
fun AcademyScreen(context: Context, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val completedIds = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("training_completed_ids", emptySet()) ?: emptySet())
        }
    }
    var score by remember { mutableIntStateOf(prefs.getInt("training_score", 0)) }
    var domain by remember { mutableStateOf(TrainingCatalog.domains.first()) }
    var level by remember { mutableStateOf(TrainingCatalog.levels.first()) }
    var selectedLessonId by remember { mutableStateOf("") }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var showHint by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val availableLessons = TrainingCatalog.lessons.filter { it.domain == domain && it.level == level }
    val lesson = availableLessons.firstOrNull { it.id == selectedLessonId } ?: availableLessons.first()
    val completedCount = completedIds.size
    val progress = completedCount.toFloat() / TrainingCatalog.lessons.size.toFloat()

    LaunchedEffect(lesson.id) {
        selectedAnswer = -1
        showHint = false
        submitted = false
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("الأكاديمية التفاعلية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تدريب تدريجي في أحد عشر مجالاً وأربعة مستويات. حل السيناريو، اطلب تلميحاً عند الحاجة، ثم راجع تفسير الإجابة.")
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("تقدمك", fontWeight = FontWeight.Bold)
                    Text("$completedCount / ${TrainingCatalog.lessons.size}")
                }
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Text("النقاط: $score  •  الدروس المكتملة: $completedCount", style = MaterialTheme.typography.labelMedium)
                Text("التقدم محفوظ محلياً على هذا الجهاز.", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("1. اختر المجال", fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TrainingCatalog.domains.forEach { item ->
                FilterChip(selected = domain == item, onClick = { domain = item; selectedLessonId = "" }, label = { Text(item) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("2. اختر المستوى", fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TrainingCatalog.levels.forEach { item ->
                FilterChip(selected = level == item, onClick = { level = item; selectedLessonId = "" }, label = { Text(item) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("3. اختر الدرس (${availableLessons.size} دروس في هذا المستوى)", fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            availableLessons.forEach { item ->
                FilterChip(selected = lesson.id == item.id, onClick = { selectedLessonId = item.id }, label = {
                    Text(if (completedIds.contains(item.id)) "✓ ${item.title}" else item.title)
                })
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(lesson.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    AssistChip(onClick = {}, label = { Text(lesson.level) })
                }
                Text(lesson.objective, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                LinkedLearningSources(context, "lesson:${lesson.id}")
                Spacer(Modifier.height(10.dp))
                Text("السيناريو", fontWeight = FontWeight.Bold)
                Text(lesson.scenario)
                Spacer(Modifier.height(12.dp))
                Text(lesson.question, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                lesson.choices.forEachIndexed { index, choice ->
                    OutlinedButton(
                        onClick = { selectedAnswer = index },
                        enabled = !submitted,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedAnswer == index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Text("${index + 1}. $choice", modifier = Modifier.fillMaxWidth())
                    }
                }
                if (!submitted) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showHint = !showHint }) {
                            Icon(Icons.Default.Lightbulb, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (showHint) "إخفاء التلميح" else "أعطني تلميحاً")
                        }
                        Button(onClick = {
                            if (selectedAnswer >= 0) {
                                submitted = true
                                if (selectedAnswer == lesson.correctIndex && !completedIds.contains(lesson.id)) {
                                    completedIds.add(lesson.id)
                                    prefs.edit().putStringSet("training_completed_ids", completedIds.toSet()).apply()
                                    score += 10
                                    prefs.edit().putInt("training_score", score).apply()
                                }
                            }
                        }, enabled = selectedAnswer >= 0) { Text("تحقق من إجابتي") }
                    }
                    if (showHint) {
                        Spacer(Modifier.height(8.dp))
                        Text("تلميح: ${lesson.hint}", color = MaterialTheme.colorScheme.tertiary)
                    }
                } else {
                    val isCorrect = selectedAnswer == lesson.correctIndex
                    Spacer(Modifier.height(10.dp))
                    Text(if (isCorrect) "إجابة صحيحة — أحسنت" else "ليست الإجابة الصحيحة", fontWeight = FontWeight.Bold, color = if (isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    Text("الإجابة الصحيحة: ${lesson.choices[lesson.correctIndex]}")
                    Spacer(Modifier.height(6.dp))
                    Text("التفسير", fontWeight = FontWeight.Bold)
                    Text(lesson.explanation)
                    Spacer(Modifier.height(8.dp))
                    Text("تحدّيك العملي", fontWeight = FontWeight.Bold)
                    Text(lesson.challenge)
                    if (!isCorrect) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            selectedAnswer = -1
                            submitted = false
                            showHint = false
                        }) { Text("أعد المحاولة") }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = {
                        val domainIndex = TrainingCatalog.domains.indexOf(domain)
                        val nextDomain = TrainingCatalog.domains[(domainIndex + 1) % TrainingCatalog.domains.size]
                        domain = nextDomain
                        level = TrainingCatalog.levels.first()
                    }) { Text("انتقل إلى المسار التالي") }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("ضوابط التدريب", fontWeight = FontWeight.Bold)
        Text("التطبيق لا ينفذ أي أمر ولا يفحص شبكات تلقائياً. التمارين مصممة للتعلم والدفاع ومختبرات تملكها أو لديك تصريح واضح لاختبارها.")
    }
}

@Composable
fun ToolLibraryScreen(modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("الكل") }
    val uriHandler = LocalUriHandler.current
    val filtered = remember(query, category) {
        ToolCatalog.tools.filter { tool ->
            (category == "الكل" || tool.category == category) &&
                (query.isBlank() || listOf(tool.name, tool.category, tool.purpose, tool.platforms).any {
                    it.contains(query.trim(), ignoreCase = true)
                })
        }
    }
    Column(modifier.fillMaxSize().padding(12.dp)) {
        Text("مكتبة الأدوات المجانية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(ToolCatalog.tools.size.toString() + " أداة ومورد تعليمي. المجانية لا تعني أن كل الميزات أو المنصات متاحة.")
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("ابحث عن أداة أو وظيفة") })
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ToolCatalog.categories.forEach { item ->
                FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) })
            }
        }
        Text("النتائج: " + filtered.size, style = MaterialTheme.typography.labelMedium)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered) { tool ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(tool.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(tool.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(5.dp))
                        Text(tool.purpose)
                        Spacer(Modifier.height(6.dp))
                        Text("المنصات: " + tool.platforms, style = MaterialTheme.typography.bodySmall)
                        Text("التثبيت / الوصول: " + tool.install, style = MaterialTheme.typography.bodySmall)
                        Text("مثال: " + tool.example, style = MaterialTheme.typography.bodySmall)
                        Text("ملاحظات وقيود: " + tool.notes, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { runCatching { uriHandler.openUri(tool.official) } }) { Text("فتح الموقع الرسمي") }
                    }
                }
            }
        }
    }
}

@Composable
fun ResultAnalysisScreen(input: String, onInput: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var analyzed by remember { mutableStateOf(false) }
    var includeRawInput by remember { mutableStateOf(false) }
    var redactSensitive by remember { mutableStateOf(true) }
    var includeIntegrityFooter by remember { mutableStateOf(true) }
    var redactionPreview by remember { mutableStateOf<RedactionPreview?>(null) }
    var exportStatus by remember { mutableStateOf("") }
    var integrityStatus by remember { mutableStateOf("") }
    val result = remember(input, analyzed) { if (analyzed) ResultAnalyzer.analyze(input) else "" }
    if (redactionPreview != null) {
        val preview = redactionPreview!!
        AlertDialog(
            onDismissRequest = { redactionPreview = null },
            title = { Text("معاينة الإخفاء قبل التصدير") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("العناصر التي تم إخفاؤها: " + preview.redactionCount, fontWeight = FontWeight.Bold)
                    if (preview.categoryCounts.isNotEmpty()) {
                        Text("التوزيع حسب الفئة:")
                        preview.categoryCounts.forEach { (category, count) ->
                            Text("• " + category + ": " + count)
                        }
                    } else {
                        Text("لم تعثر القواعد الحالية على أنماط حساسة معروفة.")
                    }
                    if (preview.rawInputTruncated) {
                        Text("تنبيه: معاينة النص الخام محدودة بأول 100,000 حرف.")
                    }
                    Text("عينة من النص بعد الإخفاء:")
                    Text(
                        preview.redactedText.take(1400),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "هذه معاينة لأنماط معروفة فقط؛ لا تضمن اكتشاف كل الأسرار. راجع التقرير النهائي يدوياً.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { redactionPreview = null }) { Text("إغلاق") }
            }
        )
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri == null) {
            exportStatus = "تم إلغاء التصدير."
        } else {
            scope.launch {
                val writeResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val report = IncidentReportFormatter.format(
                            input,
                            result,
                            includeRawInput,
                            redactSensitive = redactSensitive,
                            includeIntegrityFooter = includeIntegrityFooter
                        )
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(report.toByteArray(Charsets.UTF_8))
                            stream.flush()
                        } ?: error("تعذر فتح ملف التقرير")
                    }
                }
                exportStatus = if (writeResult.isSuccess) "تم حفظ التقرير في الموقع الذي اخترته." else
                    "تعذر حفظ التقرير: ${writeResult.exceptionOrNull()?.message ?: "خطأ غير معروف"}"
            }
        }
    }
    val integrityCheckLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            integrityStatus = "تم إلغاء اختيار التقرير."
        } else {
            scope.launch {
                val checked = withContext(Dispatchers.IO) {
                    runCatching {
                        val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val count = stream.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 2 * 1024 * 1024) { "حجم التقرير يتجاوز حد 2 ميجابايت." }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray().toString(Charsets.UTF_8)
                        } ?: error("تعذر فتح التقرير.")
                        IncidentReportIntegrity.verify(content)
                    }
                }
                integrityStatus = when {
                    checked.isFailure -> "تعذر التحقق: ${checked.exceptionOrNull()?.message ?: "خطأ غير معروف"}"
                    checked.getOrDefault(false) -> "نجحت المطابقة: محتوى التقرير يطابق بصمة SHA-256 المرفقة."
                    else -> "فشل التحقق: البصمة غير موجودة أو لا تطابق محتوى التقرير."
                }
            }
        }
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("محلل مخرجات الطرفية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("الصق رسالة الخطأ أو ناتج الأداة. التحليل محلي داخل التطبيق ولا يرسل النص إلى خادم.")
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = input, onValueChange = { onInput(it); analyzed = false; includeRawInput = false; redactionPreview = null; exportStatus = "" }, modifier = Modifier.fillMaxWidth(), minLines = 5, label = { Text("مخرجات الطرفية أو رسالة الخطأ") })
        Spacer(Modifier.height(8.dp))
        Button(onClick = { analyzed = true }, enabled = input.isNotBlank()) { Text("حلّل النتيجة") }
        if (analyzed) {
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Text(result, Modifier.padding(14.dp))
            }
            Spacer(Modifier.height(8.dp))
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تصدير التقرير", fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeRawInput, onCheckedChange = { includeRawInput = it })
                        Text("تضمين النص الأصلي")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = redactSensitive, onCheckedChange = { redactSensitive = it })
                        Text("إخفاء البيانات الحساسة آلياً قبل الحفظ")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeIntegrityFooter, onCheckedChange = { includeIntegrityFooter = it })
                        Text("إضافة بصمة SHA-256 للتحقق من سلامة التقرير")
                    }
                    Text("البصمة تكشف التغيير العرضي عند مقارنتها بنسخة موثوقة؛ ولا تُعد توقيعاً رقمياً.", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "الإخفاء محلي ويغطي أنماطاً شائعة مثل IPv4 وIPv6 والبريد وJWT ومفاتيح PEM الخاصة وكلمات المرور ومفاتيح API وبيانات اعتماد HTTP وMAC. قد لا يكتشف كل الأسرار؛ راجع الملف يدوياً.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = { redactionPreview = SensitiveDataRedactor.preview(input, result, includeRawInput) },
                        enabled = redactSensitive
                    ) {
                        Text("معاينة النص بعد الإخفاء")
                    }
                    Button(onClick = { exportLauncher.launch("CyberArabic-Incident-Report.md") }) {
                        Text("حفظ تقرير Markdown")
                    }
                    OutlinedButton(
                        onClick = { integrityCheckLauncher.launch(arrayOf("text/markdown", "text/plain", "text/*")) }
                    ) {
                        Text("التحقق من تقرير محفوظ")
                    }
                    if (integrityStatus.isNotBlank()) Text(integrityStatus, style = MaterialTheme.typography.bodySmall)
                    if (exportStatus.isNotBlank()) Text(exportStatus, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("أمثلة للأخطاء التي يتعرف عليها المحلل", fontWeight = FontWeight.Bold)
        listOf("bash: nmap: command not found", "curl: (7) Failed to connect: Connection refused", "ping: Temporary failure in name resolution", "Permission denied", "Network is unreachable", "Unable to locate package").forEach { sample ->
            TextButton(onClick = { onInput(sample); analyzed = true; includeRawInput = false; exportStatus = "" }) { Text(sample) }
        }
        Text("التحليل مبني على أنماط معروفة، وليس تشخيصاً مؤكداً. احذف كلمات المرور ومفاتيح API والبيانات الخاصة قبل لصق السجلات.")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandLabScreen(command: String, onCommand: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val explanation = remember(command) { CommandExplainer.explain(command) }
    val safety = remember(command) { CommandSafetyAnalyzer.analyze(command) }
    val spec = remember(command) { TermuxCommandPolicy.prepare(command) }
    val prefs = remember(context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var executionEnabled by remember { mutableStateOf(prefs.getBoolean("termux_execution_enabled", false)) }
    var termuxInstalled by remember { mutableStateOf(runCatching { context.packageManager.getPackageInfo("com.termux", 0) }.isSuccess) }
    var permissionGranted by remember { mutableStateOf(context.checkSelfPermission("com.termux.permission.RUN_COMMAND") == PackageManager.PERMISSION_GRANTED) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permissionGranted = it }
    var showConfirmation by remember { mutableStateOf(false) }
    var executionStatus by remember { mutableStateOf("الوضع اليدوي مفعّل افتراضياً: انسخ الأمر ونفّذه بنفسك داخل Termux.") }
    var lastResult by remember { mutableStateOf(prefs.getString("termux_last_result", null)) }

    val groups = listOf(
        "معلومات النظام" to listOf("pwd", "whoami", "uname -a", "date", "uptime"),
        "التخزين والملفات" to listOf("df -h", "free -h", "ls", "ls -la"),
        "تشخيص الشبكة المحلية" to listOf("ip addr show", "ip route show", "ping -c 2 127.0.0.1")
    )
    if (showConfirmation && spec != null) {
        AlertDialog(
            onDismissRequest = { showConfirmation = false },
            title = { Text("تأكيد تنفيذ اختياري") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الأمر: " + spec.displayCommand, fontWeight = FontWeight.Bold)
                Text("المسار التنفيذي ثابت، ولا يتم تمرير نص حر إلى shell.")
                Text("الأثر: " + spec.impact)
                Text("هذه الموافقة لهذا الأمر فقط.")
            } },
            confirmButton = { TextButton(onClick = {
                showConfirmation = false
                try {
                    prefs.edit().putString("termux_last_command", spec.displayCommand)
                        .putLong("termux_command_requested_at", System.currentTimeMillis())
                        .remove("termux_last_result").putLong("termux_last_result_at", 0L).apply()
                    TermuxCommandLauncher.launch(context, spec)
                    executionStatus = "أُرسل الطلب إلى Termux. إذا ظهر خطأ allow-external-apps، عطّل التنفيذ المباشر واستخدم النسخ اليدوي؛ لا يؤثر ذلك على التدريب."
                } catch (e: Exception) {
                    executionStatus = "تعذر إرسال الأمر: ${e.message ?: e.javaClass.simpleName}. يمكنك دائماً نسخ الأمر وتشغيله يدوياً."
                }
            }) { Text("أوافق على هذا الأمر فقط") } },
            dismissButton = { TextButton(onClick = { showConfirmation = false }) { Text("إلغاء") } }
        )
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مختبر الأوامر", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تعلّم الأمر أولاً. لا يحتاج النسخ أو الشرح إلى تثبيت Termux أو منح أي صلاحية.")
        OutlinedTextField(value = command, onValueChange = onCommand, modifier = Modifier.fillMaxWidth(), label = { Text("اكتب أمراً تريد فهمه") }, minLines = 1)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("شرح الأمر", fontWeight = FontWeight.Bold)
                Text(explanation)
                Text("مراجعة السلامة: " + when (safety.risk) {
                    CommandRisk.READ_ONLY -> "استعلام محلي — منخفض المخاطر نسبياً"
                    CommandRisk.NETWORK_DIAGNOSTIC -> "تشخيص شبكي — راجع النطاق"
                    CommandRisk.REQUIRES_REVIEW -> "يتطلب مراجعة"
                    CommandRisk.BLOCKED -> "محظور"
                }, color = MaterialTheme.colorScheme.secondary)
                Text(safety.reason, style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(command.trim())) }, enabled = command.isNotBlank(), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("نسخ الأمر")
                    }
                    if (executionEnabled) OutlinedButton(onClick = { if (spec != null) showConfirmation = true }, enabled = spec != null, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("تنفيذ اختياري")
                    }
                }
            }
        }
        Text("مكتبة الأوامر حسب الوظيفة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        groups.forEach { (title, commands) ->
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            commands.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { item ->
                        Card(Modifier.weight(1f).clickable { onCommand(item) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(when(item) {
                                    "pwd" -> "مسار العمل الحالي"
                                    "whoami" -> "هوية المستخدم"
                                    "uname -a" -> "معلومات النواة والمعمارية"
                                    "date" -> "تاريخ ووقت النظام"
                                    "uptime" -> "مدة تشغيل النظام"
                                    "df -h" -> "مساحة أنظمة الملفات"
                                    "free -h" -> "استخدام الذاكرة"
                                    "ls" -> "قائمة الملفات"
                                    "ls -la" -> "الملفات المخفية والأذونات"
                                    "ip addr show" -> "عناوين الواجهات المحلية"
                                    "ip route show" -> "مسارات الشبكة المحلية"
                                    else -> "اختبار loopback داخل الجهاز"
                                }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = { onCommand(item) }) { Text("عرض الشرح") }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("التنفيذ عبر Termux — خيار مستقل", fontWeight = FontWeight.Bold)
                Text("التدريب والنسخ يعملان دون هذا الخيار. لا تطلب صلاحية RUN_COMMAND ولا إعداد allow-external-apps إلا إذا فعّلت التنفيذ بنفسك.")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (executionEnabled) "التنفيذ المباشر مفعّل" else "التنفيذ المباشر متوقف")
                    Switch(checked = executionEnabled, onCheckedChange = {
                        executionEnabled = it
                        prefs.edit().putBoolean("termux_execution_enabled", it).apply()
                        if (!it) executionStatus = "تم إيقاف التنفيذ المباشر. النسخ اليدوي ما زال متاحاً."
                    })
                }
                if (executionEnabled) {
                    Text(if (termuxInstalled) "تم العثور على Termux." else "Termux غير مثبت.")
                    Text(if (permissionGranted) "صلاحية RUN_COMMAND متاحة." else "ستُطلب صلاحية Android فقط عند محاولة التنفيذ.")
                    Text("قد يتطلب Termux تفعيل allow-external-apps=true يدوياً. هذا الإعداد اختياري ولا يغيّره التطبيق.")
                    Button(onClick = {
                        termuxInstalled = runCatching { context.packageManager.getPackageInfo("com.termux", 0) }.isSuccess
                        permissionGranted = context.checkSelfPermission("com.termux.permission.RUN_COMMAND") == PackageManager.PERMISSION_GRANTED
                        when {
                            !termuxInstalled -> executionStatus = "ثبّت Termux أو استخدم النسخ اليدوي."
                            !permissionGranted -> permissionLauncher.launch("com.termux.permission.RUN_COMMAND")
                            spec == null -> executionStatus = "هذا الأمر غير موجود في قائمة التنفيذ المسموحة."
                            else -> showConfirmation = true
                        }
                    }, enabled = spec != null) { Text("مراجعة ثم تنفيذ الأمر الحالي") }
                    Text(executionStatus, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { lastResult = prefs.getString("termux_last_result", null) }) { Text("تحديث النتيجة") }
                        TextButton(onClick = { lastResult = null }) { Text("إخفاء") }
                    }
                    if (!lastResult.isNullOrBlank()) Text(lastResult.orEmpty(), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    endpoint: String,
    modelName: String,
    onEndpoint: (String) -> Unit,
    onModelName: (String) -> Unit,
    onSave: () -> Unit,
    onTest: () -> Unit,
    onTestVision: () -> Unit,
    status: String,
    visionStatus: String,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("الإعدادات والخصوصية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("عنوان خادم متوافق مع OpenAI Chat Completions (مطلوب لتشغيل المعلّم)")
        OutlinedTextField(
            value = endpoint,
            onValueChange = onEndpoint,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("عنوان /v1/chat/completions") },
            minLines = 2
        )
        Text("أدخل عنوان خادم يعمل فعلياً. لا يوجد خادم ذكاء اصطناعي مضمّن أو يعمل تلقائياً داخل التطبيق.")
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = modelName,
            onValueChange = onModelName,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("معرّف النموذج في الخادم") },
            singleLine = true
        )
        Text("لتحليل الصور اختر نموذجاً متعدد الوسائط (Vision) وتأكد أن الخادم يدعم image_url بصيغة Data URL.")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSave) { Text("حفظ") }
            OutlinedButton(onClick = onTest) { Text("اختبار الاتصال") }
        }
        Spacer(Modifier.height(8.dp))
        Card {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اختبار فهم الصور", fontWeight = FontWeight.Bold)
                Text("سينشئ التطبيق صورة صفراء اصطناعية صغيرة ويرسلها إلى الخادم المحدد عند الضغط فقط. لا يستخدم صورك أو ملفاتك الشخصية.")
                OutlinedButton(onClick = onTestVision) { Text("اختبار دعم Vision فعلياً") }
                Text(visionStatus, style = MaterialTheme.typography.bodySmall)
                Text("نجاح الاختبار يعني أن النموذج تعرّف على صورة الاختبار البسيطة؛ لا يضمن دقة قراءة الصور المعقدة أو لقطات الشاشة.", style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("الحالة: $status")
        Spacer(Modifier.height(12.dp))
        Text(
            "الخصوصية: عند إرسال سؤال أو صورة، يرسل التطبيق المحتوى إلى عنوان الخادم الذي أدخلته. الصور لا تُرسل عبر HTTP إلى خادم بعيد؛ استخدم HTTPS للخوادم البعيدة أو loopback للجهاز نفسه. لا ترسل كلمات مرور أو مفاتيح خاصة أو صوراً حساسة."
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "مهم: يجب تشغيل خادم يدعم OpenAI Chat Completions وتحميل نموذج محلي أولاً. دعم النص لا يعني بالضرورة دعم الصور."
        )
    }
}

private object CommandExplainer {
    fun explain(raw: String): String = CommandAnalyzer.explain(raw)
}

private object ChatStore {
    private const val KEY_MESSAGES = "saved_chat_messages"
    fun load(context: Context): List<ChatLine> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MESSAGES, null)
            ?: return listOf(ChatLine(false, "أهلاً بك في سايبر عربي. اكتب سؤالك، أو الصق أمراً أو نتيجة أو رسالة خطأ لتحليلها."))

        return try {
            val array = JSONArray(raw)
            val restored = buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val text = item.optString("text")
                    val imagePath = item.optString("imagePath").takeIf {
                        it.isNotBlank() && AssistantImageStore.isManagedPath(context, it) && File(it).isFile
                    }
                    if (text.isNotBlank()) add(ChatLine(item.optBoolean("fromUser"), text, imagePath))
                }
            }
            AssistantHistoryLimits.retainRecent(restored).ifEmpty {
                listOf(ChatLine(false, "أهلاً بك في سايبر عربي. اكتب سؤالك، أو الصق أمراً أو نتيجة أو رسالة خطأ لتحليلها."))
            }
        } catch (_: Exception) {
            listOf(ChatLine(false, "تعذر استعادة المحادثة السابقة؛ بدأت محادثة جديدة."))
        }
    }

    fun save(context: Context, messages: List<ChatLine>) {
        val array = JSONArray()
        val retained = AssistantHistoryLimits.retainRecent(messages)
        retained.forEach { line ->
            val item = JSONObject().put("fromUser", line.fromUser).put("text", line.text)
            if (!line.imagePath.isNullOrBlank() && AssistantImageStore.isManagedPath(context, line.imagePath)) {
                item.put("imagePath", line.imagePath)
            }
            array.put(item)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MESSAGES, array.toString())
            .apply()
        AssistantImageStore.cleanupUnused(context, retained.mapNotNull { it.imagePath }.toSet())
    }
}

private object CyberAssistant {
    suspend fun answer(conversation: List<ChatLine>, endpoint: String, modelName: String, context: Context): String = withContext(Dispatchers.IO) {
        var activeConnection: HttpURLConnection? = null
        try {
            if (endpoint.isBlank()) return@withContext "لم يتم إعداد الخادم. أدخل عنوان endpoint صالحاً من الإعدادات ثم احفظه."
            val url = URL(endpoint.trim())
            if (!AssistantVisionPayload.permitsEndpoint(url.protocol, url.host, url.userInfo, url.query, url.ref)) {
                return@withContext "تم إيقاف الاتصال: استخدم HTTPS للخادم البعيد أو HTTP على loopback للجهاز نفسه فقط. لا تضع بيانات اعتماد أو رموزاً داخل عنوان URL."
            }
            val recentConversation = conversation.takeLast(24)
            AssistantRequestLimits.validateMessages(recentConversation.map { it.text })?.let {
                return@withContext it
            }
            val currentImagePath = conversation.lastOrNull()
                ?.takeIf { it.fromUser }
                ?.imagePath
                ?.takeIf { AssistantImageStore.isManagedPath(context, it) && File(it).isFile }
            if (currentImagePath != null && !AssistantVisionPayload.permitsImageTransfer(url.protocol, url.host)) {
                return@withContext "تم إيقاف إرسال الصورة: عنوان الخادم ليس HTTPS ولا يشير إلى الجهاز نفسه. استخدم HTTPS أو خادماً محلياً على loopback لحماية الصورة أثناء النقل."
            }
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 7000
                readTimeout = 90000
                doOutput = true
                instanceFollowRedirects = false
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            activeConnection = connection
            val systemPrompt = """
                أنت معلّم أمن سيبراني عربي دقيق. أجب بالعربية الواضحة خطوة بخطوة.
                اشرح الأوامر ومعاملاتها ومخرجاتها والأخطاء. لا تدّع تنفيذ أو فحص شيء.
                اقتصر على التعلم والدفاع والأنظمة المملوكة أو المصرح بها.
                إذا كان الطلب خطراً أو يستهدف طرفاً دون تصريح، ارفض الجزء الضار وقدم بديلاً آمناً.
                لا تطلب كلمات مرور أو مفاتيح خاصة أو بيانات شخصية.
                ميّز بين المعلومة المؤكدة والاحتمال، واطلب تفاصيل البيئة عند الحاجة.
                عند تحليل صورة، صف ما تراه أولاً، وافصل بين الملاحظة والاستنتاج، واذكر ما لا يمكن الجزم به.
            """.trimIndent()
            val payload = JSONObject().apply {
                put("model", modelName.trim().ifBlank { "local-model" })
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    recentConversation.forEach { line ->
                        val content: Any = if (line.fromUser && line.imagePath != null && line.imagePath == currentImagePath) {
                            val base64 = AssistantImageStore.readBase64(context, line.imagePath)
                            AssistantVisionPayload.userContent(line.text, AssistantVisionPayload.dataUrl(base64))
                        } else if (line.imagePath != null && line.imagePath != currentImagePath) {
                            line.text + "\n[صورة أُرفقت في رسالة سابقة ولم تُرسل مجدداً؛ أعد إرفاقها إذا أردت تحليلها مرة أخرى]"
                        } else {
                            line.text
                        }
                        put(
                            JSONObject()
                                .put("role", if (line.fromUser) "user" else "assistant")
                                .put("content", content)
                        )
                    }
                })
                put("temperature", 0.3)
                put("max_tokens", 1200)
                put("stream", false)
            }
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.use { AssistantRequestLimits.readBoundedUtf8(it) }.orEmpty()
            connection.disconnect()
            if (code !in 200..299) {
                if (code == 400 && currentImagePath != null) {
                    "الخادم رفض صيغة الصورة أو أن النموذج المحدد لا يدعم الرؤية متعددة الوسائط (HTTP 400).\nتفاصيل الخادم: " + response.take(900) + "\nاختر نموذج Vision وتحقق من دعم الخادم لـ image_url وData URL."
                } else {
                    "تعذر الاتصال: الخادم أعاد HTTP $code.\nتفاصيل الخادم: " + response.take(1200) + "\nتحقق من عنوان الخادم وتوافق OpenAI Chat Completions."
                }
            } else {
                val json = JSONObject(response)
                json.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.takeIf { !it.isNullOrBlank() }
                    ?: "اتصل الخادم لكنه أعاد استجابة لا تطابق تنسيق OpenAI Chat Completions."
            }
        } catch (e: Exception) {
            "تعذر تجهيز الطلب أو الاتصال بالخادم.\nالسبب: " + (e.message ?: e.javaClass.simpleName) +
                "\nتحقق من الملف المرفق، وتشغيل خادم النموذج، ودعم النموذج لصيغة الطلب."
        } finally {
            activeConnection?.disconnect()
        }
    }

    suspend fun testVision(endpoint: String, modelName: String): String = withContext(Dispatchers.IO) {
        var bitmap: Bitmap? = null
        var connection: HttpURLConnection? = null
        try {
            if (endpoint.isBlank()) return@withContext "لم يتم إعداد الخادم. أدخل عنوان endpoint صالحاً من الإعدادات أولاً."
            val url = URL(endpoint.trim())
            if (!AssistantVisionPayload.permitsEndpoint(url.protocol, url.host, url.userInfo, url.query, url.ref)) {
                return@withContext "تم إيقاف اختبار الصور: استخدم HTTPS للخادم البعيد أو HTTP على loopback للجهاز نفسه فقط."
            }
            bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
                eraseColor(android.graphics.Color.YELLOW)
            }
            val imageBytes = java.io.ByteArrayOutputStream().use { output ->
                if (!bitmap!!.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                    error("تعذر إنشاء صورة الاختبار")
                }
                output.toByteArray()
            }
            val dataUrl = AssistantVisionPayload.dataUrl(
                android.util.Base64.encodeToString(imageBytes, android.util.Base64.NO_WRAP)
            )
            bitmap?.recycle()
            bitmap = null

            val payload = JSONObject().apply {
                put("model", modelName.trim().ifBlank { "local-model" })
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put(
                        "content",
                        "You are a vision compatibility probe. Inspect the image and answer with the color of the square only. Do not guess from the prompt."
                    ))
                    put(JSONObject().put(
                        "role",
                        "user"
                    ).put(
                        "content",
                        AssistantVisionPayload.userContent("What is the color of the square? Answer with one color word.", dataUrl)
                    ))
                })
                put("temperature", 0)
                put("max_tokens", 48)
                put("stream", false)
            }
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 7000
                readTimeout = 30000
                doOutput = true
                instanceFollowRedirects = false
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            connection!!.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection!!.responseCode
            val stream = if (code in 200..299) connection!!.inputStream else connection!!.errorStream
            val response = stream?.use { AssistantRequestLimits.readBoundedUtf8(it) }.orEmpty()
            if (code !in 200..299) {
                if (code == 400) {
                    "فشل اختبار الرؤية (HTTP 400): الخادم أو النموذج رفض صيغة الصورة. تحقق من دعم Vision وimage_url/Data URL. التفاصيل: " + response.take(700)
                } else {
                    "فشل اختبار الرؤية: الخادم أعاد HTTP " + code + ". التفاصيل: " + response.take(700)
                }
            } else {
                val message = JSONObject(response).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                val content = message?.opt("content")
                val answer = when (content) {
                    is String -> content
                    is JSONArray -> (0 until content.length()).mapNotNull {
                        content.optJSONObject(it)?.optString("text")?.takeIf { value -> value.isNotBlank() }
                    }.joinToString(" ")
                    else -> content?.toString().orEmpty()
                }
                when {
                    answer.isBlank() -> "استجاب الخادم، لكن لم يرجع نصاً يمكن تقييمه. تحقق من تنسيق استجابة النموذج."
                    VisionCompatibilityRules.recognizesYellow(answer) ->
                        "نجح اختبار الرؤية المبدئي: النموذج وصف مربع الاختبار بأنه أصفر. هذا يثبت أن هذا الطلب وصل إلى نموذج استجاب للصورة، ولا يضمن دقة تحليلات الصور الأخرى."
                    else ->
                        "وصل الطلب إلى الخادم، لكن النموذج لم يذكر اللون الأصفر المتوقع. قد لا يدعم الرؤية فعلياً أو أن جودة/صيغة الإدخال غير متوافقة. رد النموذج: " + answer.take(500)
                }
            }
        } catch (e: Exception) {
            "تعذر اختبار الرؤية: " + (e.message ?: e.javaClass.simpleName) +
                ". تحقق من عنوان الخادم ومعرّف النموذج ودعم image_url."
        } finally {
            bitmap?.recycle()
            connection?.disconnect()
        }
    }

    suspend fun testEndpoint(endpoint: String): String = withContext(Dispatchers.IO) {
        try {
            if (endpoint.isBlank()) return@withContext "لم يتم إعداد الخادم. أدخل عنوان endpoint صالحاً من الإعدادات أولاً."
            val endpointUrl = URL(endpoint.trim())
            if (!AssistantVisionPayload.permitsEndpoint(endpointUrl.protocol, endpointUrl.host, endpointUrl.userInfo, endpointUrl.query, endpointUrl.ref)) {
                return@withContext "تم إيقاف اختبار الاتصال: استخدم HTTPS للخادم البعيد أو HTTP على loopback للجهاز نفسه فقط."
            }
            val base = endpoint.trim().substringBeforeLast("/chat/completions").trimEnd('/')
            val url = URL("$base/models")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = false
            }
            val code = connection.responseCode
            connection.disconnect()
            if (code in 200..299) "الاتصال ناجح: الخادم يستجيب HTTP $code."
            else "الخادم موجود لكنه أعاد HTTP $code. تحقق من توافق المسار."
        } catch (e: Exception) {
            "فشل الاختبار: ${e.message ?: e.javaClass.simpleName}"
        }
    }
}
