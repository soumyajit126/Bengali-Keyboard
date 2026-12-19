package com.example.banglakeyboard.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        PersonalWordEntity::class,
        ClipboardItemEntity::class,
        TextShortcutEntity::class,
        RecentEmojiEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KeyboardDatabase : RoomDatabase() {
    abstract fun personalWordDao(): PersonalWordDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun textShortcutDao(): TextShortcutDao
    abstract fun recentEmojiDao(): RecentEmojiDao

    companion object {
        @Volatile
        private var INSTANCE: KeyboardDatabase? = null

        fun getInstance(context: Context): KeyboardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KeyboardDatabase::class.java,
                    "lipi_keyboard.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val instance = getInstance(context.applicationContext)
                                seedDefaults(instance)
                            }
                        }
                    })
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private suspend fun seedDefaults(db: KeyboardDatabase) {
            val shortcutDao = db.textShortcutDao()
            shortcutDao.upsert(TextShortcutEntity(trigger = "dhn", expansion = "ধন্যবাদ"))
            shortcutDao.upsert(TextShortcutEntity(trigger = "nm", expansion = "নমস্কার"))
            shortcutDao.upsert(TextShortcutEntity(trigger = "salam", expansion = "আসসালামু আলাইকুম"))
            shortcutDao.upsert(TextShortcutEntity(trigger = "shb", expansion = "শুভ সকাল"))
            shortcutDao.upsert(TextShortcutEntity(trigger = "km", expansion = "কেমন আছো?"))
            val wordDao = db.personalWordDao()
            wordDao.upsert(PersonalWordEntity(phonetic = "kolkata", bengali = "কলকাতা", usageCount = 3))
            wordDao.upsert(PersonalWordEntity(phonetic = "dhaka", bengali = "ঢাকা", usageCount = 3))
            wordDao.upsert(PersonalWordEntity(phonetic = "soumyajit", bengali = "সৌম্যজিৎ", usageCount = 3))
        }
    }
}
