package com.itera.app.ui.activities

import com.itera.app.domain.time.TemporalState
import com.itera.app.ui.theme.IteraColors
import com.itera.app.ui.theme.StatusColors

/** Only the states worth drawing attention to get a colored tag. */
fun temporalStateColors(state: TemporalState, colors: IteraColors): StatusColors? = when (state) {
    TemporalState.DueSoon -> colors.dueSoon
    TemporalState.Overdue -> colors.overdue
    TemporalState.Completed -> colors.completed
    TemporalState.Upcoming, TemporalState.NoDeadline -> null
}

fun temporalStateLabel(state: TemporalState): String = when (state) {
    TemporalState.DueSoon -> "Due soon"
    TemporalState.Overdue -> "Overdue"
    TemporalState.Completed -> "Completed"
    TemporalState.Upcoming -> "Upcoming"
    TemporalState.NoDeadline -> "No deadline"
}