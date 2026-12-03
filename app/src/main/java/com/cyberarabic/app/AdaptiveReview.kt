package com.cyberarabic.app

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

internal data class ReviewSchedule(
    val streak: Int,
    val intervalDays: Int,
    val dueAtMillis: Long,
    val attempts: Int
)

internal object ReviewScheduler {
    const val WRONG_RETRY_MILLIS = 10 * 60 * 1000L

    fun intervalDaysForStreak(streak: Int): Int = when {
        streak <= 0 -> 0
        streak == 1 -> 1
        streak == 2 -> 3
        streak == 3 -> 7
        streak == 4 -> 14
        else -> 30
    }

    fun next(previous: ReviewSchedule?, correct: Boolean, nowMillis: Long): ReviewSchedule {
        val attempts = (previous?.attempts ?: 0) + 1
        val streak = if (correct) (previous?.streak ?: 0) + 1 else 0
        val days = intervalDaysForStreak(streak)
        val dueAt = if (correct) {
            nowMillis + days * 24L * 60L * 60L * 1000L
        } else {
            nowMillis + WRONG_RETRY_MILLIS
        }
        return ReviewSchedule(streak, days, dueAt, attempts)
    }
}

internal object ReviewStorage {
    private const val PREFS = "cyber_arabic_settings"
    private fun key(id: String) = "review_$id"

    fun load(context: Context, lessonId: String): ReviewSchedule? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(lessonId), null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            ReviewSchedule(
                streak = json.optInt("streak", 0),
                intervalDays = json.optInt("interval", 0),
                dueAtMillis = json.optLong("dueAt", 0L),
                attempts = json.optInt("attempts", 0)
            )
        }.getOrNull()
    }

    fun save(context: Context, lessonId: String, schedule: ReviewSchedule) {
        val json = JSONObject()
            .put("streak", schedule.streak)
            .put("interval", schedule.intervalDays)
            .put("dueAt", schedule.dueAtMillis)
            .put("attempts", schedule.attempts)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(key(lessonId), json.toString()).apply()
    }
}

@Composable
fun AdaptiveReviewScreen(context: Context, modifier: Modifier = Modifier) {
    var selectedLessonId by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val dueLessons = remember(refresh, now) {
        TrainingCatalog.lessons.filter { lesson ->
            val schedule = ReviewStorage.load(context, lesson.id)
            schedule == null || schedule.dueAtMillis <= now
        }
    }
    val reviewedCount = remember(refresh) {
        TrainingCatalog.lessons.count { ReviewStorage.load(context, it.id) != null }
    }

    if (selectedLessonId != null) {
        val lesson = TrainingCatalog.lessons.firstOrNull { it.id == selectedLessonId }
        if (lesson != null) {
            AdaptiveReviewQuestion(
                context = context,
                lesson = lesson,
                modifier = modifier,
                onBack = { selectedLessonId = null; now = System.currentTimeMillis(); refresh++ },
                onSaved = { now = System.currentTimeMillis(); refresh++ }
            )
            return
        }
        selectedLessonId = null
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("المراجعة الذكية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تُرتب مراجعة الدروس حسب إجاباتك. الإجابة الصحيحة تزيد الفاصل تدريجياً، والخاطئة تعيد الدرس للمراجعة بعد 10 دقائق.")
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("ملخص المراجعة", fontWeight = FontWeight.Bold)
                Text("الدروس التي راجعتها: $reviewedCount من ${TrainingCatalog.lessons.size}")
                Text("المستحقة الآن: ${dueLessons.size}")
                Text("الفواصل الصحيحة: يوم، 3 أيام، 7 أيام، 14 يوماً، ثم 30 يوماً.")
            }
        }
        Spacer(Modifier.height(12.dp))
        if (dueLessons.isEmpty()) {
            Text("لا توجد دروس مستحقة الآن. ارجع بعد موعد المراجعة القادم.")
        } else {
            Text("دروس مستحقة للمراجعة", fontWeight = FontWeight.Bold)
            dueLessons.forEach { lesson ->
                val schedule = ReviewStorage.load(context, lesson.id)
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(lesson.title, fontWeight = FontWeight.Bold)
                            Text(lesson.domain, style = MaterialTheme.typography.bodySmall)
                            Text(if (schedule == null) "لم تتم مراجعتها بعد" else "المحاولات: ${schedule.attempts} • سلسلة صحيحة: ${schedule.streak}")
                        }
                        Button(onClick = { selectedLessonId = lesson.id }) { Text("راجع") }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("ملاحظة: المراجعة تعمل محلياً على الجهاز. المواعيد مبنية على وقت الجهاز، ولا تُرسل نتائجك إلى خادم.")
    }
}

@Composable
private fun AdaptiveReviewQuestion(
    context: Context,
    lesson: TrainingLesson,
    modifier: Modifier,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    var selected by remember(lesson.id) { mutableIntStateOf(-1) }
    var submitted by remember(lesson.id) { mutableStateOf(false) }
    var correct by remember(lesson.id) { mutableStateOf(false) }
    var nextSchedule by remember(lesson.id) { mutableStateOf<ReviewSchedule?>(null) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        TextButton(onClick = onBack) { Text("العودة إلى قائمة المراجعة") }
        Text(lesson.domain, style = MaterialTheme.typography.labelMedium)
        Text(lesson.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(lesson.question)
        Spacer(Modifier.height(10.dp))
        lesson.choices.forEachIndexed { index, choice ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .clickable(enabled = !submitted) { selected = index }
            ) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selected == index,
                        onClick = { if (!submitted) selected = index },
                        enabled = !submitted
                    )
                    Text(choice, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (!submitted) {
            Button(
                onClick = {
                    val isCorrect = selected == lesson.correctIndex
                    correct = isCorrect
                    val previous = ReviewStorage.load(context, lesson.id)
                    val schedule = ReviewScheduler.next(previous, isCorrect, System.currentTimeMillis())
                    ReviewStorage.save(context, lesson.id, schedule)
                    nextSchedule = schedule
                    submitted = true
                    onSaved()
                },
                enabled = selected in lesson.choices.indices,
                modifier = Modifier.fillMaxWidth()
            ) { Text("تحقق من الإجابة") }
        } else {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        if (correct) "إجابة صحيحة" else "إجابة غير صحيحة",
                        fontWeight = FontWeight.Bold,
                        color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Text("الإجابة الصحيحة: ${lesson.choices[lesson.correctIndex]}")
                    Text(lesson.explanation)
                    Text("الهدف: ${lesson.objective}")
                    val schedule = nextSchedule
                    if (schedule != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (correct) "موعد المراجعة القادم بعد ${schedule.intervalDays} يوم" else "أعد مراجعة هذا الدرس بعد 10 دقائق"
                        )
                        Text("سلسلة الإجابات الصحيحة: ${schedule.streak} • إجمالي المحاولات: ${schedule.attempts}")
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onBack) { Text("العودة إلى قائمة المراجعة") }
                }
            }
        }
    }
}


/** Marks weak topics from a completed assessment as short-interval review items. */
internal fun scheduleAssessmentWeakLessons(context: Context, lessons: List<TrainingLesson>) {
    val now = System.currentTimeMillis()
    lessons.forEach { lesson ->
        val previous = ReviewStorage.load(context, lesson.id)
        val next = ReviewScheduler.next(previous, correct = false, nowMillis = now)
        ReviewStorage.save(context, lesson.id, next)
    }
}
