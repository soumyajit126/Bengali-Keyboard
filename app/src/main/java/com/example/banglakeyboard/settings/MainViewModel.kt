package com.example.banglakeyboard.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.banglakeyboard.LipiApplication
import com.example.banglakeyboard.data.ClipboardItemEntity
import com.example.banglakeyboard.data.DirectBengaliLayoutStyle
import com.example.banglakeyboard.data.InputMode
import com.example.banglakeyboard.data.KeyboardSettings
import com.example.banglakeyboard.data.KeyboardThemeMode
import com.example.banglakeyboard.data.PersonalWordEntity
import com.example.banglakeyboard.data.TextShortcutEntity
import com.example.banglakeyboard.speech.ModelInstallState
import com.example.banglakeyboard.speech.SpeechModelCatalog
import com.example.banglakeyboard.speech.SpeechModelSpec
import com.example.banglakeyboard.transliteration.PhoneticEngine
import com.example.banglakeyboard.utils.ImeStatusHelper
import com.example.banglakeyboard.utils.ImeSystemStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LipiApplication
    private val repository = app.repository
    val modelManager = app.modelManager
    private val phoneticEngine = PhoneticEngine()

    val settings: StateFlow<KeyboardSettings> = repository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        KeyboardSettings()
    )

    val personalWords: StateFlow<List<PersonalWordEntity>> = repository.personalWordsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val shortcuts: StateFlow<List<TextShortcutEntity>> = repository.shortcutsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val clipboardItems: StateFlow<List<ClipboardItemEntity>> = repository.clipboardItemsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val modelStates: StateFlow<Map<String, ModelInstallState>> = modelManager.states

    private val _systemStatus = MutableStateFlow(ImeStatusHelper.queryStatus(application))
    val systemStatus: StateFlow<ImeSystemStatus> = _systemStatus.asStateFlow()

    private val _sandboxInput = MutableStateFlow("kemon acho")
    val sandboxInput: StateFlow<String> = _sandboxInput.asStateFlow()

    private val _sandboxOutput = MutableStateFlow(phoneticEngine.transliteratePhrase("kemon acho"))
    val sandboxOutput: StateFlow<String> = _sandboxOutput.asStateFlow()

    fun refreshSystemStatus() {
        _systemStatus.value = ImeStatusHelper.queryStatus(app)
        modelManager.refreshAllStates()
    }

    fun updateSandboxInput(text: String) {
        _sandboxInput.value = text
        _sandboxOutput.value = phoneticEngine.transliteratePhrase(text)
    }

    fun setThemeMode(mode: KeyboardThemeMode) = viewModelScope.launch {
        repository.preferences.setThemeMode(mode)
    }

    fun setDefaultInputMode(mode: InputMode) = viewModelScope.launch {
        repository.preferences.setInputMode(mode)
    }

    fun setDirectLayoutStyle(style: DirectBengaliLayoutStyle) = viewModelScope.launch {
        repository.preferences.setDirectLayoutStyle(style)
    }

    fun setSpacebarSwipeEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setSpacebarSwipeEnabled(enabled)
    }

    fun setEnglishAutocorrectEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setEnglishAutocorrectEnabled(enabled)
    }

    fun setKeyboardHeight(dp: Float) = viewModelScope.launch {
        repository.preferences.setKeyboardHeight(dp)
    }

    fun setKeySpacing(dp: Float) = viewModelScope.launch {
        repository.preferences.setKeySpacing(dp)
    }

    fun setShowNumberRow(show: Boolean) = viewModelScope.launch {
        repository.preferences.setShowNumberRow(show)
    }

    fun setHapticEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setHapticEnabled(enabled)
    }

    fun setVibrationDurationMs(ms: Int) = viewModelScope.launch {
        repository.preferences.setVibrationDurationMs(ms)
    }

    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setSoundEnabled(enabled)
    }

    fun setClipboardHistoryEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setClipboardHistoryEnabled(enabled)
    }

    fun setAutoSpace(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setAutoSpace(enabled)
    }

    fun setConvertBengaliDigits(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setConvertBengaliDigits(enabled)
    }

    fun setVoiceAutoPunctuation(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setVoiceAutoPunctuation(enabled)
    }

    fun setConvertPeriodToDanda(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setConvertPeriodToDanda(enabled)
    }

    fun addPersonalWord(phonetic: String, bengali: String) = viewModelScope.launch {
        repository.addPersonalWord(phonetic, bengali)
    }

    fun deletePersonalWord(id: Int) = viewModelScope.launch {
        repository.deletePersonalWord(id)
    }

    fun addShortcut(trigger: String, expansion: String) = viewModelScope.launch {
        repository.addShortcut(trigger, expansion)
    }

    fun deleteShortcut(id: Int) = viewModelScope.launch {
        repository.deleteShortcut(id)
    }

    fun togglePinClipboard(item: ClipboardItemEntity) = viewModelScope.launch {
        repository.setClipboardPinned(item.id, !item.isPinned)
    }

    fun deleteClipboard(id: Int) = viewModelScope.launch {
        repository.deleteClipboardItem(id)
    }

    fun clearAllClipboard() = viewModelScope.launch {
        repository.clearAllClipboard()
    }

    fun startModelDownload(spec: SpeechModelSpec = SpeechModelCatalog.BENGALI_STREAMING_ZIPFORMER) {
        modelManager.startDownload(spec)
    }

    fun cancelModelDownload(specId: String) {
        modelManager.cancelDownload(specId)
    }

    fun deleteModel(spec: SpeechModelSpec) = viewModelScope.launch {
        modelManager.deleteModel(spec)
        app.speechEngine.release()
    }
}
