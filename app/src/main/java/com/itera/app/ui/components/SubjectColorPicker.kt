package com.itera.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.itera.app.ui.theme.IteraMotion
import com.itera.app.ui.theme.SubjectColor
import com.itera.app.ui.theme.SubjectPalette
import com.itera.app.ui.theme.accentFor
import com.itera.app.ui.theme.iteraTween

@Composable
fun SubjectColorPicker(
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SubjectPalette.chunked(5).forEach { rowColors ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                rowColors.forEach { color ->
                    ColorDot(
                        color = color,
                        selected = color.id == selectedId,
                        darkTheme = dark,
                        onSelect = onSelect,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorDot(
    color: SubjectColor,
    selected: Boolean,
    darkTheme: Boolean,
    onSelect: (String) -> Unit,
) {
    val accent = color.accentFor(darkTheme)
    val ringColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
        animationSpec = iteraTween<Color>(IteraMotion.Fast),
        label = "colorRing",
    )
    val checkColor = if (accent.luminance() > 0.5f) Color.Black.copy(alpha = 0.75f) else Color.White

    Box(
        modifier = Modifier
            .size(48.dp)
            .selectable(
                selected = selected,
                onClick = { onSelect(color.id) },
                role = Role.RadioButton,
            )
            .semantics { contentDescription = color.name },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .border(2.dp, ringColor, CircleShape)
                .padding(4.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = checkColor,
                )
            }
        }
    }
}