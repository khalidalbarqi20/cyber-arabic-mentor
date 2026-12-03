package com.cyberarabic.app

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal data class LearningPathway(
    val id: String,
    val title: String,
    val domain: String,
    val objective: String,
    val prerequisiteLessonIds: List<String>
)

internal object LearningPathwayCatalog {
    val pathways = listOf(
        LearningPathway("path-computing", "أساسيات الحاسب والأنظمة", "أساسيات الحاسب والأنظمة",
            "ابدأ من مكونات الحاسب ونظام التشغيل والذاكرة والعمليات والعزل والإقلاع وتحليل الأعطال.",
            emptyList()),
        LearningPathway("path-protocols", "بروتوكولات الشبكات", "بروتوكولات الشبكات",
            "افهم الطبقات وعناوين IP وTCP/UDP وDNS وDHCP وTLS والتوجيه وتصميم ضوابط الشبكة.",
            listOf("comp-1", "comp-2")),
        LearningPathway("path-crypto", "التشفير وإدارة المفاتيح", "التشفير وإدارة المفاتيح",
            "تعلم الفرق بين التشفير والهاش والترميز، ثم إدارة المفاتيح والتوقيع ودورة الحياة.",
            listOf("comp-1", "comp-2", "netproto-1", "netproto-2")),
        LearningPathway("path-programming", "البرمجة الآمنة", "البرمجة الآمنة",
            "ابنِ أساس البرمجة والتحقق من المدخلات ومعالجة الأخطاء ومراجعة الشيفرة ونمذجة التهديدات.",
            listOf("comp-1", "comp-2")),
        LearningPathway("path-databases", "قواعد البيانات", "قواعد البيانات",
            "تعلم SQL والعلاقات والمعاملات والصلاحيات ومنع الحقن وحماية البيانات والتعافي.",
            listOf("comp-1", "comp-2", "prog-1", "prog-2")),
        LearningPathway("path-network", "أساسيات الشبكات والواي فاي", "الشبكات والواي فاي",
            "ابدأ بفهم الاتصال المحلي والبوابة وDNS وأمن الشبكات اللاسلكية وتشخيص الأعطال.",
            emptyList()),
        LearningPathway("path-linux", "Linux والأنظمة", "Linux والأنظمة",
            "تعلم الطرفية والهوية والصلاحيات والسجلات وتقوية الأنظمة والنسخ الاحتياطي.",
            listOf("wifi-1", "wifi-2")),
        LearningPathway("path-web", "أمن الويب", "أمن الويب",
            "افهم HTTP والجلسات وحقن SQL وCSRF وCSP ومنهجية اختبار تطبيقات الويب.",
            listOf("wifi-1", "wifi-2", "linux-1", "linux-2")),
        LearningPathway("path-tools", "أدوات الأمن", "أدوات الأمن",
            "اختر أدوات الاستكشاف والتحليل الثابت وتحليل الحزم، ثم تحقق من نتائجها ضمن النطاق.",
            listOf("wifi-1", "wifi-2", "linux-1", "linux-2")),
        LearningPathway("path-code", "تحليل الشيفرة", "تحليل الشيفرة",
            "ابنِ أساساً في قراءة الشيفرة وفهم المدخلات والأخطاء ومراجعة التغييرات.",
            listOf("linux-1", "linux-2")),
        LearningPathway("path-mobile", "أمن تطبيقات الهاتف", "أمن تطبيقات الهاتف",
            "راجع أذونات Android والتخزين والاتصالات والتحليل الثابت والديناميكي الآمن.",
            listOf("linux-1", "linux-2", "code-1", "code-2"))
    )
}

@Composable
internal fun LearningPathwaysScreen(
    context: Context,
    onOpenAcademy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = remember(context) { context.getSharedPreferences("cyber_arabic_settings", Context.MODE_PRIVATE) }
    val completedIds = remember {
        prefs.getStringSet("training_completed_ids", emptySet())?.toSet() ?: emptySet()
    }
    var selectedId by remember { mutableStateOf(LearningPathwayCatalog.pathways.first().id) }
    val selected = LearningPathwayCatalog.pathways.firstOrNull { it.id == selectedId }
        ?: LearningPathwayCatalog.pathways.first()
    val allLessons = TrainingCatalog.lessons.filter { it.domain == selected.domain }
    val completedCount = allLessons.count { it.id in completedIds }
    val unlocked = selected.prerequisiteLessonIds.all { it in completedIds }
    val prerequisites = selected.prerequisiteLessonIds.mapNotNull { id ->
        TrainingCatalog.lessons.firstOrNull { it.id == id }?.title
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Text("مسارات التعلم", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("منهج مرتب يربط الدروس بمتطلبات سابقة. افتح المسار بعد إكمال أساسياته، وتابع تقدمك من إنجازات الأكاديمية المحفوظة على الجهاز.")
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("كيف تعمل المسارات؟", fontWeight = FontWeight.Bold)
                Text("1) ابدأ بالمسار المفتوح.  2) أكمل الدروس المطلوبة.  3) تُفتح المسارات المعتمدة على تلك المتطلبات.  4) أكمل المستويات الأربعة: مبتدئ، متوسط، متقدم، احترافي.")
                Text("الفتح يعتمد على الدروس المجتازة في الأكاديمية، وليس مجرد فتح الشاشة.", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("اختر مساراً", fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LearningPathwayCatalog.pathways.forEach { path ->
                val lessons = TrainingCatalog.lessons.filter { it.domain == path.domain }
                val done = lessons.count { it.id in completedIds }
                val isUnlocked = path.prerequisiteLessonIds.all { it in completedIds }
                Card(
                    onClick = { selectedId = path.id },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedId == path.id) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(path.title, fontWeight = FontWeight.Bold)
                            Text(if (isUnlocked) "مفتوح" else "مقفل")
                        }
                        Text("$done / ${lessons.size} درس", style = MaterialTheme.typography.labelMedium)
                        LinearProgressIndicator(
                            progress = { if (lessons.isEmpty()) 0f else done.toFloat() / lessons.size },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(selected.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(selected.objective)
                LinkedLearningSources(context, "path:${selected.id}")
                Spacer(Modifier.height(8.dp))
                Text("التقدم: $completedCount / ${allLessons.size}", fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { if (allLessons.isEmpty()) 0f else completedCount.toFloat() / allLessons.size },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                if (prerequisites.isNotEmpty()) {
                    Text("المتطلبات السابقة", fontWeight = FontWeight.Bold)
                    prerequisites.forEach { Text("• $it") }
                } else {
                    Text("لا توجد متطلبات سابقة؛ هذا هو مسار البداية.", color = MaterialTheme.colorScheme.primary)
                }
                if (!unlocked) {
                    Spacer(Modifier.height(8.dp))
                    Text("أكمل الدروس المطلوبة في الأكاديمية لفتح هذا المسار.", color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(10.dp))
                Text("تسلسل الدروس حسب المستوى", fontWeight = FontWeight.Bold)
                TrainingCatalog.levels.forEach { level ->
                    val levelLessons = allLessons.filter { it.level == level }
                    if (levelLessons.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(level, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        levelLessons.forEach { lesson ->
                            val done = lesson.id in completedIds
                            Text((if (done) "✓ " else "○ ") + lesson.title)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = onOpenAcademy, enabled = unlocked, modifier = Modifier.fillMaxWidth()) {
                    Text("افتح دروس هذا المسار في الأكاديمية")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("ملاحظة: هذه المرحلة تنظّم الدروس الموجودة حالياً. توسيع محتوى كل مجال ومختبراته المتقدمة سيأتي في المراحل التالية.", style = MaterialTheme.typography.labelSmall)
    }
}
