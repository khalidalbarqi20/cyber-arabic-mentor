package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class CapstonePortfolioTest {
    @Test fun readinessRequiresWrittenResponseAndAllSelfReviewCriteria() {
        val short = CapstonePortfolioEntry("net-1", "قصير", CapstonePortfolioRules.criteria.toSet(), 1L)
        assertFalse(CapstonePortfolioRules.isReadyForReview(short))
        val partial = CapstonePortfolioEntry("net-1", "هذا مخرج مكتوب يتجاوز الحد الأدنى", setOf(CapstonePortfolioRules.criteria.first()), 1L)
        assertFalse(CapstonePortfolioRules.isReadyForReview(partial))
        val ready = CapstonePortfolioEntry("net-1", "هذا مخرج مكتوب يشرح الأدلة والتحليل والمخاطر والتحقق بشكل كافٍ", CapstonePortfolioRules.criteria.toSet(), 1L)
        assertTrue(CapstonePortfolioRules.isReadyForReview(ready))
    }

    @Test fun markdownExportContainsProjectTaskSubmissionAndSelfReview() {
        val project = CapstoneCatalog.projects.first()
        val task = project.tasks.first()
        val entry = CapstonePortfolioEntry(
            taskId = task.id,
            response = "تحققت من BSSID وسجل الأصول ثم قارنت سياسة التشفير.",
            checkedCriteria = setOf(CapstonePortfolioRules.criteria[0], CapstonePortfolioRules.criteria[1]),
            updatedAtMillis = 10L
        )
        val markdown = CapstonePortfolioFormatter.format(listOf(project), mapOf(task.id to entry))
        assertTrue(markdown.contains(project.title))
        assertTrue(markdown.contains(task.title))
        assertTrue(markdown.contains(entry.response))
        assertTrue(markdown.contains(task.deliverable))
        assertTrue(markdown.contains("[x] ${CapstonePortfolioRules.criteria[0]}"))
        assertTrue(markdown.contains("[ ] ${CapstonePortfolioRules.criteria[2]}"))
    }

    @Test fun emptyPortfolioIsClearlyIdentified() {
        val markdown = CapstonePortfolioFormatter.format(CapstoneCatalog.projects, emptyMap())
        assertTrue(markdown.contains("لم تُسجل مخرجات بعد"))
    }
}
