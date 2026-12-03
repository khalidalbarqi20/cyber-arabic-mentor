package com.cyberarabic.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

internal data class StudyUnit(
    val id: String,
    val title: String,
    val domain: String,
    val kind: String,
    val completed: Boolean
)

internal data class StudyPlanItem(
    val id: String,
    val title: String,
    val domain: String,
    val kind: String
)

internal data class StudyPlanDay(
    val dayNumber: Int,
    val weekNumber: Int,
    val items: List<StudyPlanItem>
)

internal data class StudyPlan(
    val dailyMinutes: Int,
    val daysPerWeek: Int,
    val weeks: Int,
    val createdAtMillis: Long,
    val days: List<StudyPlanDay>
)

internal data class SavedStudyPlan(
    val plan: StudyPlan,
    val completedItemIds: Set<String>
)

internal object StudyPlanGenerator {
    fun generate(
        units: List<StudyUnit>,
        weakIds: Set<String>,
        dueIds: Set<String>,
        dailyMinutes: Int,
        daysPerWeek: Int,
        weeks: Int,
        nowMillis: Long = 0L
    ): StudyPlan {
        require(dailyMinutes in 15..90 && dailyMinutes % 15 == 0) { "وقت الدراسة اليومي يجب أن يكون بين 15 و90 دقيقة وبفواصل 15 دقيقة" }
        require(daysPerWeek in 3..7) { "عدد أيام الدراسة يجب أن يكون بين 3 و7" }
        require(weeks in 1..12) { "مدة الخطة يجب أن تكون بين أسبوع و12 أسبوعاً" }

        val itemsPerDay = dailyMinutes / 15
        val totalSlots = daysPerWeek * weeks * itemsPerDay
        val ordered = units.distinctBy { it.id }.sortedWith(
            compareBy<StudyUnit> {
                when {
                    it.id in weakIds -> 0
                    it.id in dueIds -> 1
                    !it.completed && it.kind == "درس" -> 2
                    !it.completed -> 3
                    else -> 4
                }
            }.thenBy { it.domain }.thenBy { it.title }
        )
        val selected = ordered.filter { it.id in weakIds || it.id in dueIds || !it.completed }
            .take(totalSlots)
            .map { StudyPlanItem(it.id, it.title, it.domain, it.kind) }
        val days = selected.chunked(itemsPerDay).mapIndexed { index, dayItems ->
            StudyPlanDay(
                dayNumber = index % daysPerWeek + 1,
                weekNumber = index / daysPerWeek + 1,
                items = dayItems
            )
        }
        return StudyPlan(dailyMinutes, daysPerWeek, weeks, nowMillis, days)
    }
}

internal object StudyPlanCatalog {
    private const val SETTINGS = "cyber_arabic_settings"

    fun units(context: Context): List<StudyUnit> {
        val settings = context.getSharedPreferences(SETTINGS, Context.MODE_PRIVATE)
        val lessonDone = settings.getStringSet("training_completed_ids", emptySet())?.toSet() ?: emptySet()
        val units = mutableListOf<StudyUnit>()
        TrainingCatalog.lessons.forEach { lesson ->
            units += StudyUnit("lesson:${lesson.id}", lesson.title, lesson.domain, "درس", lesson.id in lessonDone)
        }

        fun addChallenges(
            preferenceName: String,
            idsAndTitles: List<Triple<String, String, String>>,
            kind: String,
            prefix: String
        ) {
            val done = context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
                .getStringSet("completed_ids", emptySet())?.toSet()
                ?: context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
                    .getStringSet("completed_task_ids", emptySet())?.toSet().orEmpty()
            idsAndTitles.forEach { (id, title, domain) ->
                units += StudyUnit("$prefix:$id", title, domain, kind, id in done)
            }
        }

        addChallenges(
            "cyber_arabic_capstones",
            CapstoneCatalog.projects.flatMap { project -> project.tasks.map { Triple(it.id, it.title, project.domain) } },
            "مشروع ختامي", "capstone"
        )
        addChallenges("cyber_arabic_advanced_network", AdvancedNetworkCatalog.challenges.map { Triple(it.id, it.title, it.module) }, "تحدي شبكات", "network")
        addChallenges("cyber_arabic_windows_ad", WindowsAdCatalog.challenges.map { Triple(it.id, it.title, it.module) }, "تحدي Windows", "windows")
        addChallenges("cyber_arabic_soc_siem", SocSiemCatalog.challenges.map { Triple(it.id, it.title, it.module) }, "تحدي SOC", "soc")
        addChallenges("cyber_arabic_digital_forensics", DigitalForensicsCatalog.challenges.map { Triple(it.id, it.title, it.module) }, "تحدي أدلة رقمية", "forensics")
        addChallenges("cyber_arabic_vulnerability_management", VulnerabilityManagementCatalog.challenges.map { Triple(it.id, it.title, it.module) }, "تحدي إدارة ثغرات", "vulnerability")
        addChallenges("cyber_arabic_mobile_security", MobileSecurityCatalog.challenges.map { Triple(it.id, it.title, it.module) }, "تحدي أمن Android", "mobile")
        return units.distinctBy { it.id }
    }

    fun weakLessonIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(SETTINGS, Context.MODE_PRIVATE)
        val weakTitles = TrainingCatalog.domains.flatMap { domain ->
            val raw = prefs.getString("assessment_$domain", null) ?: return@flatMap emptyList()
            runCatching {
                val weak = JSONObject(raw).optJSONArray("weak") ?: JSONArray()
                (0 until weak.length()).map { weak.optString(it) }
            }.getOrDefault(emptyList())
        }.toSet()
        return TrainingCatalog.lessons.filter { it.title in weakTitles }.map { "lesson:${it.id}" }.toSet()
    }

    fun dueLessonIds(context: Context, nowMillis: Long): Set<String> =
        TrainingCatalog.lessons.filter { lesson ->
            val schedule = ReviewStorage.load(context, lesson.id)
            schedule == null || schedule.dueAtMillis <= nowMillis
        }.map { "lesson:${it.id}" }.toSet()
}

internal object StudyPlanStore {
    private const val PREFS = "cyber_arabic_study_plan"
    private const val KEY_PLAN = "plan"
    private const val KEY_DONE = "completed"

    fun load(context: Context): SavedStudyPlan? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PLAN, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val daysJson = json.optJSONArray("days") ?: JSONArray()
            val days = (0 until daysJson.length()).mapNotNull dayLoop@ { dayIndex ->
                val day = daysJson.optJSONObject(dayIndex) ?: return@dayLoop null
                val itemsJson = day.optJSONArray("items") ?: JSONArray()
                val items = (0 until itemsJson.length()).mapNotNull itemLoop@ { itemIndex ->
                    val item = itemsJson.optJSONObject(itemIndex) ?: return@itemLoop null
                    StudyPlanItem(
                        id = item.optString("id"),
                        title = item.optString("title"),
                        domain = item.optString("domain"),
                        kind = item.optString("kind")
                    ).takeIf { it.id.isNotBlank() && it.title.isNotBlank() }
                }
                StudyPlanDay(day.optInt("day", 1), day.optInt("week", 1), items)
            }
            val plan = StudyPlan(
                dailyMinutes = json.optInt("dailyMinutes", 30),
                daysPerWeek = json.optInt("daysPerWeek", 5),
                weeks = json.optInt("weeks", 4),
                createdAtMillis = json.optLong("createdAt", 0L),
                days = days
            )
            SavedStudyPlan(plan, prefs.getStringSet(KEY_DONE, emptySet())?.toSet() ?: emptySet())
        }.getOrNull()
    }

    fun save(context: Context, plan: StudyPlan, completedIds: Set<String> = emptySet()) {
        val days = JSONArray().apply {
            plan.days.forEach { day ->
                put(JSONObject()
                    .put("day", day.dayNumber)
                    .put("week", day.weekNumber)
                    .put("items", JSONArray().apply {
                        day.items.forEach { item ->
                            put(JSONObject()
                                .put("id", item.id)
                                .put("title", item.title)
                                .put("domain", item.domain)
                                .put("kind", item.kind))
                        }
                    }))
            }
        }
        val json = JSONObject()
            .put("dailyMinutes", plan.dailyMinutes)
            .put("daysPerWeek", plan.daysPerWeek)
            .put("weeks", plan.weeks)
            .put("createdAt", plan.createdAtMillis)
            .put("days", days)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PLAN, json.toString())
            .putStringSet(KEY_DONE, completedIds)
            .apply()
    }

    fun saveCompleted(context: Context, completedIds: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_DONE, completedIds)
            .apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

@Composable
fun StudyPlannerScreen(context: Context, modifier: Modifier = Modifier) {
    val saved = remember(context) { StudyPlanStore.load(context) }
    var plan by remember { mutableStateOf(saved?.plan) }
    val completed = remember {
        mutableStateListOf<String>().apply { addAll(saved?.completedItemIds.orEmpty()) }
    }
    var dailyMinutes by remember { mutableIntStateOf(saved?.plan?.dailyMinutes ?: 30) }
    var daysPerWeek by remember { mutableIntStateOf(saved?.plan?.daysPerWeek ?: 5) }
    var weeks by remember { mutableIntStateOf(saved?.plan?.weeks ?: 4) }

    val totalItems = plan?.days?.sumOf { it.items.size } ?: 0
    val doneCount = completed.count { id -> plan?.days?.any { day -> day.items.any { it.id == id } } == true }
    val progress = if (totalItems == 0) 0f else doneCount.toFloat() / totalItems.toFloat()

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("مخطط الدراسة الذكي", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("ينشئ خطة محلية حسب وقتك، ويقدم الدروس الضعيفة والمراجعات المستحقة قبل المحتوى الجديد، ثم يوزع التحديات التطبيقية.")
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("إعداد الخطة", fontWeight = FontWeight.Bold)
                Text("الوقت اليومي: $dailyMinutes دقيقة")
                Slider(
                    value = dailyMinutes.toFloat(),
                    onValueChange = { dailyMinutes = (it / 15f).roundToInt().times(15).coerceIn(15, 90) },
                    valueRange = 15f..90f,
                    steps = 4
                )
                Text("أيام الدراسة أسبوعياً")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 5, 7).forEach { value ->
                        FilterChip(selected = daysPerWeek == value, onClick = { daysPerWeek = value }, label = { Text("$value أيام") })
                    }
                }
                Text("مدة الخطة")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 4, 8).forEach { value ->
                        FilterChip(selected = weeks == value, onClick = { weeks = value }, label = { Text("$value أسابيع") })
                    }
                }
                Button(
                    onClick = {
                        val now = System.currentTimeMillis()
                        val generated = StudyPlanGenerator.generate(
                            units = StudyPlanCatalog.units(context),
                            weakIds = StudyPlanCatalog.weakLessonIds(context),
                            dueIds = StudyPlanCatalog.dueLessonIds(context, now),
                            dailyMinutes = dailyMinutes,
                            daysPerWeek = daysPerWeek,
                            weeks = weeks,
                            nowMillis = now
                        )
                        plan = generated
                        completed.clear()
                        StudyPlanStore.save(context, generated)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (plan == null) "أنشئ خطتي" else "إعادة إنشاء الخطة") }
                Text("كل مهمة تقديرية بنحو 15 دقيقة. عدّل الوقت وفق صعوبة الدرس وسرعتك.", style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(10.dp))
        val currentPlan = plan
        if (currentPlan == null) {
            Text("لم تُنشأ خطة بعد. اختر وقتك وأيامك ثم أنشئ الخطة.")
        } else if (currentPlan.days.isEmpty()) {
            Text("لا توجد مهام متبقية حسب بيانات التقدم الحالية. راجع لوحة التقدم أو أعد إنشاء الخطة بعد إضافة محتوى.")
        } else {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("ملخص خطتك", fontWeight = FontWeight.Bold)
                    Text("${currentPlan.weeks} أسابيع • ${currentPlan.daysPerWeek} أيام أسبوعياً • ${currentPlan.dailyMinutes} دقيقة يومياً")
                    Text("$doneCount من $totalItems مهمة مكتملة")
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Text("الأولوية: نقاط الضعف، ثم المراجعات المستحقة، ثم الدروس والتحديات غير المكتملة.")
                }
            }
            Spacer(Modifier.height(8.dp))
            currentPlan.days.forEach { day ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("الأسبوع ${day.weekNumber} — اليوم ${day.dayNumber}", fontWeight = FontWeight.Bold)
                        day.items.forEach { item ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = item.id in completed,
                                    onCheckedChange = { checked ->
                                        if (checked) completed.add(item.id) else completed.remove(item.id)
                                        StudyPlanStore.saveCompleted(context, completed.toSet())
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(item.title, fontWeight = FontWeight.Medium)
                                    Text("${item.kind} • ${item.domain}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = {
                    StudyPlanStore.clear(context)
                    plan = null
                    completed.clear()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("حذف الخطة الحالية") }
        }
        Spacer(Modifier.height(8.dp))
        Text("الخصوصية والحدود", fontWeight = FontWeight.Bold)
        Text("الخطة تُنشأ وتُحفظ على الجهاز فقط. علامة إكمال المهمة هنا تعني أنك أنجزت جلسة المذاكرة، ولا تغيّر نتيجة الاختبار أو تقدم الدرس تلقائياً.")
    }
}
