package com.cyberarabic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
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
import java.net.HttpURLConnection
import java.net.URL

data class ChatLine(val fromUser: Boolean, val text: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CyberArabicApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CyberArabicApp() {
    var tab by remember { mutableStateOf(0) }
    var endpoint by remember { mutableStateOf("http://127.0.0.1:8080/v1/chat/completions") }
    var input by remember { mutableStateOf("") }
    var draftCommand by remember { mutableStateOf("ip addr") }
    var approved by remember { mutableStateOf(false) }
    var messages by remember { mutableStateOf(listOf(ChatLine(false, "أهلاً بك. أنا معلّمك للأمن السيبراني. اكتب هدفك أو الصق نتيجة أمر، وسأشرحها لك خطوة بخطوة."))) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val tabs = listOf("المعلّم", "الأكاديمية", "مختبر الأوامر", "الإعدادات")

    MaterialTheme(colorScheme = darkColorScheme()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Column { Text("سايبر عربي", fontWeight = FontWeight.Bold); Text("معلّم الأمن السيبراني", style = MaterialTheme.typography.labelSmall) } },
                    actions = { Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.padding(16.dp)) }
                )
            },
            bottomBar = {
                NavigationBar {
                    tabs.forEachIndexed { i, title ->
                        NavigationBarItem(selected = tab == i, onClick = { tab = i },
                            icon = { Icon(listOf(Icons.Default.SmartToy, Icons.Default.School, Icons.Default.Terminal, Icons.Default.Settings)[i], null) },
                            label = { Text(title) })
                    }
                }
            }
        ) { padding ->
            when (tab) {
                0 -> AssistantScreen(messages, input, { input = it }, busy, {
                    val q = input.trim()
                    if (q.isNotEmpty() && !busy) {
                        messages = messages + ChatLine(true, q)
                        input = ""; busy = true
                        scope.launch {
                            val answer = LocalTutor.answer(q, endpoint)
                            messages = messages + ChatLine(false, answer)
                            busy = false
                        }
                    }
                }, Modifier.padding(padding))
                1 -> AcademyScreen(Modifier.padding(padding))
                2 -> CommandLabScreen(draftCommand, { draftCommand = it }, approved, { approved = it }, Modifier.padding(padding))
                else -> SettingsScreen(endpoint, { endpoint = it }, Modifier.padding(padding))
            }
        }
    }
}

@Composable
fun AssistantScreen(messages: List<ChatLine>, input: String, onInput: (String) -> Unit, busy: Boolean, onSend: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(12.dp)) {
                Text("طريقة العمل", fontWeight = FontWeight.Bold)
                Text("1) اكتب هدفك  2) افهم الأمر  3) نفّذه بنفسك  4) أرسل النتيجة للتحليل")
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f), reverseLayout = false) {
            items(messages) { msg ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.fromUser) Arrangement.Start else Arrangement.End) {
                    Card(Modifier.fillMaxWidth(0.92f).padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = if (msg.fromUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
                        Text(msg.text, Modifier.padding(12.dp))
                    }
                }
            }
            if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, onInput, Modifier.weight(1f), placeholder = { Text("اسأل أو الصق نتيجة أمر…") }, maxLines = 4)
            IconButton(onClick = onSend, enabled = !busy) { Icon(Icons.Default.Send, "إرسال") }
        }
        Text("تحليل الصور وربط منتقي الصور قيد المرحلة التالية.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
fun AcademyScreen(modifier: Modifier = Modifier) {
    val lessons = listOf(
        "1. أساسيات Linux والطرفية" to "تعرف على الطرفية، المسارات، الملفات، الصلاحيات، وكيف تقرأ صفحة المساعدة.",
        "2. الشبكات للمبتدئين" to "IP وMAC وDNS وTCP/UDP والمنافذ، مع أمثلة عملية على شبكتك.",
        "3. فهم أدوات Kali" to "متى تستخدم nmap وcurl وdig، وما حدود كل أداة.",
        "4. قراءة نتائج الفحص" to "تمييز open وclosed وfiltered، وفهم ما تثبته النتيجة وما لا تثبته.",
        "5. مختبرات آمنة وCTF" to "تطبيق المفاهيم على أهداف تدريبية محلية أو مصرح بها فقط."
    )
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("مسارك التعليمي", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("من الصفر إلى التطبيق العملي — بالترتيب، دون افتراض معرفة مسبقة.")
        Spacer(Modifier.height(12.dp))
        lessons.forEach { (title, desc) ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(title, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(desc)
                    Text("محتوى تمهيدي — سيضاف شرح تفاعلي واختبار لكل درس.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

@Composable
fun CommandLabScreen(command: String, onCommand: (String) -> Unit, approved: Boolean, onApproved: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("مختبر شرح الأوامر", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("هذه المرحلة تشرح الأمر ولا تنفذه تلقائياً.")
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(command, onCommand, Modifier.fillMaxWidth(), label = { Text("اكتب أمراً تريد فهمه") }, minLines = 2)
        Spacer(Modifier.height(10.dp))
        val explanation = when (command.trim()) {
            "ip addr" -> "يعرض واجهات الشبكة وعناوين IP وحالة كل واجهة.\n\nip: أداة إدارة الشبكة.\naddr: اختصار address، ويطلب عرض عناوين الواجهات.\n\nلا يرسل هذا الأمر فحصاً إلى أجهزة أخرى؛ إنه يعرض معلومات جهازك."
            "pwd" -> "يعرض مسار المجلد الحالي.\n\npwd = print working directory. أمر استعلامي لا يغير الملفات."
            "ls" -> "يعرض محتويات المجلد الحالي.\n\nيمكن إضافة -l لعرض التفاصيل، و-a لإظهار الملفات المخفية."
            "whoami" -> "يعرض اسم المستخدم الحالي الذي تعمل الجلسة بصلاحياته."
            else -> "لم أضف شرحاً موثوقاً لهذا الأمر في النسخة الأولية. لا تنفذه قبل فهمه. أضفنا لاحقاً محلل أوامر يعتمد على قاعدة معرفة ونموذج محلي."
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp)) {
                Text("الشرح", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(explanation)
            }
        }
        Spacer(Modifier.height(12.dp))
        Card {
            Column(Modifier.padding(12.dp)) {
                Text("بوابة الموافقة", fontWeight = FontWeight.Bold)
                Text("لا يوجد تنفيذ أو اتصال بـ Termux في هذه النسخة. عند إضافة التنفيذ، سيظهر الأمر ومصدره ومخاطره هنا قبل طلب الموافقة.")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(approved, onApproved)
                    Text("فهمت أن الموافقة المستقبلية ستكون قبل التنفيذ")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(endpoint: String, onEndpoint: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("الإعدادات والخصوصية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("المحرك المحلي (اختياري)")
        OutlinedTextField(endpoint, onEndpoint, Modifier.fillMaxWidth(), label = { Text("عنوان واجهة OpenAI-compatible المحلية") })
        Text("مثال: llama.cpp server على 127.0.0.1:8080. لا يوجد مفتاح API ولا رسوم عند تشغيل النموذج محلياً. يجب أن يكون الخادم متاحاً من الجهاز.")
        Spacer(Modifier.height(12.dp))
        Text("الخصوصية: النسخة الحالية لا ترفع محادثاتك إلى خادم خارجي. عند تفعيل خادم محلي، تُرسل الرسائل إلى العنوان الذي تحدده.")
        Spacer(Modifier.height(8.dp))
        Text("تنبيه: لا تضع مفاتيح سرية في هذا التطبيق. لا توجد حالياً مزامنة سحابية أو تخزين دائم للمحادثات.")
    }
}

object LocalTutor {
    suspend fun answer(question: String, endpoint: String): String = withContext(Dispatchers.IO) {
        val lower = question.lowercase()
        val local = when {
            "nmap" in lower -> "nmap أداة لاستكشاف الشبكات وفحص المنافذ. قبل استخدامها: حدد عنوان جهاز تملكه أو لديك تصريح بفحصه. مثال تعليمي على جهازك المحلي: nmap 127.0.0.1\n\nتفكيك المثال:\n• nmap: تشغيل أداة الفحص.\n• 127.0.0.1: عنوان loopback الذي يشير إلى جهازك نفسه.\n\nأرسل النتيجة وسأشرح الحالات التي تظهر. هذه إجابة تعليمية ثابتة في النسخة الأولية."
            "ssh" in lower -> "SSH بروتوكول اتصال آمن بسطر الأوامر. المنفذ الافتراضي الشائع هو TCP/22، لكن يمكن تغييره. لا تشارك كلمات المرور أو المفاتيح الخاصة."
            "dns" in lower -> "DNS نظام يحوّل أسماء النطاقات إلى سجلات مثل عناوين IP. أدوات مناسبة للتعلم: dig وnslookup."
            "خطأ" in lower || "error" in lower -> "أرسل نص الخطأ كاملاً، مع الأمر الذي نفذته ونوع البيئة (Termux أم Kali). احذف كلمات المرور والمفاتيح والعناوين الحساسة."
            else -> "هذه النسخة الأولية تعمل دون إنترنت بإجابات تعليمية محدودة. للحصول على إجابة أدق، اكتب الأمر كاملاً أو أرسل نص النتيجة. ربط نموذج محلي عبر llama.cpp سيضيف محادثة توليدية دون رسوم API."
        }
        // Deliberately no network request in this MVP: no data leaves the device.
        local
    }
}
