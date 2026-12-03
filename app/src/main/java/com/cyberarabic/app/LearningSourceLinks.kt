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
import org.json.JSONArray
import org.json.JSONObject

internal data class LearningSourceTarget(val key: String, val label: String)

internal object LearningSourceLinksStore {
    private const val PREFS = "cyber_arabic_source_links"
    private const val KEY = "targets"

    fun load(context: Context): Map<String, List<String>> {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "{}") ?: "{}"
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val ids = json.optJSONArray(key) ?: JSONArray()
                    put(key, (0 until ids.length()).map { ids.optString(it) }.filter { it.isNotBlank() }.distinct())
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun add(context: Context, targetKey: String, sourceId: String) {
        val links = load(context).toMutableMap()
        links[targetKey] = (links[targetKey].orEmpty() + sourceId).distinct()
        save(context, links)
    }

    fun remove(context: Context, targetKey: String, sourceId: String) {
        val links = load(context).toMutableMap()
        links[targetKey] = links[targetKey].orEmpty().filterNot { it == sourceId }
        if (links[targetKey].isNullOrEmpty()) links.remove(targetKey)
        save(context, links)
    }

    fun removeSource(context: Context, sourceId: String) {
        val links = load(context).mapValues { (_, ids) -> ids.filterNot { it == sourceId } }.filterValues { it.isNotEmpty() }
        save(context, links)
    }

    private fun save(context: Context, links: Map<String, List<String>>) {
        val json = JSONObject()
        links.forEach { (key, ids) -> json.put(key, JSONArray(ids)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, json.toString()).apply()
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
    if (linkedIds.isEmpty()) return
    val allSources = remember { LearningSourcesStore.load(context).associateBy { it.id } }
    val linked = linkedIds.mapNotNull { allSources[it] }
    if (linked.isEmpty()) return
    Spacer(Modifier.height(10.dp))
    Text("مصادر مرتبطة بهذا المحتوى", fontWeight = FontWeight.Bold)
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
                    LearningSourceLinksStore.remove(context, targetKey, source.id)
                    linkedIds = linkedIds.filterNot { it == source.id }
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
