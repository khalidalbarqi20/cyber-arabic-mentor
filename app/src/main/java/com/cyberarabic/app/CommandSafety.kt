package com.cyberarabic.app

internal enum class CommandRisk { READ_ONLY, NETWORK_DIAGNOSTIC, REQUIRES_REVIEW, BLOCKED }

internal data class CommandSafetyReport(
    val command: String,
    val executable: String,
    val risk: CommandRisk,
    val reason: String,
    val detectedShellFeatures: List<String>,
    val handoffAllowed: Boolean
)

internal object CommandSafetyAnalyzer {
    private val readOnlyCommands = setOf("pwd", "ls", "whoami", "id", "uname", "date", "df", "du", "free", "uptime", "wc", "which", "type", "env", "printenv", "stat", "file")
    private val networkDiagnostics = setOf("ip", "ping", "dig", "nslookup", "traceroute", "tracepath")
    private val reviewCommands = setOf("nmap", "curl", "wget", "ssh", "scp", "sftp", "git", "apt", "pkg", "pip", "python", "python3", "tar", "find", "cat", "head", "tail", "grep", "chmod", "chown", "mkdir", "cp", "mv", "touch", "tee", "systemctl", "service")
    private val blockedCommands = setOf("rm", "rmdir", "dd", "mkfs", "fdisk", "parted", "wipefs", "shutdown", "reboot", "poweroff", "kill", "killall", "pkill", "su", "sudo", "mount", "umount", "iptables", "nft")

    fun analyze(raw: String): CommandSafetyReport {
        val input = raw.trim()
        if (input.isEmpty()) return report("", "", CommandRisk.BLOCKED, "لا يوجد أمر لتحليله.", emptyList())
        if (input.length > ShellCommandParser.MAX_INPUT_CHARS) {
            return report(input.take(80), "", CommandRisk.BLOCKED, "الأمر تجاوز حد التحليل البالغ 4096 حرفاً؛ لن يتم تسليمه إلى Termux.", emptyList())
        }
        val parsed = ShellCommandParser.parse(input)
        val features = buildList {
            parsed.operators.forEach { op ->
                when (op) {
                    "&&", "||" -> add("عامل ربط shell")
                    "|", "|&" -> add("عامل pipe")
                    ";", "\n" -> add("فاصل أوامر")
                    ">", ">>", ">|", ">&", "<", "<<", "<<<", "<&" -> add("إعادة توجيه إدخال/إخراج")
                    "&" -> add("عامل تشغيل بالخلفية")
                }
            }
            addAll(parsed.warnings)
        }.distinct()
        val executables = parsed.segments.mapNotNull { it.tokens.firstOrNull()?.substringAfterLast('/')?.lowercase() }
        val executable = executables.firstOrNull().orEmpty()
        val downloadToShell = Regex("""(?is)(curl|wget)[^\n]*\|\s*(sh|bash|zsh)""").containsMatchIn(input)
        val eval = executables.contains("eval")
        val unsupportedShellSyntax = parsed.warnings.isNotEmpty()
        val hasRedirection = features.any { it.startsWith("إعادة توجيه") }
        val hasChain = features.any { it.startsWith("عامل") || it.startsWith("فاصل") }


        if (downloadToShell || eval) return report(input, executable, CommandRisk.BLOCKED, "النص يحتوي نمط تنزيل وتمرير مباشر إلى shell أو eval؛ لا يمكن اعتباره آمناً للتسليم إلى Termux.", features)
        val blockedExecutable = executables.firstOrNull { it in blockedCommands }
        if (blockedExecutable != null) return report(input, blockedExecutable, CommandRisk.BLOCKED, "يتضمن الأمر أمراً قد يغيّر النظام أو يحذف بيانات أو يرفع الصلاحيات. لا يُسمح بتسليمه إلى Termux.", features)
        if (unsupportedShellSyntax || hasChain || hasRedirection) {
            return report(input, executable, CommandRisk.REQUIRES_REVIEW, "يحتوي الأمر على توسعة أو ربط أو إعادة توجيه أو اقتباس غير مكتمل. التحليل الساكن لا يحسم أثر جميع الأجزاء؛ لا يُسمح بالتسليم المباشر.", features)
        }
        if (executable in readOnlyCommands) return report(input, executable, CommandRisk.READ_ONLY, "أمر استعلام محلي معروف بالقاموس. قد تكشف المخرجات معلومات عن الجهاز أو الملفات؛ راجع المسارات والبيانات قبل مشاركتها.", features, true)
        if (executable == "ip") {
            val args = parsed.segments.firstOrNull()?.tokens?.drop(1).orEmpty()
            val readOnlyIpQuery = args.firstOrNull() in setOf("addr", "address", "route", "link", "neigh") && args.none { it in setOf("set", "add", "del", "delete", "flush") }
            return if (readOnlyIpQuery) report(input, executable, CommandRisk.NETWORK_DIAGNOSTIC, "استعلام عن حالة واجهة أو عنوان أو مسار. لا تستخدمه إلا على جهازك أو شبكة مصرح بها.", features, true)
            else report(input, executable, CommandRisk.REQUIRES_REVIEW, "أمر ip قد يغيّر إعدادات الشبكة؛ لا يُسمح بالتسليم المباشر.", features)
        }
        if (executable in networkDiagnostics) return report(input, executable, CommandRisk.NETWORK_DIAGNOSTIC, "أمر تشخيص شبكي قد يرسل حركة أو يستعلم عن وجهة؛ استخدمه فقط على شبكتك أو ضمن تصريح واضح.", features, true)
        if (executable in reviewCommands) return report(input, executable, CommandRisk.REQUIRES_REVIEW, "قد يتصل الأمر بالشبكة أو يغيّر ملفات أو يثبت برامج أو ينفذ سكربتات. راجع المعاملات والوجهة والمصدر يدوياً.", features)
        return report(input, executable, CommandRisk.REQUIRES_REVIEW, "الأمر غير موجود في قائمة السماح المحدودة. لا يمكن استنتاج أثره بأمان من اسمه وحده.", features)
    }

    private fun report(command: String, executable: String, risk: CommandRisk, reason: String, features: List<String>, handoffAllowed: Boolean = false) =
        CommandSafetyReport(command, executable, risk, reason, features, handoffAllowed)

    private fun detectShellFeatures(input: String): List<String> {
        val result = mutableListOf<String>()
        var quote: Char? = null
        var escaped = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (escaped) { escaped = false; i++; continue }
            if (c == '\\' && quote != '\'') { escaped = true; i++; continue }
            if (quote != null) { if (c == quote) quote = null; i++; continue }
            if (c == '\'' || c == '"') { quote = c; i++; continue }
            when {
                input.startsWith("&&", i) || input.startsWith("||", i) -> { result += "عامل ربط shell"; i += 2 }
                input.startsWith(">>", i) -> { result += "إعادة توجيه إلى ملف"; i += 2 }
                c == '|' -> { result += "عامل pipe"; i++ }
                c == ';' || c == '\n' -> { result += "فاصل أوامر"; i++ }
                c == '>' || c == '<' -> { result += "إعادة توجيه إدخال/إخراج"; i++ }
                else -> i++
            }
        }
        if (quote != null) result += "اقتباس غير مغلق"
        if (escaped) result += "شرطة هروب نهائية"
        return result.distinct()
    }

    private fun tokenize(input: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var quote: Char? = null
        var escaped = false
        for (c in input) {
            if (escaped) { current.append(c); escaped = false; continue }
            if (c == '\\' && quote != '\'') { escaped = true; continue }
            if (quote != null) { if (c == quote) quote = null else current.append(c); continue }
            when {
                c == '\'' || c == '"' -> quote = c
                c.isWhitespace() -> if (current.isNotEmpty()) { tokens += current.toString(); current.clear() }
                else -> current.append(c)
            }
        }
        if (current.isNotEmpty()) tokens += current.toString()
        return tokens
    }
}