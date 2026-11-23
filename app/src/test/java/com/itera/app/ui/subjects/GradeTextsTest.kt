package com.itera.app.ui.subjects

import com.itera.app.domain.academic.GradeSummary
import com.itera.app.domain.academic.PassOutlook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class GradeTextsTest {

    private val partial = GradeSummary(totalWeight = 50.0, gradedWeight = 50.0, earnedPoints = 5.0)

    private fun text(outlook: PassOutlook, summary: GradeSummary = partial) =
        outlookText(summary, outlook, gradeMax = 20.0, locale = Locale.US)

    @Test
    fun without_assessments_it_asks_to_add_them() {
        val empty = GradeSummary(0.0, 0.0, 0.0)

        assertEquals(
            "Add your assessments to see what you need to pass.",
            text(PassOutlook.Needs(11.0, 100.0), empty),
        )
    }

    @Test
    fun it_says_when_the_subject_is_already_passed() {
        assertEquals(
            "You have already passed with the points earned so far.",
            text(PassOutlook.AlreadyPassed),
        )
    }

    @Test
    fun it_says_which_average_is_needed_on_the_rest() {
        assertEquals(
            "You need an average of 12 on the remaining 50% to pass.",
            text(PassOutlook.Needs(12.0, 50.0)),
        )
    }

    @Test
    fun the_needed_average_is_rounded_up_never_down() {
        assertTrue(text(PassOutlook.Needs(11.004, 80.0)).contains("average of 11.01 "))
    }

    @Test
    fun it_explains_when_passing_is_out_of_reach() {
        assertEquals(
            "You would need 47 on the remaining 20%, which is above the maximum of 20.",
            text(PassOutlook.OutOfReach(47.0, 20.0)),
        )
    }

    @Test
    fun it_says_when_everything_is_graded_and_it_was_not_enough() {
        assertEquals(
            "Everything is graded and the passing grade was not reached.",
            text(PassOutlook.Failed),
        )
    }
}