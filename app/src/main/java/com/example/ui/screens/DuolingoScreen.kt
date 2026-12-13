package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DuolingoActivityEntity
import com.example.ui.DashboardUiState
import com.example.ui.DuolingoActivityProgress
import com.example.ui.components.ActivityCheckboxButton
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DuolingoEditorDialog
import com.example.ui.components.SevenDayMiniStrip
import com.example.ui.components.activityIconForKey
import com.example.ui.theme.StreakAmber
import com.example.ui.theme.resolveAccentStyle
import com.example.util.DateUtils

private enum class DuolingoFilter {
    ALL, REMAINING, COMPLETED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuolingoScreen(
    state: DashboardUiState,
    onBack: () -> Unit,
    onToggleSubActivity: (Long) -> Unit,
    onOpenSubActivity: (Long) -> Unit,
    onAddSubActivity: (name: String, category: String, iconKey: String, accentKey: String, targetMinutes: Int) -> Unit,
    onEditSubActivity: (id: Long, name: String, category: String, iconKey: String, accentKey: String, targetMinutes: Int) -> Unit,
    onDeleteSubActivity: (Long) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf(DuolingoFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntity by remember { mutableStateOf<DuolingoActivityEntity?>(null) }
    var deletingEntity by remember { mutableStateOf<DuolingoActivityEntity?>(null) }

    val filteredList = remember(state.duolingoSubActivities, selectedFilter) {
        when (selectedFilter) {
            DuolingoFilter.ALL -> state.duolingoSubActivities
            DuolingoFilter.REMAINING -> state.duolingoSubActivities.filter { !it.completedToday }
            DuolingoFilter.COMPLETED -> state.duolingoSubActivities.filter { it.completedToday }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.duolingo_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "${state.duolingoCompletedCount}/${state.duolingoTotalCount} completed today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("duolingo_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_duolingo_activity_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.add_activity),
                )
            }
        },
    ) { innerPadding ->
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
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    DuolingoHeroBanner(
                        completedCount = state.duolingoCompletedCount,
                        totalCount = state.duolingoTotalCount,
                        todayMinutes = state.duolingoTodayMinutes,
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedFilter == DuolingoFilter.ALL,
                            onClick = { selectedFilter = DuolingoFilter.ALL },
                            label = { Text("All (${state.duolingoTotalCount})") },
                        )
                        FilterChip(
                            selected = selectedFilter == DuolingoFilter.REMAINING,
                            onClick = { selectedFilter = DuolingoFilter.REMAINING },
                            label = {
                                val remaining = (state.duolingoTotalCount - state.duolingoCompletedCount).coerceAtLeast(0)
                                Text("Remaining ($remaining)")
                            },
                        )
                        FilterChip(
                            selected = selectedFilter == DuolingoFilter.COMPLETED,
                            onClick = { selectedFilter = DuolingoFilter.COMPLETED },
                            label = { Text("Done (${state.duolingoCompletedCount})") },
                        )
                    }
                }

                if (filteredList.isEmpty()) {
                    item {
                        DuolingoEmptyState(
                            hasAnyActivities = state.duolingoSubActivities.isNotEmpty(),
                            onAddClick = { showAddDialog = true },
                        )
                    }
                } else {
                    items(
                        items = filteredList,
                        key = { "duo_${it.entity.id}" },
                    ) { item ->
                        DuolingoSubActivityCard(
                            item = item,
                            onToggle = { onToggleSubActivity(item.entity.id) },
                            onOpen = { onOpenSubActivity(item.entity.id) },
                            onEdit = { editingEntity = item.entity },
                            onDelete = { deletingEntity = item.entity },
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DuolingoEditorDialog(
            isEditing = false,
            onDismiss = { showAddDialog = false },
            onSave = { name, category, iconKey, accentKey, targetMinutes ->
                onAddSubActivity(name, category, iconKey, accentKey, targetMinutes)
                showAddDialog = false
            },
        )
    }

    editingEntity?.let { target ->
        DuolingoEditorDialog(
            initialName = target.name,
            initialCategory = target.category,
            initialIconKey = target.iconKey,
            initialAccentKey = target.accentKey,
            initialTargetMinutes = target.targetMinutes,
            isEditing = true,
            onDismiss = { editingEntity = null },
            onSave = { name, category, iconKey, accentKey, targetMinutes ->
                onEditSubActivity(target.id, name, category, iconKey, accentKey, targetMinutes)
                editingEntity = null
            },
        )
    }

    deletingEntity?.let { target ->
        ConfirmDeleteDialog(
            title = "Remove ${target.name}?",
            message = "This will remove ${target.name} and its completion history from your Duolingo list.",
            onDismiss = { deletingEntity = null },
            onConfirm = {
                onDeleteSubActivity(target.id)
                deletingEntity = null
            },
        )
    }
}

@Composable
private fun DuolingoHeroBanner(
    completedCount: Int,
    totalCount: Int,
    todayMinutes: Int,
) {
    val fraction = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "duo_banner_progress",
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_duolingo_banner_1797125614665),
                contentDescription = stringResource(R.string.cd_duolingo_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xFF0A2E20).copy(alpha = 0.72f),
                            1.0f to Color(0xFF061E14).copy(alpha = 0.90f),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "LEARNING HUB",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF8EF0BA),
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "$completedCount/$totalCount completed",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.16f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = Color(0xFF8EF0BA),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${todayMinutes}m today",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = Color(0xFF56E396),
                        trackColor = Color.White.copy(alpha = 0.24f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                    Text(
                        text = if (totalCount > 0 && completedCount == totalCount) {
                            "All learning tracks completed today!"
                        } else {
                            "Tap any activity for timer, reminders & history"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DuolingoSubActivityCard(
    item: DuolingoActivityProgress,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val accent = resolveAccentStyle(item.entity.accentKey, isDark)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (item.completedToday) accent.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline,
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("duolingo_item_${item.entity.id}")
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.container),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = activityIconForKey(item.entity.iconKey),
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = item.entity.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.container,
                        ) {
                            Text(
                                text = item.entity.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.onContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.currentStreak > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = StreakAmber,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${item.currentStreak}d streak",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StreakAmber,
                                )
                            }
                        }
                        Text(
                            text = if (item.todayMinutes > 0) "${item.todayMinutes}m today"
                            else "${item.entity.targetMinutes}m goal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (item.entity.reminderEnabled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Reminder set",
                                    tint = accent.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = DateUtils.formatTime12h(
                                        item.entity.reminderHour,
                                        item.entity.reminderMinute,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent.primary,
                                )
                            }
                        }
                    }
                }

                ActivityCheckboxButton(
                    checked = item.completedToday,
                    accentColor = accent.primary,
                    onToggle = onToggle,
                    labelDescription = "Mark ${item.entity.name} completed today",
                    modifier = Modifier.testTag("duolingo_checkbox_${item.entity.id}"),
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("duolingo_menu_${item.entity.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Options for ${item.entity.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Remove") },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${item.totalCompletions} total sessions • ${item.totalMinutes}m total",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SevenDayMiniStrip(
                    days = item.last7Days,
                    accentColor = accent.primary,
                )
            }
        }
    }
}

@Composable
private fun DuolingoEmptyState(
    hasAnyActivities: Boolean,
    onAddClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = if (hasAnyActivities) "Nothing in this filter"
                else stringResource(R.string.duolingo_empty_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = if (hasAnyActivities) "Try switching back to All to see every learning activity."
                else stringResource(R.string.duolingo_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!hasAnyActivities) {
                Spacer(modifier = Modifier.height(4.dp))
                androidx.compose.material3.Button(onClick = onAddClick) {
                    Text(stringResource(R.string.add_activity))
                }
            }
        }
    }
}
