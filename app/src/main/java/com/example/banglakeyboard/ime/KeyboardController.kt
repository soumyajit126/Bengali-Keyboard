package com.example.banglakeyboard.ime

import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.example.banglakeyboard.data.DirectBengaliLayoutStyle
import com.example.banglakeyboard.data.InputMode
import com.example.banglakeyboard.data.KeyboardRepository
import com.example.banglakeyboard.data.KeyboardSettings
import com.example.banglakeyboard.speech.OfflineSpeechEngine
import com.example.banglakeyboard.speech.SpeechState
import com.example.banglakeyboard.transliteration.PhoneticEngine
import com.example.banglakeyboard.transliteration.SuggestionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KeyboardUiState(
    val mode: InputMode = InputMode.PHONETIC,
    val directLayoutStyle: DirectBengaliLayoutStyle = DirectBengaliLayoutStyle.PROBHAT,
    val layer: KeyboardLayer = KeyboardLayer.ALPHA,
    val panel: KeyboardPanel = KeyboardPanel.KEYS,
    val shifted: Boolean = false,
    val capsLock: Boolean = false,
    val composingRaw: String = "",
    val composingPreview: String = "",
    val suggestions: List<String> = listOf("আমি", "তুমি", "কেমন", "ভালো", "ধন্যবাদ", "বাংলা"),
    val isPasswordField: Boolean = false,
    val imeActionLabel: String = "↵",
    val activeVoicePartial: String = "",
    val activeVoiceCommitted: String = "",
    val voiceStatusMessage: String? = null,
    val modeSwitchBanner: String? = null,
    val lastSwitchDirection: Int = 1 // 1 = forward/right, -1 = backward/left
)

/**
 * Central state & input controller for the real Android InputMethodService.
 * Respects password/sensitive fields: never records passwords to clipboard or personal dictionary.
 */
class KeyboardController(
    private val scope: CoroutineScope,
    private val repository: KeyboardRepository,
    private val speechEngine: OfflineSpeechEngine,
    private val feedbackManager: FeedbackManager,
    private val onRequestMicPermission: () -> Unit,
    private val onOpenModelsScreen: () -> Unit,
    private val onOpenSettingsScreen: () -> Unit
) {
    private val phoneticEngine = PhoneticEngine()
    private val suggestionEngine = SuggestionEngine(phoneticEngine)

    private val _uiState = MutableStateFlow(KeyboardUiState())
    val uiState: StateFlow<KeyboardUiState> = _uiState.asStateFlow()

    val speechState: StateFlow<SpeechState> = speechEngine.state
    val voiceAmplitude: StateFlow<Float> = speechEngine.amplitude

    private var currentInputConnection: InputConnection? = null
    private var currentEditorInfo: EditorInfo? = null
    private var currentSettings: KeyboardSettings = KeyboardSettings()
    private var personalWordMap: Map<String, List<String>> = emptyMap()
    private var shortcutMap: Map<String, String> = emptyMap()
    private var lastCommittedWord: String? = null
    private var lastShiftTapTime: Long = 0L
    private var voiceJob: Job? = null
    private var bannerJob: Job? = null
    private var directWordBuffer: StringBuilder = StringBuilder()

    fun updateSettings(settings: KeyboardSettings) {
        currentSettings = settings
        _uiState.update { state ->
            state.copy(
                mode = if (state.composingRaw.isEmpty()) settings.defaultInputMode else state.mode,
                directLayoutStyle = settings.directLayoutStyle
            )
        }
        refreshSuggestions()
    }

    fun updatePersonalWords(map: Map<String, List<String>>) {
        personalWordMap = map
        refreshSuggestions()
    }

    fun updateShortcuts(map: Map<String, String>) {
        shortcutMap = map
        refreshSuggestions()
    }

    fun onStartInputView(ic: InputConnection?, editorInfo: EditorInfo?) {
        currentInputConnection = ic
        currentEditorInfo = editorInfo

        val isPassword = isSensitiveInputType(editorInfo?.inputType ?: 0)
        val actionLabel = resolveActionLabel(editorInfo)

        directWordBuffer.clear()
        lastCommittedWord = extractPreviousWord(ic)

        _uiState.update {
            it.copy(
                mode = if (isPassword) InputMode.ENGLISH else currentSettings.defaultInputMode,
                layer = KeyboardLayer.ALPHA,
                panel = KeyboardPanel.KEYS,
                shifted = false,
                capsLock = false,
                composingRaw = "",
                composingPreview = "",
                isPasswordField = isPassword,
                imeActionLabel = actionLabel,
                voiceStatusMessage = null
            )
        }
        refreshSuggestions()
    }

    fun onFinishInputView() {
        stopVoiceTyping()
        commitComposingIfAny(appendSpace = false)
        currentInputConnection = null
        currentEditorInfo = null
    }

    fun onKeyPress(key: KeySpec) {
        val ic = currentInputConnection ?: return
        feedbackManager.performKeyFeedback(
            hapticEnabled = currentSettings.hapticEnabled,
            vibrationDurationMs = currentSettings.vibrationDurationMs,
            soundEnabled = currentSettings.soundEnabled,
            isSpecialKey = key.type != KeyType.CHAR
        )

        when (key.type) {
            KeyType.CHAR -> handleCharInput(ic, key.output)
            KeyType.PERIOD -> handlePeriodInput(ic, key.output)
            KeyType.SPACE -> handleSpace(ic)
            KeyType.BACKSPACE -> handleBackspace(ic)
            KeyType.ENTER -> handleEnter(ic)
            KeyType.SHIFT -> handleShift()
            KeyType.SYMBOLS -> toggleSymbols()
            KeyType.LANGUAGE -> cycleLanguageMode()
            KeyType.EMOJI -> {
                commitComposingIfAny(appendSpace = false)
                onPanelSelected(KeyboardPanel.EMOJI)
            }
        }
    }

    fun onAlternativeSelected(text: String) {
        val ic = currentInputConnection ?: return
        feedbackManager.performKeyFeedback(
            hapticEnabled = currentSettings.hapticEnabled,
            vibrationDurationMs = currentSettings.vibrationDurationMs,
            soundEnabled = currentSettings.soundEnabled
        )
        handleCharInput(ic, text)
    }

    fun onSuggestionSelected(word: String) {
        val ic = currentInputConnection ?: return
        feedbackManager.performKeyFeedback(
            hapticEnabled = currentSettings.hapticEnabled,
            vibrationDurationMs = currentSettings.vibrationDurationMs,
            soundEnabled = currentSettings.soundEnabled,
            isSpecialKey = true
        )
        val raw = _uiState.value.composingRaw
        if (raw.isNotEmpty() && !_uiState.value.isPasswordField) {
            scope.launch(Dispatchers.IO) {
                repository.recordPersonalUsage(raw, word)
            }
        }
        if (_uiState.value.mode == InputMode.DIRECT && directWordBuffer.isNotEmpty()) {
            ic.deleteSurroundingText(directWordBuffer.length, 0)
            directWordBuffer.clear()
        }
        ic.commitText("$word ", 1)
        lastCommittedWord = word
        _uiState.update { it.copy(composingRaw = "", composingPreview = "") }
        refreshSuggestions()
    }

    fun onEmojiSelected(emoji: String) {
        val ic = currentInputConnection ?: return
        feedbackManager.performKeyFeedback(
            hapticEnabled = currentSettings.hapticEnabled,
            vibrationDurationMs = currentSettings.vibrationDurationMs,
            soundEnabled = currentSettings.soundEnabled
        )
        commitComposingIfAny(appendSpace = false)
        ic.commitText(emoji, 1)
        if (!_uiState.value.isPasswordField) {
            scope.launch(Dispatchers.IO) {
                repository.recordEmojiUse(emoji)
            }
        }
    }

    fun onClipboardItemSelected(text: String) {
        val ic = currentInputConnection ?: return
        commitComposingIfAny(appendSpace = false)
        ic.commitText(text, 1)
        _uiState.update { it.copy(panel = KeyboardPanel.KEYS) }
    }

    fun onPanelSelected(panel: KeyboardPanel) {
        if (panel != KeyboardPanel.VOICE) {
            stopVoiceTyping()
        }
        _uiState.update { state ->
            state.copy(panel = if (state.panel == panel && panel != KeyboardPanel.KEYS) KeyboardPanel.KEYS else panel)
        }
    }

    fun setMode(mode: InputMode, direction: Int = 1, showBanner: Boolean = false) {
        commitComposingIfAny(appendSpace = false)
        directWordBuffer.clear()
        _uiState.update {
            it.copy(
                mode = mode,
                layer = KeyboardLayer.ALPHA,
                panel = KeyboardPanel.KEYS,
                shifted = false,
                capsLock = false,
                lastSwitchDirection = direction,
                modeSwitchBanner = if (showBanner) mode.badgeLabel else null
            )
        }
        if (showBanner) {
            bannerJob?.cancel()
            bannerJob = scope.launch {
                delay(950L)
                _uiState.update { it.copy(modeSwitchBanner = null) }
            }
        }
        scope.launch { repository.preferences.setInputMode(mode) }
        refreshSuggestions()
    }

    /**
     * Cycles keyboard modes on horizontal spacebar swipe:
     *   direction > 0 (Swipe RIGHT): English → Bengali Phonetic → Direct Bengali → English
     *   direction < 0 (Swipe LEFT):  English → Direct Bengali → Bengali Phonetic → English
     */
    fun switchModeBySwipe(direction: Int) {
        if (!currentSettings.spacebarSwipeEnabled) return
        val next = if (direction >= 0) _uiState.value.mode.next() else _uiState.value.mode.previous()
        feedbackManager.performKeyFeedback(
            hapticEnabled = currentSettings.hapticEnabled,
            vibrationDurationMs = (currentSettings.vibrationDurationMs * 0.7f).toInt().coerceAtLeast(8),
            soundEnabled = false,
            isSpecialKey = true
        )
        setMode(next, direction = if (direction >= 0) 1 else -1, showBanner = true)
    }

    fun toggleThemeQuick() {
        val next = when (currentSettings.themeMode) {
            com.example.banglakeyboard.data.KeyboardThemeMode.DARK -> com.example.banglakeyboard.data.KeyboardThemeMode.LIGHT
            else -> com.example.banglakeyboard.data.KeyboardThemeMode.DARK
        }
        scope.launch { repository.preferences.setThemeMode(next) }
    }

    fun openSettings() {
        onOpenSettingsScreen()
    }

    fun openModelsManager() {
        stopVoiceTyping()
        onOpenModelsScreen()
    }

    fun requestMicPermission() {
        onRequestMicPermission()
    }

    fun moveCursorBy(steps: Int) {
        val ic = currentInputConnection ?: return
        val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(steps).coerceAtMost(3)) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    fun toggleVoiceTyping() {
        if (_uiState.value.isPasswordField) {
            _uiState.update { it.copy(voiceStatusMessage = "Voice typing is disabled in password fields for privacy.") }
            return
        }
        if (_uiState.value.panel == KeyboardPanel.VOICE && voiceJob?.isActive == true) {
            stopVoiceTyping()
            _uiState.update { it.copy(panel = KeyboardPanel.KEYS) }
            return
        }
        startVoiceTyping()
    }

    fun startVoiceTyping() {
        if (_uiState.value.isPasswordField) return
        commitComposingIfAny(appendSpace = false)
        _uiState.update {
            it.copy(
                panel = KeyboardPanel.VOICE,
                activeVoicePartial = "",
                activeVoiceCommitted = "",
                voiceStatusMessage = null
            )
        }
        voiceJob?.cancel()
        voiceJob = scope.launch {
            speechEngine.startListening(
                onPartialResult = { partial ->
                    _uiState.update { it.copy(activeVoicePartial = partial) }
                    currentInputConnection?.setComposingText(partial, 1)
                },
                onFinalResult = { finalSegment ->
                    val ic = currentInputConnection
                    ic?.commitText("$finalSegment ", 1)
                    lastCommittedWord = finalSegment.split(" ").lastOrNull()
                    _uiState.update { state ->
                        val combined = if (state.activeVoiceCommitted.isEmpty()) finalSegment
                        else "${state.activeVoiceCommitted} $finalSegment"
                        state.copy(
                            activeVoicePartial = "",
                            activeVoiceCommitted = combined
                        )
                    }
                }
            )
        }
    }

    fun stopVoiceTyping() {
        speechEngine.stopListening()
        voiceJob?.cancel()
        voiceJob = null
        currentInputConnection?.finishComposingText()
        _uiState.update { it.copy(activeVoicePartial = "") }
    }

    fun insertVoicePunctuation(punctuation: String) {
        val ic = currentInputConnection ?: return
        ic.finishComposingText()
        ic.commitText("$punctuation ", 1)
    }

    private fun handleCharInput(ic: InputConnection, text: String) {
        val state = _uiState.value
        val usePhonetic = state.mode == InputMode.PHONETIC &&
            state.layer == KeyboardLayer.ALPHA &&
            !state.isPasswordField &&
            text.length == 1 && (text[0].isLetter() || text[0] == '^' || text[0] == ':')

        if (usePhonetic) {
            val updatedRaw = state.composingRaw + text
            val candidates = suggestionEngine.getSuggestionsForPhonetic(
                composingText = updatedRaw,
                personalWords = personalWordMap,
                shortcuts = shortcutMap,
                previousWord = lastCommittedWord,
                convertDigits = currentSettings.convertBengaliDigits
            )
            val preview = candidates.firstOrNull { it != updatedRaw } ?: phoneticEngine.transliterate(updatedRaw)
            ic.setComposingText(preview, 1)
            _uiState.update {
                it.copy(
                    composingRaw = updatedRaw,
                    composingPreview = preview,
                    suggestions = candidates,
                    shifted = if (state.capsLock) true else false
                )
            }
            return
        }

        if (state.mode == InputMode.ENGLISH &&
            state.layer == KeyboardLayer.ALPHA &&
            !state.isPasswordField &&
            text.length == 1 && text[0].isLetter()
        ) {
            val updatedRaw = state.composingRaw + text
            ic.setComposingText(updatedRaw, 1)
            val suggestions = suggestionEngine.getSuggestionsForEnglish(
                composingText = updatedRaw,
                shortcuts = shortcutMap,
                previousWord = lastCommittedWord,
                autocorrectEnabled = currentSettings.englishAutocorrectEnabled
            )
            _uiState.update {
                it.copy(
                    composingRaw = updatedRaw,
                    composingPreview = updatedRaw,
                    suggestions = suggestions,
                    shifted = if (state.capsLock) true else false
                )
            }
            return
        }

        // Direct Bengali / symbols / password field
        commitComposingIfAny(appendSpace = false)
        ic.commitText(text, 1)
        if (state.mode == InputMode.DIRECT && text.none { it.isWhitespace() }) {
            directWordBuffer.append(text)
            refreshSuggestions()
        }
        if (state.shifted && !state.capsLock) {
            _uiState.update { it.copy(shifted = false) }
        }
    }

    private fun handlePeriodInput(ic: InputConnection, periodText: String) {
        commitComposingIfAny(appendSpace = false)
        directWordBuffer.clear()
        ic.commitText(periodText, 1)
        if (currentSettings.autoSpaceAfterPunctuation && !_uiState.value.isPasswordField) {
            ic.commitText(" ", 1)
        }
        refreshSuggestions()
    }

    private fun handleSpace(ic: InputConnection) {
        if (_uiState.value.composingRaw.isNotEmpty()) {
            commitComposingIfAny(appendSpace = true)
        } else {
            if (directWordBuffer.isNotEmpty()) {
                val shortcut = shortcutMap[directWordBuffer.toString()]
                if (shortcut != null) {
                    ic.deleteSurroundingText(directWordBuffer.length, 0)
                    ic.commitText("$shortcut ", 1)
                    lastCommittedWord = shortcut
                } else {
                    lastCommittedWord = directWordBuffer.toString()
                    ic.commitText(" ", 1)
                }
                directWordBuffer.clear()
            } else {
                ic.commitText(" ", 1)
            }
            refreshSuggestions()
        }
    }

    fun handleBackspace(ic: InputConnection? = currentInputConnection) {
        val connection = ic ?: return
        val state = _uiState.value
        if (state.composingRaw.isNotEmpty()) {
            val trimmed = state.composingRaw.dropLast(1)
            if (trimmed.isEmpty()) {
                connection.commitText("", 1)
                _uiState.update { it.copy(composingRaw = "", composingPreview = "") }
                refreshSuggestions()
            } else if (state.mode == InputMode.PHONETIC) {
                val candidates = suggestionEngine.getSuggestionsForPhonetic(
                    composingText = trimmed,
                    personalWords = personalWordMap,
                    shortcuts = shortcutMap,
                    previousWord = lastCommittedWord,
                    convertDigits = currentSettings.convertBengaliDigits
                )
                val preview = candidates.firstOrNull { it != trimmed } ?: phoneticEngine.transliterate(trimmed)
                connection.setComposingText(preview, 1)
                _uiState.update { it.copy(composingRaw = trimmed, composingPreview = preview, suggestions = candidates) }
            } else {
                connection.setComposingText(trimmed, 1)
                val suggestions = suggestionEngine.getSuggestionsForEnglish(
                    composingText = trimmed,
                    shortcuts = shortcutMap,
                    previousWord = lastCommittedWord,
                    autocorrectEnabled = currentSettings.englishAutocorrectEnabled
                )
                _uiState.update { it.copy(composingRaw = trimmed, composingPreview = trimmed, suggestions = suggestions) }
            }
            return
        }

        val selected = connection.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            directWordBuffer.clear()
            connection.commitText("", 1)
        } else {
            val beforeCursor = runCatching { connection.getTextBeforeCursor(6, 0)?.toString().orEmpty() }.getOrDefault("")
            val deleteCount = BengaliUnicodeHelper.backspaceDeleteLength(beforeCursor).coerceAtLeast(1)
            if (directWordBuffer.isNotEmpty()) {
                val trim = deleteCount.coerceAtMost(directWordBuffer.length)
                directWordBuffer.setLength(directWordBuffer.length - trim)
            }
            connection.deleteSurroundingText(deleteCount, 0)
        }
        refreshSuggestions()
    }

    private fun handleEnter(ic: InputConnection) {
        commitComposingIfAny(appendSpace = false)
        directWordBuffer.clear()
        val info = currentEditorInfo
        val actionId = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_UNSPECIFIED
        val noEnterAction = info?.imeOptions?.and(EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

        if (!noEnterAction && actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(actionId)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        refreshSuggestions()
    }

    private fun handleShift() {
        val now = System.currentTimeMillis()
        val isDoubleTap = now - lastShiftTapTime < 350L
        lastShiftTapTime = now
        _uiState.update { state ->
            when {
                state.capsLock -> state.copy(shifted = false, capsLock = false)
                isDoubleTap && state.shifted -> state.copy(shifted = true, capsLock = true)
                else -> state.copy(shifted = !state.shifted, capsLock = false)
            }
        }
    }

    private fun toggleSymbols() {
        commitComposingIfAny(appendSpace = false)
        _uiState.update { state ->
            val next = when (state.layer) {
                KeyboardLayer.ALPHA -> KeyboardLayer.SYMBOLS_1
                KeyboardLayer.SYMBOLS_1 -> KeyboardLayer.SYMBOLS_2
                KeyboardLayer.SYMBOLS_2 -> KeyboardLayer.ALPHA
            }
            state.copy(layer = next)
        }
    }

    private fun cycleLanguageMode() {
        val next = _uiState.value.mode.next()
        setMode(next, direction = 1, showBanner = true)
    }

    private fun commitComposingIfAny(appendSpace: Boolean) {
        val ic = currentInputConnection ?: return
        val state = _uiState.value
        val raw = state.composingRaw
        if (raw.isEmpty()) return

        val shortcut = shortcutMap[raw.lowercase()]
        val toCommit = shortcut ?: when (state.mode) {
            InputMode.PHONETIC -> state.composingPreview.ifEmpty { phoneticEngine.transliterate(raw) }
            InputMode.ENGLISH -> if (appendSpace && currentSettings.englishAutocorrectEnabled && !state.isPasswordField) {
                suggestionEngine.getEnglishAutocorrect(raw) ?: raw
            } else raw
            InputMode.DIRECT -> raw
        }

        ic.commitText(if (appendSpace) "$toCommit " else toCommit, 1)
        lastCommittedWord = toCommit
        _uiState.update { it.copy(composingRaw = "", composingPreview = "") }
        refreshSuggestions()
    }

    private fun refreshSuggestions() {
        val state = _uiState.value
        if (state.isPasswordField) {
            _uiState.update { it.copy(suggestions = emptyList()) }
            return
        }
        val list = when (state.mode) {
            InputMode.PHONETIC -> suggestionEngine.getSuggestionsForPhonetic(
                composingText = state.composingRaw,
                personalWords = personalWordMap,
                shortcuts = shortcutMap,
                previousWord = lastCommittedWord,
                convertDigits = currentSettings.convertBengaliDigits
            )
            InputMode.DIRECT -> suggestionEngine.getSuggestionsForDirectBengali(
                currentWord = directWordBuffer.toString(),
                shortcuts = shortcutMap,
                previousWord = lastCommittedWord
            )
            InputMode.ENGLISH -> suggestionEngine.getSuggestionsForEnglish(
                composingText = state.composingRaw,
                shortcuts = shortcutMap,
                previousWord = lastCommittedWord,
                autocorrectEnabled = currentSettings.englishAutocorrectEnabled
            )
        }
        _uiState.update { it.copy(suggestions = list) }
    }

    private fun isSensitiveInputType(inputType: Int): Boolean {
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
    }

    private fun resolveActionLabel(editorInfo: EditorInfo?): String {
        val action = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: return "↵"
        return when (action) {
            EditorInfo.IME_ACTION_SEARCH -> "🔍"
            EditorInfo.IME_ACTION_SEND -> "➤"
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_DONE -> "✓"
            EditorInfo.IME_ACTION_NEXT -> "⇥"
            else -> "↵"
        }
    }

    private fun extractPreviousWord(ic: InputConnection?): String? {
        return try {
            ic?.getTextBeforeCursor(40, 0)?.toString()
                ?.trimEnd()
                ?.split(Regex("\\s+"))
                ?.lastOrNull()
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}
