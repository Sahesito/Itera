package com.itera.app.ui.activities

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.itera.app.domain.model.ActivityError
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.model.MAX_ACTIVITY_TITLE_LENGTH
import com.itera.app.domain.model.MAX_CUSTOM_TYPE_LABEL_LENGTH
import com.itera.app.domain.model.Priority
import com.itera.app.domain.model.Subject
import com.itera.app.domain.time.LocalTimeAdjustment
import com.itera.app.ui.components.ClockIcon
import com.itera.app.ui.components.IteraButton
import com.itera.app.ui.components.IteraButtonVariant
import com.itera.app.ui.components.IteraChoiceChip
import com.itera.app.ui.components.IteraDatePickerDialog
import com.itera.app.ui.components.IteraPickerField
import com.itera.app.ui.components.IteraSegmentedControl
import com.itera.app.ui.components.IteraTextField
import com.itera.app.ui.components.IteraTimePickerDialog
import com.itera.app.ui.components.themedAccent
import com.itera.app.ui.theme.IteraShapes
import com.itera.app.ui.theme.IteraTheme
import com.itera.app.ui.theme.subjectColorById
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.Alignment
import com.itera.app.ui.components.IteraCheckCircle
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.itera.app.ui.notifications.openNotificationSettings
import com.itera.app.ui.notifications.rememberNotificationPermissionRequest
import com.itera.app.ui.notifications.rememberNotificationsEnabled
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityEditorSheet(
    state: ActivityEditorState,
    subjects: List<Subject>,
    viewModel: ActivitiesViewModel,
) {
    val spacing = IteraTheme.spacing
    val deviceZone = remember { ZoneId.systemDefault() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val notificationsEnabled by rememberNotificationsEnabled()
    val requestNotifications = rememberNotificationPermissionRequest()
    val skippedReminders = remember(
        state.deadlineMode,
        state.date,
        state.time,
        state.zone,
        state.reminders,
    ) {
        state.skippedReminders(Instant.now(), deviceZone)
    }

    val titleError = (state.error as? EditorError.Domain)?.error?.takeIf {
        it == ActivityError.BLANK_TITLE || it == ActivityError.TITLE_TOO_LONG
    }
    val labelError = (state.error as? EditorError.Domain)?.error == ActivityError.CUSTOM_LABEL_TOO_LONG
    val generalError = state.error?.takeIf {
        !(it is EditorError.Domain && (it.error == ActivityError.BLANK_TITLE ||
                it.error == ActivityError.TITLE_TOO_LONG ||
                it.error == ActivityError.CUSTOM_LABEL_TOO_LONG))
    }

    ModalBottomSheet(
        onDismissRequest = viewModel::onEditorDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = IteraShapes.Sheet,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            Text(
                text = if (state.id == null) "New activity" else "Edit activity",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            IteraTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = "Title",
                errorMessage = titleError?.message(),
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
            )

            Section("Subject") {
                ChipRow {
                    IteraChoiceChip(
                        label = "None",
                        selected = state.subjectId == null,
                        onClick = { viewModel.onSubjectSelect(null) },
                    )
                    subjects.forEach { subject ->
                        IteraChoiceChip(
                            label = subject.name,
                            selected = state.subjectId == subject.id,
                            onClick = { viewModel.onSubjectSelect(subject.id) },
                            dotColor = subjectColorById(subject.colorId).themedAccent(),
                        )
                    }
                }
            }

            Section("Type") {
                ChipRow {
                    ActivityType.entries.forEach { type ->
                        IteraChoiceChip(
                            label = type.label(),
                            selected = state.type == type,
                            onClick = { viewModel.onTypeSelect(type) },
                        )
                    }
                }
                if (state.type == ActivityType.OTHER) {
                    IteraTextField(
                        value = state.customTypeLabel,
                        onValueChange = viewModel::onCustomTypeLabelChange,
                        label = "Type name",
                        errorMessage = if (labelError) {
                            "Use at most $MAX_CUSTOM_TYPE_LABEL_LENGTH characters"
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Section("Priority") {
                IteraSegmentedControl(
                    options = Priority.entries.map { it.label() },
                    selectedIndex = Priority.entries.indexOf(state.priority),
                    onSelect = { viewModel.onPriorityChange(Priority.entries[it]) },
                )
            }

            Section("Deadline") {
                IteraSegmentedControl(
                    options = listOf("None", "Date only", "Date & time"),
                    selectedIndex = DeadlineMode.entries.indexOf(state.deadlineMode),
                    onSelect = { viewModel.onDeadlineModeChange(DeadlineMode.entries[it]) },
                )
                if (state.deadlineMode != DeadlineMode.NONE) {
                    IteraPickerField(
                        label = "Date",
                        value = state.date?.let { formatDateFull(it) },
                        placeholder = "Pick a date",
                        icon = Icons.Default.DateRange,
                        onClick = viewModel::onShowDatePicker,
                    )
                }
                if (state.deadlineMode == DeadlineMode.EXACT) {
                    IteraPickerField(
                        label = "Time",
                        value = state.time?.let { formatTimeShort(it) },
                        placeholder = "Pick a time",
                        icon = ClockIcon,
                        onClick = viewModel::onShowTimePicker,
                    )
                    if (state.zone.id != deviceZone.id) {
                        Hint("This time uses the ${state.zone.id} time zone.")
                    }
                    when (state.timeAdjustment()) {
                        LocalTimeAdjustment.ShiftedForwardForGap -> Hint(
                            "That time does not exist on this date because the clocks change. " +
                                    "It will be moved forward.",
                        )
                        LocalTimeAdjustment.AmbiguousUsedEarlierOffset -> Hint(
                            "That time happens twice on this date. The first one will be used.",
                        )
                        LocalTimeAdjustment.None -> Unit
                    }
                }
                if (state.deadlineMode == DeadlineMode.DATE_ONLY) {
                    Hint("The deadline has no time. It counts as overdue once this day ends.")
                }
            }

            Section("Reminders") {
                val presets = presetsFor(state.deadlineMode)
                if (presets.isEmpty()) {
                    Hint("Add a deadline to set reminders.")
                } else {
                    val customRules = state.reminders.filter { rule -> presets.none { it.matches(rule) } }
                    ChipRow {
                        presets.forEach { preset ->
                            val selected = state.reminders.any { preset.matches(it) }
                            IteraChoiceChip(
                                label = preset.label(),
                                selected = selected,
                                onClick = {
                                    // Ask for the permission at the moment it becomes useful.
                                    if (!selected && !notificationsEnabled) requestNotifications()
                                    viewModel.onReminderPresetToggle(preset)
                                },
                                role = Role.Checkbox,
                            )
                        }
                        customRules.forEach { rule ->
                            IteraChoiceChip(
                                label = reminderLabel(rule).replaceFirstChar { it.uppercase() },
                                selected = true,
                                onClick = { viewModel.onRemoveReminder(rule.id) },
                                role = Role.Checkbox,
                            )
                        }
                        IteraChoiceChip(
                            label = "+ Custom",
                            selected = false,
                            onClick = viewModel::onShowCustomReminder,
                        )
                    }
                    if (customRules.isNotEmpty()) {
                        Hint("Tap a custom reminder to remove it.")
                    }
                    if (skippedReminders.isNotEmpty()) {
                        Hint(
                            "Already in the past and will be skipped: " +
                                    skippedReminders.joinToString { reminderLabel(it) } + ".",
                        )
                    }
                    if (state.reminders.isNotEmpty() && !notificationsEnabled) {
                        Hint("Notifications are turned off for Itera, so these reminders will not show.")
                        IteraButton(
                            text = "Open notification settings",
                            onClick = { openNotificationSettings(context) },
                            variant = IteraButtonVariant.Tertiary,
                        )
                    }
                }
            }

            Section("Checklist") {
                state.subtasks.forEach { subtask ->
                    key(subtask.id) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IteraCheckCircle(
                                checked = subtask.isDone,
                                onCheckedChange = { viewModel.onSubtaskDoneChange(subtask.id, it) },
                                contentDescription = "Subtask done",
                            )
                            IteraTextField(
                                value = subtask.title,
                                onValueChange = { viewModel.onSubtaskTitleChange(subtask.id, it) },
                                label = "Subtask",
                                modifier = Modifier.weight(1f),
                                trailingContent = {
                                    IconButton(onClick = { viewModel.onRemoveSubtask(subtask.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove subtask",
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
                IteraButton(
                    text = "Add subtask",
                    onClick = viewModel::onAddSubtask,
                    variant = IteraButtonVariant.Tertiary,
                    icon = Icons.Default.Add,
                )
            }

            Section("Details") {
                IteraTextField(
                    value = state.description,
                    onValueChange = viewModel::onDescriptionChange,
                    label = "Description",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                IteraTextField(
                    value = state.notes,
                    onValueChange = viewModel::onNotesChange,
                    label = "Notes",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (generalError != null) {
                Text(
                    text = generalError.message(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            IteraButton(
                text = "Save",
                onClick = viewModel::onSave,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
            IteraButton(
                text = "Cancel",
                onClick = viewModel::onEditorDismiss,
                variant = IteraButtonVariant.Tertiary,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.id != null) {
                IteraButton(
                    text = "Delete activity",
                    onClick = viewModel::onDeleteRequest,
                    variant = IteraButtonVariant.Destructive,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (state.confirmingDelete) {
        AlertDialog(
            onDismissRequest = viewModel::onDeleteCancel,
            title = { Text("Delete activity?") },
            text = { Text("The activity, its checklist and its reminders will be removed.") },
            confirmButton = {
                IteraButton(
                    text = "Delete",
                    onClick = viewModel::onDeleteConfirm,
                    variant = IteraButtonVariant.Destructive,
                )
            },
            dismissButton = {
                IteraButton(
                    text = "Cancel",
                    onClick = viewModel::onDeleteCancel,
                    variant = IteraButtonVariant.Tertiary,
                )
            },
        )
    }
    if (state.showCustomReminder) {
        CustomReminderDialog(
            allowMinutesBefore = state.deadlineMode == DeadlineMode.EXACT,
            onConfirm = { rule ->
                if (!notificationsEnabled) requestNotifications()
                viewModel.onAddReminder(rule)
            },
            onDismiss = viewModel::onDismissCustomReminder,
        )
    }
    if (state.showDatePicker) {
        IteraDatePickerDialog(
            initialDate = state.date ?: LocalDate.now(state.zone),
            onConfirm = viewModel::onDateSelected,
            onDismiss = viewModel::onDismissDatePicker,
        )
    }
    if (state.showTimePicker) {
        IteraTimePickerDialog(
            initialTime = state.time ?: LocalTime.of(9, 0),
            onConfirm = viewModel::onTimeSelected,
            onDismiss = viewModel::onDismissTimePicker,
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(IteraTheme.spacing.md)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun ReminderPreset.label(): String = when (this) {
    ReminderPreset.DAY_BEFORE -> "Day before at ${formatTimeShort(DefaultDayBeforeTime)}"
    ReminderPreset.TWO_HOURS -> "2 hours before"
    ReminderPreset.ONE_HOUR -> "1 hour before"
    ReminderPreset.THIRTY_MINUTES -> "30 minutes before"
}

private fun EditorError.message(): String = when (this) {
    EditorError.DeadlineIncomplete -> "Pick a date and a time, or choose another deadline option."
    is EditorError.Domain -> error.message()
}

private fun ActivityError.message(): String = when (this) {
    ActivityError.BLANK_TITLE -> "Enter a title"
    ActivityError.TITLE_TOO_LONG -> "Use at most $MAX_ACTIVITY_TITLE_LENGTH characters"
    ActivityError.CUSTOM_LABEL_TOO_LONG ->
        "Use at most $MAX_CUSTOM_TYPE_LABEL_LENGTH characters"
    ActivityError.REMINDERS_NEED_DEADLINE -> "Reminders need a deadline."
    ActivityError.REMINDER_NEEDS_EXACT_TIME ->
        "Reminders before the deadline need an exact time."
    ActivityError.INVALID_REMINDER -> "That reminder is not valid."
    ActivityError.SUBJECT_NOT_FOUND -> "That subject no longer exists."
    ActivityError.ACTIVITY_NOT_FOUND -> "This activity no longer exists."
}