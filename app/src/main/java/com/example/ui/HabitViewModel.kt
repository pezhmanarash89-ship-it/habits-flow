package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HabitRepository
import com.example.data.local.CompletionLogEntity
import com.example.data.local.DuolingoActivityEntity
import com.example.data.local.MainActivityEntity
import com.example.data.local.OwnerTypes
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class DayProgress(
    val dateKey: String,
    val shortDay: String,
    val completed: Boolean,
    val totalMinutes: Int,
)

data class MainActivityProgress(
    val entity: MainActivityEntity,
    val completedToday: Boolean,
    val todayMinutes: Int,
    val totalMinutes: Int,
    val currentStreak: Int,
    val totalCompletions: Int,
    val last7Days: List<DayProgress>,
)

data class DuolingoActivityProgress(
    val entity: DuolingoActivityEntity,
    val completedToday: Boolean,
    val todayMinutes: Int,
    val totalMinutes: Int,
    val currentStreak: Int,
    val totalCompletions: Int,
    val last7Days: List<DayProgress>,
)

data class DashboardUiState(
    val isLoading: Boolean = true,
    val mainActivities: List<MainActivityProgress> = emptyList(),
    val duolingoSubActivities: List<DuolingoActivityProgress> = emptyList(),
    val duolingoCompletedCount: Int = 0,
    val duolingoTotalCount: Int = 0,
    val duolingoTodayMinutes: Int = 0,
    val totalTodayMinutes: Int = 0,
    val completedMainPillarsCount: Int = 0,
    val totalMainPillarsCount: Int = 0,
)

data class ActivityDetailUiState(
    val id: Long,
    val ownerType: String,
    val title: String,
    val categoryOrSubtitle: String,
    val iconKey: String,
    val accentKey: String,
    val targetMinutes: Int,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val reminderMessage: String,
    val completedToday: Boolean,
    val todayMinutes: Int,
    val totalMinutes: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCompletions: Int,
    val weeklyCompletedDays: Int,
    val last14Days: List<DayProgress>,
    val historyLogs: List<CompletionLogEntity>,
)

data class StudyTimerState(
    val ownerType: String? = null,
    val ownerId: Long? = null,
    val elapsedSeconds: Long = 0L,
    val isRunning: Boolean = false,
)

class HabitViewModel(
    private val repository: HabitRepository,
) : ViewModel() {

    private val _timerState = MutableStateFlow(StudyTimerState())
    val timerState: StateFlow<StudyTimerState> = _timerState.asStateFlow()
    private var timerJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
        }
    }

    val dashboardState: StateFlow<DashboardUiState> = combine(
        repository.observeMainActivities(),
        repository.observeMainActivityLogs(),
        repository.observeDuolingoActivities(),
        repository.observeDuolingoLogs(),
    ) { mainList, mainLogs, duolingoList, duolingoLogs ->
        val today = DateUtils.todayDateKey()
        val last7Keys = DateUtils.lastNDaysKeys(7)

        val mainLogsByOwner = mainLogs.groupBy { it.ownerId }
        val mainProgress = mainList.map { entity ->
            val logs = mainLogsByOwner[entity.id].orEmpty()
            val completedDates = logs.map { it.dateKey }.toSet()
            val todayLogs = logs.filter { it.dateKey == today }
            MainActivityProgress(
                entity = entity,
                completedToday = todayLogs.isNotEmpty(),
                todayMinutes = todayLogs.sumOf { it.durationMinutes ?: 0 },
                totalMinutes = logs.sumOf { it.durationMinutes ?: 0 },
                currentStreak = DateUtils.calculateCurrentStreak(completedDates),
                totalCompletions = logs.size,
                last7Days = buildDayProgressList(last7Keys, logs),
            )
        }

        val duoLogsByOwner = duolingoLogs.groupBy { it.ownerId }
        val duoProgress = duolingoList.map { entity ->
            val logs = duoLogsByOwner[entity.id].orEmpty()
            val completedDates = logs.map { it.dateKey }.toSet()
            val todayLogs = logs.filter { it.dateKey == today }
            DuolingoActivityProgress(
                entity = entity,
                completedToday = todayLogs.isNotEmpty(),
                todayMinutes = todayLogs.sumOf { it.durationMinutes ?: 0 },
                totalMinutes = logs.sumOf { it.durationMinutes ?: 0 },
                currentStreak = DateUtils.calculateCurrentStreak(completedDates),
                totalCompletions = logs.size,
                last7Days = buildDayProgressList(last7Keys, logs),
            )
        }

        val duoCompleted = duoProgress.count { it.completedToday }
        val duoTotal = duoProgress.size
        val duoTodayMinutes = duoProgress.sumOf { it.todayMinutes }
        val mainMinutesToday = mainProgress.sumOf { it.todayMinutes }
        val duolingoFullyDone = duoTotal > 0 && duoCompleted == duoTotal
        val completedPillars = mainProgress.count { it.completedToday } + if (duolingoFullyDone) 1 else 0
        val totalPillars = mainProgress.size + 1

        DashboardUiState(
            isLoading = false,
            mainActivities = mainProgress,
            duolingoSubActivities = duoProgress,
            duolingoCompletedCount = duoCompleted,
            duolingoTotalCount = duoTotal,
            duolingoTodayMinutes = duoTodayMinutes,
            totalTodayMinutes = mainMinutesToday + duoTodayMinutes,
            completedMainPillarsCount = completedPillars,
            totalMainPillarsCount = totalPillars,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardUiState(isLoading = true),
    )

    fun observeDuolingoActivityDetail(activityId: Long): Flow<ActivityDetailUiState?> {
        return combine(
            repository.observeDuolingoActivityById(activityId),
            repository.observeLogsForDuolingoActivity(activityId),
        ) { entity, logs ->
            entity?.let {
                buildDetailUiState(
                    id = it.id,
                    ownerType = OwnerTypes.DUOLINGO_SUB,
                    title = it.name,
                    categoryOrSubtitle = it.category,
                    iconKey = it.iconKey,
                    accentKey = it.accentKey,
                    targetMinutes = it.targetMinutes,
                    reminderEnabled = it.reminderEnabled,
                    reminderHour = it.reminderHour,
                    reminderMinute = it.reminderMinute,
                    reminderMessage = it.reminderMessage,
                    logs = logs,
                )
            }
        }
    }

    fun observeMainActivityDetail(activityId: Long): Flow<ActivityDetailUiState?> {
        return combine(
            repository.observeMainActivityById(activityId),
            repository.observeLogsForMainActivity(activityId),
        ) { entity, logs ->
            entity?.let {
                buildDetailUiState(
                    id = it.id,
                    ownerType = OwnerTypes.MAIN_ACTIVITY,
                    title = it.title,
                    categoryOrSubtitle = it.subtitle.ifBlank { "Daily Activity" },
                    iconKey = it.iconKey,
                    accentKey = it.accentKey,
                    targetMinutes = it.targetMinutes,
                    reminderEnabled = it.reminderEnabled,
                    reminderHour = it.reminderHour,
                    reminderMinute = it.reminderMinute,
                    reminderMessage = it.reminderMessage,
                    logs = logs,
                )
            }
        }
    }

    fun toggleDuolingoToday(id: Long) {
        viewModelScope.launch {
            repository.toggleTodayCompletion(OwnerTypes.DUOLINGO_SUB, id)
        }
    }

    fun toggleMainActivityToday(id: Long) {
        viewModelScope.launch {
            repository.toggleTodayCompletion(OwnerTypes.MAIN_ACTIVITY, id)
        }
    }

    fun logSession(
        ownerType: String,
        ownerId: Long,
        durationMinutes: Int?,
        note: String,
    ) {
        viewModelScope.launch {
            repository.logCompletionSession(
                ownerType = ownerType,
                ownerId = ownerId,
                durationMinutes = durationMinutes,
                note = note,
            )
            if (_timerState.value.ownerType == ownerType && _timerState.value.ownerId == ownerId) {
                resetTimer()
            }
        }
    }

    fun deleteCompletionLog(logId: Long) {
        viewModelScope.launch {
            repository.deleteCompletionLog(logId)
        }
    }

    fun addDuolingoActivity(
        name: String,
        category: String,
        iconKey: String,
        accentKey: String,
        targetMinutes: Int,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addDuolingoActivity(name, category, iconKey, accentKey, targetMinutes)
        }
    }

    fun updateDuolingoActivity(
        id: Long,
        name: String,
        category: String,
        iconKey: String,
        accentKey: String,
        targetMinutes: Int,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateDuolingoActivity(id, name, category, iconKey, accentKey, targetMinutes)
        }
    }

    fun deleteDuolingoActivity(id: Long) {
        viewModelScope.launch {
            if (_timerState.value.ownerType == OwnerTypes.DUOLINGO_SUB && _timerState.value.ownerId == id) {
                resetTimer()
            }
            repository.deleteDuolingoActivity(id)
        }
    }

    fun updateReminder(
        ownerType: String,
        id: Long,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        message: String,
    ) {
        viewModelScope.launch {
            if (ownerType == OwnerTypes.DUOLINGO_SUB) {
                repository.updateDuolingoReminder(id, enabled, hour, minute, message)
            } else {
                repository.updateMainActivityReminder(id, enabled, hour, minute, message)
            }
        }
    }

    fun addMainActivity(
        title: String,
        subtitle: String,
        iconKey: String,
        accentKey: String,
        targetMinutes: Int,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addMainActivity(title, subtitle, iconKey, accentKey, targetMinutes)
        }
    }

    fun updateMainActivityDetails(
        id: Long,
        title: String,
        subtitle: String,
        targetMinutes: Int,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.updateMainActivityDetails(id, title, subtitle, targetMinutes)
        }
    }

    fun deleteMainActivity(id: Long) {
        viewModelScope.launch {
            if (_timerState.value.ownerType == OwnerTypes.MAIN_ACTIVITY && _timerState.value.ownerId == id) {
                resetTimer()
            }
            repository.deleteMainActivity(id)
        }
    }

    fun startOrResumeTimer(ownerType: String, ownerId: Long) {
        val current = _timerState.value
        val sameOwner = current.ownerType == ownerType && current.ownerId == ownerId
        if (sameOwner && current.isRunning) return

        val startingSeconds = if (sameOwner) current.elapsedSeconds else 0L
        timerJob?.cancel()
        _timerState.value = StudyTimerState(
            ownerType = ownerType,
            ownerId = ownerId,
            elapsedSeconds = startingSeconds,
            isRunning = true,
        )
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _timerState.value = _timerState.value.copy(
                    elapsedSeconds = _timerState.value.elapsedSeconds + 1L,
                )
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _timerState.value = _timerState.value.copy(isRunning = false)
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerState.value = StudyTimerState()
    }

    private fun buildDayProgressList(
        keys: List<String>,
        logs: List<CompletionLogEntity>,
    ): List<DayProgress> {
        val byDate = logs.groupBy { it.dateKey }
        return keys.map { key ->
            val dayLogs = byDate[key].orEmpty()
            DayProgress(
                dateKey = key,
                shortDay = DateUtils.shortWeekdayLabel(key),
                completed = dayLogs.isNotEmpty(),
                totalMinutes = dayLogs.sumOf { it.durationMinutes ?: 0 },
            )
        }
    }

    private fun buildDetailUiState(
        id: Long,
        ownerType: String,
        title: String,
        categoryOrSubtitle: String,
        iconKey: String,
        accentKey: String,
        targetMinutes: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        reminderMessage: String,
        logs: List<CompletionLogEntity>,
    ): ActivityDetailUiState {
        val today = DateUtils.todayDateKey()
        val completedDates = logs.map { it.dateKey }.toSet()
        val todayLogs = logs.filter { it.dateKey == today }
        val last14Keys = DateUtils.lastNDaysKeys(14)
        val last7Keys = last14Keys.takeLast(7).toSet()
        return ActivityDetailUiState(
            id = id,
            ownerType = ownerType,
            title = title,
            categoryOrSubtitle = categoryOrSubtitle,
            iconKey = iconKey,
            accentKey = accentKey,
            targetMinutes = targetMinutes,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            reminderMessage = reminderMessage,
            completedToday = todayLogs.isNotEmpty(),
            todayMinutes = todayLogs.sumOf { it.durationMinutes ?: 0 },
            totalMinutes = logs.sumOf { it.durationMinutes ?: 0 },
            currentStreak = DateUtils.calculateCurrentStreak(completedDates),
            bestStreak = DateUtils.calculateBestStreak(completedDates),
            totalCompletions = logs.size,
            weeklyCompletedDays = last7Keys.count { completedDates.contains(it) },
            last14Days = buildDayProgressList(last14Keys, logs),
            historyLogs = logs,
        )
    }
}
