package com.taskflow.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.taskflow.app.domain.model.TaskCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun observeById(taskId: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE category = :category ORDER BY createdAt DESC")
    fun observeByCategory(category: TaskCategory): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status != 'COMPLETED' ORDER BY CASE priority WHEN 'HIGH' THEN 3 WHEN 'MEDIUM' THEN 2 ELSE 1 END DESC, CASE WHEN dueDateTime IS NULL THEN 1 ELSE 0 END ASC, dueDateTime ASC")
    suspend fun getActiveTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE status != 'COMPLETED' ORDER BY CASE priority WHEN 'HIGH' THEN 3 WHEN 'MEDIUM' THEN 2 ELSE 1 END DESC, CASE WHEN dueDateTime IS NULL THEN 1 ELSE 0 END ASC, dueDateTime ASC, createdAt DESC")
    suspend fun getWidgetTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getById(taskId: Long): TaskEntity?

    @Query("SELECT * FROM tasks")
    suspend fun getAllOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE reminderTime IS NOT NULL AND reminderTime > :now AND status != 'COMPLETED'")
    suspend fun getTasksWithActiveReminders(now: Long): List<TaskEntity>

    @Query(
        """
        SELECT * FROM tasks 
        WHERE category = :category AND status != 'COMPLETED' 
        ORDER BY 
            CASE priority WHEN 'HIGH' THEN 3 WHEN 'MEDIUM' THEN 2 ELSE 1 END DESC,
            CASE WHEN dueDateTime IS NULL THEN 1 ELSE 0 END ASC,
            dueDateTime ASC
        LIMIT 1
        """
    )
    suspend fun getTopActiveTaskForCategory(category: TaskCategory): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("UPDATE tasks SET orderIndex = :orderIndex WHERE id = :taskId")
    suspend fun updateOrderIndex(taskId: Long, orderIndex: Int)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteById(taskId: Long)
}
