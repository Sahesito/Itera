package com.itera.app.domain.academic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GradesLogicTest {

    private val passing = 11.0
    private val max = 20.0

    private fun outlook(vararg items: AssessmentScore) =
        passOutlook(summarizeGrades(items.toList()), passing, max)

    @Test
    fun the_average_is_weighted_by_the_graded_assessments() {
        val summary = summarizeGrades(
            listOf(AssessmentScore(20.0, 15.0), AssessmentScore(30.0, 10.0)),
        )

        assertEquals(6.0, summary.earnedPoints, 1e-9)
        assertEquals(50.0, summary.gradedWeight, 1e-9)
        assertEquals(12.0, summary.average!!, 1e-9)
    }

    @Test
    fun ungraded_assessments_count_in_the_total_but_not_in_the_average() {
        val summary = summarizeGrades(
            listOf(AssessmentScore(20.0, 15.0), AssessmentScore(30.0, null)),
        )

        assertEquals(50.0, summary.totalWeight, 1e-9)
        assertEquals(20.0, summary.gradedWeight, 1e-9)
        assertEquals(15.0, summary.average!!, 1e-9)
        assertEquals(80.0, summary.remainingWeight, 1e-9)
    }

    @Test
    fun with_nothing_graded_there_is_no_average() {
        val summary = summarizeGrades(listOf(AssessmentScore(30.0, null)))

        assertNull(summary.average)
        assertEquals(0.0, summary.earnedPoints, 1e-9)
    }

    @Test
    fun enough_points_already_earned_means_passed() {
        assertEquals(PassOutlook.AlreadyPassed, outlook(AssessmentScore(60.0, 19.0))) // 11.4 points
    }

    @Test
    fun it_tells_which_average_is_needed_on_the_rest() {
        val result = outlook(AssessmentScore(50.0, 10.0)) // 5 points earned, 50 % left

        assertTrue(result is PassOutlook.Needs)
        result as PassOutlook.Needs
        assertEquals(12.0, result.averageNeeded, 1e-9)
        assertEquals(50.0, result.remainingWeight, 1e-9)
    }

    @Test
    fun it_says_when_the_needed_average_is_above_the_scale() {
        val result = outlook(AssessmentScore(80.0, 2.0)) // 1.6 points earned, 20 % left

        assertTrue(result is PassOutlook.OutOfReach)
        assertEquals(47.0, (result as PassOutlook.OutOfReach).averageNeeded, 1e-9)
    }

    @Test
    fun with_everything_graded_and_not_enough_it_is_failed() {
        assertEquals(PassOutlook.Failed, outlook(AssessmentScore(100.0, 8.0)))
    }

    @Test
    fun without_assessments_the_whole_passing_grade_is_still_needed() {
        val result = outlook()

        assertTrue(result is PassOutlook.Needs)
        assertEquals(11.0, (result as PassOutlook.Needs).averageNeeded, 1e-9)
        assertEquals(100.0, result.remainingWeight, 1e-9)
    }
}