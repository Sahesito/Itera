package com.itera.app.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.IteraTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

private const val FIRST_YEAR = 2000
private const val LAST_YEAR = 2100

/**
 * Material 3 date picker. It works in UTC milliseconds internally, so the conversion
 * below always goes through UTC to avoid shifting the day.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IteraDatePickerDialog(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val safeInitial = if (initialDate.year in FIRST_YEAR..LAST_YEAR) initialDate else LocalDate.now()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = safeInitial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = FIRST_YEAR..LAST_YEAR,
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            IteraButton(
                text = "OK",
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis == null) {
                        onDismiss()
                    } else {
                        onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
            )
        },
        dismissButton = {
            IteraButton(
                text = "Cancel",
                onClick = onDismiss,
                variant = IteraButtonVariant.Tertiary,
            )
        },
    ) {
        DatePicker(state = state)
    }
}

/** Time picker with a dial and a keyboard mode, so hours and minutes are easy to set. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IteraTimePickerDialog(
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = DateFormat.is24HourFormat(context),
    )
    var typing by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = IteraShapes.Card,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(IteraTheme.spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(IteraTheme.spacing.lg),
            ) {
                Text(
                    text = "Select time",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (typing) TimeInput(state = state) else TimePicker(state = state)
                IteraButton(
                    text = if (typing) "Use dial" else "Type time",
                    onClick = { typing = !typing },
                    variant = IteraButtonVariant.Tertiary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(IteraTheme.spacing.md),
                ) {
                    IteraButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        variant = IteraButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                    IteraButton(
                        text = "OK",
                        onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}