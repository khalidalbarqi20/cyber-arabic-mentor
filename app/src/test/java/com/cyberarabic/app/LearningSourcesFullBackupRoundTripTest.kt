package com.cyberarabic.app

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LearningSourcesFullBackupRoundTripTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        LocalLearningDatabase.get(context).close()
        context.deleteDatabase("cyberarabic-learning.db")
        context.getSharedPreferences("cyber_arabic_db_migration", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences("cyber_arabic_learning_sources", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences("cyber_arabic_source_links", Context.MODE_PRIVATE)
            .edit().clear().commit()
        File(context.filesDir, "learning-media").deleteRecursively()
        File(context.filesDir, "learning-media").mkdirs()
        context.cacheDir.listFiles().orEmpty()
            .filter { it.name.startsWith("learning-restore-") }
            .forEach { it.deleteRecursively() }
    }

    @Test
    fun zipRoundTripsTextLinksImagesVideosAndLessonLinks() = runBlocking {
        val imageBytes = byteArrayOf(1, 2, 3, 4, 5, 6)
        val videoBytes = ByteArray(257) { (it % 251).toByte() }
        val imageUri = createManagedSourceFile("source.png", imageBytes)
        val videoUri = createManagedSourceFile("source.mp4", videoBytes)

        val sources = listOf(
            LearningSource("note-1", LearningSourceType.TEXT, "ملاحظة", "شرح DNS", "شبكات", isFavorite = true),
            LearningSource("link-1", LearningSourceType.LINK, "مرجع", "https://example.com/dns", "ويب"),
            LearningSource("image-1", LearningSourceType.IMAGE, "مخطط", uri = imageUri, mimeType = "image/png"),
            LearningSource("video-1", LearningSourceType.VIDEO, "شرح مرئي", uri = videoUri, mimeType = "video/mp4")
        )
        val links = mapOf("lesson:dns-basics" to sources.map { it.id })
        val archive = ByteArrayOutputStream()

        LearningSourcesFullBackup.export(context, sources, links, archive)

        val entries = readZipEntries(archive.toByteArray())
        assertTrue(entries.containsKey("manifest.json"))
        assertEquals(3, entries.size)

        val restored = LearningSourcesFullBackup.restore(
            context,
            ByteArrayInputStream(archive.toByteArray()),
            existingSources = emptyList(),
            existingLinks = emptyMap()
        )

        assertEquals(4, restored.importedSources)
        assertEquals(2, restored.importedMedia)
        assertEquals(sources.map { it.id }.toSet(), restored.sources.map { it.id }.toSet())
        assertEquals(links, restored.links)

        val restoredImage = restored.sources.single { it.id == "image-1" }
        val restoredVideo = restored.sources.single { it.id == "video-1" }
        assertArrayEquals(imageBytes, context.contentResolver.openInputStream(Uri.parse(restoredImage.uri))!!.use { it.readBytes() })
        assertArrayEquals(videoBytes, context.contentResolver.openInputStream(Uri.parse(restoredVideo.uri))!!.use { it.readBytes() })

        val persistedSources = LocalLearningDatabase.get(context).loadSources(context)
        val persistedLinks = LocalLearningDatabase.get(context).loadLinks(context)
        assertEquals(4, persistedSources.size)
        assertEquals(links.keys, persistedLinks.keys)
        assertEquals(links.getValue("lesson:dns-basics").toSet(), persistedLinks.getValue("lesson:dns-basics").toSet())
        assertTrue(persistedSources.single { it.id == "note-1" }.isFavorite)

        val persistedBeforeFailure = LocalLearningDatabase.get(context).loadSources(context)
        val linksBeforeFailure = LocalLearningDatabase.get(context).loadLinks(context)
        val rollbackImageUri = createManagedSourceFile("rollback.png", byteArrayOf(9, 8, 7, 6))
        val rollbackSource = LearningSource(
            "image-rollback", LearningSourceType.IMAGE, "صورة", uri = rollbackImageUri, mimeType = "image/png"
        )
        val rollbackArchive = ByteArrayOutputStream()
        LearningSourcesFullBackup.export(context, listOf(rollbackSource), emptyMap(), rollbackArchive)

        val rollbackEntries = readZipEntries(rollbackArchive.toByteArray())
        val rollbackManifest = JSONObject(String(rollbackEntries.getValue("manifest.json"), Charsets.UTF_8))
        rollbackManifest.put("links", JSONObject().put("lesson:broken", JSONArray().put("missing-source")))
        rollbackEntries["manifest.json"] = rollbackManifest.toString().toByteArray(Charsets.UTF_8)
        val corruptedArchive = writeZipEntries(rollbackEntries)
        val mediaBytesBeforeFailure = LearningMediaFiles.usedBytes(context)

        val failure = runCatching {
            LearningSourcesFullBackup.restore(
                context,
                ByteArrayInputStream(corruptedArchive),
                existingSources = persistedBeforeFailure,
                existingLinks = linksBeforeFailure
            )
        }.exceptionOrNull()

        assertNotNull("The invalid link must reject the archive", failure)
        assertTrue("Expected an invalid-archive argument error", failure is IllegalArgumentException)
        assertEquals(mediaBytesBeforeFailure, LearningMediaFiles.usedBytes(context))
        assertEquals(
            persistedBeforeFailure.map { it.id }.toSet(),
            LocalLearningDatabase.get(context).loadSources(context).map { it.id }.toSet()
        )
        assertEquals(linksBeforeFailure, LocalLearningDatabase.get(context).loadLinks(context))
        assertTrue(context.cacheDir.listFiles().orEmpty().none { it.name.startsWith("learning-restore-") })
    }

        private fun createManagedSourceFile(name: String, bytes: ByteArray): String {
        val directory = File(context.filesDir, "learning-media").apply { mkdirs() }
        val file = File(directory, name).apply { writeBytes(bytes) }
        return FileProvider.getUriForFile(context, "com.cyberarabic.app.files", file).toString()
    }

    private fun readZipEntries(bytes: ByteArray): LinkedHashMap<String, ByteArray> {
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes()
                zip.closeEntry()
            }
        }
        return entries
    }

    private fun writeZipEntries(entries: Map<String, ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }
}
