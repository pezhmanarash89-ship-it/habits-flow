package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    // --- Main Activities ---
    @Query("SELECT * FROM main_activities ORDER BY sortOrder ASC, id ASC")
    fun observeMainActivities(): Flow<List<MainActivityEntity>>

    @Query("SELECT * FROM main_activities WHERE id = :id")
    fun observeMainActivityById(id: Long): Flow<MainActivityEntity?>

    @Query("SELECT * FROM main_activities WHERE id = :id")
    suspend fun getMainActivityById(id: Long): MainActivityEntity?

    @Query("SELECT COUNT(*) FROM main_activities")
    suspend fun countMainActivities(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMainActivities(items: List<MainActivityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMainActivity(item: MainActivityEntity): Long

    @Update
    suspend fun updateMainActivity(item: MainActivityEntity)

    @Query("DELETE FROM main_activities WHERE id = :id")
    suspend fun deleteMainActivityById(id: Long)

    // --- Duolingo Sub-Activities ---
    @Query("SELECT * FROM duolingo_sub_activities ORDER BY sortOrder ASC, id ASC")
    fun observeDuolingoActivities(): Flow<List<DuolingoActivityEntity>>

    @Query("SELECT * FROM duolingo_sub_activities WHERE id = :id")
    fun observeDuolingoActivityById(id: Long): Flow<DuolingoActivityEntity?>

    @Query("SELECT * FROM duolingo_sub_activities WHERE id = :id")
    suspend fun getDuolingoActivityById(id: Long): DuolingoActivityEntity?

    @Query("SELECT COUNT(*) FROM duolingo_sub_activities")
    suspend fun countDuolingoActivities(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM duolingo_sub_activities")
    suspend fun maxDuolingoSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDuolingoActivities(items: List<DuolingoActivityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDuolingoActivity(item: DuolingoActivityEntity): Long

    @Update
    suspend fun updateDuolingoActivity(item: DuolingoActivityEntity)

    @Query("DELETE FROM duolingo_sub_activities WHERE id = :id")
    suspend fun deleteDuolingoActivityById(id: Long)

    // --- Completion Logs ---
    @Query("SELECT * FROM completion_logs WHERE ownerType = :ownerType ORDER BY completedAtMillis DESC")
    fun observeLogsByOwnerType(ownerType: String): Flow<List<CompletionLogEntity>>

    @Query("SELECT * FROM completion_logs WHERE ownerType = :ownerType AND ownerId = :ownerId ORDER BY completedAtMillis DESC")
    fun observeLogsForOwner(ownerType: String, ownerId: Long): Flow<List<CompletionLogEntity>>

    @Query("SELECT * FROM completion_logs WHERE ownerType = :ownerType AND ownerId = :ownerId AND dateKey = :dateKey")
    suspend fun getLogsForDate(ownerType: String, ownerId: Long, dateKey: String): List<CompletionLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletionLog(log: CompletionLogEntity): Long

    @Query("DELETE FROM completion_logs WHERE id = :logId")
    suspend fun deleteCompletionLogById(logId: Long)

    @Query("DELETE FROM completion_logs WHERE ownerType = :ownerType AND ownerId = :ownerId AND dateKey = :dateKey")
    suspend fun deleteLogsForDate(ownerType: String, ownerId: Long, dateKey: String)

    @Query("DELETE FROM completion_logs WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun deleteAllLogsForOwner(ownerType: String, ownerId: Long)

    @Transaction
    suspend fun deleteDuolingoActivityWithLogs(id: Long) {
        deleteAllLogsForOwner(OwnerTypes.DUOLINGO_SUB, id)
        deleteDuolingoActivityById(id)
    }

    @Transaction
    suspend fun deleteMainActivityWithLogs(id: Long) {
        deleteAllLogsForOwner(OwnerTypes.MAIN_ACTIVITY, id)
        deleteMainActivityById(id)
    }
}
