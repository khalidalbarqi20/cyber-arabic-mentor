package com.cyberarabic.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal enum class MissionPhase { DISCOVER, ANALYZE, EXPLOIT, REMEDIATE, VERIFY, REPORT, COMPLETE }

internal data class MissionReply(
    val output: String,
    val phase: MissionPhase,
    val completed: Boolean,
    val hints: List<String> = emptyList()
)

/**
 * Safe, deterministic command interpreter for the in-app cyber range.
 * It never invokes a process, shell, Termux intent, network socket, or device API.
 * All command results are derived from the mission JSON and its mutable virtual state.
 */
internal class MissionEngine private constructor(
    private val definition: JSONObject,
    private val files: MutableMap<String, String>,
    private val flags: MutableSet<String>,
    private val evidence: MutableSet<String>,
    private var phase: MissionPhase,
    private val history: MutableList<String>
) {
    val missionId: String = definition.getString("id")
    val title: String = definition.getString("title")
    val description: String = definition.getString("description")
    val currentPhase: MissionPhase get() = phase
    val isComplete: Boolean get() = phase == MissionPhase.COMPLETE

    fun execute(rawInput: String): MissionReply {
        val raw = rawInput.trim()
        if (raw.isEmpty()) return reply("اكتب أمراً. استخدم help لعرض الأوامر المتاحة.")
        if (raw.length > 240 || raw.any { it == '\n' || it == '\r' }) {
            return reply("رُفض الأمر: الحد الأقصى 240 حرفاً، ويسمح بسطر واحد فقط.")
        }
        if (raw.any { it in listOf(';', '|', '&', '`', '$', '>', '<') }) {
            return reply("رُفضت صيغة shell المركبة. هذا مختبر تعليمي وليس shell حقيقياً؛ نفّذ أمراً واحداً في كل مرة.")
        }
        val args = tokenize(raw) ?: return reply("تعذر تحليل الأمر. راجع علامات الاقتباس والمسافات.")
        if (args.isEmpty()) return reply("اكتب أمراً.")
        val command = args.first()
        val output = when (command) {
            "help" -> helpText()
            "clear" -> "تم مسح سجل العرض فقط. حالة المهمة وملفات المختبر لم تتغير."
            "pwd" -> "/home/analyst"
            "whoami" -> "analyst"
            "ls" -> listFiles(args.drop(1))
            "cat" -> readFile(args.drop(1))
            "grep" -> grep(args.drop(1))
            "find" -> find(args.drop(1))
            "ip" -> showInterfaces()
            "nmap" -> scanVirtualHost(args.drop(1))
            "curl" -> simulatedCurl(args.drop(1))
            "lab" -> lab(args.drop(1))
            else -> "الأمر غير معروف في هذا المختبر: $command\nاكتب help لعرض الأوامر المدعومة."
        }
        history += raw
        return reply(output)
    }

    fun hint(): String {
        val hints = definition.getJSONArray("hints")
        val key = when (phase) {
            MissionPhase.DISCOVER -> "discover"
            MissionPhase.ANALYZE -> "analyze"
            MissionPhase.EXPLOIT -> "exploit"
            MissionPhase.REMEDIATE -> "remediate"
            MissionPhase.VERIFY -> "verify"
            MissionPhase.REPORT -> "report"
            MissionPhase.COMPLETE -> "complete"
        }
        return hints.optJSONObject(0)?.optString(key, "راجع هدف المرحلة الحالية.") ?: "راجع هدف المرحلة الحالية."
    }

    fun transcript(): String = history.joinToString("\n")

    fun saveState(): String = JSONObject().apply {
        put("missionId", missionId)
        put("files", JSONObject().apply { files.forEach { (k, v) -> put(k, v) } })
        definition.optJSONObject("world")?.optJSONObject("network")?.let { put("network", it) }
        put("flags", JSONArray(flags.toList()))
        put("evidence", JSONArray(evidence.toList()))
        put("phase", phase.name)
        put("history", JSONArray(history))
    }.toString()

    private fun listFiles(arguments: List<String>): String {
        val includeHidden = arguments.contains("-a") || arguments.contains("-la") || arguments.contains("-al")
        val path = arguments.lastOrNull { !it.startsWith("-") } ?: "/home/analyst"
        val normalized = resolvePath(path)
        val entries = files.keys.filter { it.substringBeforeLast('/', "") == normalized }
            .map { it.substringAfterLast('/') }
            .filter { includeHidden || !it.startsWith(".") }
            .distinct().sorted()
        val children = files.keys.filter { it.startsWith(normalized.trimEnd('/') + "/") }
            .map { it.removePrefix(normalized.trimEnd('/') + "/").substringBefore('/') }
        val visibleEntries = (entries + children).distinct().sorted()
        applyTriggers("ls", normalized, null)
        if (visibleEntries.isEmpty()) return "ls: لا توجد ملفات ظاهرة في $normalized"
        return visibleEntries.joinToString("  ")
    }

    private fun readFile(arguments: List<String>): String {
        val pathArg = arguments.firstOrNull { !it.startsWith("-") }
            ?: return "الاستخدام: cat <file>"
        val path = resolvePath(pathArg)
        val content = files[path] ?: return "cat: $path: لا يوجد هذا الملف في نظام الملفات الوهمي."
        evidence += "read:$path"
        applyTriggers("cat", path, null)
        return content
    }

    private fun grep(arguments: List<String>): String {
        val recursive = arguments.contains("-R") || arguments.contains("-r")
        val values = arguments.filterNot { it.startsWith("-") }
        if (values.size < 2) return "الاستخدام: grep [-R] <نص> <ملف|مجلد>"
        val needle = values[0].trim('"', '\'')
        val target = resolvePath(values[1])
        val matches = files.filter { (path, _) ->
            if (recursive) path == target || path.startsWith(target.trimEnd('/') + "/") else path == target
        }.flatMap { (path, content) ->
            content.lines().mapIndexedNotNull { index, line ->
                if (line.contains(needle, ignoreCase = true)) "$path:${index + 1}:$line" else null
            }
        }
        if (matches.isEmpty()) return "لم توجد مطابقة لـ '$needle' ضمن $target"
        evidence += "grep:$needle"
        applyTriggers("grep", target, needle)
        return matches.joinToString("\n")
    }

    private fun find(arguments: List<String>): String {
        val path = resolvePath(arguments.firstOrNull { !it.startsWith("-") } ?: ".")
        val nameIndex = arguments.indexOf("-name")
        val pattern = if (nameIndex >= 0) arguments.getOrNull(nameIndex + 1)?.trim('"', '\'') else null
        val matches = files.keys.filter { it == path || it.startsWith(path.trimEnd('/') + "/") }
            .filter { pattern == null || globMatch(it.substringAfterLast('/'), pattern) }
            .sorted()
        return if (matches.isEmpty()) "لم يعثر find على ملفات مطابقة." else matches.joinToString("\n")
    }

    /** Simulated HTTP client: reads only the virtual route and files for this mission. */
    private fun simulatedCurl(arguments: List<String>): String {
        val url = arguments.lastOrNull() ?: return "الاستخدام: curl http://shop.training/products?id=1"
        if (!url.startsWith("http://shop.training/")) return "curl: المضيف غير موجود في خادم الويب الوهمي. لم يتم فتح أي اتصال."
        val route = url.removePrefix("http://shop.training").substringBefore('?')
        if (route != "/products") return "HTTP/1.1 404 Not Found\nالمسار غير معرّف في خادم التدريب."
        val query = url.substringAfter('?', "")
        val unsafe = files["/var/www/shop/query-mode.txt"] == "unsafe"
        val injection = query.contains("OR", ignoreCase = true) && query.contains("1=1")
        val output = when {
            injection && unsafe -> "HTTP/1.1 200 OK\nنتائج وهمية: Notebook, Training Key, Hidden Admin Item\nتم إرجاع سجلات إضافية بسبب بناء الاستعلام غير الآمن."
            injection && !unsafe -> "HTTP/1.1 200 OK\nنتيجة وهمية واحدة فقط: Notebook\nتم التعامل مع الإدخال كبيانات بعد الإصلاح."
            query.contains("id=1") -> "HTTP/1.1 200 OK\nنتيجة وهمية: Notebook"
            else -> "HTTP/1.1 400 Bad Request\nمعامل id مطلوب."
        }
        applyTriggers("curl", route, url)
        return output
    }

    /** Read-only network discovery against nodes declared in this mission JSON only. */
    private fun showInterfaces(): String {
        val network = definition.optJSONObject("world")?.optJSONObject("network")
            ?: return "لا توجد واجهات شبكة معرفة في هذا العالم الوهمي."
        val interfaces = network.optJSONArray("interfaces") ?: JSONArray()
        if (interfaces.length() == 0) return "لا توجد واجهات شبكة افتراضية."
        return (0 until interfaces.length()).mapNotNull { interfaces.optString(it).takeIf(String::isNotBlank) }
            .joinToString("\\n")
    }

    private fun scanVirtualHost(arguments: List<String>): String {
        val target = arguments.lastOrNull()?.takeIf { !it.startsWith("-") }
            ?: return "الاستخدام: nmap [-sV] <عنوان-داخل-المختبر>"
        val network = definition.optJSONObject("world")?.optJSONObject("network")
            ?: return "nmap: لا توجد شبكة افتراضية في هذه المهمة."
        val nodes = network.optJSONArray("nodes") ?: JSONArray()
        val node = (0 until nodes.length()).mapNotNull { nodes.optJSONObject(it) }
            .firstOrNull { it.optString("ip") == target || it.optString("hostname") == target }
            ?: return "Host $target: لا يوجد ضمن نطاق الشبكة الوهمية لهذه المهمة. لم يُرسل أي اتصال."
        val ports = node.optJSONArray("ports") ?: JSONArray()
        val rows = (0 until ports.length()).mapNotNull { index ->
            val port = ports.optJSONObject(index) ?: return@mapNotNull null
            val number = port.optInt("port", -1)
            if (number !in 1..65535) null else
                "$number/tcp  ${port.optString("state", "open")}  ${port.optString("service", "unknown")}"
        }
        val output = buildString {
            append("Virtual scan report for ").append(node.optString("ip")).append(" (")
                .append(node.optString("hostname")).append(")\\n")
            append("Host is up (simulated).\\n")
            append(if (rows.isEmpty()) "No declared ports." else rows.joinToString("\\n"))
            append("\\n\\nتنبيه: هذه نتائج مولّدة من ملف المهمة، وليست فحصاً لشبكة فعلية.")
        }
        applyNetworkTriggers(target)
        return output
    }

    private fun isVirtualPortOpen(ip: String, port: Int): Boolean {
        val nodes = definition.optJSONObject("world")?.optJSONObject("network")?.optJSONArray("nodes") ?: return false
        for (i in 0 until nodes.length()) {
            val node = nodes.optJSONObject(i) ?: continue
            if (node.optString("ip") != ip) continue
            val ports = node.optJSONArray("ports") ?: return false
            for (j in 0 until ports.length()) {
                val item = ports.optJSONObject(j) ?: continue
                if (item.optInt("port") == port && item.optString("state", "open") == "open") return true
            }
        }
        return false
    }

    private fun applyNetworkUpdates(updates: JSONArray?) {
        if (updates == null) return
        val nodes = definition.optJSONObject("world")?.optJSONObject("network")?.optJSONArray("nodes") ?: return
        for (i in 0 until updates.length()) {
            val update = updates.optJSONObject(i) ?: continue
            val ip = update.optString("ip")
            val removePort = update.optInt("removePort", -1)
            if (removePort !in 1..65535) continue
            for (j in 0 until nodes.length()) {
                val node = nodes.optJSONObject(j) ?: continue
                if (node.optString("ip") != ip) continue
                val oldPorts = node.optJSONArray("ports") ?: JSONArray()
                val newPorts = JSONArray()
                for (k in 0 until oldPorts.length()) {
                    val item = oldPorts.optJSONObject(k) ?: continue
                    if (item.optInt("port") != removePort) newPorts.put(item)
                }
                node.put("ports", newPorts)
            }
        }
    }

    private fun applyNetworkTriggers(target: String) {
        val triggers = definition.optJSONArray("networkTriggers") ?: return
        for (i in 0 until triggers.length()) {
            val trigger = triggers.optJSONObject(i) ?: continue
            if (trigger.optString("target") != target) continue
            if (trigger.optString("fromPhase").let { it.isNotBlank() && it != phase.name }) continue
            trigger.optString("setFlag").takeIf { it.isNotBlank() }?.let { flags += it }
            trigger.optString("evidence").takeIf { it.isNotBlank() }?.let { evidence += it }
            trigger.optString("nextPhase").takeIf { it.isNotBlank() }?.let {
                phase = runCatching { MissionPhase.valueOf(it) }.getOrDefault(phase)
            }
        }
    }

    private fun lab(arguments: List<String>): String {
        val actionName = arguments.joinToString(" ")
        val actions = definition.optJSONObject("actions") ?: return "لا توجد إجراءات معرفة لهذه المهمة."
        val action = actions.optJSONObject(actionName) ?: return "أمر المهمة غير معروف: $actionName"
        val requiredPhase = action.optString("requiresPhase").takeIf { it.isNotBlank() }
        if (requiredPhase != null && phase.name != requiredPhase) {
            return action.optString("blockedMessage", "لم تتحقق شروط هذه الخطوة بعد.")
        }
        val requiredFlags = action.optJSONArray("requiresFlags") ?: JSONArray()
        for (i in 0 until requiredFlags.length()) {
            if (requiredFlags.getString(i) !in flags) {
                return action.optString("blockedMessage", "لم تتحقق شروط هذه الخطوة بعد.")
            }
        }
        val verify = action.optJSONObject("verify")
        if (verify != null) {
            val filePath = verify.optString("file")
            val forbiddenText = verify.optString("mustNotContain")
            val content = files[filePath].orEmpty()
            val requiredFlag = verify.optString("requiresFlag")
            if (content.contains(forbiddenText) || (requiredFlag.isNotBlank() && requiredFlag !in flags)) {
                return action.optString("failedMessage", "فشل التحقق. راجع الإصلاح.")
            }
        }
        val verifyNetwork = action.optJSONObject("verifyNetwork")
        if (verifyNetwork != null) {
            val ip = verifyNetwork.optString("ip")
            val port = verifyNetwork.optInt("portMustBeClosed", -1)
            if (port in 1..65535 && isVirtualPortOpen(ip, port)) {
                return action.optString("failedMessage", "فشل التحقق من حالة المنفذ.")
            }
        }
        val updates = action.optJSONObject("fileUpdates")
        if (updates != null) updates.keys().forEach { path -> files[path] = updates.getString(path) }
        applyNetworkUpdates(action.optJSONArray("networkUpdates"))
        addArrayValues(action.optJSONArray("setFlags"), flags)
        addArrayValues(action.optJSONArray("evidence"), evidence)
        action.optString("nextPhase").takeIf { it.isNotBlank() }?.let {
            phase = runCatching { MissionPhase.valueOf(it) }.getOrDefault(phase)
        }
        return action.optString("output", "تم تنفيذ إجراء المختبر.")
    }

    private fun applyTriggers(command: String, path: String, searchedText: String?) {
        val triggers = definition.optJSONArray("triggers") ?: return
        for (i in 0 until triggers.length()) {
            val trigger = triggers.optJSONObject(i) ?: continue
            if (trigger.optString("command") != command) continue
            if (trigger.optString("path").let { it.isNotBlank() && it != path }) continue
            if (trigger.optString("contains").let { it.isNotBlank() && !searchedText.orEmpty().contains(it, true) }) continue
            if (trigger.optString("fromPhase").let { it.isNotBlank() && it != phase.name }) continue
            trigger.optString("setFlag").takeIf { it.isNotBlank() }?.let { flags += it }
            trigger.optString("evidence").takeIf { it.isNotBlank() }?.let { evidence += it }
            trigger.optString("nextPhase").takeIf { it.isNotBlank() }?.let {
                phase = runCatching { MissionPhase.valueOf(it) }.getOrDefault(phase)
            }
        }
    }

    private fun addArrayValues(array: JSONArray?, destination: MutableSet<String>) {
        if (array == null) return
        for (i in 0 until array.length()) destination += array.getString(i)
    }

    private fun helpText() = """
الأوامر المتاحة في هذا العالم الوهمي:
  pwd                         عرض المسار الحالي
  whoami                      عرض مستخدم المختبر
  ls [-la] [path]             عرض الملفات
  cat <file>                  قراءة ملف
  grep [-R] <text> <path>     البحث في الملفات
  find <path> -name <pattern> البحث عن ملف
  ip                          عرض واجهات الشبكة الافتراضية (إن وجدت)
  nmap -sV <target>            فحص جهاز معرف في عالم المهمة فقط
  curl http://shop.training/... طلب HTTP إلى خادم الويب الوهمي فقط
  lab <action>                تنفيذ إجراء المهمة بعد استيفاء شروطه
  lab verify                  التحقق من المعالجة
  lab report                  إنشاء تقرير المهمة
ملاحظة: أوامر الشبكة تقرأ بيانات المهمة فقط؛ لا يتم تشغيل أوامر النظام أو فتح اتصالات.
""".trimIndent()

    private fun advanceIf(expected: MissionPhase, next: MissionPhase) {
        if (phase == expected) phase = next
    }

    private fun reply(output: String) = MissionReply(output, phase, isComplete)

    private fun resolvePath(path: String): String {
        val base = if (path.startsWith("/")) path else "/home/analyst/$path"
        return normalizePath(base)
    }

    private fun normalizePath(path: String): String {
        val parts = mutableListOf<String>()
        path.split('/').forEach {
            when (it) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts += it
            }
        }
        return "/" + parts.joinToString("/")
    }

    private fun globMatch(name: String, pattern: String): Boolean =
        pattern == name || (pattern.startsWith("*") && name.endsWith(pattern.removePrefix("*"))) ||
            (pattern.endsWith("*") && name.startsWith(pattern.removeSuffix("*")))

    private fun tokenize(input: String): List<String>? {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var quote: Char? = null
        input.forEach { ch ->
            when {
                quote != null && ch == quote -> quote = null
                quote != null -> current.append(ch)
                ch == '"' || ch == '\'' -> quote = ch
                ch.isWhitespace() -> if (current.isNotEmpty()) { result += current.toString(); current.clear() }
                else -> current.append(ch)
            }
        }
        if (quote != null) return null
        if (current.isNotEmpty()) result += current.toString()
        return result
    }

    companion object {
        fun load(context: Context, missionId: String = "linux-files-001"): MissionEngine {
            val json = context.assets.open("missions/$missionId.json").bufferedReader().use { it.readText() }
            return fromJson(json)
        }

        fun fromJson(json: String): MissionEngine {
            val definition = JSONObject(json)
            val filesJson = definition.getJSONObject("world").getJSONObject("files")
            val files = mutableMapOf<String, String>()
            filesJson.keys().forEach { key -> files[key] = filesJson.getString(key) }
            return MissionEngine(definition, files, mutableSetOf(), mutableSetOf(), MissionPhase.DISCOVER, mutableListOf())
        }

        fun restoreFromAssets(context: Context, json: String, missionId: String = "linux-files-001"): MissionEngine {
            val definition = context.assets.open("missions/$missionId.json").bufferedReader().use { it.readText() }
            return restore(json, definition)
        }

        fun restore(json: String, definitionJson: String): MissionEngine {
            val state = JSONObject(json)
            val engine = fromJson(definitionJson)
            val fileState = state.getJSONObject("files")
            state.optJSONObject("network")?.let { savedNetwork ->
                engine.definition.optJSONObject("world")?.put("network", JSONObject(savedNetwork.toString()))
            }
            engine.files.clear()
            fileState.keys().forEach { key -> engine.files[key] = fileState.getString(key) }
            val flagsArray = state.getJSONArray("flags")
            for (i in 0 until flagsArray.length()) engine.flags += flagsArray.getString(i)
            val evidenceArray = state.getJSONArray("evidence")
            for (i in 0 until evidenceArray.length()) engine.evidence += evidenceArray.getString(i)
            engine.phase = runCatching { MissionPhase.valueOf(state.getString("phase")) }.getOrDefault(MissionPhase.DISCOVER)
            val historyArray = state.getJSONArray("history")
            for (i in 0 until historyArray.length()) engine.history += historyArray.getString(i)
            return engine
        }
    }
}
