package com.example.banglakeyboard.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalWordDao {
    @Query("SELECT * FROM personal_words ORDER BY usageCount DESC, updatedAt DESC")
    fun observeAll(): Flow<List<PersonalWordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(word: PersonalWordEntity)

    @Query("UPDATE personal_words SET usageCount = usageCount + 1, updatedAt = :timestamp WHERE phonetic = :phonetic AND bengali = :bengali")
    suspend fun incrementUsage(phonetic: String, bengali: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM personal_words WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, createdAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<ClipboardItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ClipboardItemEntity)

    @Query("DELETE FROM clipboard_items WHERE text = :text AND isPinned = 0")
    suspend fun deleteDuplicateUnpinned(text: String)

    @Query("UPDATE clipboard_items SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Int, pinned: Boolean)

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0")
    suspend fun clearUnpinned()

    @Query("DELETE FROM clipboard_items")
    suspend fun clearAll()
}

@Dao
interface TextShortcutDao {
    @Query("SELECT * FROM text_shortcuts ORDER BY trigger ASC")
    fun observeAll(): Flow<List<TextShortcutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shortcut: TextShortcutEntity)

    @Query("DELETE FROM text_shortcuts WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface RecentEmojiDao {
    @Query("SELECT * FROM recent_emojis ORDER BY lastUsedAt DESC LIMIT 28")
    fun observeRecent(): Flow<List<RecentEmojiEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RecentEmojiEntity)

    @Query("DELETE FROM recent_emojis")
    suspend fun clearAll()
}
