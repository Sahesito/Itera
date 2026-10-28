package com.itera.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** A container/content color pair used for tags and states. */
@Immutable
data class StatusColors(val container: Color, val content: Color)

/** A subject color. Persist [id], never the raw color value. */
@Immutable
data class SubjectColor(val id: String, val name: String, val accent: Color)

/** Semantic colors that Material 3 does not provide out of the box. */
@Immutable
data class IteraColors(
    val headerGradientStart: Color,
    val headerGradientEnd: Color,
    // Temporal states (reserved for urgency)
    val upcoming: StatusColors,
    val dueSoon: StatusColors,
    val overdue: StatusColors,
    val completed: StatusColors,
    val noDeadline: StatusColors,
    // Priorities (a separate scale so they never get confused with urgency)
    val priorityLow: StatusColors,
    val priorityMedium: StatusColors,
    val priorityHigh: StatusColors,
)

val LightIteraColors = IteraColors(
    headerGradientStart = Color(0xFF7B5CFF),
    headerGradientEnd = Color(0xFF5B3DE0),
    upcoming = StatusColors(Color(0xFFE8EEF9), Color(0xFF3C4A66)),
    dueSoon = StatusColors(Color(0xFFFFF1D6), Color(0xFF8A5300)),
    overdue = StatusColors(Color(0xFFFFE1E6), Color(0xFFB0213F)),
    completed = StatusColors(Color(0xFFDDF5EA), Color(0xFF12704D)),
    noDeadline = StatusColors(Color(0xFFEEEDF2), Color(0xFF5E5875)),
    priorityLow = StatusColors(Color(0xFFE6EAF0), Color(0xFF475569)),
    priorityMedium = StatusColors(Color(0xFFE4DBFF), Color(0xFF4B2BD6)),
    priorityHigh = StatusColors(Color(0xFFFFE3DC), Color(0xFFB4381F)),
)

val DarkIteraColors = IteraColors(
    headerGradientStart = Color(0xFF3B4268),
    headerGradientEnd = Color(0xFF272C4A),
    upcoming = StatusColors(Color(0xFF232B3A), Color(0xFFB9CBEA)),
    dueSoon = StatusColors(Color(0xFF3A3122), Color(0xFFF6D9A0)),
    overdue = StatusColors(Color(0xFF3D2528), Color(0xFFF5B5BE)),
    completed = StatusColors(Color(0xFF1F3329), Color(0xFFA9E3C4)),
    noDeadline = StatusColors(Color(0xFF272A31), Color(0xFFB4BAC6)),
    priorityLow = StatusColors(Color(0xFF262B33), Color(0xFFB7C0CF)),
    priorityMedium = StatusColors(Color(0xFF2C2F4A), Color(0xFFC9CCFF)),
    priorityHigh = StatusColors(Color(0xFF3E2A25), Color(0xFFF8C0B0)),
)

val LocalIteraColors = staticCompositionLocalOf { LightIteraColors }

/** Fixed palette of 10 subject colors. */
val SubjectPalette: List<SubjectColor> = listOf(
    SubjectColor("violet", "Violet", Color(0xFF7C5CFF)),
    SubjectColor("blue", "Blue", Color(0xFF3B82F6)),
    SubjectColor("teal", "Teal", Color(0xFF14B8A6)),
    SubjectColor("green", "Green", Color(0xFF22A06B)),
    SubjectColor("lime", "Lime", Color(0xFF84CC16)),
    SubjectColor("amber", "Amber", Color(0xFFF59E0B)),
    SubjectColor("orange", "Orange", Color(0xFFF97316)),
    SubjectColor("coral", "Coral", Color(0xFFEF5B5B)),
    SubjectColor("pink", "Pink", Color(0xFFEC4899)),
    SubjectColor("slate", "Slate", Color(0xFF64748B)),
)

fun subjectColorById(id: String?): SubjectColor =
    SubjectPalette.firstOrNull { it.id == id } ?: SubjectPalette.first()

/** Soft tinted background for a subject card. */
fun SubjectColor.container(darkTheme: Boolean): Color =
    accent.copy(alpha = if (darkTheme) 0.16f else 0.12f)

/** In dark theme the subject accent is lightened toward a pastel tone. */
fun SubjectColor.accentFor(darkTheme: Boolean): Color =
    if (darkTheme) lerp(accent, Color.White, 0.35f) else accent