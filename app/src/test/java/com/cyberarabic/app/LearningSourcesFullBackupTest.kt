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

    @Test fun rejectsDuplicateZipEntryNames() {
        val seen = mutableSetOf<String>()
        assertTrue(LearningSourcesFullBackupRules.registerUniqueArchiveEntry("manifest.json", seen))
        assertTrue(LearningSourcesFullBackupRules.registerUniqueArchiveEntry("media/a.jpg", seen))
        assertFalse(LearningSourcesFullBackupRules.registerUniqueArchiveEntry("manifest.json", seen))
        assertFalse(LearningSourcesFullBackupRules.registerUniqueArchiveEntry("media/a.jpg", seen))
    }

    @Test fun preventsRestoreFromExceedingLibraryAndLinkLimits() {
        assertTrue(LearningSourcesFullBackupRules.canMergeSourceCounts(1000, 1000))
        assertFalse(LearningSourcesFullBackupRules.canMergeSourceCounts(1500, 501))
        assertFalse(LearningSourcesFullBackupRules.canMergeSourceCounts(2001, 0))
        assertFalse(LearningSourcesFullBackupRules.canMergeSourceCounts(-1, 1))
        assertTrue(LearningSourcesFullBackupRules.isWithinLinkCount(20000))
        assertFalse(LearningSourcesFullBackupRules.isWithinLinkCount(20001))
        assertFalse(LearningSourcesFullBackupRules.isWithinLinkCount(-1))
    }

    @Test fun enforcesPerFileAndAggregateMediaLimits() {
        val maxVideo = 250L * 1024 * 1024
        val maxTotal = 500L * 1024 * 1024
        assertTrue(LearningSourcesFullBackupRules.isWithinMediaLimits(1, 1))
        assertTrue(LearningSourcesFullBackupRules.isWithinMediaLimits(maxVideo, maxTotal))
        assertFalse(LearningSourcesFullBackupRules.isWithinMediaLimits(maxVideo + 1, maxTotal))
        assertFalse(LearningSourcesFullBackupRules.isWithinMediaLimits(1, maxTotal + 1))
        assertFalse(LearningSourcesFullBackupRules.isWithinMediaLimits(0, 0))
    }

    @Test fun rejectsMalformedOrOversizedManifestFieldsInsteadOfTruncating() {
        assertTrue(LearningSourcesFullBackupRules.hasValidTextFields(
            LearningSourceType.TEXT, "ملاحظات", "شرح", "شبكات", ""
        ))
        assertFalse(LearningSourcesFullBackupRules.hasValidTextFields(
            LearningSourceType.TEXT, "x".repeat(121), "شرح", "", ""
        ))
        assertFalse(LearningSourcesFullBackupRules.hasValidTextFields(
            LearningSourceType.TEXT, "عنوان", "x".repeat(20001), "", ""
        ))
        assertFalse(LearningSourcesFullBackupRules.hasValidTextFields(
            LearningSourceType.TEXT, "عنوان", "نص", "x".repeat(61), ""
        ))
        assertTrue(LearningSourcesFullBackupRules.hasValidTextFields(
            LearningSourceType.LINK, "مرجع", "https://example.com", "", ""
        ))
        assertFalse(LearningSourcesFullBackupRules.hasValidTextFields(
            LearningSourceType.LINK, "مرجع", "javascript:alert(1)", "", ""
        ))
        assertFalse(LearningSourcesFullBackupRules.hasValidTextFields(
            LearningSourceType.IMAGE, "صورة", "", "", "video/mp4"
        ))
    }

    @Test fun rejectsMalformedSourceAndTargetIdentifiersForBackup() {
        assertTrue(LearningSourceLinkRules.isValidSourceId("source-1"))
        assertFalse(LearningSourceLinkRules.isValidSourceId(" source-1 "))
        assertFalse(LearningSourceLinkRules.isValidSourceId("source\nid"))
        assertTrue(LearningSourceLinkRules.isValidTargetKey("lesson:basics"))
        assertFalse(LearningSourceLinkRules.isValidTargetKey("lesson:\ninvalid"))
    }

    @Test fun verifiesSha256AndRejectsDigestMismatch() {
        val digest = LearningSourcesFullBackupRules.sha256Hex("archive-media".toByteArray())
        assertEquals("d402d4e0c665b5be9ee4c0f6d9fffd59bff19d35ae4d8dd2775055c9556c1293", digest)
        assertTrue(LearningSourcesFullBackupRules.digestMatches(digest, digest))
        assertFalse(LearningSourcesFullBackupRules.digestMatches("0".repeat(64), digest))
        assertFalse(LearningSourcesFullBackupRules.digestMatches("not-a-digest", digest))
    }
}
