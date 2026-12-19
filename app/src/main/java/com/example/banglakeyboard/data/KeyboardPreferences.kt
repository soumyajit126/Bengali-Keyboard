package com.example.banglakeyboard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lipiDataStore: DataStore<Preferences> by preferencesDataStore(name = "lipi_prefs")

enum class KeyboardThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

/**
 * Cycle order strictly follows:
 * English → Bengali Phonetic → Direct Bengali → English
 */
enum class InputMode(val shortLabel: String, val displayName: String, val badgeLabel: String) {
    ENGLISH("EN", "EN", "English"),
    PHONETIC("অ→A", "বাংলা (Phonetic)", "বাংলা (Phonetic)"),
    DIRECT("কখ", "বাংলা (Letters)", "বাংলা (Letters)");

    fun next(): InputMode {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }

    fun previous(): InputMode {
        val values = entries
        return values[(ordinal - 1 + values.size) % values.size]
    }
}

enum class DirectBengaliLayoutStyle(val label: String, val subtitle: String) {
    PROBHAT("Probhat", "Phonetic-adjacent Bengali letter arrangement"),
    ALPHABETIC("বর্ণমালা", "Grouped alphabetical vowels & consonants")
}

data class KeyboardSettings(
    val themeMode: KeyboardThemeMode = KeyboardThemeMode.SYSTEM,
    val defaultInputMode: InputMode = InputMode.PHONETIC,
    val directLayoutStyle: DirectBengaliLayoutStyle = DirectBengaliLayoutStyle.PROBHAT,
    val spacebarSwipeEnabled: Boolean = true,
    val englishAutocorrectEnabled: Boolean = true,
    val keyboardHeightDp: Float = 264f,
    val keySpacingDp: Float = 5f,
    val showNumberRow: Boolean = true,
    val hapticEnabled: Boolean = true,
    val vibrationDurationMs: Int = 18,
    val soundEnabled: Boolean = false,
    val clipboardHistoryEnabled: Boolean = true,
    val autoSpaceAfterPunctuation: Boolean = true,
    val convertBengaliDigits: Boolean = true,
    val voiceAutoPunctuation: Boolean = true,
    val convertPeriodToDanda: Boolean = true,
    val selectedModelId: String = "streaming-zipformer-bn-vosk-2026-02-09"
)

class KeyboardPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val INPUT_MODE = stringPreferencesKey("input_mode")
        val DIRECT_LAYOUT_STYLE = stringPreferencesKey("direct_layout_style")
        val SPACEBAR_SWIPE = booleanPreferencesKey("spacebar_swipe_enabled")
        val ENGLISH_AUTOCORRECT = booleanPreferencesKey("english_autocorrect_enabled")
        val KEYBOARD_HEIGHT = floatPreferencesKey("keyboard_height_dp")
        val KEY_SPACING = floatPreferencesKey("key_spacing_dp")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val VIBRATION_MS = intPreferencesKey("vibration_ms")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val CLIPBOARD_ENABLED = booleanPreferencesKey("clipboard_enabled")
        val AUTO_SPACE = booleanPreferencesKey("auto_space")
        val BENGALI_DIGITS = booleanPreferencesKey("bengali_digits")
        val VOICE_PUNCTUATION = booleanPreferencesKey("voice_punctuation")
        val PERIOD_TO_DANDA = booleanPreferencesKey("period_to_danda")
        val SELECTED_MODEL = stringPreferencesKey("selected_model_id")
    }

    val settingsFlow: Flow<KeyboardSettings> = context.lipiDataStore.data.map { prefs ->
        KeyboardSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { KeyboardThemeMode.valueOf(it) }.getOrNull() }
                ?: KeyboardThemeMode.SYSTEM,
            defaultInputMode = prefs[Keys.INPUT_MODE]?.let { runCatching { InputMode.valueOf(it) }.getOrNull() }
                ?: InputMode.PHONETIC,
            directLayoutStyle = prefs[Keys.DIRECT_LAYOUT_STYLE]?.let {
                runCatching { DirectBengaliLayoutStyle.valueOf(it) }.getOrNull()
            } ?: DirectBengaliLayoutStyle.PROBHAT,
            spacebarSwipeEnabled = prefs[Keys.SPACEBAR_SWIPE] ?: true,
            englishAutocorrectEnabled = prefs[Keys.ENGLISH_AUTOCORRECT] ?: true,
            keyboardHeightDp = (prefs[Keys.KEYBOARD_HEIGHT] ?: 264f).coerceIn(220f, 340f),
            keySpacingDp = (prefs[Keys.KEY_SPACING] ?: 5f).coerceIn(2f, 10f),
            showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: true,
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            vibrationDurationMs = (prefs[Keys.VIBRATION_MS] ?: 18).coerceIn(5, 60),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: false,
            clipboardHistoryEnabled = prefs[Keys.CLIPBOARD_ENABLED] ?: true,
            autoSpaceAfterPunctuation = prefs[Keys.AUTO_SPACE] ?: true,
            convertBengaliDigits = prefs[Keys.BENGALI_DIGITS] ?: true,
            voiceAutoPunctuation = prefs[Keys.VOICE_PUNCTUATION] ?: true,
            convertPeriodToDanda = prefs[Keys.PERIOD_TO_DANDA] ?: true,
            selectedModelId = prefs[Keys.SELECTED_MODEL] ?: "streaming-zipformer-bn-vosk-2026-02-09"
        )
    }

    suspend fun setThemeMode(mode: KeyboardThemeMode) = context.lipiDataStore.edit {
        it[Keys.THEME_MODE] = mode.name
    }

    suspend fun setInputMode(mode: InputMode) = context.lipiDataStore.edit {
        it[Keys.INPUT_MODE] = mode.name
    }

    suspend fun setDirectLayoutStyle(style: DirectBengaliLayoutStyle) = context.lipiDataStore.edit {
        it[Keys.DIRECT_LAYOUT_STYLE] = style.name
    }

    suspend fun setSpacebarSwipeEnabled(enabled: Boolean) = context.lipiDataStore.edit {
        it[Keys.SPACEBAR_SWIPE] = enabled
    }

    suspend fun setEnglishAutocorrectEnabled(enabled: Boolean) = context.lipiDataStore.edit {
        it[Keys.ENGLISH_AUTOCORRECT] = enabled
    }

    suspend fun setKeyboardHeight(heightDp: Float) = context.lipiDataStore.edit {
        it[Keys.KEYBOARD_HEIGHT] = heightDp.coerceIn(220f, 340f)
    }

    suspend fun setKeySpacing(spacingDp: Float) = context.lipiDataStore.edit {
        it[Keys.KEY_SPACING] = spacingDp.coerceIn(2f, 10f)
    }

    suspend fun setShowNumberRow(show: Boolean) = context.lipiDataStore.edit {
        it[Keys.SHOW_NUMBER_ROW] = show
    }

    suspend fun setHapticEnabled(enabled: Boolean) = context.lipiDataStore.edit {
        it[Keys.HAPTIC_ENABLED] = enabled
    }

    suspend fun setVibrationDurationMs(ms: Int) = context.lipiDataStore.edit {
        it[Keys.VIBRATION_MS] = ms.coerceIn(5, 60)
    }

    suspend fun setSoundEnabled(enabled: Boolean) = context.lipiDataStore.edit {
        it[Keys.SOUND_ENABLED] = enabled
    }

    suspend fun setClipboardHistoryEnabled(enabled: Boolean) = context.lipiDataStore.edit {
        it[Keys.CLIPBOARD_ENABLED] = enabled
    }

    suspend fun setAutoSpace(enabled: Boolean) = context.lipiDataStore.edit {
        it[Keys.AUTO_SPACE] = enabled
    }

    suspend fun setConvertBengaliDigits(enabled: Boolean) = context.lipiDataStore.edit {
        it[Keys.BENGALI_DIGITS] = enabled
    }

    suspend fun setVoiceAutoPunctuation(enabled: Boolean) = context.lipiDataStore.edit {
        it[Keys.VOICE_PUNCTUATION] = enabled
    }

    suspend fun setConvertPeriodToDanda(enabled: Boolean) = context.lipiDataStore.edit {
        it[Keys.PERIOD_TO_DANDA] = enabled
    }

    suspend fun setSelectedModelId(id: String) = context.lipiDataStore.edit {
        it[Keys.SELECTED_MODEL] = id
    }
}
