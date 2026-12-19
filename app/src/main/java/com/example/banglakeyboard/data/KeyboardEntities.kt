package com.example.banglakeyboard.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "personal_words",
    indices = [Index(value = ["phonetic", "bengali"], unique = true)]
)
data class PersonalWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val phonetic: String,
    val bengali: String,
    val usageCount: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "clipboard_items")
data class ClipboardItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val text: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "text_shortcuts",
    indices = [Index(value = ["trigger"], unique = true)]
)
data class TextShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val trigger: String,
    val expansion: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_emojis")
data class RecentEmojiEntity(
    @PrimaryKey val emoji: String,
    val lastUsedAt: Long = System.currentTimeMillis(),
    val count: Int = 1
)
