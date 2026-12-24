package com.decideit.app.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WheelValidatorTest {
    private val validator = WheelValidator(WheelLimits())

    @Test
    fun dropsBlankOptionsAndRequiresTwoRemaining() {
        val assessment = validator.assess("  Lunch  ", listOf(" Soup ", " ", "Salad", ""))
        assertEquals("Lunch", assessment.normalizedTitle)
        assertEquals(listOf("Soup", "Salad"), assessment.keptOptions)
        assertTrue(assessment.canSave)
        assertNull(assessment.titleProblem)
        assertNull(assessment.optionsProblem)
    }

    @Test
    fun blankTitleAndTooFewOptionsCannotSave() {
        val assessment = validator.assess("   ", listOf("Only one", " "))
        assertEquals(TitleProblem.Blank, assessment.titleProblem)
        assertEquals(OptionsProblem.TooFew, assessment.optionsProblem)
        assertTrue(!assessment.canSave)
    }

    @Test
    fun duplicateOptionsAreAllowedAndReported() {
        val assessment = validator.assess("Games", listOf("Chess", "chess", "Cards"))
        assertTrue(assessment.canSave)
        assertEquals("Chess", assessment.duplicateExample)
    }

    @Test
    fun tooManyOptionsCannotSave() {
        val limits = WheelLimits(maxOptions = 3)
        val assessment = WheelValidator(limits).assess("A", listOf("1", "2", "3", "4"))
        assertEquals(OptionsProblem.TooMany, assessment.optionsProblem)
    }
}
