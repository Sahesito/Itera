package com.itera.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itera.app.ui.theme.IteraMotion
import com.itera.app.ui.theme.IteraTheme
import com.itera.app.ui.theme.LocalReducedMotion
import com.itera.app.ui.theme.iteraTween
import androidx.compose.animation.core.animateFloat

// ---------- Loading ----------

@Composable
private fun Modifier.shimmer(): Modifier {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = lerp(base, MaterialTheme.colorScheme.onSurface, 0.08f)
    if (LocalReducedMotion.current) return background(base)

    val transition = rememberInfiniteTransition(label = "shimmer")
    val offset by transition.animateFloat(
        initialValue = -600f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerOffset",
    )
    return background(
        Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(offset, 0f),
            end = Offset(offset + 600f, 0f),
        ),
    )
}

@Composable
fun SkeletonBox(modifier: Modifier = Modifier) {
    Box(modifier = modifier.clip(RoundedCornerShape(8.dp)).shimmer())
}

/** Placeholder with the same shape as an activity card. */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    IteraCard(modifier = modifier.fillMaxWidth()) {
        SkeletonBox(Modifier.height(14.dp).fillMaxWidth(0.4f))
        Spacer(Modifier.height(10.dp))
        SkeletonBox(Modifier.height(18.dp).fillMaxWidth(0.8f))
        Spacer(Modifier.height(10.dp))
        SkeletonBox(Modifier.height(14.dp).fillMaxWidth(0.55f))
    }
}

// ---------- Empty and error ----------

@Composable
private fun StateBadge(
    container: Color,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun StateLayout(
    badge: @Composable () -> Unit,
    title: String,
    message: String,
    modifier: Modifier,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    actionVariant: IteraButtonVariant,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(IteraTheme.spacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(IteraTheme.spacing.md),
    ) {
        badge()
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            IteraButton(
                text = actionLabel,
                onClick = onAction,
                variant = actionVariant,
            )
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    StateLayout(
        badge = {
            StateBadge(MaterialTheme.colorScheme.primaryContainer) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else {
                    Box(
                        Modifier
                            .size(16.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                    )
                }
            }
        },
        title = title,
        message = message,
        modifier = modifier,
        actionLabel = actionLabel,
        onAction = onAction,
        actionVariant = IteraButtonVariant.Secondary,
    )
}

@Composable
fun ErrorState(
    title: String,
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StateLayout(
        badge = {
            StateBadge(MaterialTheme.colorScheme.errorContainer) {
                Text(
                    text = "!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
        title = title,
        message = message,
        modifier = modifier,
        actionLabel = retryLabel,
        onAction = onRetry,
        actionVariant = IteraButtonVariant.Primary,
    )
}

// ---------- Success ----------

/** Circle with an animated checkmark, for confirming a completed action. */
@Composable
fun SuccessCheck(
    modifier: Modifier = Modifier,
    diameter: Dp = 56.dp,
) {
    val colors = IteraTheme.colors.completed
    val progress = remember { Animatable(0f) }
    val spec = iteraTween<Float>(IteraMotion.Slow)

    LaunchedEffect(Unit) {
        progress.animateTo(1f, spec)
    }

    Canvas(modifier = modifier.size(diameter)) {
        drawCircle(color = colors.container)

        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.67f)
            lineTo(w * 0.74f, h * 0.36f)
        }
        val measure = PathMeasure()
        measure.setPath(path, false)
        val visible = Path()
        measure.getSegment(0f, measure.length * progress.value, visible, true)

        drawPath(
            path = visible,
            color = colors.content,
            style = Stroke(
                width = w * 0.08f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}