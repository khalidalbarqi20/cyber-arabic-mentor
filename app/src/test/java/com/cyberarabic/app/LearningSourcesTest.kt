package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class LearningSourcesTest {
    @Test fun acceptsPlainTextWithTitle() {
        assertNull(LearningSourceRules.validate(LearningSourceType.TEXT, "ملاحظات TCP", "شرح المصافحة الثلاثية"))
    }

    @Test fun rejectsEmptyOrOversizedTextAndTitle() {
        assertNotNull(LearningSourceRules.validate(LearningSourceType.TEXT, "عنوان", "  "))
        assertNotNull(LearningSourceRules.validate(LearningSourceType.TEXT, "عنوان", "x".repeat(20001)))
        assertNotNull(LearningSourceRules.validate(LearningSourceType.TEXT, "x".repeat(121), "نص"))
    }

    @Test fun acceptsOnlyHttpAndHttpsLinksWithHost() {
        assertTrue(LearningSourceRules.isValidWebLink("https://example.com/lesson"))
        assertTrue(LearningSourceRules.isValidWebLink("http://example.org"))
        assertFalse(LearningSourceRules.isValidWebLink("javascript:alert(1)"))
        assertFalse(LearningSourceRules.isValidWebLink("file:///etc/passwd"))
        assertFalse(LearningSourceRules.isValidWebLink("https:///missing-host"))
        assertFalse(LearningSourceRules.isValidWebLink("not-a-url"))
    }

    @Test fun validatesAttachmentUris() {
        assertNull(LearningSourceRules.validate(LearningSourceType.IMAGE, "صورة", "", "content://media/item/1"))
        assertNull(LearningSourceRules.validate(LearningSourceType.VIDEO, "فيديو", "", "content://media/item/2"))
        assertNull(LearningSourceRules.validate(LearningSourceType.IMAGE, "صورة داخلية", "", "content://com.cyberarabic.app.files/learning-media/photo.jpg"))
        assertNotNull(LearningSourceRules.validate(LearningSourceType.IMAGE, "صورة", "", "file:///tmp/a.png"))
    }

    @Test fun rejectsBlankTitlesForAllSourceTypes() {
        LearningSourceType.values().forEach { type ->
            assertNotNull(LearningSourceRules.validate(type, " ", "https://example.com", "content://media/item/1"))
        }
    }
}
