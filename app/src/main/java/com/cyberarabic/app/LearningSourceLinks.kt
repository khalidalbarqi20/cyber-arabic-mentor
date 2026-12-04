package com.cyberarabic.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal data class LearningSourceTarget(val key: String, val label: String)

internal object LearningSourceLinkRules {
    const val MAX_TARGET_KEY_LENGTH = 256
    const val MAX_SOURCE_ID_LENGTH = 100
    const val MAX_LINKS = 20000

    fun isValidTargetKey(value: String): Boolean =
        value.isNotBlank() && value == value.trim() && value.length <= MAX_TARGET_KEY_LENGTH && value.none { it.isISOControl() }
    fun isValidSourceId(value: String): Boolean =
        value.isNotBlank() && value == value.trim() && value.length <= MAX_SOURCE_ID_LENGTH && value.none { it.isISOControl() }
    fun isWithinLimit(total: Long): Boolean = total in 0L..MAX_LINKS.toLong()
}

internal object LearningSourceLinksStore {
    fun load(context: Context): Map<String, List<String>> =
        LocalLearningDatabase.get(context).loadLinks(context)

    fun add(context: Context, targetKey: String, sourceId: String) {
        require(LearningSourceLinkRules.isValidTargetKey(targetKey)) { "هدف الربط غير صالح" }
        require(LearningSourceLinkRules.isValidSourceId(sourceId)) { "معرّف المصدر غير صالح" }
        require(LearningSourcesStore.load(context).any { it.id == sourceId }) { "المصدر غير موجود في المكتبة" }
        val links = load(context).toMutableMap()
        val currentIds = links[targetKey].orEmpty()
        if (sourceId in currentIds) return
        val total = links.values.fold(0L) { count, ids -> count + ids.distinct().size }
        require(LearningSourceLinkRules.isWithinLimit(total + 1)) { "وصلت الروابط إلى الحد الأقصى وهو 20000" }
        links[targetKey] = currentIds + sourceId
        save(context, links)
    }

    fun remove(context: Context, targetKey: String, sourceId: String) {
        require(LearningSourceLinkRules.isValidTargetKey(targetKey)) { "هدف الربط غير صالح" }
        require(LearningSourceLinkRules.isValidSourceId(sourceId)) { "معرّف المصدر غير صالح" }
        val links = load(context).toMutableMap()
        links[targetKey] = links[targetKey].orEmpty().filterNot { it == sourceId }
        if (links[targetKey].isNullOrEmpty()) links.remove(targetKey)
        save(context, links)
    }

    fun removeSource(context: Context, sourceId: String) {
        require(LearningSourceLinkRules.isValidSourceId(sourceId)) { "معرّف المصدر غير صالح" }
        val links = load(context).mapValues { (_, ids) -> ids.filterNot { it == sourceId } }.filterValues { it.isNotEmpty() }
        save(context, links)
    }

    private fun save(context: Context, links: Map<String, List<String>>) {
        require(links.keys.all(LearningSourceLinkRules::isValidTargetKey)) { "توجد أهداف ربط غير صالحة" }
        require(links.values.flatten().all(LearningSourceLinkRules::isValidSourceId)) { "توجد معرّفات مصادر غير صالحة" }
        val total = links.values.fold(0L) { count, ids -> count + ids.distinct().size }
        require(LearningSourceLinkRules.isWithinLimit(total)) { "عدد الروابط يتجاوز الحد المسموح" }
        LocalLearningDatabase.get(context).saveLinks(context, links.mapValues { it.value.distinct() })
    }

    fun targets(): List<LearningSourceTarget> = buildList {
        TrainingCatalog.lessons.forEach { add(LearningSourceTarget("lesson:${it.id}", "درس: ${it.title}")) }
        PracticalLabsCatalog.labs.forEach { lab ->
            lab.steps.forEach { step -> add(LearningSourceTarget("labstep:${step.id}", "مختبر ${lab.title} — ${step.title}")) }
        }
        LearningPathwayCatalog.pathways.forEach { add(LearningSourceTarget("path:${it.id}", "مسار: ${it.title}")) }
    }
}
@Composable
internal fun LinkedLearningSources(context: Context, targetKey: String) {
    var linkedIds by remember(targetKey) { mutableStateOf(LearningSourceLinksStore.load(context)[targetKey].orEmpty()) }
    var linkError by remember(targetKey) { mutableStateOf("") }
    if (linkedIds.isEmpty()) return
    val allSources = remember(targetKey, linkedIds) { LearningSourcesStore.load(context).associateBy { it.id } }
    val linked = linkedIds.mapNotNull { allSources[it] }
    if (linked.isEmpty()) return
    Spacer(Modifier.height(10.dp))
    Text("مصادر مرتبطة بهذا المحتوى", fontWeight = FontWeight.Bold)
    if (linkError.isNotBlank()) Text(linkError, color = MaterialTheme.colorScheme.error)
    linked.forEach { source ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp)) {
                Text(source.title, fontWeight = FontWeight.SemiBold)
                when (source.type) {
                    LearningSourceType.TEXT -> Text(source.content)
                    LearningSourceType.LINK -> Text(source.content, color = MaterialTheme.colorScheme.tertiary)
                    LearningSourceType.IMAGE -> LearningImagePreview(source.uri)
                    LearningSourceType.VIDEO -> LearningVideoPreview(source.uri)
                }
                TextButton(onClick = {
                    runCatching { LearningSourceLinksStore.remove(context, targetKey, source.id) }
                        .onSuccess {
                            linkedIds = linkedIds.filterNot { it == source.id }
                            linkError = ""
                        }
                        .onFailure { linkError = "تعذر إزالة الربط: ${it.message ?: "خطأ"}" }
                }) { Text("إزالة الربط") }
                if (source.type != LearningSourceType.TEXT) {
                    TextButton(onClick = {
                        runCatching {
                            val target = if (source.type == LearningSourceType.LINK) Uri.parse(source.content) else Uri.parse(source.uri)
                            val intent = Intent(Intent.ACTION_VIEW, target).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            if (source.type == LearningSourceType.IMAGE || source.type == LearningSourceType.VIDEO) intent.setDataAndType(target, source.mimeType)
                            context.startActivity(intent)
                        }
                    }) { Text(if (source.type == LearningSourceType.LINK) "فتح الرابط" else "فتح الملف") }
                }
            }
        }
    }
}
