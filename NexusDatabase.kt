package com.nexus.assistant.database

import android.content.Context
import androidx.room.*

// ─── Entities ───────────────────────────────────────────

@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val message: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val sessionId: String = "default"
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val triggerTime: Long,
    val isDone: Boolean = false
)

// ─── DAOs ────────────────────────────────────────────────

@Dao
interface ChatDao {
    @Query("SELECT * FROM chats ORDER BY timestamp DESC LIMIT 100")
    suspend fun getAll(): List<ChatEntity>

    @Insert
    suspend fun insert(chat: ChatEntity)

    @Query("DELETE FROM chats")
    suspend fun deleteAll()

    @Query("SELECT * FROM chats WHERE sessionId = :sid ORDER BY timestamp ASC LIMIT 20")
    suspend fun getSession(sid: String): List<ChatEntity>
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY timestamp DESC")
    suspend fun getAll(): List<NoteEntity>

    @Insert
    suspend fun insert(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes")
    suspend fun deleteAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE isDone = 0 ORDER BY triggerTime ASC")
    suspend fun getPending(): List<ReminderEntity>

    @Insert
    suspend fun insert(r: ReminderEntity): Long

    @Update
    suspend fun update(r: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Int)
}

// ─── Database ────────────────────────────────────────────

@Database(
    entities = [ChatEntity::class, NoteEntity::class, ReminderEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NexusDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun noteDao(): NoteDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile private var INSTANCE: NexusDatabase? = null

        fun get(context: Context): NexusDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context.applicationContext,
                    NexusDatabase::class.java, "nexus_db")
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
    }
}
