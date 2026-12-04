package com.cyberarabic.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.net.URI
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_LEARNING_SOURCES = 2000

internal enum class LearningSourceType { TEXT, LINK, IMAGE, VIDEO }

internal data class LearningSource(
    val id: String,
    val type: LearningSourceType,
    val title: String,
    val content: String = "",
    val category: String = "",
    val uri: String = "",
    val mimeType: String = "",
    val addedAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false
)

internal object LearningSourceRules {
    fun validate(type: LearningSourceType, title: String, content: String, uri: String = ""): String? {
        if (title.trim().isEmpty()) return "اكتب عنواناً للمصدر"
        if (title.trim().length > 120) return "العنوان طويل؛ الحد 120 حرفاً"
        return when (type) {
            LearningSourceType.TEXT -> when {
                content.trim().isEmpty() -> "اكتب النص أو الملاحظات أولاً"
                content.length > 20000 -> "النص طويل؛ الحد 20 ألف حرف"
                else -> null
            }
            LearningSourceType.LINK -> if (isValidWebLink(content.trim())) null else "أدخل رابطاً صحيحاً يبدأ بـ http أو https"
            LearningSourceType.IMAGE, LearningSourceType.VIDEO ->
                if (uri.startsWith("content://")) null else "ملف الوسائط غير صالح"
        }
    }

    fun isValidWebLink(value: String): Boolean = try {
        val parsed = URI(value)
        (parsed.scheme.equals("https", true) || parsed.scheme.equals("http", true)) &&
            !parsed.host.isNullOrBlank() && value.length <= 2048
    } catch (_: Exception) { false }
}

internal object LearningSourcesStore {
    fun load(context: Context): List<LearningSource> =
        LocalLearningDatabase.get(context).loadSources(context)

    fun save(context: Context, sources: List<LearningSource>) =
        LocalLearningDatabase.get(context).saveSources(context, sources)

    fun displayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: uri.lastPathSegment ?: "ملف مرفق"
        } catch (_: Exception) { uri.lastPathSegment ?: "ملف مرفق" }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningSourcesScreen(context: Context, modifier: Modifier = Modifier, incomingShare: Intent? = null, onShareConsumed: () -> Unit = {}) {
    val sources = remember { mutableStateListOf<LearningSource>().apply { addAll(LearningSourcesStore.load(context)) } }
    var selectedType by remember { mutableStateOf(LearningSourceType.TEXT) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("الكل") }
    var editingSource by remember { mutableStateOf<LearningSource?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf("") }
    var editContent by remember { mutableStateOf("") }
    var editError by remember { mutableStateOf("") }
    var linkingSource by remember { mutableStateOf<LearningSource?>(null) }
    var targetSearch by remember { mutableStateOf("") }
    var mediaUsage by remember { mutableLongStateOf(LearningMediaFiles.usedBytes(context)) }
    var backupBusy by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    fun addSource(source: LearningSource): Boolean {
        if (sources.size >= MAX_LEARNING_SOURCES) {
            if (source.uri.isNotBlank()) LearningMediaFiles.deleteManaged(context, source.uri)
            message = "وصلت مكتبة التعلم إلى الحد الأقصى وهو 2000 مصدر"
            return false
        }
        val updatedSources = listOf(source) + sources.toList()
        return try {
            LearningSourcesStore.save(context, updatedSources)
            sources.add(0, source)
            title = ""
            content = ""
            category = ""
            if (source.type == LearningSourceType.IMAGE || source.type == LearningSourceType.VIDEO) {
                mediaUsage = LearningMediaFiles.usedBytes(context)
            }
            message = "تمت إضافة المصدر وحفظه على هذا الجهاز"
            true
        } catch (error: Exception) {
            if (source.uri.isNotBlank()) LearningMediaFiles.deleteManaged(context, source.uri)
            message = "تعذر حفظ المصدر: ${error.message ?: "خطأ غير معروف"}"
            false
        }
    }

    suspend fun addPickedFileNow(uri: Uri, type: LearningSourceType, providedMime: String? = null): Boolean {
        val rawMime = runCatching { context.contentResolver.getType(uri) }
            .getOrNull().orEmpty().ifBlank { providedMime.orEmpty() }
        val mime = rawMime.takeIf { it.isNotBlank() && it.length <= 120 }?.lowercase().orEmpty()
        val validMime = if (type == LearningSourceType.IMAGE) mime.startsWith("image/") else mime.startsWith("video/")
        if (!validMime) {
            message = "تم تجاهل ملف وارد لأن نوعه لا يطابق صورة أو فيديو."
            return false
        }
        val displayName = LearningSourcesStore.displayName(context, uri)
        message = "جارٍ نسخ الملف إلى مساحة التطبيق الخاصة..."
        try {
            val privateUri = withContext(Dispatchers.IO) { LearningMediaFiles.copyIntoPrivateStorage(context, uri, mime) }
            val item = LearningSource(
                id = UUID.randomUUID().toString(),
                type = type,
                title = (title.trim().ifBlank { displayName }).take(120),
                category = category.trim().take(60),
                uri = privateUri,
                mimeType = mime
            )
            val saved = addSource(item)
            if (saved) message = "تم حفظ الملف داخل مساحة التطبيق الخاصة؛ لا يعتمد على بقاء الملف الأصلي"
            return saved
        } catch (error: Exception) {
            message = "تعذر حفظ الملف: ${error.message ?: "خطأ غير معروف"}"
            return false
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val json = LearningSourcesBackup.encode(sources.toList())
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(json) }
                    ?: error("تعذر فتح ملف النسخة الاحتياطية للكتابة")
                message = "تم تصدير نسخة احتياطية للنصوص والروابط"
            }.onFailure { message = "فشل التصدير: ${it.message ?: "خطأ غير معروف"}" }
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= 5 * 1024 * 1024) { "حجم النسخة الاحتياطية يتجاوز 5 ميجابايت" }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                } ?: error("تعذر قراءة ملف النسخة الاحتياطية")
                val result = LearningSourcesBackup.decode(String(bytes, Charsets.UTF_8))
                val existingIds = sources.map { it.id }.toSet()
                val additions = result.sources.filterNot { it.id in existingIds }
                val mergedSources = additions + sources.toList()
                require(mergedSources.size <= MAX_LEARNING_SOURCES) { "الاستيراد سيتجاوز الحد الأقصى وهو 2000 مصدر" }
                LearningSourcesStore.save(context, mergedSources)
                sources.addAll(0, additions)
                message = "تم استيراد ${additions.size} مصدر نصي/رابط. المرفقات غير مضمنة في هذه النسخة وعددها ${result.skippedAttachments}."
            }.onFailure { message = "تعذر استيراد النسخة: ${it.message ?: "ملف غير صالح"}" }
        }
    }

    val fullBackupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            val sourceSnapshot = sources.toList()
            val linkSnapshot = LearningSourceLinksStore.load(context)
            message = "جارٍ إنشاء نسخة كاملة من المكتبة..."
            backupBusy = true
            coroutineScope.launch {
                try {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val output = context.contentResolver.openOutputStream(uri) ?: error("تعذر فتح ملف النسخة للكتابة")
                            output.use { LearningSourcesFullBackup.export(context, sourceSnapshot, linkSnapshot, it) }
                        }
                    }.onSuccess {
                        message = "تم إنشاء نسخة كاملة تشمل النصوص والروابط والارتباطات والصور والفيديوهات"
                    }.onFailure { error ->
                        message = "فشل إنشاء النسخة الكاملة: ${error.message ?: "خطأ غير معروف"}"
                    }
                } finally { backupBusy = false }
            }
        }
    }
    val fullBackupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val sourceSnapshot = sources.toList()
            val linkSnapshot = LearningSourceLinksStore.load(context)
            message = "جارٍ فحص النسخة واستعادة محتوياتها..."
            backupBusy = true
            coroutineScope.launch {
                try {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val input = context.contentResolver.openInputStream(uri) ?: error("تعذر قراءة ملف النسخة")
                            input.use { LearningSourcesFullBackup.restore(context, it, sourceSnapshot, linkSnapshot) }
                        }
                    }.onSuccess { restored ->
                        sources.clear()
                        sources.addAll(restored.sources)
                        mediaUsage = LearningMediaFiles.usedBytes(context)
                        message = "تمت الاستعادة: ${restored.importedSources} مصدر جديد، منها ${restored.importedMedia} مرفقاً. تم الاحتفاظ بمحتوياتك الحالية."
                    }.onFailure { error ->
                        message = "تعذرت الاستعادة ولم تُستبدل مكتبتك الحالية: ${error.message ?: "ملف غير صالح"}"
                    }
                } finally { backupBusy = false }
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) coroutineScope.launch { addPickedFileNow(uri, LearningSourceType.IMAGE) }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) coroutineScope.launch { addPickedFileNow(uri, LearningSourceType.VIDEO) }
    }

    LaunchedEffect(incomingShare) {
        val shared = incomingShare ?: return@LaunchedEffect
        try {
            if (shared.action == Intent.ACTION_SEND || shared.action == Intent.ACTION_SEND_MULTIPLE) {
                val shareWarnings = mutableListOf<String>()
                val rawText = runCatching { shared.getCharSequenceExtra(Intent.EXTRA_TEXT) }.getOrNull()
                val sharedText = when {
                    rawText == null -> null
                    rawText.length > 20000 -> {
                        shareWarnings += "تم رفض النص الوارد لأنه يتجاوز 20000 حرف؛ لم نقص المحتوى بصمت."
                        null
                    }
                    else -> rawText.toString()
                }
                val sharedSubject = runCatching { shared.getStringExtra(Intent.EXTRA_SUBJECT) }.getOrNull()
                if (!sharedText.isNullOrBlank()) {
                    val sharedSource = LearningSourceSharing.fromSharedText(sharedText, sharedSubject)
                    if (sharedSource != null) {
                        if (!addSource(sharedSource)) shareWarnings += "تعذر حفظ النص الوارد."
                    } else {
                        shareWarnings += "تم رفض النص الوارد لأنه يحتوي رابطاً غير صالح أو يتجاوز الحد المسموح."
                    }
                }

                val sharedUris = linkedSetOf<Uri>()
                var skippedByLimit = 0
                runCatching { shared.clipData }.getOrNull()?.let { clip ->
                    val collected = minOf(clip.itemCount, 21)
                    for (index in 0 until collected) {
                        runCatching { clip.getItemAt(index).uri }.getOrNull()?.let { sharedUris.add(it) }
                    }
                    if (clip.itemCount > collected) skippedByLimit += clip.itemCount - collected
                }
                if (shared.action == Intent.ACTION_SEND_MULTIPLE) {
                    val multiple = runCatching {
                        if (Build.VERSION.SDK_INT >= 33) {
                            shared.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            shared.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                        }
                    }.getOrNull().orEmpty()
                    multiple.take(21).forEach { sharedUris.add(it) }
                    if (multiple.size > 21) skippedByLimit += multiple.size - 21
                } else {
                    val single = runCatching {
                        if (Build.VERSION.SDK_INT >= 33) {
                            shared.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            shared.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                        }
                    }.getOrNull()
                    single?.let { sharedUris.add(it) }
                }

                val selectedUris = sharedUris.take(20)
                skippedByLimit += (sharedUris.size - selectedUris.size).coerceAtLeast(0)
                var supportedMediaCount = 0
                selectedUris.forEach { sharedUri ->
                    val mime = runCatching { context.contentResolver.getType(sharedUri) }
                        .getOrNull().orEmpty().ifBlank { shared.type.orEmpty() }
                    val mediaType = LearningSourceSharing.mediaTypeForMime(mime)
                    if (mediaType != null) {
                        if (addPickedFileNow(sharedUri, mediaType, mime)) supportedMediaCount++
                        else shareWarnings += "تعذر حفظ أحد ملفات المشاركة."
                    } else {
                        shareWarnings += "تم تجاهل ملف وارد غير مدعوم؛ يدعم التطبيق الصور والفيديو والنصوص والروابط فقط."
                    }
                }
                if (skippedByLimit > 0) shareWarnings += "تم تجاهل ملفات زائدة؛ الحد الأقصى للمشاركة الواحدة هو 20 ملفاً."
                if (sharedText.isNullOrBlank() && supportedMediaCount == 0 && skippedByLimit == 0 && shareWarnings.isEmpty()) {
                    shareWarnings += "المشاركة الواردة لا تحتوي نصاً أو ملفاً مدعوماً."
                }
                if (shareWarnings.isNotEmpty()) message = shareWarnings.distinct().joinToString(" ")
            } else {
                message = "نوع المشاركة الواردة غير مدعوم."
            }
        } catch (error: Exception) {
            message = "تعذر معالجة المشاركة الواردة بأمان: ${error.message ?: "محتوى غير صالح"}"
        } finally {
            onShareConsumed()
        }
    }

    LaunchedEffect(Unit) {
        // Upgrade previously saved external content:// references by copying first.
        // Keep the old reference untouched if copying fails, so migration never loses access.
        val legacyMedia = sources.toList().filter {
            (it.type == LearningSourceType.IMAGE || it.type == LearningSourceType.VIDEO) &&
                it.uri.startsWith("content://") && !LearningMediaFiles.isManaged(it.uri)
        }
        val migratedSources = sources.toMutableList()
        val copiedUris = mutableListOf<String>()
        legacyMedia.forEach { legacy ->
            val copied = withContext(Dispatchers.IO) {
                runCatching { LearningMediaFiles.copyIntoPrivateStorage(context, Uri.parse(legacy.uri), legacy.mimeType) }
            }
            copied.onSuccess { privateUri ->
                val index = migratedSources.indexOfFirst { it.id == legacy.id }
                if (index >= 0) {
                    migratedSources[index] = migratedSources[index].copy(uri = privateUri)
                    copiedUris += privateUri
                } else {
                    LearningMediaFiles.deleteManaged(context, privateUri)
                }
            }
        }
        if (copiedUris.isNotEmpty()) {
            runCatching {
                LearningSourcesStore.save(context, migratedSources)
                sources.clear()
                sources.addAll(migratedSources)
                mediaUsage = LearningMediaFiles.usedBytes(context)
                message = "تم نقل ${copiedUris.size} من ملفاتك القديمة إلى مساحة التطبيق الخاصة. بقيت الملفات التي تعذر نسخها على مراجعها الأصلية دون حذف."
            }.onFailure { error ->
                copiedUris.forEach { LearningMediaFiles.deleteManaged(context, it) }
                message = "تعذر حفظ نقل الملفات القديمة؛ احتفظنا بالمراجع الأصلية: ${error.message ?: "خطأ"}"
            }
        }
    }

    val filtered = sources.filter { source ->
        val matchesSearch = search.isBlank() ||
            source.title.contains(search, true) ||
            source.content.contains(search, true) ||
            source.category.contains(search, true)
        val typeLabel = when (source.type) {
            LearningSourceType.TEXT -> "نصوص"
            LearningSourceType.LINK -> "روابط"
            LearningSourceType.IMAGE -> "صور"
            LearningSourceType.VIDEO -> "فيديوهات"
        }
        val matchesFilter = when (filter) { "المفضلة" -> source.isFavorite; "الكل" -> true; else -> filter == typeLabel }
        matchesSearch && matchesFilter
    }

    Column(modifier.fillMaxSize().padding(14.dp)) {
        Text("مصادر التعلم", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("مكتبتك الشخصية لحفظ الملاحظات والروابط والصور والفيديوهات والعودة إليها أثناء التعلم.")
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("إضافة مصدر جديد", fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedType == LearningSourceType.TEXT, onClick = { selectedType = LearningSourceType.TEXT }, label = { Text("نص") })
                    FilterChip(selected = selectedType == LearningSourceType.LINK, onClick = { selectedType = LearningSourceType.LINK }, label = { Text("رابط") })
                    FilterChip(selected = selectedType == LearningSourceType.IMAGE, onClick = { selectedType = LearningSourceType.IMAGE }, label = { Text("صورة") })
                    FilterChip(selected = selectedType == LearningSourceType.VIDEO, onClick = { selectedType = LearningSourceType.VIDEO }, label = { Text("فيديو") })
                }
                OutlinedTextField(value = title, onValueChange = { title = it.take(121) }, label = { Text("عنوان المصدر") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it.take(60) }, label = { Text("تصنيف اختياري: شبكات، ويب، تشفير...") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                when (selectedType) {
                    LearningSourceType.TEXT -> {
                        OutlinedTextField(value = content, onValueChange = { content = it.take(20001) }, label = { Text("النص أو الملاحظات") }, modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 7)
                        Button(onClick = {
                            val error = LearningSourceRules.validate(selectedType, title, content)
                            if (error != null) message = error else addSource(LearningSource(UUID.randomUUID().toString(), selectedType, title.trim(), content.trim(), category.trim().take(60)))
                        }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Save, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("حفظ النص") }
                    }
                    LearningSourceType.LINK -> {
                        OutlinedTextField(value = content, onValueChange = { content = it.take(2049) }, label = { Text("الرابط يبدأ بـ https://") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Button(onClick = {
                            val error = LearningSourceRules.validate(selectedType, title, content)
                            if (error != null) message = error else addSource(LearningSource(UUID.randomUUID().toString(), selectedType, title.trim(), content.trim(), category.trim().take(60)))
                        }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.AddLink, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("حفظ الرابط") }
                    }
                    LearningSourceType.IMAGE -> {
                        Text("اختر صورة؛ سيُنسخ الملف إلى مساحة التطبيق الخاصة (حتى 25 ميجابايت).")
                        Button(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Image, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("اختيار صورة") }
                    }
                    LearningSourceType.VIDEO -> {
                        Text("اختر فيديو؛ سيُنسخ إلى مساحة التطبيق الخاصة (حتى 250 ميجابايت).")
                        Button(onClick = { videoPicker.launch(arrayOf("video/*")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.VideoLibrary, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("اختيار فيديو") }
                    }
                }
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(message, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { fullBackupExportLauncher.launch("cyberarabic-learning-library.zip") }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.FileDownload, contentDescription = null); Spacer(Modifier.width(5.dp)); Text("نسخة كاملة ZIP")
            }
            OutlinedButton(onClick = { fullBackupImportLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*")) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.FileUpload, contentDescription = null); Spacer(Modifier.width(5.dp)); Text("استعادة كاملة")
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { backupExportLauncher.launch("cyberarabic-learning-sources.json") }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.FileDownload, contentDescription = null); Spacer(Modifier.width(5.dp)); Text("JSON نصوص")
            }
            OutlinedButton(onClick = { backupImportLauncher.launch(arrayOf("application/json", "text/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.FileUpload, contentDescription = null); Spacer(Modifier.width(5.dp)); Text("JSON استيراد")
            }
        }
        Text("النسخة الكاملة ZIP تشمل النصوص والروابط والتصنيفات والمفضلة وارتباطات الدروس والمختبرات والمسارات وملفات الصور والفيديو. خيارات JSON القديمة تحفظ النصوص والروابط فقط.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        Text("تنبيه خصوصية: ملف ZIP غير مشفر؛ احفظه في مكان موثوق ولا تستورد ملفات من مصدر مجهول. بصمات SHA-256 تكشف تلف الملف ولا تثبت هوية مصدره.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        Text("مساحة المرفقات: ${mediaUsage / (1024 * 1024)} / 500 ميجابايت", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("ابحث في مكتبتك") }, leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("الكل", "المفضلة", "نصوص", "روابط", "صور", "فيديوهات").forEach { value ->
                FilterChip(selected = filter == value, onClick = { filter = value }, label = { Text(value) })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("المحفوظات", fontWeight = FontWeight.Bold)
            Text(filtered.size.toString() + " من " + sources.size.toString(), style = MaterialTheme.typography.labelMedium)
        }
        if (filtered.isEmpty()) {
            Text(if (sources.isEmpty()) "لم تضف أي مصدر بعد. ابدأ بملاحظاتك أو رابط أو ملف." else "لا توجد نتائج مطابقة.")
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(item.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(when (item.type) {
                                    LearningSourceType.TEXT -> "نص"
                                    LearningSourceType.LINK -> "رابط"
                                    LearningSourceType.IMAGE -> "صورة"
                                    LearningSourceType.VIDEO -> "فيديو"
                                }, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
                            }
                            if (item.category.isNotBlank()) Text("التصنيف: " + item.category, style = MaterialTheme.typography.labelSmall)
                            when (item.type) {
                                LearningSourceType.TEXT -> Text(item.content, maxLines = 5)
                                LearningSourceType.LINK -> Text(item.content, color = MaterialTheme.colorScheme.tertiary, maxLines = 2)
                                LearningSourceType.IMAGE -> LearningImagePreview(item.uri)
                                LearningSourceType.VIDEO -> LearningVideoPreview(item.uri)
                            }
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    val index = sources.indexOfFirst { it.id == item.id }
                                    if (index >= 0) {
                                        val updated = sources[index].copy(isFavorite = !sources[index].isFavorite)
                                        val updatedSources = sources.toMutableList().apply { this[index] = updated }
                                        runCatching {
                                            LearningSourcesStore.save(context, updatedSources)
                                            sources[index] = updated
                                        }.onFailure { message = "تعذر حفظ تغيير المفضلة: ${it.message ?: "خطأ"}" }
                                    }
                                }) {
                                    Icon(if (item.isFavorite) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = "تبديل المفضلة")
                                }
                                TextButton(onClick = { linkingSource = item; targetSearch = "" }) { Icon(Icons.Default.Link, contentDescription = null); Text("ربط") }
                                TextButton(onClick = { runCatching { LearningSourceSharing.share(context, item) }.onFailure { message = "تعذرت مشاركة المصدر: ${it.message ?: "خطأ"}" } }) { Icon(Icons.Default.Share, contentDescription = null); Text("مشاركة") }
                                TextButton(onClick = {
                                    editingSource = item
                                    editTitle = item.title
                                    editCategory = item.category
                                    editContent = item.content
                                    editError = ""
                                }) { Icon(Icons.Default.Edit, contentDescription = null); Text("تعديل") }
                                if (item.type != LearningSourceType.TEXT) {
                                    TextButton(onClick = {
                                        try {
                                            val target = if (item.type == LearningSourceType.LINK) Uri.parse(item.content) else Uri.parse(item.uri)
                                            val intent = Intent(Intent.ACTION_VIEW, target).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            if (item.type == LearningSourceType.IMAGE || item.type == LearningSourceType.VIDEO) intent.setDataAndType(target, item.mimeType)
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "تعذر فتح المصدر؛ قد يكون الملف الأصلي نُقل أو حُذف أو لا يوجد تطبيق مناسب", Toast.LENGTH_LONG).show()
                                        }
                                    }) { Icon(Icons.Default.OpenInNew, contentDescription = null); Text(if (item.type == LearningSourceType.LINK) "فتح الرابط" else "فتح الملف") }
                                }
                                TextButton(onClick = {
                                    val updatedSources = sources.filterNot { it.id == item.id }
                                    runCatching {
                                        val updatedLinks = LearningSourceLinksStore.load(context)
                                            .mapValues { (_, ids) -> ids.filterNot { it == item.id } }
                                            .filterValues { it.isNotEmpty() }
                                        LocalLearningDatabase.get(context).saveSourcesAndLinks(context, updatedSources, updatedLinks)
                                    }.onSuccess {
                                        sources.clear()
                                        sources.addAll(updatedSources)
                                        if (item.uri.isNotBlank()) {
                                            LearningMediaFiles.deleteManaged(context, item.uri)
                                            mediaUsage = LearningMediaFiles.usedBytes(context)
                                            runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(item.uri), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                                        }
                                        message = "تم حذف المصدر من مكتبتك"
                                    }.onFailure { message = "تعذر حذف المصدر دون تغيير المكتبة: ${it.message ?: "خطأ"}" }
                                }) { Icon(Icons.Default.DeleteOutline, contentDescription = null); Text("حذف") }
                            }
                        }
                    }
                }
            }
        }
        Text("خصوصية: تُحفظ النصوص والروابط وبيانات المرفقات محلياً على الجهاز فقط. لا توجد مزامنة سحابية أو رفع إلى خادم.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
    }
    linkingSource?.let { current ->
        val targets = LearningSourceLinksStore.targets().filter { it.label.contains(targetSearch, ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { linkingSource = null },
            title = { Text("ربط المصدر بمحتوى تعليمي") },
            text = {
                Column {
                    Text("اختر درساً أو خطوة مختبر أو مساراً لعرض هذا المصدر داخله.")
                    OutlinedTextField(value = targetSearch, onValueChange = { targetSearch = it }, label = { Text("ابحث عن درس أو مختبر أو مسار") }, singleLine = true)
                    Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                        targets.forEach { target ->
                            TextButton(onClick = {
                                runCatching { LearningSourceLinksStore.add(context, target.key, current.id) }
                                    .onSuccess {
                                        message = "تم ربط المصدر بـ ${target.label}"
                                        linkingSource = null
                                    }
                                    .onFailure { message = "تعذر ربط المصدر: ${it.message ?: "خطأ"}" }
                            }, modifier = Modifier.fillMaxWidth()) { Text(target.label, modifier = Modifier.fillMaxWidth()) }
                        }
                        if (targets.isEmpty()) Text("لا توجد نتائج مطابقة.")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { linkingSource = null }) { Text("إغلاق") } }
        )
    }
    if (backupBusy) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("جارٍ تنفيذ النسخ الاحتياطي") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator()
                Text("لا تغلق التطبيق أو تحاول تعديل المكتبة حتى تكتمل العملية.")
            } },
            confirmButton = { }
        )
    }
    editingSource?.let { current ->
        AlertDialog(
            onDismissRequest = { editingSource = null },
            title = { Text("تعديل المصدر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it.take(120) }, label = { Text("العنوان") }, singleLine = true)
                    OutlinedTextField(value = editCategory, onValueChange = { editCategory = it.take(60) }, label = { Text("التصنيف") }, singleLine = true)
                    if (current.type == LearningSourceType.TEXT || current.type == LearningSourceType.LINK) {
                        OutlinedTextField(value = editContent, onValueChange = { editContent = it.take(if (current.type == LearningSourceType.TEXT) 20000 else 2048) }, label = { Text(if (current.type == LearningSourceType.TEXT) "النص" else "الرابط") }, minLines = 2)
                    }
                    if (editError.isNotBlank()) Text(editError, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val validation = LearningSourceRules.validate(current.type, editTitle, editContent, current.uri)
                    if (validation != null) {
                        editError = validation
                    } else {
                        val index = sources.indexOfFirst { it.id == current.id }
                        if (index >= 0) {
                            val updated = current.copy(
                                title = editTitle.trim(),
                                category = editCategory.trim(),
                                content = if (current.type == LearningSourceType.TEXT || current.type == LearningSourceType.LINK) editContent.trim() else current.content
                            )
                            val updatedSources = sources.toMutableList().apply { this[index] = updated }
                            runCatching {
                                LearningSourcesStore.save(context, updatedSources)
                                sources[index] = updated
                                editingSource = null
                            }.onFailure { editError = "تعذر حفظ التعديل: ${it.message ?: "خطأ"}" }
                        } else {
                            editingSource = null
                        }
                    }
                }) { Text("حفظ التعديل") }
            },
            dismissButton = { TextButton(onClick = { editingSource = null }) { Text("إلغاء") } }
        )
    }
}
