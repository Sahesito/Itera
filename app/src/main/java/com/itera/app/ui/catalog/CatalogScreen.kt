package com.itera.app.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.itera.app.ui.components.EmptyState
import com.itera.app.ui.components.ErrorState
import com.itera.app.ui.components.IteraButton
import com.itera.app.ui.components.IteraButtonVariant
import com.itera.app.ui.components.IteraCard
import com.itera.app.ui.components.IteraLinearProgress
import com.itera.app.ui.components.IteraProgressRing
import com.itera.app.ui.components.IteraTag
import com.itera.app.ui.components.IteraTextField
import com.itera.app.ui.components.SkeletonCard
import com.itera.app.ui.components.SuccessCheck
import com.itera.app.ui.components.themedContainer
import com.itera.app.ui.theme.IteraCountdownTextStyle
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.IteraTheme
import com.itera.app.ui.theme.SubjectPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.itera.app.ui.components.themedAccent

@Composable
fun CatalogScreen() {
    val systemDark = isSystemInDarkTheme()
    var dark by remember { mutableStateOf(systemDark) }

    IteraTheme(darkTheme = dark) {
        CatalogContent(dark = dark, onDarkChange = { dark = it })
    }
}

@Composable
private fun CatalogContent(dark: Boolean, onDarkChange: (Boolean) -> Unit) {
    val spacing = IteraTheme.spacing

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = spacing.maxContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.xxl),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Design catalog",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Text(
                            text = "Dark",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Switch(checked = dark, onCheckedChange = onDarkChange)
                    }
                }

                HeaderSection()
                ButtonsSection()
                CardsSection()
                TagsSection()
                FieldsSection()
                StatesSection()
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(IteraTheme.spacing.md)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        content()
    }
}

@Composable
private fun HeaderSection() {
    val spacing = IteraTheme.spacing
    val extra = IteraTheme.colors
    var progress by remember { mutableStateOf(0.6f) }

    Section("Header and progress") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(IteraShapes.Card)
                .background(
                    Brush.linearGradient(
                        listOf(extra.headerGradientStart, extra.headerGradientEnd),
                    ),
                )
                .padding(spacing.xl),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                IteraProgressRing(
                    progress = progress,
                    diameter = 84.dp,
                    strokeWidth = 9.dp,
                    progressColor = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                ) {
                    Text(
                        text = "${(progress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                Column {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = "Progress of your day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
        IteraLinearProgress(progress = progress)
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            IteraButton(
                text = "-10%",
                onClick = { progress = (progress - 0.1f).coerceAtLeast(0f) },
                variant = IteraButtonVariant.Secondary,
                modifier = Modifier.weight(1f),
            )
            IteraButton(
                text = "+10%",
                onClick = { progress = (progress + 0.1f).coerceAtMost(1f) },
                variant = IteraButtonVariant.Secondary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ButtonsSection() {
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Section("Buttons") {
        IteraButton(
            text = "Save activity",
            onClick = {},
            icon = Icons.Default.Add,
            modifier = Modifier.fillMaxWidth(),
        )
        IteraButton(
            text = "Reschedule",
            onClick = {},
            variant = IteraButtonVariant.Secondary,
            icon = Icons.Default.DateRange,
            modifier = Modifier.fillMaxWidth(),
        )
        IteraButton(
            text = "Cancel",
            onClick = {},
            variant = IteraButtonVariant.Tertiary,
            modifier = Modifier.fillMaxWidth(),
        )
        IteraButton(
            text = "Delete",
            onClick = {},
            variant = IteraButtonVariant.Destructive,
            icon = Icons.Default.Delete,
            modifier = Modifier.fillMaxWidth(),
        )
        IteraButton(
            text = "Disabled",
            onClick = {},
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        IteraButton(
            text = if (loading) "Saving..." else "Tap to simulate saving",
            onClick = {
                scope.launch {
                    loading = true
                    delay(1500)
                    loading = false
                }
            },
            loading = loading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CardsSection() {
    val extra = IteraTheme.colors
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val blue = SubjectPalette[1]
    val coral = SubjectPalette[7]
    val teal = SubjectPalette[2]

    Section("Cards") {
        IteraCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = {},
            containerColor = blue.themedContainer(),
            accentColor = blue.themedAccent(),
        ) {
            Text("Calculus II", style = MaterialTheme.typography.labelMedium, color = onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text("Problem set 5", style = MaterialTheme.typography.titleMedium, color = onSurface)
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IteraTag("Due soon", extra.dueSoon)
                Text(
                    text = "Due in 45 min",
                    style = IteraCountdownTextStyle,
                    color = extra.dueSoon.content,
                )
            }
        }

        IteraCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = {},
            containerColor = coral.themedContainer(),
            accentColor = coral.themedAccent(),
        ) {
            Text("Physics Lab", style = MaterialTheme.typography.labelMedium, color = onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(
                "Lab report: pendulum experiment with a very long title that wraps to two lines",
                style = MaterialTheme.typography.titleMedium,
                color = onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IteraTag("Overdue", extra.overdue)
                Text(
                    text = "Overdue by 20 min",
                    style = IteraCountdownTextStyle,
                    color = extra.overdue.content,
                )
            }
        }

        IteraCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = teal.themedContainer(),
            accentColor = teal.themedAccent(),
        ) {
            Text("History", style = MaterialTheme.typography.labelMedium, color = onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text("Reading: chapter 4", style = MaterialTheme.typography.titleMedium, color = onSurface)
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IteraTag("No deadline", extra.noDeadline)
                Text(
                    text = "Exact time not defined",
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TagsSection() {
    val extra = IteraTheme.colors

    Section("Tags") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IteraTag("Upcoming", extra.upcoming)
            IteraTag("Due soon", extra.dueSoon)
            IteraTag("Overdue", extra.overdue)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IteraTag("Completed", extra.completed)
            IteraTag("No deadline", extra.noDeadline)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IteraTag("Low", extra.priorityLow)
            IteraTag("Medium", extra.priorityMedium)
            IteraTag("High", extra.priorityHigh)
        }
    }
}

@Composable
private fun FieldsSection() {
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("31/02/2027") }
    var notes by remember { mutableStateOf("") }

    Section("Text fields") {
        IteraTextField(
            value = title,
            onValueChange = { title = it },
            label = "Title",
            placeholder = "Problem set 5",
            helperText = "Give it a short, clear name",
            modifier = Modifier.fillMaxWidth(),
        )
        IteraTextField(
            value = date,
            onValueChange = { date = it },
            label = "Due date",
            errorMessage = "That date does not exist",
            modifier = Modifier.fillMaxWidth(),
        )
        IteraTextField(
            value = notes,
            onValueChange = { notes = it },
            label = "Notes",
            singleLine = false,
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StatesSection() {
    var replay by remember { mutableIntStateOf(0) }

    Section("Loading, empty, error and success") {
        SkeletonCard()
        EmptyState(
            title = "No activities yet",
            message = "Add your first assignment or exam and it will show up here.",
            icon = Icons.Default.DateRange,
            actionLabel = "Add activity",
            onAction = {},
        )
        ErrorState(
            title = "Something went wrong",
            message = "We could not load your activities. Check your storage and try again.",
            retryLabel = "Try again",
            onRetry = {},
        )
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            key(replay) { SuccessCheck() }
        }
        IteraButton(
            text = "Replay success animation",
            onClick = { replay++ },
            variant = IteraButtonVariant.Tertiary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}