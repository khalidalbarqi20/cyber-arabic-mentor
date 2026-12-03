package com.cyberarabic.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val PREFS = "cyber_arabic_settings"
private const val DEFAULT_ENDPOINT = "http://127.0.0.1:8080/v1/chat/completions"

data class ChatLine(val fromUser: Boolean, val text: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CyberArabicApp(applicationContext) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CyberArabicApp(context: Context) {
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var tab by remember { mutableIntStateOf(0) }
    var endpoint by remember { mutableStateOf(prefs.getString("endpoint", DEFAULT_ENDPOINT) ?: DEFAULT_ENDPOINT) }
    var input by remember { mutableStateOf("") }
    var draftCommand by remember { mutableStateOf("nmap -sV 127.0.0.1") }
    var messages by remember { mutableStateOf(ChatStore.load(context)) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("المساعد المحلي غير متصل حتى تضبط خادم النموذج وتشغّله.") }
    val scope = rememberCoroutineScope()
    val tabs = listOf("المعلّم", "الأكاديمية", "الأدوات", "مختبر الأوامر", "الإعدادات")

    MaterialTheme(colorScheme = darkColorScheme()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("سايبر عربي", fontWeight = FontWeight.Bold)
                            Text("معلّم الأمن السيبراني", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    actions = { Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.padding(16.dp)) }
                )
            },
            bottomBar = {
                NavigationBar {
                    tabs.forEachIndexed { i, title ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = {
                                Icon(
                                    listOf(Icons.Default.SmartToy, Icons.Default.School, Icons.Default.Build, Icons.Default.Terminal, Icons.Default.Settings)[i],
                                    contentDescription = null
                                )
                            },
                            label = { Text(title) }
                        )
                    }
                }
            }
        ) { padding ->
            when (tab) {
                0 -> AssistantScreen(
                    messages, input, { input = it }, busy, status,
                    onSend = {
                        val q = input.trim()
                        if (q.isNotEmpty() && !busy) {
                            val conversation = messages + ChatLine(true, q)
                            messages = conversation
                            ChatStore.save(context, conversation)
                            input = ""
                            busy = true
                            scope.launch {
                                val result = CyberAssistant.answer(conversation, endpoint)
                                val completedConversation = conversation + ChatLine(false, result)
                                messages = completedConversation
                                ChatStore.save(context, completedConversation)
                                status = if (result.startsWith("تعذر الاتصال")) "الخادم غير متصل" else "اكتمل الرد"
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.padding(padding)
                )
                1 -> AcademyScreen(Modifier.padding(padding))
                2 -> ToolsScreen(Modifier.padding(padding))
                3 -> CommandLabScreen(draftCommand, { draftCommand = it }, Modifier.padding(padding))
                else -> SettingsScreen(
                    endpoint,
                    onEndpoint = { endpoint = it },
                    onSave = {
                        prefs.edit().putString("endpoint", endpoint.trim()).apply()
                        status = "تم حفظ عنوان الخادم على الجهاز"
                    },
                    onTest = {
                        scope.launch {
                            status = CyberAssistant.testEndpoint(endpoint)
                        }
                    },
                    status = status,
                    modifier = Modifier.padding(padding)
                )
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
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().padding(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(12.dp)) {
                Text("المعلّم الذكي", fontWeight = FontWeight.Bold)
                Text("اسأل بالعربية، أو أرسل أمراً أو نتيجة فحص أو رسالة خطأ. يتطلب الرد التوليدي تشغيل خادم نموذج محلي.")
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
                        Text(msg.text, Modifier.padding(12.dp))
                    }
                }
            }
            if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = onInput,
                modifier = Modifier.weight(1f),
                placeholder = { Text("اسأل أو الصق نتيجة أمر…") },
                maxLines = 4
            )
            IconButton(onClick = onSend, enabled = !busy && input.isNotBlank()) {
                Icon(Icons.Default.Send, contentDescription = "إرسال")
            }
        }
    }
}

@Composable
fun AcademyScreen(modifier: Modifier = Modifier) {
    val lessons = listOf(
        "1. أساسيات Linux والطرفية" to "المسارات والملفات والصلاحيات والأوامر الأساسية. جرّب pwd وls وwhoami.",
        "2. أساسيات الشبكات" to "IPv4 وIPv6 وMAC وDNS وTCP/UDP والمنافذ وعناوين loopback.",
        "3. أدوات الاستكشاف" to "مقدمة في nmap وcurl وdig وip مع الالتزام بالأهداف المملوكة أو المصرح بها.",
        "4. قراءة نتائج الفحص" to "معاني open وclosed وfiltered، والفرق بين الملاحظة والاستنتاج.",
        "5. أمن الأنظمة" to "التحديثات، أقل الصلاحيات، الجدران النارية، والسجلات.",
        "6. مختبرات CTF" to "التدريب داخل مختبر محلي أو منصة مصرح بها، دون استهداف أنظمة الغير."
    )
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("مسارك التعليمي", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("محتوى تأسيسي منظم. هذه ليست بعدُ منصة دروس تفاعلية كاملة.")
        Spacer(Modifier.height(12.dp))
        lessons.forEach { (title, desc) ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(title, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(desc)
                }
            }
        }
    }
}

@Composable
fun CommandLabScreen(command: String, onCommand: (String) -> Unit, modifier: Modifier = Modifier) {
    val explanation = remember(command) { CommandExplainer.explain(command) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("مختبر شرح الأوامر", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تحليل تعليمي فقط؛ التطبيق لا ينفذ الأوامر.")
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = command,
            onValueChange = onCommand,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("اكتب أمراً تريد فهمه") },
            minLines = 2
        )
        Spacer(Modifier.height(10.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp)) {
                Text("الشرح", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(explanation)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("أمثلة للتجربة", fontWeight = FontWeight.Bold)
        listOf("pwd", "ls -la", "ip addr", "whoami", "nmap -sV 127.0.0.1", "curl -I https://example.com", "dig example.com", "ping -c 4 127.0.0.1").forEach {
            TextButton(onClick = { onCommand(it) }) { Text(it) }
        }
    }
}

@Composable
fun SettingsScreen(
    endpoint: String,
    onEndpoint: (String) -> Unit,
    onSave: () -> Unit,
    onTest: () -> Unit,
    status: String,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("الإعدادات والخصوصية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("عنوان خادم llama.cpp المتوافق مع OpenAI API")
        OutlinedTextField(
            value = endpoint,
            onValueChange = onEndpoint,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("عنوان /v1/chat/completions") },
            minLines = 2
        )
        Text("مثال على خادم يعمل على الجهاز نفسه: $DEFAULT_ENDPOINT")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSave) { Text("حفظ") }
            OutlinedButton(onClick = onTest) { Text("اختبار الاتصال") }
        }
        Spacer(Modifier.height(12.dp))
        Text("الحالة: $status")
        Spacer(Modifier.height(12.dp))
        Text(
            "الخصوصية: عند إرسال سؤال، يرسله التطبيق إلى عنوان الخادم الذي أدخلته. لا يوجد خادم سحابي افتراضي ولا مفتاح API مضمّن. لا تستخدم عنواناً عاماً غير موثوق ولا ترسل كلمات مرور أو مفاتيح خاصة."
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "مهم: يجب تشغيل llama.cpp server وتحميل نموذج محلي أولاً. وجود العنوان وحده لا يعني أن الذكاء الاصطناعي يعمل."
        )
    }
}


@Composable
fun ToolsScreen(modifier: Modifier = Modifier) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("الكل") }
    val filtered = remember(query, category) {
        CyberToolCatalog.tools.filter { tool ->
            (category == "الكل" || tool.category == category) &&
                (query.isBlank() || listOf(tool.name, tool.category, tool.platforms, tool.purpose, tool.cost)
                    .any { it.contains(query.trim(), ignoreCase = true) })
        }
    }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text("مكتبة الأدوات المجانية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("أدوات حقيقية للتعلم والفحص الدفاعي. اقرأ القيود قبل التثبيت أو الاستخدام.")
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ابحث باسم الأداة أو وظيفتها") }, singleLine = true)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CyberToolCatalog.categories.forEach { item ->
                FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) })
            }
        }
        Text("${filtered.size} أداة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            items(filtered, key = { it.name }) { tool ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(tool.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            AssistChip(onClick = { category = tool.category }, label = { Text(tool.category) })
                        }
                        Text(tool.cost, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("الأنظمة: ${tool.platforms}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(5.dp))
                        Text(tool.purpose)
                        Spacer(Modifier.height(6.dp))
                        Text("مثال تعليمي", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                            Text(tool.example, Modifier.fillMaxWidth().padding(8.dp), style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text("ملاحظة وحدود: ${tool.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        CyberToolCatalog.officialLinks[tool.name]?.let { officialUrl ->
                            TextButton(onClick = { uriHandler.openUri(officialUrl) }) {
                                Text("الموقع الرسمي / التنزيل")
                            }
                        }
                    }
                }
            }
            if (filtered.isEmpty()) item { Text("لا توجد نتائج مطابقة. جرّب كلمة بحث أخرى أو اختر «الكل».", Modifier.padding(16.dp)) }
            item {
                Text("ملاحظة: كلمة «مجاني» لا تعني أن كل الإضافات أو الخدمات أو الميزات مجانية. بعض الأدوات لها خطط مدفوعة أو قيود حسب النظام. تحقق دائماً من الموقع الرسمي والترخيص قبل التثبيت.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
    }
}

private object CommandExplainer {
    fun explain(raw: String): String = CommandAnalyzer.explain(raw)
}

private object ChatStore {
    private const val KEY_MESSAGES = "saved_chat_messages"
    private const val MAX_SAVED_MESSAGES = 100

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
                    if (text.isNotBlank()) add(ChatLine(item.optBoolean("fromUser"), text))
                }
            }
            restored.ifEmpty {
                listOf(ChatLine(false, "أهلاً بك في سايبر عربي. اكتب سؤالك، أو الصق أمراً أو نتيجة أو رسالة خطأ لتحليلها."))
            }
        } catch (_: Exception) {
            listOf(ChatLine(false, "تعذر استعادة المحادثة السابقة؛ بدأت محادثة جديدة."))
        }
    }

    fun save(context: Context, messages: List<ChatLine>) {
        val array = JSONArray()
        messages.takeLast(MAX_SAVED_MESSAGES).forEach { line ->
            array.put(JSONObject().put("fromUser", line.fromUser).put("text", line.text))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MESSAGES, array.toString())
            .apply()
    }
}

private object CyberAssistant {
    suspend fun answer(conversation: List<ChatLine>, endpoint: String): String = withContext(Dispatchers.IO) {
        try {
            val url = URL(endpoint.trim())
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 7000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            val systemPrompt = """
                أنت معلّم أمن سيبراني عربي دقيق. أجب بالعربية الواضحة خطوة بخطوة.
                اشرح الأوامر ومعاملاتها ومخرجاتها والأخطاء. لا تدّع تنفيذ أو فحص شيء.
                اقتصر على التعلم والدفاع والأنظمة المملوكة أو المصرح بها.
                إذا كان الطلب خطراً أو يستهدف طرفاً دون تصريح، ارفض الجزء الضار وقدم بديلاً آمناً.
                لا تطلب كلمات مرور أو مفاتيح خاصة أو بيانات شخصية.
                ميّز بين المعلومة المؤكدة والاحتمال، واطلب تفاصيل البيئة عند الحاجة.
            """.trimIndent()
            val payload = JSONObject().apply {
                put("model", "local-model")
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    conversation.takeLast(24).forEach { line ->
                        put(
                            JSONObject()
                                .put("role", if (line.fromUser) "user" else "assistant")
                                .put("content", line.text)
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
            val response = stream.bufferedReader().use { it.readText() }
            connection.disconnect()
            if (code !in 200..299) {
                "تعذر الاتصال: الخادم أعاد HTTP $code.\nتفاصيل الخادم: ${response.take(1200)}\nتحقق من تشغيل llama.cpp وصحة المسار."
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
            "تعذر الاتصال بالخادم المحلي.\nالسبب: ${e.message ?: e.javaClass.simpleName}\n\nتحقق من تشغيل llama.cpp server، والمنفذ، والمسار /v1/chat/completions. إذا كان الخادم على جهاز آخر، استخدم عنوان IP المحلي لذلك الجهاز بدلاً من 127.0.0.1."
        }
    }

    suspend fun testEndpoint(endpoint: String): String = withContext(Dispatchers.IO) {
        try {
            val base = endpoint.trim().substringBeforeLast("/chat/completions").trimEnd('/')
            val url = URL("$base/models")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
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
