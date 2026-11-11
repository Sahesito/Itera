package com.itera.app.ui.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.itera.app.domain.time.Deadline
import com.itera.app.domain.time.calculateTemporalState
import com.itera.app.ui.activities.ActivityRow
import com.itera.app.ui.activities.formatCountdown
import com.itera.app.ui.activities.formatDateFull
import com.itera.app.ui.activities.formatTimeShort
import com.itera.app.ui.activities.label
import com.itera.app.ui.activities.temporalStateColors
import com.itera.app.ui.activities.temporalStateLabel
import com.itera.app.ui.components.IteraCard
import com.itera.app.ui.components.IteraCheckCircle
import com.itera.app.ui.components.IteraTag
import com.itera.app.ui.components.themedAccent
import com.itera.app.ui.components.themedContainer
import com.itera.app.ui.theme.IteraCountdownTextStyle
import com.itera.app.ui.theme.IteraMotion
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.IteraTheme
import com.itera.app.ui.theme.iteraTween
import com.itera.app.ui.theme.subjectColorById
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.format.TextStyle as DateTextStyle

// ---------- Month ----------

@Composable
internal fun MonthGrid(
    selectedDate: LocalDate,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    summaryFor: (LocalDate) -> DaySummary,
    onDateSelect: (LocalDate) -> Unit,
) {
    val grid = remember(selectedDate.year, selectedDate.month, firstDayOfWeek) {
        monthGrid(YearMonth.from(selectedDate), firstDayOfWeek)
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            repeat(7) { offset ->
                Text(
                    text = firstDayOfWeek.plus(offset.toLong())
                        .getDisplayName(DateTextStyle.SHORT, Locale.getDefault()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        grid.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    DayCell(
                        date = date,
                        inMonth = date.month == selectedDate.month,
                        selected = date == selectedDate,
                        isToday = date == today,
                        summary = summaryFor(date),
                        onClick = { onDateSelect(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    selected: Boolean,
    isToday: Boolean,
    summary: DaySummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val numberBackground by animateColorAsState(
        targetValue = if (selected) scheme.primary else Color.Transparent,
        animationSpec = iteraTween<Color>(IteraMotion.Fast),
        label = "dayBackground",
    )
    val numberColor = when {
        selected -> scheme.onPrimary
        !inMonth -> scheme.onSurfaceVariant.copy(alpha = 0.5f)
        else -> scheme.onSurface
    }
    val description = "${formatDateFull(date)}, ${summary.pending} pending"

    Column(
        modifier = modifier
            .height(56.dp)
            .clip(IteraShapes.Field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(numberBackground)
                .then(
                    if (isToday && !selected) {
                        Modifier.border(1.5.dp, scheme.primary, CircleShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = numberColor,
            )
        }
        Row(
            modifier = Modifier
                .height(8.dp)
                .padding(top = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            summary.subjectColorIds.forEach { colorId ->
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(
                            color = colorId?.let { subjectColorById(it).themedAccent() }
                                ?: scheme.onSurfaceVariant,
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
}

// ---------- Day headers and lists ----------

private fun dayLabel(date: LocalDate, today: LocalDate, locale: Locale): String {
    val text = DateTimeFormatter.ofPattern("EEEE, MMM d", locale).format(date)
    return if (date == today) "Today · $text" else text
}

@Composable
internal fun DayHeader(
    date: LocalDate,
    today: LocalDate,
    summary: DaySummary,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val clickable = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(clickable)
            .padding(top = IteraTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = dayLabel(date, today, Locale.getDefault()),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (summary.total == 0) "Nothing due" else "${summary.pending} pending of ${summary.total}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (summary.hasExamConflict) {
                IteraTag(
                    text = "${summary.pendingExams} exams this day",
                    colors = IteraTheme.colors.dueSoon,
                )
            }
        }
    }
}

/** Timed activities first, then the ones that only have a date. */
internal fun LazyListScope.agendaItems(
    date: LocalDate,
    agenda: DayAgenda,
    itemContent: @Composable (ActivityRow, Modifier) -> Unit,
) {
    if (agenda.isEmpty) return

    items(agenda.timed, key = { it.activity.id }) { row ->
        itemContent(row, Modifier.animateItem())
    }
    if (agenda.untimed.isNotEmpty()) {
        item(key = "untimed-$date") {
            Text(
                text = "No time set",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(agenda.untimed, key = { it.activity.id }) { row ->
            itemContent(row, Modifier.animateItem())
        }
    }
}

@Composable
internal fun AgendaItem(
    row: ActivityRow,
    now: Instant,
    zone: ZoneId,
    warningWindow: Duration,
    onClick: () -> Unit,
    onToggleCompleted: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = row.activity
    val subjectColor = row.subject?.let { subjectColorById(it.colorId) }
    val temporal = calculateTemporalState(now, summary.deadline, summary.isCompleted, warningWindow)
    val tagColors = temporalStateColors(temporal, IteraTheme.colors)
    val countdown = if (summary.isCompleted) null else formatCountdown(now, summary.deadline, zone)
    val exact = summary.deadline as? Deadline.Exact
    val timeLabel = exact?.let { formatTimeShort(it.instant.atZone(zone).toLocalTime()) } ?: "No time"
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    IteraCard(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (summary.isCompleted) 0.6f else 1f),
        onClick = onClick,
        containerColor = subjectColor?.themedContainer() ?: MaterialTheme.colorScheme.surface,
        accentColor = subjectColor?.themedAccent(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.titleSmall,
                color = if (exact != null) onSurface else onSurfaceVariant,
                modifier = Modifier.width(64.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = listOfNotNull(row.subject?.name, summary.type.label(summary.customTypeLabel))
                        .joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = onSurface,
                    textDecoration = if (summary.isCompleted) TextDecoration.LineThrough else null,
                )
                if (tagColors != null || countdown != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (tagColors != null) {
                            IteraTag(text = temporalStateLabel(temporal), colors = tagColors)
                        }
                        if (countdown != null) {
                            Text(
                                text = countdown,
                                style = IteraCountdownTextStyle,
                                color = tagColors?.content ?: onSurface,
                            )
                        }
                    }
                }
            }
            IteraCheckCircle(
                checked = summary.isCompleted,
                onCheckedChange = onToggleCompleted,
                contentDescription = "Mark ${summary.title} as done",
            )
        }
    }
}