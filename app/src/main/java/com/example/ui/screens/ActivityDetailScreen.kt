package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.CompletionLogEntity
import com.example.data.local.OwnerTypes
import com.example.ui.ActivityDetailUiState
import com.example.ui.DayProgress
import com.example.ui.StudyTimerState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DuolingoEditorDialog
import com.example.ui.components.MainActivityEditorDialog
import com.example.ui.components.activityIconForKey
import com.example.ui.theme.StreakAmber
import com.example.ui.theme.resolveAccentStyle
import com.example.util.DateUtils
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDetailScreen(
    detail: ActivityDetailUiState?,
    timerState: StudyTimerState,
    onBack: () -> Unit,
    onToggleToday: () -> Unit,
    onLogSession: (durationMinutes: Int?, note: String) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int, message: String) -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onEditDuolingo: (name: String, category: String, iconKey: String, accentKey: String, targetMinutes: Int) -> Unit,
    onEditMain: (title: String, subtitle: String, targetMinutes: Int) -> Unit,
    onDeleteActivity: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = detail?.title ?: "Activity",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (detail != null) {
                            Text(
                                text = detail.categoryOrSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                actions = {
                    if (detail != null) {
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("detail_edit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.edit_activity),
                            )
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("detail_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.delete_activity),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Activity not found",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        val isDark = isSystemInDarkTheme()
        val accent = resolveAccentStyle(detail.accentKey, isDark)
        val isThisTimer = timerState.ownerType == detail.ownerType && timerState.ownerId == detail.id

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    CompletionAndStatsCard(
                        detail = detail,
                        accentPrimary = accent.primary,
                        accentContainer = accent.container,
                        accentOnContainer = accent.onContainer,
                        onToggleToday = onToggleToday,
                    )
                }

                item {
                    DurationTrackingCard(
                        detail = detail,
                        accentPrimary = accent.primary,
                        elapsedSeconds = if (isThisTimer) timerState.elapsedSeconds else 0L,
                        isRunning = isThisTimer && timerState.isRunning,
                        onStartTimer = onStartTimer,
                        onPauseTimer = onPauseTimer,
                        onResetTimer = onResetTimer,
                        onLogSession = { mins, note ->
                            onLogSession(mins, note)
                            scope.launch {
                                val msg = if (mins != null) "Logged ${mins}m session!" else "Completion logged!"
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                    )
                }

                item {
                    ReminderConfigCard(
                        detail = detail,
                        accentPrimary = accent.primary,
                        accentContainer = accent.container,
                        onUpdateReminder = { enabled, hour, minute, message ->
                            onUpdateReminder(enabled, hour, minute, message)
                            scope.launch {
                                val msg = if (enabled) {
                                    "Daily reminder set for ${DateUtils.formatTime12h(hour, minute)}"
                                } else {
                                    "Daily reminder turned off"
                                }
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        onPermissionDenied = {
                            scope.launch {
                                snackbarHostState.showSnackbar("Enable notification permission in Settings to receive reminders.")
                            }
                        },
                    )
                }

                item {
                    FourteenDayProgressCard(
                        days = detail.last14Days,
                        weeklyCount = detail.weeklyCompletedDays,
                        accentPrimary = accent.primary,
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Completion History",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        Text(
                            text = "${detail.historyLogs.size} entries",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (detail.historyLogs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "No completions recorded yet",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Check off today or log a timed session above to build your history.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = detail.historyLogs,
                        key = { "log_${it.id}" },
                    ) { log ->
                        CompletionHistoryRow(
                            log = log,
                            accentPrimary = accent.primary,
                            accentContainer = accent.container,
                            accentOnContainer = accent.onContainer,
                            onDelete = { onDeleteLog(log.id) },
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }

    if (showEditDialog && detail != null) {
        if (detail.ownerType == OwnerTypes.DUOLINGO_SUB) {
            DuolingoEditorDialog(
                initialName = detail.title,
                initialCategory = detail.categoryOrSubtitle,
                initialIconKey = detail.iconKey,
                initialAccentKey = detail.accentKey,
                initialTargetMinutes = detail.targetMinutes,
                isEditing = true,
                onDismiss = { showEditDialog = false },
                onSave = { name, category, iconKey, accentKey, targetMinutes ->
                    onEditDuolingo(name, category, iconKey, accentKey, targetMinutes)
                    showEditDialog = false
                },
            )
        } else {
            MainActivityEditorDialog(
                initialTitle = detail.title,
                initialSubtitle = detail.categoryOrSubtitle,
                initialTargetMinutes = detail.targetMinutes,
                isEditing = true,
                onDismiss = { showEditDialog = false },
                onSave = { title, subtitle, targetMinutes ->
                    onEditMain(title, subtitle, targetMinutes)
                    showEditDialog = false
                },
            )
        }
    }

    if (showDeleteDialog && detail != null) {
        ConfirmDeleteDialog(
            title = "Remove ${detail.title}?",
            message = "This will permanently delete ${detail.title} and all of its completion history.",
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                onDeleteActivity()
                onBack()
            },
        )
    }
}

@Composable
private fun CompletionAndStatsCard(
    detail: ActivityDetailUiState,
    accentPrimary: Color,
    accentContainer: Color,
    accentOnContainer: Color,
    onToggleToday: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accentContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = activityIconForKey(detail.iconKey),
                        contentDescription = null,
                        tint = accentPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (detail.completedToday) "Completed Today" else "Not Completed Yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (detail.completedToday) accentPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Daily goal: ${detail.targetMinutes} min • Today: ${detail.todayMinutes} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = onToggleToday,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (detail.completedToday) accentContainer else accentPrimary,
                    contentColor = if (detail.completedToday) accentOnContainer else Color.White,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("detail_complete_button"),
            ) {
                Icon(
                    imageVector = if (detail.completedToday) Icons.Rounded.CheckCircle
                    else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (detail.completedToday) "Completed Today (Tap to Undo)"
                    else "Mark Completed Today",
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile(
                    label = "Streak",
                    value = "${detail.currentStreak}d",
                    highlight = StreakAmber,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Best",
                    value = "${detail.bestStreak}d",
                    highlight = accentPrimary,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Sessions",
                    value = "${detail.totalCompletions}",
                    highlight = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Total Time",
                    value = "${detail.totalMinutes}m",
                    highlight = accentPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    highlight: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = highlight,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationTrackingCard(
    detail: ActivityDetailUiState,
    accentPrimary: Color,
    elapsedSeconds: Long,
    isRunning: Boolean,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onLogSession: (durationMinutes: Int?, note: String) -> Unit,
) {
    var selectedMinutes by remember(detail.id) { mutableStateOf<Int?>(detail.targetMinutes) }
    var note by remember { mutableStateOf("") }
    val presetDurations = listOf(null, 5, 10, 15, 20, 30, 45)

    val minsPart = elapsedSeconds / 60
    val secsPart = elapsedSeconds % 60
    val formattedTimer = String.format(Locale.US, "%02d:%02d", minsPart, secsPart)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = accentPrimary,
                )
                Column {
                    Text(
                        text = "Optional Duration & Session Log",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Track time live or log a quick duration",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Live Timer Bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formattedTimer,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isRunning) accentPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("timer_display"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = { if (isRunning) onPauseTimer() else onStartTimer() },
                            modifier = Modifier.testTag("timer_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isRunning) "Pause timer" else "Start timer",
                                tint = accentPrimary,
                            )
                        }
                        if (elapsedSeconds > 0L) {
                            IconButton(onClick = onResetTimer) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Reset timer",
                                )
                            }
                            TextButton(
                                onClick = {
                                    val loggedMins = ((elapsedSeconds + 59) / 60).toInt().coerceAtLeast(1)
                                    onLogSession(loggedMins, note)
                                    note = ""
                                },
                            ) {
                                Text("Save ${((elapsedSeconds + 59) / 60).coerceAtLeast(1)}m")
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                presetDurations.forEach { mins ->
                    FilterChip(
                        selected = selectedMinutes == mins,
                        onClick = { selectedMinutes = mins },
                        label = { Text(if (mins == null) "No duration" else "${mins} min") },
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Session note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedButton(
                onClick = {
                    onLogSession(selectedMinutes, note)
                    note = ""
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("log_session_button"),
            ) {
                Text(
                    text = if (selectedMinutes != null) "Log ${selectedMinutes}m Completion"
                    else "Log Completion",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderConfigCard(
    detail: ActivityDetailUiState,
    accentPrimary: Color,
    accentContainer: Color,
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int, message: String) -> Unit,
    onPermissionDenied: () -> Unit,
) {
    val context = LocalContext.current
    var enabled by remember(detail.id, detail.reminderEnabled) { mutableStateOf(detail.reminderEnabled) }
    var hour by remember(detail.id, detail.reminderHour) { mutableIntStateOf(detail.reminderHour) }
    var minute by remember(detail.id, detail.reminderMinute) { mutableIntStateOf(detail.reminderMinute) }
    var message by remember(detail.id, detail.reminderMessage) { mutableStateOf(detail.reminderMessage) }
    var showTimePicker by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            enabled = true
            onUpdateReminder(true, hour, minute, message)
        } else {
            enabled = false
            onPermissionDenied()
        }
    }

    LaunchedEffect(detail.reminderEnabled, detail.reminderHour, detail.reminderMinute, detail.reminderMessage) {
        enabled = detail.reminderEnabled
        hour = detail.reminderHour
        minute = detail.reminderMinute
        message = detail.reminderMessage
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (enabled) Icons.Rounded.NotificationsActive
                        else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (enabled) accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column {
                        Text(
                            text = "Daily Reminder",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (enabled) {
                                "Scheduled daily at ${DateUtils.formatTime12h(hour, minute)}"
                            } else {
                                "Off • Customize time for ${detail.title}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Switch(
                    checked = enabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    enabled = true
                                    onUpdateReminder(true, hour, minute, message)
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                enabled = true
                                onUpdateReminder(true, hour, minute, message)
                            }
                        } else {
                            enabled = false
                            onUpdateReminder(false, hour, minute, message)
                        }
                    },
                    modifier = Modifier.testTag("reminder_toggle"),
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accentContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showTimePicker = true }
                    .testTag("reminder_time_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = accentPrimary,
                        )
                        Text(
                            text = "Reminder Time",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = DateUtils.formatTime12h(hour, minute),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentPrimary,
                    )
                }
            }

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Custom reminder note (optional)") },
                placeholder = { Text("Time for your daily ${detail.title} session!") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (message != detail.reminderMessage) {
                Button(
                    onClick = { onUpdateReminder(enabled, hour, minute, message) },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("Save Reminder Note")
                }
            }
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Set Daily Reminder Time") },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                Button(
                    onClick = {
                        hour = timePickerState.hour
                        minute = timePickerState.minute
                        showTimePicker = false
                        onUpdateReminder(enabled, hour, minute, message)
                    },
                ) {
                    Text("Set Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun FourteenDayProgressCard(
    days: List<DayProgress>,
    weeklyCount: Int,
    accentPrimary: Color,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "14-Day Consistency",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "$weeklyCount/7 days this week",
                    style = MaterialTheme.typography.labelLarge,
                    color = accentPrimary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                days.forEach { day ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (day.completed) accentPrimary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                ),
                        )
                        Text(
                            text = day.shortDay,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionHistoryRow(
    log: CompletionLogEntity,
    accentPrimary: Color,
    accentContainer: Color,
    accentOnContainer: Color,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accentPrimary,
                modifier = Modifier.size(22.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = DateUtils.formatDisplayDate(log.dateKey),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = DateUtils.formatTimeOfDay(log.completedAtMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (log.note.isNotBlank()) {
                    Text(
                        text = log.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (log.durationMinutes != null && log.durationMinutes > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentContainer,
                ) {
                    Text(
                        text = "${log.durationMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentOnContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete completion entry",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
