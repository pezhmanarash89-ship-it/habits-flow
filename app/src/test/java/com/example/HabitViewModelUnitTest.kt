package com.example

import com.example.data.HabitRepository
import com.example.data.SeedFlagStore
import com.example.data.local.CompletionLogEntity
import com.example.data.local.DuolingoActivityEntity
import com.example.data.local.HabitDao
import com.example.data.local.MainActivityEntity
import com.example.data.local.OwnerTypes
import com.example.reminder.ReminderAlarmPort
import com.example.ui.HabitViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HabitViewModelUnitTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDao: InMemoryHabitDao
    private lateinit var fakeScheduler: FakeReminderScheduler
    private lateinit var fakeSeedStore: InMemorySeedFlagStore
    private lateinit var repository: HabitRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = InMemoryHabitDao()
        fakeScheduler = FakeReminderScheduler()
        fakeSeedStore = InMemorySeedFlagStore()
        repository = HabitRepository(fakeDao, fakeScheduler, fakeSeedStore)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial seeding populates 3 main activities and all 8 Duolingo sub-activities`() = runTest(testDispatcher) {
        repository.ensureSeeded()

        val main = repository.observeMainActivities().first()
        val duo = repository.observeDuolingoActivities().first()

        assertEquals(listOf("Exercise", "Walking", "Back Exercises"), main.map { it.title })
        assertEquals(
            listOf("English", "Turkish", "Arabic", "French", "German", "Korean", "Chess", "Mathematics"),
            duo.map { it.name },
        )
    }

    @Test
    fun `completing 5 of 8 Duolingo sub-activities updates parent progress to 5 over 8`() = runTest(testDispatcher) {
        repository.ensureSeeded()
        val duo = repository.observeDuolingoActivities().first()
        assertEquals(8, duo.size)

        duo.take(5).forEach { sub ->
            repository.toggleTodayCompletion(OwnerTypes.DUOLINGO_SUB, sub.id)
        }

        val viewModel = HabitViewModel(repository)
        val state = viewModel.dashboardState.first { !it.isLoading && it.duolingoTotalCount == 8 }

        assertEquals(5, state.duolingoCompletedCount)
        assertEquals(8, state.duolingoTotalCount)
        assertEquals(3, state.mainActivities.size)
        assertTrue(state.mainActivities.none { it.entity.title == "English" || it.entity.title == "Chess" })
    }

    @Test
    fun `sub-activity supports independent duration logging, reminder scheduling, edit, and removal`() = runTest(testDispatcher) {
        repository.ensureSeeded()
        val customId = repository.addDuolingoActivity(
            name = "Spanish",
            category = "Language",
            iconKey = "language",
            accentKey = "coral",
            targetMinutes = 20,
        )

        repository.logCompletionSession(
            ownerType = OwnerTypes.DUOLINGO_SUB,
            ownerId = customId,
            durationMinutes = 25,
            note = "Verbs practice",
        )
        repository.updateDuolingoReminder(
            id = customId,
            enabled = true,
            hour = 20,
            minute = 15,
            message = "Practice Spanish!",
        )
        repository.updateDuolingoActivity(
            id = customId,
            name = "Spanish B1",
            category = "Language",
            iconKey = "language",
            accentKey = "emerald",
            targetMinutes = 30,
        )

        val logs = repository.observeLogsForDuolingoActivity(customId).first()
        val updated = repository.observeDuolingoActivityById(customId).first()!!

        assertEquals(1, logs.size)
        assertEquals(25, logs.first().durationMinutes)
        assertEquals("Verbs practice", logs.first().note)
        assertEquals("Spanish B1", updated.name)
        assertTrue(updated.reminderEnabled)
        assertEquals(20, updated.reminderHour)
        assertEquals(15, updated.reminderMinute)
        assertTrue(fakeScheduler.scheduledKeys.contains("${OwnerTypes.DUOLINGO_SUB}:$customId"))

        repository.deleteDuolingoActivity(customId)
        val afterDelete = repository.observeDuolingoActivities().first()
        assertFalse(afterDelete.any { it.id == customId })
        assertFalse(fakeScheduler.scheduledKeys.contains("${OwnerTypes.DUOLINGO_SUB}:$customId"))
    }
}

private class InMemorySeedFlagStore : SeedFlagStore {
    private var seeded = false
    override fun isSeeded(): Boolean = seeded
    override fun markSeeded() {
        seeded = true
    }
}

private class FakeReminderScheduler : ReminderAlarmPort {
    val scheduledKeys = mutableSetOf<String>()

    override fun scheduleDailyReminder(
        ownerType: String,
        ownerId: Long,
        title: String,
        message: String,
        hour: Int,
        minute: Int,
    ) {
        scheduledKeys.add("$ownerType:$ownerId")
    }

    override fun cancelReminder(ownerType: String, ownerId: Long) {
        scheduledKeys.remove("$ownerType:$ownerId")
    }
}

private class InMemoryHabitDao : HabitDao {
    private val mainFlow = MutableStateFlow<List<MainActivityEntity>>(emptyList())
    private val duoFlow = MutableStateFlow<List<DuolingoActivityEntity>>(emptyList())
    private val logsFlow = MutableStateFlow<List<CompletionLogEntity>>(emptyList())
    private var nextMainId = 1L
    private var nextDuoId = 1L
    private var nextLogId = 1L

    override fun observeMainActivities(): Flow<List<MainActivityEntity>> =
        mainFlow.map { list -> list.sortedWith(compareBy({ it.sortOrder }, { it.id })) }

    override fun observeMainActivityById(id: Long): Flow<MainActivityEntity?> =
        mainFlow.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getMainActivityById(id: Long): MainActivityEntity? =
        mainFlow.value.firstOrNull { it.id == id }

    override suspend fun countMainActivities(): Int = mainFlow.value.size

    override suspend fun insertMainActivities(items: List<MainActivityEntity>) {
        items.forEach { insertMainActivity(it) }
    }

    override suspend fun insertMainActivity(item: MainActivityEntity): Long {
        val assignedId = if (item.id == 0L) nextMainId++ else item.id
        val stored = item.copy(id = assignedId)
        mainFlow.value = mainFlow.value.filterNot { it.id == assignedId } + stored
        return assignedId
    }

    override suspend fun updateMainActivity(item: MainActivityEntity) {
        mainFlow.value = mainFlow.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun deleteMainActivityById(id: Long) {
        mainFlow.value = mainFlow.value.filterNot { it.id == id }
    }

    override fun observeDuolingoActivities(): Flow<List<DuolingoActivityEntity>> =
        duoFlow.map { list -> list.sortedWith(compareBy({ it.sortOrder }, { it.id })) }

    override fun observeDuolingoActivityById(id: Long): Flow<DuolingoActivityEntity?> =
        duoFlow.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getDuolingoActivityById(id: Long): DuolingoActivityEntity? =
        duoFlow.value.firstOrNull { it.id == id }

    override suspend fun countDuolingoActivities(): Int = duoFlow.value.size

    override suspend fun maxDuolingoSortOrder(): Int = duoFlow.value.maxOfOrNull { it.sortOrder } ?: 0

    override suspend fun insertDuolingoActivities(items: List<DuolingoActivityEntity>) {
        items.forEach { insertDuolingoActivity(it) }
    }

    override suspend fun insertDuolingoActivity(item: DuolingoActivityEntity): Long {
        val assignedId = if (item.id == 0L) nextDuoId++ else item.id
        val stored = item.copy(id = assignedId)
        duoFlow.value = duoFlow.value.filterNot { it.id == assignedId } + stored
        return assignedId
    }

    override suspend fun updateDuolingoActivity(item: DuolingoActivityEntity) {
        duoFlow.value = duoFlow.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun deleteDuolingoActivityById(id: Long) {
        duoFlow.value = duoFlow.value.filterNot { it.id == id }
    }

    override fun observeLogsByOwnerType(ownerType: String): Flow<List<CompletionLogEntity>> =
        logsFlow.map { list ->
            list.filter { it.ownerType == ownerType }.sortedByDescending { it.completedAtMillis }
        }

    override fun observeLogsForOwner(ownerType: String, ownerId: Long): Flow<List<CompletionLogEntity>> =
        logsFlow.map { list ->
            list.filter { it.ownerType == ownerType && it.ownerId == ownerId }
                .sortedByDescending { it.completedAtMillis }
        }

    override suspend fun getLogsForDate(
        ownerType: String,
        ownerId: Long,
        dateKey: String,
    ): List<CompletionLogEntity> =
        logsFlow.value.filter { it.ownerType == ownerType && it.ownerId == ownerId && it.dateKey == dateKey }

    override suspend fun insertCompletionLog(log: CompletionLogEntity): Long {
        val assignedId = if (log.id == 0L) nextLogId++ else log.id
        val stored = log.copy(id = assignedId)
        logsFlow.value = logsFlow.value.filterNot { it.id == assignedId } + stored
        return assignedId
    }

    override suspend fun deleteCompletionLogById(logId: Long) {
        logsFlow.value = logsFlow.value.filterNot { it.id == logId }
    }

    override suspend fun deleteLogsForDate(ownerType: String, ownerId: Long, dateKey: String) {
        logsFlow.value = logsFlow.value.filterNot {
            it.ownerType == ownerType && it.ownerId == ownerId && it.dateKey == dateKey
        }
    }

    override suspend fun deleteAllLogsForOwner(ownerType: String, ownerId: Long) {
        logsFlow.value = logsFlow.value.filterNot { it.ownerType == ownerType && it.ownerId == ownerId }
    }
}
