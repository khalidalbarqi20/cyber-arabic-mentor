package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class LearningSourceManagementTest {
    @Test fun newSourcesAreNotFavoriteByDefault() {
        val source = LearningSource(
            id = "source-1",
            type = LearningSourceType.TEXT,
            title = "ملاحظات"
        )
        assertFalse(source.isFavorite)
    }

    @Test fun favoriteStateCanBeChangedWithoutChangingSourceIdentity() {
        val source = LearningSource(
            id = "source-2",
            type = LearningSourceType.LINK,
            title = "مرجع الشبكات",
            content = "https://example.com"
        )
        val favorite = source.copy(isFavorite = true)
        assertEquals(source.id, favorite.id)
        assertEquals(source.content, favorite.content)
        assertTrue(favorite.isFavorite)
    }

    @Test fun editingTextAndLinksRetainsTheirTypes() {
        val note = LearningSource("source-3", LearningSourceType.TEXT, "قديم", "محتوى قديم")
        val editedNote = note.copy(title = "جديد", content = "محتوى محدث")
        assertEquals(LearningSourceType.TEXT, editedNote.type)
        assertEquals("محتوى محدث", editedNote.content)

        val link = LearningSource("source-4", LearningSourceType.LINK, "مرجع", "https://example.com")
        val editedLink = link.copy(content = "https://example.org")
        assertTrue(LearningSourceRules.isValidWebLink(editedLink.content))
    }
    @Test fun validatesTitleLengthAndUriForEverySourceType() {
        val mediaUri = "content://com.cyberarabic.app.files/learning-media/photo.jpg"
        assertNull(LearningSourceRules.validate(LearningSourceType.IMAGE, "صورة", "", mediaUri))
        assertNull(LearningSourceRules.validate(LearningSourceType.VIDEO, "فيديو", "", mediaUri))
        assertNotNull(LearningSourceRules.validate(LearningSourceType.IMAGE, "x".repeat(121), "", mediaUri))
        assertNotNull(LearningSourceRules.validate(LearningSourceType.VIDEO, "فيديو", "", "file:///tmp/video.mp4"))
    }

}
