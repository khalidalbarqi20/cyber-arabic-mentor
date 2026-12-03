package com.cyberarabic.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

internal data class DashboardAssessment(
    val attempts: Int,
    val bestPercent: Int,
    val lastPercent: Int,
    val level: String,
    val weakTitles: List<String>
)

internal data class DashboardDomainProgress(
    val domain: String,
    val totalLessons: Int,
    val completedLessons: Int,
    val assessment: DashboardAssessment?
)

internal data class DashboardSnapshot(
    val totalLessons: Int,
    val completedLessons: Int,
    val completionPercent: Int,
    val totalDomains: Int,
    val assessedDomains: Int,
    val passedDomains: Int,
    val assessmentAttempts: Int,
    val dueReviews: Int,
    val weakTopicCount: Int,
    val domains: List<DashboardDomainProgress>
)

internal object ProgressCalculator {
    fun calculate(
        lessons: List<TrainingLesson>,
        domains: List<String>,
        completedIds: Set<String>,
        assessments: Map<String, DashboardAssessment>,
        dueLessonIds: Set<String>
    ): DashboardSnapshot {
        val total = lessons.size
        val completed = lessons.count { it.id in completedIds }
        val domainProgress = domains.map { domain ->
            val domainLessons = lessons.filter { it.domain == domain }
            DashboardDomainProgress(
                domain = domain,
                totalLessons = domainLessons.size,
                completedLessons = domainLessons.count { it.id in completedIds },
                assessment = assessments[domain]
            )
        }
        val availableAssessments = domainProgress.mapNotNull { it.assessment }
        val weakCount = availableAssessments.flatMap { it.weakTitles }.toSet().size
        return DashboardSnapshot(
            totalLessons = total,
            completedLessons = completed,
            completionPercent = if (total == 0) 0 else completed * 100 / total,
            totalDomains = domains.size,
            assessedDomains = availableAssessments.size,
            passedDomains = availableAssessments.count { it.lastPercent >= TrainingAssessment.PASS_PERCENT },
            assessmentAttempts = availableAssessments.sumOf { it.attempts },
            dueReviews = dueLessonIds.size,
            weakTopicCount = weakCount,
            domains = domainProgress
        )
    }
}

@Composable
fun ProgressDashboardScreen(context: Context, modifier: Modifier = Modifier) {
    var refresh by remember { mutableIntStateOf(0) }
    val snapshot = remember(refresh) {
        val prefs = context.getSharedPreferences("cyber_arabic_settings", Context.MODE_PRIVATE)
        val completedIds = prefs.getStringSet("training_completed_ids", emptySet())?.toSet() ?: emptySet()
        val assessments = TrainingCatalog.domains.mapNotNull { domain ->
            val raw = prefs.getString("assessment_$domain", null) ?: return@mapNotNull null
            val record = runCatching {
                val json = JSONObject(raw)
                val weak = json.optJSONArray("weak") ?: JSONArray()
                domain to DashboardAssessment(
                    attempts = json.optInt("attempts", 0),
                    bestPercent = json.optInt("best", 0),
                    lastPercent = json.optInt("last", 0),
                    level = json.optString("level", "غير مقيم"),
                    weakTitles = (0 until weak.length()).map { weak.optString(it) }
                )
            }.getOrNull()
            record
        }.toMap()
        val now = System.currentTimeMillis()
        val dueIds = TrainingCatalog.lessons.filter { lesson ->
            val raw = prefs.getString("review_${lesson.id}", null) ?: return@filter true
            val dueAt = runCatching { JSONObject(raw).optLong("dueAt", 0L) }.getOrDefault(0L)
            dueAt <= now
        }.map { it.id }.toSet()
        ProgressCalculator.calculate(
            lessons = TrainingCatalog.lessons,
            domains = TrainingCatalog.domains,
            completedIds = completedIds,
            assessments = assessments,
            dueLessonIds = dueIds
        )
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("لوحة التقدم", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("ملخص موحد للتعلم والاختبارات والمراجعة. تُقرأ البيانات المحفوظة محلياً على هذا الجهاز.")
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("إنجاز الأكاديمية", fontWeight = FontWeight.Bold)
                Text("${snapshot.completedLessons} من ${snapshot.totalLessons} درساً — ${snapshot.completionPercent}٪")
                LinearProgressIndicator(
                    progress = { snapshot.completionPercent / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("المسارات التي أديت اختبارها: ${snapshot.assessedDomains} / ${snapshot.totalDomains}")
                Text("المسارات المجتازة في آخر محاولة: ${snapshot.passedDomains}")
                Text("إجمالي محاولات الاختبارات: ${snapshot.assessmentAttempts}")
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryTile("مراجعات مستحقة", snapshot.dueReviews.toString(), Modifier.weight(1f))
            SummaryTile("موضوعات ضعيفة", snapshot.weakTopicCount.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Text("تفصيل المسارات", fontWeight = FontWeight.Bold)
        snapshot.domains.forEach { item ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(item.domain, fontWeight = FontWeight.Bold)
                    Text("إنجاز الدروس: ${item.completedLessons} / ${item.totalLessons}")
                    val percent = if (item.totalLessons == 0) 0 else item.completedLessons * 100 / item.totalLessons
                    LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
                    val assessment = item.assessment
                    if (assessment == null) {
                        Text("لم تؤد الاختبار النهائي بعد")
                    } else {
                        Text("آخر اختبار: ${assessment.lastPercent}٪ • الأفضل: ${assessment.bestPercent}٪")
                        Text("المحاولات: ${assessment.attempts} • المستوى: ${assessment.level}")
                        if (assessment.weakTitles.isNotEmpty()) {
                            Text("تحتاج مراجعة: ${assessment.weakTitles.joinToString("، ")}", color = MaterialTheme.colorScheme.error)
                        } else {
                            Text("لا توجد نقاط ضعف في آخر اختبار", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { refresh++ }, modifier = Modifier.fillMaxWidth()) {
            Text("تحديث البيانات")
        }
        Text(
            "ملاحظة: لوحة التقدم لا ترسل بياناتك إلى أي خادم. اجتياز الاختبار مؤشر تعليمي داخلي وليس شهادة مهنية.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun SummaryTile(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}
