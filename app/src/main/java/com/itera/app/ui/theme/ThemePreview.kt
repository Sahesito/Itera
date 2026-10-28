package com.itera.app.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
private fun Tag(label: String, colors: StatusColors) {
    Box(
        modifier = Modifier
            .background(colors.container, IteraShapes.Chip)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(label, color = colors.content, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun PaletteSample() {
    val extra = IteraTheme.colors
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Itera",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .background(
                        Brush.horizontalGradient(listOf(extra.headerGradientStart, extra.headerGradientEnd)),
                        IteraShapes.Card,
                    ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag("Upcoming", extra.upcoming)
                Tag("Due soon", extra.dueSoon)
                Tag("Overdue", extra.overdue)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag("Completed", extra.completed)
                Tag("No deadline", extra.noDeadline)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag("Low", extra.priorityLow)
                Tag("Medium", extra.priorityMedium)
                Tag("High", extra.priorityHigh)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SubjectPalette.forEach { subject ->
                    Box(
                        modifier = Modifier
                            .height(24.dp)
                            .weight(1f)
                            .background(subject.accent, IteraShapes.Chip),
                    )
                }
            }
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Composable
private fun PaletteLightPreview() {
    IteraTheme(darkTheme = false) { PaletteSample() }
}

@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PaletteDarkPreview() {
    IteraTheme(darkTheme = true) { PaletteSample() }
}