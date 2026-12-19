package com.example.banglakeyboard

import android.app.Application
import com.example.banglakeyboard.data.KeyboardDatabase
import com.example.banglakeyboard.data.KeyboardPreferences
import com.example.banglakeyboard.data.KeyboardRepository
import com.example.banglakeyboard.speech.SherpaSpeechEngine
import com.example.banglakeyboard.speech.SpeechModelManager

class LipiApplication : Application() {
    val database: KeyboardDatabase by lazy { KeyboardDatabase.getInstance(this) }
    val preferences: KeyboardPreferences by lazy { KeyboardPreferences(this) }
    val repository: KeyboardRepository by lazy { KeyboardRepository(database, preferences) }
    val modelManager: SpeechModelManager by lazy { SpeechModelManager(this) }
    val speechEngine: SherpaSpeechEngine by lazy { SherpaSpeechEngine(this, modelManager) }
}
