package com.itera.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itera.app.ui.theme.IteraMotion
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.iteraTween

enum class IteraButtonVariant { Primary, Secondary, Tertiary, Destructive }

@Composable
fun IteraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: IteraButtonVariant = IteraButtonVariant.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val interactive = enabled && !loading
    val haptics = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (pressed && interactive) 0.97f else 1f,
        animationSpec = iteraTween<Float>(IteraMotion.Fast),
        label = "buttonScale",
    )

    val contentColor: Color = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.38f)
        variant == IteraButtonVariant.Primary -> scheme.onPrimary
        variant == IteraButtonVariant.Secondary -> scheme.onSecondaryContainer
        variant == IteraButtonVariant.Tertiary -> scheme.primary
        else -> scheme.onError
    }

    val containerBrush: Brush = when {
        !enabled && variant == IteraButtonVariant.Tertiary -> SolidColor(Color.Transparent)
        !enabled -> SolidColor(scheme.onSurface.copy(alpha = 0.12f))
        variant == IteraButtonVariant.Primary -> Brush.horizontalGradient(
            listOf(scheme.primary, lerp(scheme.primary, Color.Black, 0.14f)),
        )
        variant == IteraButtonVariant.Secondary -> SolidColor(scheme.secondaryContainer)
        variant == IteraButtonVariant.Tertiary -> SolidColor(Color.Transparent)
        else -> SolidColor(scheme.error)
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minHeight = 52.dp)
            .clip(IteraShapes.Button)
            .background(containerBrush)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = interactive,
                role = Role.Button,
                onClick = {
                    if (variant == IteraButtonVariant.Primary) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                },
            )
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            loading -> CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.dp,
            )
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = contentColor,
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
        )
    }
}