package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class VisionCompatibilityRulesTest {
    @Test fun recognizesEnglishAndArabicYellowDescriptions() {
        assertTrue(VisionCompatibilityRules.recognizesYellow("Yellow"))
        assertTrue(VisionCompatibilityRules.recognizesYellow("The square is yellow."))
        assertTrue(VisionCompatibilityRules.recognizesYellow("المربع لونه أصفر"))
    }

    @Test fun rejectsAnswersThatDenyTheExpectedColor() {
        assertFalse(VisionCompatibilityRules.recognizesYellow("The square is not yellow."))
        assertFalse(VisionCompatibilityRules.recognizesYellow("المربع ليس أصفر"))
    }

    @Test fun rejectsUnrelatedOrUncertainAnswers() {
        assertFalse(VisionCompatibilityRules.recognizesYellow("I cannot view images."))
        assertFalse(VisionCompatibilityRules.recognizesYellow("Blue"))
        assertFalse(VisionCompatibilityRules.recognizesYellow(""))
    }
}
