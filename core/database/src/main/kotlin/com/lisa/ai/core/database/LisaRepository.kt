package com.lisa.ai.core.database

import com.lisa.ai.core.common.BackgroundJobItem
import com.lisa.ai.core.common.ChatMessage
import com.lisa.ai.core.common.CustomCommandItem
import com.lisa.ai.core.common.JobStatus
import com.lisa.ai.core.common.MemoryItem
import com.lisa.ai.core.common.MessageRole
import com.lisa.ai.core.common.NoteItem
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.core.common.ReminderItem
import com.lisa.ai.core.common.TaskItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class LisaRepository(private val db: LisaDatabase) {

    fun observeMessages(sessionId: String = "default"): Flow<List<ChatMessage>> =
        db.chatDao().observeMessages(sessionId).map { list -> list.map { it.toDomain() } }

    suspend fun getRecentMessages(limit: Int = 20): List<ChatMessage> =
        db.chatDao().getRecentMessages(limit).reversed().map { it.toDomain() }

    suspend fun saveMessage(message: ChatMessage): Long = db.chatDao().insert(
        ChatMessageEntity(
            sessionId = message.sessionId,
            role = message.role.name,
            content = message.content,
            mode = message.mode.id,
            timestamp = message.timestamp,
            isError = message.isError
        )
    )

    suspend fun clearChat(sessionId: String = "default") = db.chatDao().clearSession(sessionId)

    // Memories
    fun observeMemories(): Flow<List<MemoryItem>> =
        db.memoryDao().observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAllMemories(): List<MemoryItem> = db.memoryDao().getAll().map { it.toDomain() }

    suspend fun saveMemory(item: MemoryItem): Long = db.memoryDao().upsert(
        MemoryEntity(
            id = item.id,
            memoryKey = item.key.trim(),
            memoryValue = item.value.trim(),
            category = item.category.trim().ifEmpty { "Preference" },
            updatedAt = System.currentTimeMillis()
        )
    )

    suspend fun deleteMemory(item: MemoryItem) = db.memoryDao().delete(
        MemoryEntity(item.id, item.key, item.value, item.category, item.updatedAt)
    )

    suspend fun clearAllMemories() = db.memoryDao().clearAll()

    // Notes
    fun observeNotes(): Flow<List<NoteItem>> =
        db.noteDao().observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun saveNote(item: NoteItem): Long = db.noteDao().upsert(
        NoteEntity(item.id, item.title.trim(), item.content.trim(), System.currentTimeMillis())
    )

    suspend fun deleteNote(item: NoteItem) = db.noteDao().delete(
        NoteEntity(item.id, item.title, item.content, item.updatedAt)
    )

    // Reminders
    fun observeReminders(): Flow<List<ReminderItem>> =
        db.reminderDao().observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun saveReminder(item: ReminderItem): Long = db.reminderDao().upsert(
        ReminderEntity(item.id, item.title.trim(), item.notes.trim(), item.triggerAtMillis, item.isCompleted, item.workRequestId)
    )

    suspend fun setReminderCompleted(id: Long, done: Boolean) = db.reminderDao().markCompleted(id, done)

    suspend fun deleteReminder(item: ReminderItem) = db.reminderDao().delete(
        ReminderEntity(item.id, item.title, item.notes, item.triggerAtMillis, item.isCompleted, item.workRequestId)
    )

    // Tasks
    fun observeTasks(): Flow<List<TaskItem>> =
        db.taskDao().observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun saveTask(item: TaskItem): Long = db.taskDao().upsert(
        TaskEntity(item.id, item.title.trim(), item.priority, item.isDone, item.createdAt)
    )

    suspend fun setTaskDone(id: Long, done: Boolean) = db.taskDao().markDone(id, done)

    suspend fun deleteTask(item: TaskItem) = db.taskDao().delete(
        TaskEntity(item.id, item.title, item.priority, item.isDone, item.createdAt)
    )

    // Background jobs
    fun observeJobs(): Flow<List<BackgroundJobItem>> =
        db.backgroundJobDao().observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getJobById(id: Long): BackgroundJobItem? = db.backgroundJobDao().getById(id)?.toDomain()

    suspend fun saveJob(item: BackgroundJobItem): Long = db.backgroundJobDao().upsert(
        BackgroundJobEntity(
            id = item.id,
            title = item.title,
            prompt = item.prompt,
            mode = item.mode.id,
            status = item.status.id,
            progress = item.progress,
            resultText = item.resultText,
            errorText = item.errorText,
            workRequestId = item.workRequestId,
            createdAt = item.createdAt,
            updatedAt = System.currentTimeMillis()
        )
    )

    suspend fun updateJobState(
        id: Long,
        status: JobStatus,
        progress: Int,
        resultText: String = "",
        errorText: String = ""
    ) = db.backgroundJobDao().updateState(id, status.id, progress, resultText, errorText, System.currentTimeMillis())

    suspend fun updateJobWorkId(id: Long, workId: String) = db.backgroundJobDao().updateWorkId(id, workId)

    suspend fun deleteJob(item: BackgroundJobItem) = db.backgroundJobDao().delete(
        BackgroundJobEntity(
            item.id, item.title, item.prompt, item.mode.id, item.status.id,
            item.progress, item.resultText, item.errorText, item.workRequestId,
            item.createdAt, item.updatedAt
        )
    )

    // Custom commands
    fun observeCustomCommands(): Flow<List<CustomCommandItem>> =
        db.customCommandDao().observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAllCustomCommands(): List<CustomCommandItem> =
        db.customCommandDao().getAll().map { it.toDomain() }

    suspend fun saveCustomCommand(item: CustomCommandItem): Long = db.customCommandDao().upsert(
        CustomCommandEntity(item.id, item.phrase.trim(), item.actionType, item.target.trim(), item.createdAt)
    )

    suspend fun deleteCustomCommand(item: CustomCommandItem) = db.customCommandDao().delete(
        CustomCommandEntity(item.id, item.phrase, item.actionType, item.target, item.createdAt)
    )

    private fun ChatMessageEntity.toDomain() = ChatMessage(
        id = id,
        sessionId = sessionId,
        role = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.ASSISTANT),
        content = content,
        mode = PersonalityMode.fromId(mode),
        timestamp = timestamp,
        isError = isError
    )

    private fun MemoryEntity.toDomain() = MemoryItem(id, memoryKey, memoryValue, category, updatedAt)
    private fun NoteEntity.toDomain() = NoteItem(id, title, content, updatedAt)
    private fun ReminderEntity.toDomain() = ReminderItem(id, title, notes, triggerAtMillis, isCompleted, workRequestId)
    private fun TaskEntity.toDomain() = TaskItem(id, title, priority, isDone, createdAt)
    private fun BackgroundJobEntity.toDomain() = BackgroundJobItem(
        id, title, prompt, PersonalityMode.fromId(mode), JobStatus.fromId(status),
        progress, resultText, errorText, workRequestId, createdAt, updatedAt
    )
    private fun CustomCommandEntity.toDomain() = CustomCommandItem(id, phrase, actionType, target, createdAt)
}

object MemoryBackupCodec {
    fun encode(memories: List<MemoryItem>): String {
        val array = JSONArray()
        memories.forEach { item ->
            array.put(
                JSONObject()
                    .put("key", item.key)
                    .put("value", item.value)
                    .put("category", item.category)
                    .put("updatedAt", item.updatedAt)
            )
        }
        return JSONObject()
            .put("app", "LisaAI")
            .put("version", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("memories", array)
            .toString(2)
    }

    fun decode(json: String): Result<List<MemoryItem>> = runCatching {
        val root = JSONObject(json)
        val array = root.getJSONArray("memories")
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    MemoryItem(
                        key = obj.getString("key"),
                        value = obj.getString("value"),
                        category = obj.optString("category", "Preference"),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }
}
