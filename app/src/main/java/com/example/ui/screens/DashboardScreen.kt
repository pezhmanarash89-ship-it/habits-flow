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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.DashboardUiState
import com.example.ui.MainActivityProgress
import com.example.ui.components.ActivityCheckboxButton
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.MainActivityEditorDialog
import com.example.ui.components.SevenDayMiniStrip
import com.example.ui.components.activityIconForKey
import com.example.ui.theme.DuolingoEmerald
import com.example.ui.theme.StreakAmber
import com.example.ui.theme.resolveAccentStyle
import com.example.util.DateUtils

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onToggleMainActivity: (Long) -> Unit,
    onOpenMainActivity: (Long) -> Unit,
    onOpenDuolingo: () -> Unit,
    onAddMainActivity: (title: String, subtitle: String, targetMinutes: Int) -> Unit,
) {
    var showAddMainDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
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
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    DashboardHeroCard(state = state)
                }

                // --- LEARNING SECTION: ONE DEDICATED DUOLINGO PARENT CARD ---
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.section_learning),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "Expandable Category",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                item {
                    DuolingoParentDashboardCard(
                        completedCount = state.duolingoCompletedCount,
                        totalCount = state.duolingoTotalCount,
                        todayMinutes = state.duolingoTodayMinutes,
                        subActivityStatuses = state.duolingoSubActivities.map { it.completedToday },
                        onClick = onOpenDuolingo,
                    )
                }

                // --- DAILY MAIN ACTIVITIES SECTION (SEPARATE FROM DUOLINGO) ---
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.section_main_activities),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        FilledTonalButton(
                            onClick = { showAddMainDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("add_main_activity_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                items(
                    items = state.mainActivities,
                    key = { "main_${it.entity.id}" },
                ) { item ->
                    MainActivityDashboardCard(
                        item = item,
                        onToggle = { onToggleMainActivity(item.entity.id) },
                        onOpen = { onOpenMainActivity(item.entity.id) },
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showAddMainDialog) {
        MainActivityEditorDialog(
            isEditing = false,
            onDismiss = { showAddMainDialog = false },
            onSave = { title, subtitle, targetMinutes ->
                onAddMainActivity(title, subtitle, targetMinutes)
                showAddMainDialog = false
            },
        )
    }
}

@Composable
private fun DashboardHeroCard(state: DashboardUiState) {
    val overallFraction = if (state.totalMainPillarsCount > 0) {
        state.completedMainPillarsCount.toFloat() / state.totalMainPillarsCount.toFloat()
    } else {
        0f
    }
    val surfaceColor = MaterialTheme.colorScheme.surface

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_dashboard_hero_1797125614423),
                contentDescription = stringResource(R.string.cd_hero_illustration),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to surfaceColor.copy(alpha = 0.96f),
                            0.55f to surfaceColor.copy(alpha = 0.88f),
                            1.0f to surfaceColor.copy(alpha = 0.25f),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_subtitle).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.dashboard_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${state.completedMainPillarsCount}/${state.totalMainPillarsCount} pillars",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (state.totalTodayMinutes > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "${state.totalTodayMinutes}m today",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    shape = CircleShape,
                    color = surfaceColor.copy(alpha = 0.92f),
                    tonalElevation = 4.dp,
                ) {
                    CircularProgressRing(
                        progress = overallFraction,
                        ringColor = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        size = 72.dp,
                        strokeWidth = 7.dp,
                        modifier = Modifier.padding(4.dp),
                    ) {
                        Text(
                            text = "${(overallFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuolingoParentDashboardCard(
    completedCount: Int,
    totalCount: Int,
    todayMinutes: Int,
    subActivityStatuses: List<Boolean>,
    onClick: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val accent = resolveAccentStyle("emerald", isDark)
    val fraction = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "duo_parent_progress",
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accent.primary.copy(alpha = 0.55f)),
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("duolingo_parent_card")
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(accent.container),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = "Duolingo Learning Hub",
                            tint = accent.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.duolingo_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.duolingo_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.container,
                ) {
                    Text(
                        text = "$completedCount/$totalCount completed",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.onContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("duolingo_progress_badge"),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = accent.primary,
                trackColor = accent.container.copy(alpha = 0.6f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    subActivityStatuses.forEach { done ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (done) accent.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                ),
                        )
                    }
                    if (todayMinutes > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${todayMinutes}m today",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent.primary,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Open",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open Duolingo learning activities",
                        tint = accent.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MainActivityDashboardCard(
    item: MainActivityProgress,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val accent = resolveAccentStyle(item.entity.accentKey, isDark)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (item.completedToday) accent.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outline,
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("main_activity_card_${item.entity.id}")
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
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
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = item.entity.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.entity.subtitle.isNotBlank()) {
                    Text(
                        text = item.entity.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                                text = "${item.currentStreak}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = StreakAmber,
                            )
                        }
                    }
                    Text(
                        text = if (item.todayMinutes > 0) "${item.todayMinutes}m logged"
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
                                contentDescription = "Reminder active",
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

            SevenDayMiniStrip(
                days = item.last7Days,
                accentColor = accent.primary,
            )

            ActivityCheckboxButton(
                checked = item.completedToday,
                accentColor = if (isDark) DuolingoEmerald else accent.primary,
                onToggle = onToggle,
                labelDescription = "Mark ${item.entity.title} completed today",
                modifier = Modifier.testTag("main_checkbox_${item.entity.id}"),
            )
        }
    }
}
