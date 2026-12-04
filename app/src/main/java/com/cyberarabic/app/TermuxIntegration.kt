package com.cyberarabic.app

import android.annotation.SuppressLint
import android.app.IntentService
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import java.util.concurrent.atomic.AtomicInteger

/**
 * A deliberately small, exact-match allowlist. Raw user input is never passed to a shell.
 * Each accepted command is converted to a fixed executable path plus a fixed argument array.
 */
internal data class TermuxCommandSpec(
    val displayCommand: String,
    val executablePath: String,
    val arguments: Array<String>,
    val impact: String
)

@SuppressLint("SdCardPath") // These are Termux's documented app-private executable and home paths, not this app's storage.
internal object TermuxCommandPolicy {
    private data class Entry(
        val executable: String,
        val arguments: List<String>,
        val impact: String
    )

    private val entries = mapOf(
        "pwd" to Entry("pwd", emptyList(), "يعرض مسار مجلد العمل الحالي."),
        "whoami" to Entry("whoami", emptyList(), "يعرض اسم مستخدم Termux الحالي."),
        "uname -a" to Entry("uname", listOf("-a"), "يعرض معلومات النظام والنواة."),
        "date" to Entry("date", emptyList(), "يعرض التاريخ والوقت المحليين."),
        "uptime" to Entry("uptime", emptyList(), "يعرض مدة التشغيل وحمل النظام."),
        "df -h" to Entry("df", listOf("-h"), "يعرض استخدام أنظمة الملفات؛ لا يغيّرها."),
        "free -h" to Entry("free", listOf("-h"), "يعرض استخدام الذاكرة؛ لا يغيّرها."),
        "ls" to Entry("ls", emptyList(), "يعرض أسماء العناصر في مجلد Termux الحالي."),
        "ls -la" to Entry("ls", listOf("-la"), "يعرض أسماء وبيانات العناصر المخفية في مجلد Termux الحالي."),
        "ip addr show" to Entry("ip", listOf("addr", "show"), "يعرض عناوين واجهات الشبكة المحلية فقط."),
        "ip route show" to Entry("ip", listOf("route", "show"), "يعرض جدول المسارات المحلي فقط."),
        "ping -c 2 127.0.0.1" to Entry("ping", listOf("-c", "2", "127.0.0.1"), "يرسل حزمتين إلى loopback داخل الجهاز؛ لا يستهدف شبكة خارجية.")
    )

    fun prepare(raw: String): TermuxCommandSpec? {
        val normalized = raw.trim().replace(Regex("\\s+"), " ")
        if (normalized.isEmpty() || normalized.length > 160 || raw.contains("\n") || raw.contains("\r")) return null
        // Exact allowlist matching rejects shell syntax, paths, quoting, substitutions and extra args.
        val entry = entries[normalized] ?: return null
        return TermuxCommandSpec(
            displayCommand = normalized,
            executablePath = "/data/data/com.termux/files/usr/bin/${entry.executable}",
            arguments = entry.arguments.toTypedArray(),
            impact = entry.impact
        )
    }

    fun allowedCommands(): List<String> = entries.keys.toList()
}

internal data class TermuxExecutionResult(
    val stdout: String,
    val stderr: String,
    val exitCode: Int?,
    val errorCode: Int?,
    val errorMessage: String
) {
    fun toDisplayText(): String = buildString {
        if (stdout.isNotBlank()) {
            append("المخرجات:\n").append(stdout.take(6000)).append("\n")
            if (stdout.length > 6000) append("[تم اقتطاع المخرجات بعد 6000 حرف؛ أعد تشغيل أمر أضيق نطاقاً إذا احتجت بقية النتيجة.]\n")
        }
        if (stderr.isNotBlank()) {
            append("الأخطاء:\n").append(stderr.take(3000)).append("\n")
            if (stderr.length > 3000) append("[تم اقتطاع رسائل الخطأ بعد 3000 حرف.]\n")
        }
        if (exitCode != null) append("رمز الخروج: ").append(exitCode).append("\n")
        if (errorCode != null && errorCode != -1) append("رمز خطأ خدمة Termux: ").append(errorCode).append("\n")
        if (errorMessage.isNotBlank()) {
            append("تفاصيل الخدمة: ").append(errorMessage.take(1500)).append("\n")
            if (errorMessage.length > 1500) append("[تم اقتطاع تفاصيل الخدمة بعد 1500 حرف.]\n")
        }
        if (isEmpty()) append("لم تصل مخرجات من Termux.")
    }
}

internal object TermuxResultParser {
    private const val STDOUT = "stdout"
    private const val STDERR = "stderr"
    private const val EXIT_CODE = "exitCode"
    private const val ERROR = "err"
    private const val ERROR_MESSAGE = "errmsg"

    fun parse(bundle: Bundle?): TermuxExecutionResult {
        if (bundle == null) return TermuxExecutionResult("", "", null, null, "لم تصل حزمة نتيجة من Termux.")
        return parseFields(
            stdout = bundle.getString(STDOUT).orEmpty(),
            stderr = bundle.getString(STDERR).orEmpty(),
            exitCode = if (bundle.containsKey(EXIT_CODE)) bundle.getInt(EXIT_CODE) else null,
            errorCode = if (bundle.containsKey(ERROR)) bundle.getInt(ERROR) else null,
            errorMessage = bundle.getString(ERROR_MESSAGE).orEmpty()
        )
    }

    fun parseFields(
        stdout: String,
        stderr: String,
        exitCode: Int?,
        errorCode: Int?,
        errorMessage: String
    ) = TermuxExecutionResult(stdout, stderr, exitCode, errorCode, errorMessage)
}

@SuppressLint("SdCardPath") // RUN_COMMAND requires Termux's own private working directory.
internal object TermuxCommandLauncher {
    private const val ACTION = "com.termux.RUN_COMMAND"
    private const val EXTRA_PATH = "com.termux.RUN_COMMAND_PATH"
    private const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    private const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    private const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    private const val EXTRA_PENDING_INTENT = "com.termux.RUN_COMMAND_PENDING_INTENT"
    private val nextId = AtomicInteger((System.nanoTime() and 0x7fffffffL).toInt())

    fun launch(context: Context, spec: TermuxCommandSpec) {
        val id = nextId.incrementAndGet()
        val resultIntent = Intent(context, TermuxResultService::class.java).putExtra(TermuxResultService.EXTRA_EXECUTION_ID, id)
        val pendingFlags = PendingIntent.FLAG_ONE_SHOT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val resultPendingIntent = PendingIntent.getService(context, id, resultIntent, pendingFlags)

        val intent = Intent(ACTION).apply {
            component = ComponentName("com.termux", "com.termux.app.RunCommandService")
            putExtra(EXTRA_PATH, spec.executablePath)
            putExtra(EXTRA_ARGUMENTS, spec.arguments)
            putExtra(EXTRA_WORKDIR, "/data/data/com.termux/files/home")
            putExtra(EXTRA_BACKGROUND, true)
            putExtra(EXTRA_PENDING_INTENT, resultPendingIntent)
        }
        context.startService(intent)
    }
}

class TermuxResultService : IntentService("CyberArabicTermuxResultService") {
    override fun onHandleIntent(intent: Intent?) {
        if (intent == null) return
        val resultBundle = intent.getBundleExtra("result")
        val result = TermuxResultParser.parse(resultBundle)
        val executionId = intent.getIntExtra(EXTRA_EXECUTION_ID, -1)
        val displayText = buildString {
            append(result.toDisplayText())
            if (executionId >= 0) append("\nمعرّف التنفيذ: ").append(executionId)
        }
        getSharedPreferences("cyber_arabic_settings", Context.MODE_PRIVATE).edit()
            .putString("termux_last_result", displayText)
            .putInt("termux_last_execution_id", executionId)
            .putLong("termux_last_result_at", System.currentTimeMillis())
            .apply()
    }

    companion object {
        const val EXTRA_EXECUTION_ID = "execution_id"
    }
}
