package com.example.banglakeyboard.data

import kotlinx.coroutines.flow.Flow

class KeyboardRepository(
    private val database: KeyboardDatabase,
    val preferences: KeyboardPreferences
) {
    private val personalWordDao = database.personalWordDao()
    private val clipboardDao = database.clipboardDao()
    private val shortcutDao = database.textShortcutDao()
    private val recentEmojiDao = database.recentEmojiDao()

    val settingsFlow: Flow<KeyboardSettings> = preferences.settingsFlow
    val personalWordsFlow: Flow<List<PersonalWordEntity>> = personalWordDao.observeAll()
    val clipboardItemsFlow: Flow<List<ClipboardItemEntity>> = clipboardDao.observeRecent()
    val shortcutsFlow: Flow<List<TextShortcutEntity>> = shortcutDao.observeAll()
    val recentEmojisFlow: Flow<List<RecentEmojiEntity>> = recentEmojiDao.observeRecent()

    suspend fun addPersonalWord(phonetic: String, bengali: String) {
        val cleanPhonetic = phonetic.trim().lowercase()
        val cleanBengali = bengali.trim()
        if (cleanPhonetic.isEmpty() || cleanBengali.isEmpty()) return
        personalWordDao.upsert(PersonalWordEntity(phonetic = cleanPhonetic, bengali = cleanBengali))
    }

    suspend fun recordPersonalUsage(phonetic: String, bengali: String) {
        val cleanPhonetic = phonetic.trim().lowercase()
        val cleanBengali = bengali.trim()
        if (cleanPhonetic.length < 2 || cleanBengali.isEmpty()) return
        personalWordDao.incrementUsage(cleanPhonetic, cleanBengali)
    }

    suspend fun deletePersonalWord(id: Int) = personalWordDao.deleteById(id)

    suspend fun addClipboardItem(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 1000) return
        clipboardDao.deleteDuplicateUnpinned(clean)
        clipboardDao.insert(ClipboardItemEntity(text = clean))
    }

    suspend fun setClipboardPinned(id: Int, pinned: Boolean) = clipboardDao.setPinned(id, pinned)
    suspend fun deleteClipboardItem(id: Int) = clipboardDao.deleteById(id)
    suspend fun clearUnpinnedClipboard() = clipboardDao.clearUnpinned()
    suspend fun clearAllClipboard() = clipboardDao.clearAll()

    suspend fun addShortcut(trigger: String, expansion: String) {
        val cleanTrigger = trigger.trim().lowercase()
        val cleanExpansion = expansion.trim()
        if (cleanTrigger.isEmpty() || cleanExpansion.isEmpty()) return
        shortcutDao.upsert(TextShortcutEntity(trigger = cleanTrigger, expansion = cleanExpansion))
    }

    suspend fun deleteShortcut(id: Int) = shortcutDao.deleteById(id)

    suspend fun recordEmojiUse(emoji: String) {
        recentEmojiDao.upsert(RecentEmojiEntity(emoji = emoji, lastUsedAt = System.currentTimeMillis()))
    }
}
