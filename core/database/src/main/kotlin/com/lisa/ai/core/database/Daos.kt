package com.lisa.ai.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    fun observeMessages(sessionId: String = "default"): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int = 20, sessionId: String = "default"): List<ChatMessageEntity>

    @Insert
    suspend fun insert(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun clearSession(sessionId: String = "default")
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MemoryEntity): Long

    @Update
    suspend fun update(entity: MemoryEntity)

    @Delete
    suspend fun delete(entity: MemoryEntity)

    @Query("DELETE FROM memories")
    suspend fun clearAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NoteEntity): Long

    @Delete
    suspend fun delete(entity: NoteEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY isCompleted ASC, triggerAtMillis ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReminderEntity): Long

    @Query("UPDATE reminders SET isCompleted = :done WHERE id = :id")
    suspend fun markCompleted(id: Long, done: Boolean)

    @Delete
    suspend fun delete(entity: ReminderEntity)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM daily_tasks ORDER BY isDone ASC, createdAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TaskEntity): Long

    @Query("UPDATE daily_tasks SET isDone = :done WHERE id = :id")
    suspend fun markDone(id: Long, done: Boolean)

    @Delete
    suspend fun delete(entity: TaskEntity)
}

@Dao
interface BackgroundJobDao {
    @Query("SELECT * FROM background_jobs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BackgroundJobEntity>>

    @Query("SELECT * FROM background_jobs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): BackgroundJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BackgroundJobEntity): Long

    @Query("UPDATE background_jobs SET status = :status, progress = :progress, resultText = :resultText, errorText = :errorText, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateState(
        id: Long,
        status: String,
        progress: Int,
        resultText: String,
        errorText: String,
        updatedAt: Long
    )

    @Query("UPDATE background_jobs SET workRequestId = :workId WHERE id = :id")
    suspend fun updateWorkId(id: Long, workId: String)

    @Delete
    suspend fun delete(entity: BackgroundJobEntity)
}

@Dao
interface CustomCommandDao {
    @Query("SELECT * FROM custom_commands ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomCommandEntity>>

    @Query("SELECT * FROM custom_commands")
    suspend fun getAll(): List<CustomCommandEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomCommandEntity): Long

    @Delete
    suspend fun delete(entity: CustomCommandEntity)
}
