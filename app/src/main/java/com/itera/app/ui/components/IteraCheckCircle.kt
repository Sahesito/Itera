package com.itera.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.itera.app.ui.theme.IteraMotion
import com.itera.app.ui.theme.IteraTheme
import com.itera.app.ui.theme.iteraTween

/** A round check with a 48 dp touch area, used to complete activities and subtasks. */
@Composable
fun IteraCheckCircle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val done = IteraTheme.colors.completed
    val fill by animateColorAsState(
        targetValue = if (checked) done.content else Color.Transparent,
        animationSpec = iteraTween<Color>(IteraMotion.Fast),
        label = "checkFill",
    )
    val border by animateColorAsState(
        targetValue = if (checked) done.content else MaterialTheme.colorScheme.outline,
        animationSpec = iteraTween<Color>(IteraMotion.Fast),
        label = "checkBorder",
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Checkbox)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .border(2.dp, border, CircleShape)
                .clip(CircleShape)
                .background(fill),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = done.container,
                )
            }
        }
    }
}