package com.itera.app.domain.academic

/** One assessment as the calculation sees it. */
data class AssessmentScore(val weight: Double, val score: Double?)

data class GradeSummary(
    /** Sum of the weights of every assessment, graded or not. */
    val totalWeight: Double,
    /** Sum of the weights of the assessments that already have a score. */
    val gradedWeight: Double,
    /** Points earned so far towards the final grade, on the subject's scale. */
    val earnedPoints: Double,
) {
    /** Weighted average of what is graded so far. Null if nothing is graded. */
    val average: Double? get() = if (gradedWeight <= 0.0) null else earnedPoints * 100.0 / gradedWeight

    /** Share of the final grade that is still to be earned. */
    val remainingWeight: Double get() = (100.0 - gradedWeight).coerceAtLeast(0.0)
}

fun summarizeGrades(assessments: List<AssessmentScore>): GradeSummary {
    var total = 0.0
    var graded = 0.0
    var earned = 0.0
    for (assessment in assessments) {
        total += assessment.weight
        assessment.score?.let { score ->
            graded += assessment.weight
            earned += score * assessment.weight / 100.0
        }
    }
    return GradeSummary(total, graded, earned)
}

sealed interface PassOutlook {
    /** The points already earned reach the passing grade. */
    data object AlreadyPassed : PassOutlook

    /** Everything is graded and the passing grade was not reached. */
    data object Failed : PassOutlook

    /** The average needed on the remaining weight to reach the passing grade. */
    data class Needs(val averageNeeded: Double, val remainingWeight: Double) : PassOutlook

    /** The average needed is higher than the top of the scale. */
    data class OutOfReach(val averageNeeded: Double, val remainingWeight: Double) : PassOutlook
}

private const val EPSILON = 1e-9

fun passOutlook(summary: GradeSummary, passingGrade: Double, gradeMax: Double): PassOutlook {
    if (summary.earnedPoints >= passingGrade) return PassOutlook.AlreadyPassed
    val remaining = summary.remainingWeight
    if (remaining <= EPSILON) return PassOutlook.Failed
    val needed = (passingGrade - summary.earnedPoints) * 100.0 / remaining
    return if (needed > gradeMax + EPSILON) {
        PassOutlook.OutOfReach(needed, remaining)
    } else {
        PassOutlook.Needs(needed, remaining)
    }
}