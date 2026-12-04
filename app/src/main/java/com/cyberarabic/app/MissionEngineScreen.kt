package com.cyberarabic.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class TerminalLine(val command: String, val output: String)

@Composable
internal fun MissionEngineScreen(context: Context, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_settings", Context.MODE_PRIVATE) }
    var selectedMissionId by remember { mutableStateOf("linux-files-001") }
    var showMissionMenu by remember { mutableStateOf(false) }
    fun missionStateKey(id: String) = "mission_${id}_state"
    var engine by remember(context) {
        mutableStateOf(prefs.getString(missionStateKey("linux-files-001"), null)?.let {
            runCatching { MissionEngine.restoreFromAssets(context, it, "linux-files-001") }.getOrNull()
        } ?: MissionEngine.load(context, "linux-files-001"))
    }
    var command by remember { mutableStateOf("") }
    var showHint by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    revision // Recompose phase and mission progress after each simulated command.
    val lines = remember { mutableStateListOf<TerminalLine>() }
    val clipboard = LocalClipboardManager.current
    val phase = engine.currentPhase
    val phaseLabels = listOf(
        MissionPhase.DISCOVER to "الاكتشاف", MissionPhase.ANALYZE to "التحليل",
        MissionPhase.EXPLOIT to "إثبات الأثر", MissionPhase.REMEDIATE to "الإصلاح",
        MissionPhase.VERIFY to "التحقق", MissionPhase.REPORT to "التقرير",
        MissionPhase.COMPLETE to "مكتملة"
    )
    val suggestions = when (phase) {
        MissionPhase.DISCOVER -> when (selectedMissionId) {
            "network-recon-001" -> listOf("ip", "nmap -sV 10.10.10.10")
            "auth-log-analysis-001" -> listOf("ls -la /var/log")
            "web-sqli-001" -> listOf("curl http://shop.training/products?id=1")
            else -> listOf("pwd", "ls -la", "ls -la project")
        }
        MissionPhase.ANALYZE -> when (selectedMissionId) {
            "network-recon-001" -> listOf("nmap -sV 10.10.10.10", "cat README.txt")
            "auth-log-analysis-001" -> listOf("grep -n \"Failed password\" /var/log/auth.log", "cat /var/log/auth.log")
            else -> listOf("cat README.txt", "grep -R DEMO_API_KEY project", "cat project/.env.bak")
        }
        MissionPhase.EXPLOIT -> listOf(when (selectedMissionId) {
            "auth-log-analysis-001" -> "lab simulate-bruteforce"
            "network-recon-001" -> "lab simulate-risk"
            "web-sqli-001" -> "lab simulate-sqli"
            else -> "lab simulate-leak"
        })
        MissionPhase.REMEDIATE -> listOf(when (selectedMissionId) {
            "auth-log-analysis-001" -> "lab contain-source"
            "network-recon-001" -> "lab harden-service"
            "web-sqli-001" -> "lab fix-query"
            else -> "lab rotate-demo-key"
        })
        MissionPhase.VERIFY -> when (selectedMissionId) {
            "network-recon-001" -> listOf("nmap -sV 10.10.10.10", "lab verify")
            "web-sqli-001" -> listOf("curl http://shop.training/products?id=1%20OR%201=1", "lab verify")
            else -> listOf("lab verify")
        }
        MissionPhase.REPORT -> listOf("lab report")
        MissionPhase.COMPLETE -> listOf("help", "ls -la")
    }
    fun runCommand(value: String) {
        val input = value.trim()
        if (input.isEmpty()) return
        val result = engine.execute(input)
        lines.add(TerminalLine(input, result.output))
        command = ""
        showHint = false
        prefs.edit().putString(missionStateKey(selectedMissionId), engine.saveState()).apply()
        revision++
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") }
            Column(Modifier.weight(1f)) {
                Text("مختبر المهام", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Box {
                    TextButton(onClick = { showMissionMenu = true }, contentPadding = PaddingValues(0.dp)) {
                        Text(when (selectedMissionId) {
                                "network-recon-001" -> "مهمة الشبكات 002 ▾"
                                "auth-log-analysis-001" -> "مهمة SOC 003 ▾"
                                "web-sqli-001" -> "مهمة الويب 004 ▾"
                                else -> "مهمة الملفات 001 ▾"
                            }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                    }
                    DropdownMenu(expanded = showMissionMenu, onDismissRequest = { showMissionMenu = false }) {
                        DropdownMenuItem(text = { Text("001 • الملف الاحتياطي المكشوف") }, onClick = {
                            showMissionMenu = false
                            selectedMissionId = "linux-files-001"
                            engine = prefs.getString(missionStateKey("linux-files-001"), null)?.let {
                                runCatching { MissionEngine.restoreFromAssets(context, it, "linux-files-001") }.getOrNull()
                            } ?: MissionEngine.load(context, "linux-files-001")
                            lines.clear(); command = ""; revision++
                        })
                        DropdownMenuItem(text = { Text("002 • استكشاف الشبكة الوهمية") }, onClick = {
                            showMissionMenu = false
                            selectedMissionId = "network-recon-001"
                            engine = prefs.getString(missionStateKey("network-recon-001"), null)?.let {
                                runCatching { MissionEngine.restoreFromAssets(context, it, "network-recon-001") }.getOrNull()
                            } ?: MissionEngine.load(context, "network-recon-001")
                            lines.clear(); command = ""; revision++
                        })
                        DropdownMenuItem(text = { Text("003 • تحليل سجلات الدخول (SOC)") }, onClick = {
                            showMissionMenu = false
                            selectedMissionId = "auth-log-analysis-001"
                            engine = prefs.getString(missionStateKey("auth-log-analysis-001"), null)?.let {
                                runCatching { MissionEngine.restoreFromAssets(context, it, "auth-log-analysis-001") }.getOrNull()
                            } ?: MissionEngine.load(context, "auth-log-analysis-001")
                            lines.clear(); command = ""; revision++
                        })
                        DropdownMenuItem(text = { Text("004 • مختبر الويب SQLi") }, onClick = {
                            showMissionMenu = false
                            selectedMissionId = "web-sqli-001"
                            engine = prefs.getString(missionStateKey("web-sqli-001"), null)?.let {
                                runCatching { MissionEngine.restoreFromAssets(context, it, "web-sqli-001") }.getOrNull()
                            } ?: MissionEngine.load(context, "web-sqli-001")
                            lines.clear(); command = ""; revision++
                        })
                    }
                }
            }
            IconButton(onClick = {
                prefs.edit().remove(missionStateKey(selectedMissionId)).apply()
                engine = MissionEngine.load(context, selectedMissionId)
                lines.clear()
                revision++
            }) { Icon(Icons.Default.Refresh, contentDescription = "إعادة المهمة") }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(engine.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(engine.description, style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("مرحلة المهمة", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    Text(phaseLabels.first { it.first == phase }.second, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    phaseLabels.forEach { (p, label) ->
                        val active = p == phase
                        val done = phase.ordinal > p.ordinal
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height(5.dp).background(
                                if (done || active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                RoundedCornerShape(8.dp)))
                            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("طرفية المختبر الوهمي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("بدون Termux • دون اتصال", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
        }
        Card(Modifier.weight(1f).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF050B12)), shape = RoundedCornerShape(16.dp)) {
            LazyColumn(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text("CyberArabic Virtual Lab [isolated]", color = Color(0xFF63E6BE), fontFamily = FontFamily.Monospace)
                    Text("اكتب help لعرض الأوامر. جميع الملفات والأجهزة داخل عالم وهمي.", color = Color(0xFF9FB3C8), style = MaterialTheme.typography.bodySmall)
                }
                items(lines) { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("analyst@cyberlab:~$ \${entry.command}", color = Color(0xFF63E6BE), fontFamily = FontFamily.Monospace)
                        Text(entry.output, color = Color(0xFFE2E8F0), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (engine.isComplete) item { Text("MISSION COMPLETE ✓", color = Color(0xFF63E6BE), fontWeight = FontWeight.Bold) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            suggestions.forEach { suggestion ->
                SuggestionChip(onClick = { command = suggestion }, label = {
                    Text(suggestion, fontFamily = FontFamily.Monospace, maxLines = 1)
                })
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = command, onValueChange = { command = it }, modifier = Modifier.weight(1f),
                singleLine = true, label = { Text("اكتب أمر المختبر") },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
            IconButton(onClick = { runCommand(command) }, enabled = command.isNotBlank()) {
                Icon(Icons.Default.Send, contentDescription = "تنفيذ داخل المحاكي", tint = MaterialTheme.colorScheme.primary)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { showHint = !showHint }) {
                Icon(Icons.Default.Lightbulb, contentDescription = null); Spacer(Modifier.width(5.dp))
                Text(if (showHint) "إخفاء التلميح" else "تلميح المرحلة")
            }
            TextButton(onClick = { clipboard.setText(AnnotatedString(suggestions.first())) }) {
                Icon(Icons.Default.ContentCopy, contentDescription = null); Spacer(Modifier.width(5.dp))
                Text("نسخ اقتراح")
            }
        }
        if (showHint) Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Text(engine.hint(), Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
        }
        Text("هذه طرفية محاكاة: لا تشغّل أوامر Android أو Linux، ولا تصل إلى ملفات هاتفك أو شبكتك.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}
