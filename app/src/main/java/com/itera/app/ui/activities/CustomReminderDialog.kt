package com.itera.app.ui.activities

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.itera.app.domain.model.ReminderRule
import com.itera.app.ui.components.ClockIcon
import com.itera.app.ui.components.IteraButton
import com.itera.app.ui.components.IteraButtonVariant
import com.itera.app.ui.components.IteraPickerField
import com.itera.app.ui.components.IteraSegmentedControl
import com.itera.app.ui.components.IteraTextField
import com.itera.app.ui.components.IteraTimePickerDialog
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.IteraTheme

/**
 * Builds one custom reminder. "Before deadline" needs an exact time, so it is only offered
 * when [allowMinutesBefore] is true.
 */
@Composable
fun CustomReminderDialog(
    allowMinutesBefore: Boolean,
    onConfirm: (ReminderRule) -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = IteraTheme.spacing
    var kindIndex by remember { mutableIntStateOf(if (allowMinutesBefore) 0 else 1) }
    var amountText by remember { mutableStateOf("") }
    var unitIndex by remember { mutableIntStateOf(1) }
    var time by remember { mutableStateOf(DefaultDayBeforeTime) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = IteraShapes.Card,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                Text(
                    text = "Custom reminder",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (allowMinutesBefore) {
                    IteraSegmentedControl(
                        options = listOf("Before deadline", "Day before at"),
                        selectedIndex = kindIndex,
                        onSelect = {
                            kindIndex = it
                            showError = false
                        },
                    )
                }

                if (kindIndex == 0) {
                    IteraTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it.filter(Char::isDigit).take(5)
                            showError = false
                        },
                        label = "Amount",
                        errorMessage = if (showError) "Enter between 1 minute and 30 days" else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    IteraSegmentedControl(
                        options = listOf("Minutes", "Hours", "Days"),
                        selectedIndex = unitIndex,
                        onSelect = {
                            unitIndex = it
                            showError = false
                        },
                    )
                } else {
                    IteraPickerField(
                        label = "Time on the previous day",
                        value = formatTimeShort(time),
                        placeholder = "Pick a time",
                        icon = ClockIcon,
                        onClick = { showTimePicker = true },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                    IteraButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        variant = IteraButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                    IteraButton(
                        text = "Add",
                        onClick = {
                            if (kindIndex == 0) {
                                val rule = customBeforeRule(
                                    amountText.toIntOrNull(),
                                    ReminderUnit.entries[unitIndex],
                                )
                                if (rule == null) showError = true else onConfirm(rule)
                            } else {
                                onConfirm(customDayBeforeRule(time))
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        IteraTimePickerDialog(
            initialTime = time,
            onConfirm = {
                time = it
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false },
        )
    }
}