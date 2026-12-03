package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class LearningSourcesFullBackupTest {
    @Test fun acceptsOnlyFlatMediaEntriesUnderDedicatedDirectory() {
        assertTrue(LearningSourcesFullBackup.isSafeMediaEntryName("media/lesson-video.mp4"))
        assertTrue(LearningSourcesFullBackup.isSafeMediaEntryName("media/1234567890.jpg"))
        assertFalse(LearningSourcesFullBackup.isSafeMediaEntryName("../manifest.json"))
        assertFalse(LearningSourcesFullBackup.isSafeMediaEntryName("media/../../private.db"))
        assertFalse(LearningSourcesFullBackup.isSafeMediaEntryName("/media/photo.jpg"))
        assertFalse(LearningSourcesFullBackup.isSafeMediaEntryName("media/subfolder/photo.jpg"))
        assertFalse(LearningSourcesFullBackup.isSafeMediaEntryName("media/.."))
        assertFalse(LearningSourcesFullBackup.isSafeMediaEntryName("media/."))
        assertFalse(LearningSourcesFullBackup.isSafeMediaEntryName("other/photo.jpg"))
    }
}
