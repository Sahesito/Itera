package com.itera.app.ui.settings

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itera.app.data.preferences.AllowedWarningWindowHours
import com.itera.app.data.preferences.ThemeMode
import com.itera.app.data.preferences.UserPreferences
import com.itera.app.ui.components.IteraButton
import com.itera.app.ui.components.IteraButtonVariant
import com.itera.app.ui.components.IteraCard
import com.itera.app.ui.components.IteraSegmentedControl
import com.itera.app.ui.notifications.openNotificationSettings
import com.itera.app.ui.notifications.rememberNotificationPermissionRequest
import com.itera.app.ui.notifications.rememberNotificationsEnabled
import com.itera.app.ui.theme.IteraTheme

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val notificationsEnabled by rememberNotificationsEnabled()
    val requestNotifications = rememberNotificationPermissionRequest()
    val context = LocalContext.current

    SettingsContent(
        preferences = preferences,
        notificationsEnabled = notificationsEnabled,
        onThemeModeChange = viewModel::setThemeMode,
        onWarningWindowChange = viewModel::setWarningWindowHours,
        onRemindersChange = { enabled ->
            viewModel.setRemindersEnabled(enabled)
            if (enabled && !notificationsEnabled) requestNotifications()
        },
        onOpenNotificationSettings = { openNotificationSettings(context) },
    )
}

@Composable
private fun SettingsContent(
    preferences: UserPreferences,
    notificationsEnabled: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onWarningWindowChange: (Int) -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val spacing = IteraTheme.spacing
    val themeLabels = listOf("System", "Light", "Dark")
    val warningLabels = AllowedWarningWindowHours.map { "$it h" }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = spacing.maxContentWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            SettingsSection(
                title = "Appearance",
                description = "Choose how Itera looks.",
            ) {
                IteraSegmentedControl(
                    options = themeLabels,
                    selectedIndex = ThemeMode.entries.indexOf(preferences.themeMode),
                    onSelect = { onThemeModeChange(ThemeMode.entries[it]) },
                )
            }

            SettingsSection(
                title = "Reminders",
                description = "Get a notification before your deadlines. You choose the timing on each activity.",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Deadline reminders",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Switch(
                        checked = preferences.remindersEnabled,
                        onCheckedChange = onRemindersChange,
                    )
                }
                if (preferences.remindersEnabled && !notificationsEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Notifications are turned off for Itera, so reminders will not show.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                    IteraButton(
                        text = "Open notification settings",
                        onClick = onOpenNotificationSettings,
                        variant = IteraButtonVariant.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            SettingsSection(
                title = "Due soon alert",
                description = "An activity is marked as due soon when this much time is left.",
            ) {
                IteraSegmentedControl(
                    options = warningLabels,
                    selectedIndex = AllowedWarningWindowHours.indexOf(preferences.warningWindowHours),
                    onSelect = { onWarningWindowChange(AllowedWarningWindowHours[it]) },
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    description: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    IteraCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}