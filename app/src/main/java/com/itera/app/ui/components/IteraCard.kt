package com.itera.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.IteraTheme
import com.itera.app.ui.theme.SubjectColor
import com.itera.app.ui.theme.container
import com.itera.app.ui.theme.accentFor

/**
 * Base card. Pass [accentColor] for the vertical subject strip and
 * [containerColor] (for example from [themedContainer]) for the soft tint.
 */
@Composable
fun IteraCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    accentColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val inner: @Composable () -> Unit = {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            if (accentColor != null) {
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(accentColor),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(IteraTheme.spacing.lg),
                content = content,
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = IteraShapes.Card,
            color = containerColor,
            border = border,
            content = inner,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = IteraShapes.Card,
            color = containerColor,
            border = border,
            content = inner,
        )
    }
}

/** Soft tinted card background for a subject, adapted to the active theme. */
@Composable
private fun isDarkSurface(): Boolean =
    MaterialTheme.colorScheme.surface.luminance() < 0.5f

/** Soft tinted card background for a subject, adapted to the active theme. */
@Composable
fun SubjectColor.themedContainer(): Color = container(darkTheme = isDarkSurface())

/** Subject accent color, lightened to a pastel tone in dark theme. */
@Composable
fun SubjectColor.themedAccent(): Color = accentFor(darkTheme = isDarkSurface())