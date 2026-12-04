package com.cyberarabic.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Local-only database. The first open imports the previous SharedPreferences payloads
 * in one transaction; legacy keys are retained as a recovery copy.
 */
internal class LocalLearningDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE learning_sources (
                id TEXT PRIMARY KEY NOT NULL,
                type TEXT NOT NULL,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                category TEXT NOT NULL,
                uri TEXT NOT NULL,
                mime_type TEXT NOT NULL,
                added_at INTEGER NOT NULL,
                is_favorite INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE learning_source_links (
                target_key TEXT NOT NULL,
                source_id TEXT NOT NULL,
                PRIMARY KEY(target_key, source_id)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_learning_source_links_source ON learning_source_links(source_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    @Synchronized
    fun ensureLegacyMigrated(context: Context) {
        val prefs = context.getSharedPreferences(MIGRATION_PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(MIGRATION_DONE, false)) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            val oldSources = context.getSharedPreferences(OLD_SOURCES_PREFS, Context.MODE_PRIVATE)
                .getString(OLD_SOURCES_KEY, "[]") ?: "[]"
            val migratedSources = LegacyLearningDataParser.parseSources(oldSources)
            migratedSources.forEach { source ->
                val values = ContentValues().apply {
                    put("id", source.id)
                    put("type", source.type.name)
                    put("title", source.title)
                    put("content", source.content)
                    put("category", source.category)
                    put("uri", source.uri)
                    put("mime_type", source.mimeType)
                    put("added_at", source.addedAt)
                    put("is_favorite", if (source.isFavorite) 1 else 0)
                }
                db.insertWithOnConflict("learning_sources", null, values, SQLiteDatabase.CONFLICT_IGNORE)
            }

            val oldLinks = context.getSharedPreferences(OLD_LINKS_PREFS, Context.MODE_PRIVATE)
                .getString(OLD_LINKS_KEY, "{}") ?: "{}"
            val validSourceIds = migratedSources.map { it.id }.toSet()
            LegacyLearningDataParser.parseLinks(oldLinks, validSourceIds).forEach { (target, sourceIds) ->
                sourceIds.forEach { sourceId ->
                    val values = ContentValues().apply {
                        put("target_key", target)
                        put("source_id", sourceId)
                    }
                    db.insertWithOnConflict("learning_source_links", null, values, SQLiteDatabase.CONFLICT_IGNORE)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        // Keep the original preference payloads untouched as a recovery copy.
        prefs.edit().putBoolean(MIGRATION_DONE, true).apply()
    }

    fun loadSources(context: Context): List<LearningSource> {
        ensureLegacyMigrated(context)
        val result = mutableListOf<LearningSource>()
        readableDatabase.query("learning_sources", null, null, null, null, null, "added_at DESC").use { cursor ->
            while (cursor.moveToNext()) {
                val type = runCatching { LearningSourceType.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("type"))) }.getOrNull() ?: continue
                result += LearningSource(
                    id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                    type = type,
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    content = cursor.getString(cursor.getColumnIndexOrThrow("content")),
                    category = cursor.getString(cursor.getColumnIndexOrThrow("category")),
                    uri = cursor.getString(cursor.getColumnIndexOrThrow("uri")),
                    mimeType = cursor.getString(cursor.getColumnIndexOrThrow("mime_type")),
                    addedAt = cursor.getLong(cursor.getColumnIndexOrThrow("added_at")),
                    isFavorite = cursor.getInt(cursor.getColumnIndexOrThrow("is_favorite")) != 0
                )
            }
        }
        return result
    }

    fun saveSources(context: Context, sources: List<LearningSource>) {
        ensureLegacyMigrated(context)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("learning_sources", null, null)
            sources.forEach { source ->
                val values = ContentValues().apply {
                    put("id", source.id); put("type", source.type.name); put("title", source.title)
                    put("content", source.content); put("category", source.category); put("uri", source.uri)
                    put("mime_type", source.mimeType); put("added_at", source.addedAt)
                    put("is_favorite", if (source.isFavorite) 1 else 0)
                }
                db.insertOrThrow("learning_sources", null, values)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun saveSourcesAndLinks(context: Context, sources: List<LearningSource>, links: Map<String, List<String>>) {
        ensureLegacyMigrated(context)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("learning_sources", null, null)
            sources.forEach { source ->
                val values = ContentValues().apply {
                    put("id", source.id); put("type", source.type.name); put("title", source.title)
                    put("content", source.content); put("category", source.category); put("uri", source.uri)
                    put("mime_type", source.mimeType); put("added_at", source.addedAt)
                    put("is_favorite", if (source.isFavorite) 1 else 0)
                }
                db.insertOrThrow("learning_sources", null, values)
            }
            db.delete("learning_source_links", null, null)
            links.forEach { (target, ids) ->
                ids.distinct().forEach { id ->
                    val values = ContentValues().apply { put("target_key", target); put("source_id", id) }
                    db.insertOrThrow("learning_source_links", null, values)
                }
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun loadLinks(context: Context): Map<String, List<String>> {
        ensureLegacyMigrated(context)
        val result = linkedMapOf<String, MutableList<String>>()
        readableDatabase.query("learning_source_links", arrayOf("target_key", "source_id"), null, null, null, null, null).use { cursor ->
            while (cursor.moveToNext()) {
                result.getOrPut(cursor.getString(0)) { mutableListOf() }.add(cursor.getString(1))
            }
        }
        return result
    }

    fun saveLinks(context: Context, links: Map<String, List<String>>) {
        ensureLegacyMigrated(context)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("learning_source_links", null, null)
            links.forEach { (target, ids) ->
                ids.distinct().forEach { id ->
                    val values = ContentValues().apply { put("target_key", target); put("source_id", id) }
                    db.insertOrThrow("learning_source_links", null, values)
                }
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    companion object {
        private const val DB_NAME = "cyberarabic-learning.db"
        private const val DB_VERSION = 1
        private const val MIGRATION_PREFS = "cyber_arabic_db_migration"
        private const val MIGRATION_DONE = "legacy_preferences_imported_v1"
        private const val OLD_SOURCES_PREFS = "cyber_arabic_learning_sources"
        private const val OLD_SOURCES_KEY = "items"
        private const val OLD_LINKS_PREFS = "cyber_arabic_source_links"
        private const val OLD_LINKS_KEY = "targets"
        @Volatile private var instance: LocalLearningDatabase? = null

        fun get(context: Context): LocalLearningDatabase = instance ?: synchronized(this) {
            instance ?: LocalLearningDatabase(context).also { instance = it }
        }
    }
}
