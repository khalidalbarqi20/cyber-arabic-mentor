package com.cyberarabic.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class CapstonePortfolioEntry(
    val taskId: String,
    val response: String,
    val checkedCriteria: Set<String>,
    val updatedAtMillis: Long
)

internal object CapstonePortfolioRules {
    val criteria = listOf("الدليل أو البيانات", "التفسير والتحليل", "المخاطر والأثر", "طريقة التحقق من النتيجة")

    fun isReadyForReview(entry: CapstonePortfolioEntry): Boolean =
        entry.response.trim().length >= 20 && criteria.all { it in entry.checkedCriteria }
}

internal object CapstonePortfolioFormatter {
    fun format(projects: List<CapstoneProject>, entries: Map<String, CapstonePortfolioEntry>): String {
        return buildString {
            appendLine("# ملف إنجاز CyberArabic")
            appendLine()
            appendLine("هذا ملف مخرجات تعليمية ذاتية من مشاريع محاكاة، وليس شهادة مهنية أو إثبات خبرة ميدانية.")
            appendLine()
            projects.forEach { project ->
                val projectEntries = project.tasks.mapNotNull { task -> entries[task.id]?.takeIf { it.response.isNotBlank() || it.checkedCriteria.isNotEmpty() }?.let { task to it } }
                if (projectEntries.isNotEmpty()) {
                    appendLine("## ${project.title}")
                    appendLine()
                    appendLine("المجال: ${project.domain}")
                    appendLine()
                    projectEntries.forEach { (task, entry) ->
                        appendLine("### ${task.title}")
                        appendLine()
                        appendLine("**المخرج المطلوب:** ${task.deliverable}")
                        appendLine()
                        appendLine("**إجابة المتعلم:**")
                        appendLine()
                        entry.response.lines().forEach { appendLine("> $it") }
                        appendLine()
                        appendLine("**مراجعة ذاتية:**")
                        appendLine()
                        CapstonePortfolioRules.criteria.forEach { criterion ->
                            appendLine("- [${if (criterion in entry.checkedCriteria) "x" else " "}] $criterion")
                        }
                        appendLine()
                    }
                }
            }
            if (entries.values.none { it.response.isNotBlank() || it.checkedCriteria.isNotEmpty() }) {
                appendLine("لم تُسجل مخرجات بعد.")
            }
        }
    }
}

internal object CapstonePortfolioStore {
    private const val PREFS = "cyber_arabic_capstone_portfolio"

    fun load(context: Context, taskId: String): CapstonePortfolioEntry {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("entry_$taskId", null)
            ?: return CapstonePortfolioEntry(taskId, "", emptySet(), 0L)
        return runCatching {
            val json = JSONObject(raw)
            val criteria = json.optJSONArray("criteria") ?: JSONArray()
            CapstonePortfolioEntry(
                taskId = taskId,
                response = json.optString("response", ""),
                checkedCriteria = (0 until criteria.length()).map { criteria.optString(it) }.toSet(),
                updatedAtMillis = json.optLong("updatedAt", 0L)
            )
        }.getOrDefault(CapstonePortfolioEntry(taskId, "", emptySet(), 0L))
    }

    fun save(context: Context, taskId: String, response: String, checkedCriteria: Set<String>) {
        val json = JSONObject()
            .put("response", response.take(12000))
            .put("criteria", JSONArray(checkedCriteria.filter { it in CapstonePortfolioRules.criteria }))
            .put("updatedAt", System.currentTimeMillis())
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("entry_$taskId", json.toString()).apply()
    }

    fun allEntries(context: Context): Map<String, CapstonePortfolioEntry> =
        CapstoneCatalog.projects.flatMap { it.tasks }.mapNotNull { task ->
            val entry = load(context, task.id)
            if (entry.response.isNotBlank() || entry.checkedCriteria.isNotEmpty()) task.id to entry else null
        }.toMap()

    fun exportMarkdown(context: Context): String =
        CapstonePortfolioFormatter.format(CapstoneCatalog.projects, allEntries(context))
}
