package com.taskflow.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskHistoryDao {
    @Query("SELECT * FROM task_history WHERE taskId = :taskId ORDER BY changedAt DESC")
    fun observeForTask(taskId: Long): Flow<List<TaskHistoryEntity>>

    @Query("SELECT * FROM task_history WHERE taskId = :taskId ORDER BY changedAt ASC")
    suspend fun getForTaskOnce(taskId: Long): List<TaskHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: TaskHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<TaskHistoryEntity>)
}
