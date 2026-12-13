package com.example.data

import android.content.Context
import com.example.data.local.CompletionLogEntity
import com.example.data.local.DuolingoActivityEntity
import com.example.data.local.HabitDao
import com.example.data.local.MainActivityEntity
import com.example.data.local.OwnerTypes
import com.example.reminder.ReminderAlarmPort
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface SeedFlagStore {
    fun isSeeded(): Boolean
    fun markSeeded()
}

class SharedPrefsSeedFlagStore(context: Context) : SeedFlagStore {
    private val prefs = context.applicationContext
        .getSharedPreferences("habitflow_prefs", Context.MODE_PRIVATE)

    override fun isSeeded(): Boolean = prefs.getBoolean(KEY_SEEDED_V1, false)

    override fun markSeeded() {
        prefs.edit().putBoolean(KEY_SEEDED_V1, true).apply()
    }

    private companion object {
        const val KEY_SEEDED_V1 = "seeded_v1"
    }
}

class HabitRepository(
    private val dao: HabitDao,
    private val reminderScheduler: ReminderAlarmPort,
    private val seedFlagStore: SeedFlagStore,
) {
    constructor(
        dao: HabitDao,
        reminderScheduler: ReminderAlarmPort,
        appContext: Context,
    ) : this(
        dao = dao,
        reminderScheduler = reminderScheduler,
        seedFlagStore = SharedPrefsSeedFlagStore(appContext),
    )

    private val seedMutex = Mutex()

    fun observeMainActivities(): Flow<List<MainActivityEntity>> = dao.observeMainActivities()

    fun observeMainActivityById(id: Long): Flow<MainActivityEntity?> = dao.observeMainActivityById(id)

    fun observeMainActivityLogs(): Flow<List<CompletionLogEntity>> =
        dao.observeLogsByOwnerType(OwnerTypes.MAIN_ACTIVITY)

    fun observeLogsForMainActivity(id: Long): Flow<List<CompletionLogEntity>> =
        dao.observeLogsForOwner(OwnerTypes.MAIN_ACTIVITY, id)

    fun observeDuolingoActivities(): Flow<List<DuolingoActivityEntity>> =
        dao.observeDuolingoActivities()

    fun observeDuolingoActivityById(id: Long): Flow<DuolingoActivityEntity?> =
        dao.observeDuolingoActivityById(id)

    fun observeDuolingoLogs(): Flow<List<CompletionLogEntity>> =
        dao.observeLogsByOwnerType(OwnerTypes.DUOLINGO_SUB)

    fun observeLogsForDuolingoActivity(id: Long): Flow<List<CompletionLogEntity>> =
        dao.observeLogsForOwner(OwnerTypes.DUOLINGO_SUB, id)

    suspend fun ensureSeeded() {
        if (seedFlagStore.isSeeded()) return
        seedMutex.withLock {
            if (seedFlagStore.isSeeded()) return
            if (dao.countMainActivities() == 0) {
                dao.insertMainActivities(defaultMainActivities())
            }
            if (dao.countDuolingoActivities() == 0) {
                dao.insertDuolingoActivities(defaultDuolingoActivities())
            }
            seedFlagStore.markSeeded()
        }
    }

    suspend fun toggleTodayCompletion(
        ownerType: String,
        ownerId: Long,
        defaultDurationMinutes: Int? = null,
    ) {
        val today = DateUtils.todayDateKey()
        val existingToday = dao.getLogsForDate(ownerType, ownerId, today)
        if (existingToday.isNotEmpty()) {
            dao.deleteLogsForDate(ownerType, ownerId, today)
        } else {
            dao.insertCompletionLog(
                CompletionLogEntity(
                    ownerType = ownerType,
                    ownerId = ownerId,
                    dateKey = today,
                    durationMinutes = defaultDurationMinutes,
                    note = "",
                    completedAtMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun logCompletionSession(
        ownerType: String,
        ownerId: Long,
        durationMinutes: Int?,
        note: String,
        dateKey: String = DateUtils.todayDateKey(),
    ) {
        dao.insertCompletionLog(
            CompletionLogEntity(
                ownerType = ownerType,
                ownerId = ownerId,
                dateKey = dateKey,
                durationMinutes = durationMinutes?.takeIf { it > 0 },
                note = note.trim(),
                completedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteCompletionLog(logId: Long) {
        dao.deleteCompletionLogById(logId)
    }

    suspend fun addDuolingoActivity(
        name: String,
        category: String,
        iconKey: String,
        accentKey: String,
        targetMinutes: Int,
    ): Long {
        val nextSortOrder = dao.maxDuolingoSortOrder() + 1
        return dao.insertDuolingoActivity(
            DuolingoActivityEntity(
                name = name.trim(),
                category = category.trim().ifEmpty { "Learning" },
                iconKey = iconKey,
                accentKey = accentKey,
                targetMinutes = targetMinutes.coerceIn(1, 240),
                sortOrder = nextSortOrder,
            ),
        )
    }

    suspend fun updateDuolingoActivity(
        id: Long,
        name: String,
        category: String,
        iconKey: String,
        accentKey: String,
        targetMinutes: Int,
    ) {
        val existing = dao.getDuolingoActivityById(id) ?: return
        val updated = existing.copy(
            name = name.trim(),
            category = category.trim().ifEmpty { existing.category },
            iconKey = iconKey,
            accentKey = accentKey,
            targetMinutes = targetMinutes.coerceIn(1, 240),
        )
        dao.updateDuolingoActivity(updated)
        if (updated.reminderEnabled) {
            reminderScheduler.scheduleDailyReminder(
                ownerType = OwnerTypes.DUOLINGO_SUB,
                ownerId = updated.id,
                title = "Duolingo: ${updated.name}",
                message = updated.reminderMessage.ifBlank {
                    "Time for your daily ${updated.name} session!"
                },
                hour = updated.reminderHour,
                minute = updated.reminderMinute,
            )
        }
    }

    suspend fun deleteDuolingoActivity(id: Long) {
        reminderScheduler.cancelReminder(OwnerTypes.DUOLINGO_SUB, id)
        dao.deleteDuolingoActivityWithLogs(id)
    }

    suspend fun updateDuolingoReminder(
        id: Long,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        message: String,
    ) {
        val existing = dao.getDuolingoActivityById(id) ?: return
        val updated = existing.copy(
            reminderEnabled = enabled,
            reminderHour = hour.coerceIn(0, 23),
            reminderMinute = minute.coerceIn(0, 59),
            reminderMessage = message.trim(),
        )
        dao.updateDuolingoActivity(updated)
        if (enabled) {
            reminderScheduler.scheduleDailyReminder(
                ownerType = OwnerTypes.DUOLINGO_SUB,
                ownerId = updated.id,
                title = "Duolingo: ${updated.name}",
                message = updated.reminderMessage.ifBlank {
                    "Time for your daily ${updated.name} session!"
                },
                hour = updated.reminderHour,
                minute = updated.reminderMinute,
            )
        } else {
            reminderScheduler.cancelReminder(OwnerTypes.DUOLINGO_SUB, updated.id)
        }
    }

    suspend fun updateMainActivityReminder(
        id: Long,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        message: String,
    ) {
        val existing = dao.getMainActivityById(id) ?: return
        val updated = existing.copy(
            reminderEnabled = enabled,
            reminderHour = hour.coerceIn(0, 23),
            reminderMinute = minute.coerceIn(0, 59),
            reminderMessage = message.trim(),
        )
        dao.updateMainActivity(updated)
        if (enabled) {
            reminderScheduler.scheduleDailyReminder(
                ownerType = OwnerTypes.MAIN_ACTIVITY,
                ownerId = updated.id,
                title = updated.title,
                message = updated.reminderMessage.ifBlank {
                    "Time for ${updated.title}!"
                },
                hour = updated.reminderHour,
                minute = updated.reminderMinute,
            )
        } else {
            reminderScheduler.cancelReminder(OwnerTypes.MAIN_ACTIVITY, updated.id)
        }
    }

    suspend fun addMainActivity(
        title: String,
        subtitle: String,
        iconKey: String,
        accentKey: String,
        targetMinutes: Int,
    ): Long {
        val current = dao.countMainActivities()
        return dao.insertMainActivity(
            MainActivityEntity(
                title = title.trim(),
                subtitle = subtitle.trim(),
                iconKey = iconKey,
                accentKey = accentKey,
                targetMinutes = targetMinutes.coerceIn(1, 240),
                sortOrder = current + 1,
            ),
        )
    }

    suspend fun updateMainActivityDetails(
        id: Long,
        title: String,
        subtitle: String,
        targetMinutes: Int,
    ) {
        val existing = dao.getMainActivityById(id) ?: return
        dao.updateMainActivity(
            existing.copy(
                title = title.trim(),
                subtitle = subtitle.trim(),
                targetMinutes = targetMinutes.coerceIn(1, 240),
            ),
        )
    }

    suspend fun deleteMainActivity(id: Long) {
        reminderScheduler.cancelReminder(OwnerTypes.MAIN_ACTIVITY, id)
        dao.deleteMainActivityWithLogs(id)
    }

    companion object {
        private const val KEY_SEEDED_V1 = "seeded_v1"

        fun defaultMainActivities(): List<MainActivityEntity> = listOf(
            MainActivityEntity(
                title = "Exercise",
                subtitle = "Strength & cardio conditioning",
                iconKey = "exercise",
                accentKey = "coral",
                targetMinutes = 30,
                reminderHour = 8,
                reminderMinute = 0,
                sortOrder = 1,
            ),
            MainActivityEntity(
                title = "Walking",
                subtitle = "Daily outdoor brisk walk",
                iconKey = "walking",
                accentKey = "teal",
                targetMinutes = 25,
                reminderHour = 17,
                reminderMinute = 30,
                sortOrder = 2,
            ),
            MainActivityEntity(
                title = "Back Exercises",
                subtitle = "Posture & spinal mobility",
                iconKey = "back",
                accentKey = "amber",
                targetMinutes = 15,
                reminderHour = 12,
                reminderMinute = 30,
                sortOrder = 3,
            ),
        )

        fun defaultDuolingoActivities(): List<DuolingoActivityEntity> = listOf(
            DuolingoActivityEntity(
                name = "English",
                category = "Language",
                iconKey = "language",
                accentKey = "emerald",
                targetMinutes = 15,
                reminderHour = 18,
                reminderMinute = 0,
                sortOrder = 1,
            ),
            DuolingoActivityEntity(
                name = "Turkish",
                category = "Language",
                iconKey = "language",
                accentKey = "coral",
                targetMinutes = 15,
                reminderHour = 18,
                reminderMinute = 30,
                sortOrder = 2,
            ),
            DuolingoActivityEntity(
                name = "Arabic",
                category = "Language",
                iconKey = "language",
                accentKey = "amber",
                targetMinutes = 15,
                reminderHour = 19,
                reminderMinute = 0,
                sortOrder = 3,
            ),
            DuolingoActivityEntity(
                name = "French",
                category = "Language",
                iconKey = "language",
                accentKey = "cobalt",
                targetMinutes = 15,
                reminderHour = 19,
                reminderMinute = 30,
                sortOrder = 4,
            ),
            DuolingoActivityEntity(
                name = "German",
                category = "Language",
                iconKey = "language",
                accentKey = "teal",
                targetMinutes = 15,
                reminderHour = 20,
                reminderMinute = 0,
                sortOrder = 5,
            ),
            DuolingoActivityEntity(
                name = "Korean",
                category = "Language",
                iconKey = "language",
                accentKey = "plum",
                targetMinutes = 15,
                reminderHour = 20,
                reminderMinute = 30,
                sortOrder = 6,
            ),
            DuolingoActivityEntity(
                name = "Chess",
                category = "Strategy",
                iconKey = "chess",
                accentKey = "emerald",
                targetMinutes = 20,
                reminderHour = 21,
                reminderMinute = 0,
                sortOrder = 7,
            ),
            DuolingoActivityEntity(
                name = "Mathematics",
                category = "STEM",
                iconKey = "math",
                accentKey = "cobalt",
                targetMinutes = 20,
                reminderHour = 21,
                reminderMinute = 30,
                sortOrder = 8,
            ),
        )
    }
}
