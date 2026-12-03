package com.cyberarabic.app

import android.content.Context
import androidx.compose.foundation.clickable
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

internal data class AssessmentGrade(
    val domain: String,
    val correct: Int,
    val total: Int,
    val percentage: Int,
    val passed: Boolean,
    val level: String,
    val weakLessons: List<TrainingLesson>
)

internal object TrainingAssessment {
    const val PASS_PERCENT = 80

    fun questionsFor(domain: String): List<TrainingLesson> =
        TrainingCatalog.lessons.filter { it.domain == domain }

    fun grade(domain: String, answers: Map<String, Int>): AssessmentGrade {
        val questions = questionsFor(domain)
        require(questions.isNotEmpty()) { "المسار غير موجود أو لا يحتوي أسئلة" }
        require(answers.keys.containsAll(questions.map { it.id })) { "أجب عن جميع أسئلة الاختبار أولاً" }
        require(questions.all { lesson -> answers[lesson.id]?.let { it in lesson.choices.indices } == true }) { "توجد إجابة غير صالحة" }

        val correct = questions.count { answers[it.id] == it.correctIndex }
        val percentage = (correct * 100) / questions.size
        val level = when {
            percentage >= 95 -> "متقن"
            percentage >= 85 -> "متقدم"
            percentage >= 70 -> "متوسط"
            percentage >= 50 -> "نامٍ"
            else -> "مبتدئ"
        }
        return AssessmentGrade(
            domain = domain,
            correct = correct,
            total = questions.size,
            percentage = percentage,
            passed = percentage >= PASS_PERCENT,
            level = level,
            weakLessons = questions.filter { answers[it.id] != it.correctIndex }
        )
    }
}

private data class AssessmentRecord(
    val attempts: Int,
    val bestPercent: Int,
    val lastPercent: Int,
    val level: String,
    val weakTitles: List<String>
)

private object AssessmentStorage {
    fun load(context: Context, domain: String): AssessmentRecord? {
        val raw = context.getSharedPreferences("cyber_arabic_settings", Context.MODE_PRIVATE)
            .getString("assessment_${domain}", null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val weak = json.optJSONArray("weak") ?: JSONArray()
            AssessmentRecord(
                attempts = json.optInt("attempts", 0),
                bestPercent = json.optInt("best", 0),
                lastPercent = json.optInt("last", 0),
                level = json.optString("level", "غير مقيم"),
                weakTitles = (0 until weak.length()).map { weak.optString(it) }
            )
        }.getOrNull()
    }

    fun save(context: Context, grade: AssessmentGrade) {
        val prefs = context.getSharedPreferences("cyber_arabic_settings", Context.MODE_PRIVATE)
        val old = load(context, grade.domain)
        val weak = JSONArray().apply { grade.weakLessons.forEach { put(it.title) } }
        val json = JSONObject()
            .put("attempts", (old?.attempts ?: 0) + 1)
            .put("best", maxOf(old?.bestPercent ?: 0, grade.percentage))
            .put("last", grade.percentage)
            .put("level", grade.level)
            .put("weak", weak)
        prefs.edit().putString("assessment_${grade.domain}", json.toString()).apply()
    }
}

@Composable
fun AssessmentHubScreen(context: Context, modifier: Modifier = Modifier) {
    var selectedDomain by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    if (selectedDomain != null) {
        AssessmentQuizScreen(
            context = context,
            domain = selectedDomain!!,
            modifier = modifier,
            onBack = { selectedDomain = null; refresh++ },
            onSaved = { refresh++ }
        )
        return
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("الاختبارات النهائية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("اختبار مستقل لكل مسار. يتكون كل اختبار من أسئلة الدروس الثمانية للمسار، ولا تُسجل النتيجة إلا بعد الإجابة عن جميع الأسئلة.")
        Spacer(Modifier.height(8.dp))
        Card {
            Column(Modifier.padding(12.dp)) {
                Text("معيار الاجتياز: ${TrainingAssessment.PASS_PERCENT}٪", fontWeight = FontWeight.Bold)
                Text("التقييم يوضح مستوى الأداء في هذا الاختبار، وليس شهادة مهنية أو اعتماداً خارجياً.")
            }
        }
        Spacer(Modifier.height(12.dp))
        TrainingCatalog.domains.forEach { domain ->
            key(domain, refresh) {
                val record = AssessmentStorage.load(context, domain)
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(domain, fontWeight = FontWeight.Bold)
                        Text("عدد الأسئلة: ${TrainingAssessment.questionsFor(domain).size}")
                        if (record != null) {
                            Text("آخر نتيجة: ${record.lastPercent}٪ • أفضل نتيجة: ${record.bestPercent}٪")
                            Text("المحاولات: ${record.attempts} • المستوى: ${record.level}")
                            if (record.weakTitles.isNotEmpty()) {
                                Text("تحتاج مراجعة: ${record.weakTitles.joinToString("، ")}", color = MaterialTheme.colorScheme.error)
                            } else {
                                Text("لا توجد نقاط ضعف مسجلة في آخر محاولة", color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            Text("لم تؤد الاختبار بعد")
                        }
                        Spacer(Modifier.height(6.dp))
                        Button(onClick = { selectedDomain = domain }) {
                            Text(if (record == null) "ابدأ الاختبار" else "إعادة الاختبار")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("كيف يعمل التقييم؟", fontWeight = FontWeight.Bold)
        Text("يُحسب المستوى من النسبة: مبتدئ أقل من 50٪، نامٍ 50–69٪، متوسط 70–84٪، متقدم 85–94٪، ومتقن 95٪ فأعلى. الاجتياز يتطلب 80٪. تُحفظ آخر نتيجة وأفضل نتيجة والموضوعات التي أخطأت فيها على الجهاز.")
    }
}

@Composable
private fun AssessmentQuizScreen(
    context: Context,
    domain: String,
    modifier: Modifier,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val questions = remember(domain) { TrainingAssessment.questionsFor(domain) }
    val answers = remember(domain) { mutableStateMapOf<String, Int>() }
    var submitted by remember(domain) { mutableStateOf(false) }
    var grade by remember(domain) { mutableStateOf<AssessmentGrade?>(null) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        TextButton(onClick = onBack) { Text("رجوع إلى المسارات") }
        Text("اختبار: $domain", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("أجب عن جميع الأسئلة. يمكنك مراجعة اختياراتك قبل اعتماد النتيجة.")
        Spacer(Modifier.height(10.dp))
        questions.forEachIndexed { index, lesson ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("${index + 1}. ${lesson.title}", fontWeight = FontWeight.Bold)
                    Text(lesson.question)
                    lesson.choices.forEachIndexed { choiceIndex, choice ->
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = !submitted) {
                                answers[lesson.id] = choiceIndex
                            }.padding(vertical = 4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = answers[lesson.id] == choiceIndex,
                                onClick = { if (!submitted) answers[lesson.id] = choiceIndex },
                                enabled = !submitted
                            )
                            Text(choice, modifier = Modifier.weight(1f))
                        }
                    }
                    if (submitted) {
                        val correct = answers[lesson.id] == lesson.correctIndex
                        Text(
                            if (correct) "صحيح" else "الإجابة الصحيحة: ${lesson.choices[lesson.correctIndex]}",
                            color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        if (!correct) Text("راجع: ${lesson.objective}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (!submitted) {
            Text("تمت الإجابة عن ${answers.size} من ${questions.size}")
            Button(
                onClick = {
                    val result = TrainingAssessment.grade(domain, answers.toMap())
                    grade = result
                    submitted = true
                    AssessmentStorage.save(context, result)
                    scheduleAssessmentWeakLessons(context, result.weakLessons)
                    onSaved()
                },
                enabled = answers.size == questions.size,
                modifier = Modifier.fillMaxWidth()
            ) { Text("اعتماد النتيجة") }
        } else {
            val result = grade
            if (result != null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(if (result.passed) "اجتزت المسار" else "لم تصل إلى درجة الاجتياز", fontWeight = FontWeight.Bold)
                        Text("${result.correct} / ${result.total} إجابات صحيحة — ${result.percentage}٪")
                        Text("مستواك في هذا الاختبار: ${result.level}")
                        Text("درجة الاجتياز: ${TrainingAssessment.PASS_PERCENT}٪")
                        if (result.weakLessons.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("نقاط تحتاج مراجعة", fontWeight = FontWeight.Bold)
                            result.weakLessons.forEach { Text("• ${it.title}: ${it.objective}") }
                        } else {
                            Text("ممتاز؛ لم تُسجل إجابات خاطئة في هذه المحاولة.")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onBack) { Text("العودة إلى الاختبارات") }
                    }
                }
            }
        }
    }
}
