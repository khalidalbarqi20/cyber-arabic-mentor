package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class LearningSourceSharingTest {
    @Test fun sharedHttpLinksBecomeLinkSources() {
        val source = LearningSourceSharing.fromSharedText(" https://example.com/security ", "مرجع")
        assertNotNull(source)
        assertEquals(LearningSourceType.LINK, source?.type)
        assertEquals("https://example.com/security", source?.content)
        assertEquals("مرجع", source?.title)
    }

    @Test fun sharedPlainTextBecomesTextSourceAndIsBounded() {
        val source = LearningSourceSharing.fromSharedText("ملاحظة من تطبيق آخر", null)
        assertEquals(LearningSourceType.TEXT, source?.type)
        assertEquals("مشاركة واردة", source?.title)
        assertEquals("ملاحظة من تطبيق آخر", source?.content)
        val oversized = LearningSourceSharing.fromSharedText("x".repeat(25000), null)
        assertEquals(20000, oversized?.content?.length)
    }

    @Test fun ignoresBlankTextAndClassifiesOnlyImagesAndVideos() {
        assertNull(LearningSourceSharing.fromSharedText("   ", "فارغ"))
        assertEquals(LearningSourceType.IMAGE, LearningSourceSharing.mediaTypeForMime("image/jpeg"))
        assertEquals(LearningSourceType.VIDEO, LearningSourceSharing.mediaTypeForMime("video/mp4"))
        assertNull(LearningSourceSharing.mediaTypeForMime("application/pdf"))
    }
}
