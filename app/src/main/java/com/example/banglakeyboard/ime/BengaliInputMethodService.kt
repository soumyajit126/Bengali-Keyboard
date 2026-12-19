package com.example.banglakeyboard.ime

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.banglakeyboard.LipiApplication
import com.example.banglakeyboard.data.KeyboardSettings
import com.example.banglakeyboard.data.KeyboardThemeMode
import com.example.banglakeyboard.speech.SpeechModelCatalog
import com.example.ui.theme.LipiTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Production Android InputMethodService hosting the Lipi Bengali Keyboard via Jetpack Compose.
 * Works across WhatsApp, Telegram, Instagram, Chrome, Gmail, and all Android applications.
 */
class BengaliInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private lateinit var controller: KeyboardController
    private var clipboardManager: ClipboardManager? = null
    private var currentClipboardEnabled = true

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (!currentClipboardEnabled) return@OnPrimaryClipChangedListener
        if (controller.uiState.value.isPasswordField) return@OnPrimaryClipChangedListener
        val text = clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!text.isNullOrBlank()) {
            val app = application as LipiApplication
            serviceScope.launch(Dispatchers.IO) {
                app.repository.addClipboardItem(text)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        val app = application as LipiApplication
        val feedback = FeedbackManager(this)
        controller = KeyboardController(
            scope = serviceScope,
            repository = app.repository,
            speechEngine = app.speechEngine,
            feedbackManager = feedback,
            onRequestMicPermission = {
                val intent = Intent(this, VoicePermissionActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            },
            onOpenModelsScreen = {
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(MainActivity.EXTRA_OPEN_TAB, "models")
                }
                startActivity(intent)
            },
            onOpenSettingsScreen = {
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(MainActivity.EXTRA_OPEN_TAB, "settings")
                }
                startActivity(intent)
            }
        )

        serviceScope.launch {
            app.repository.settingsFlow.collectLatest { settings ->
                currentClipboardEnabled = settings.clipboardHistoryEnabled
                app.speechEngine.autoPunctuation = settings.voiceAutoPunctuation
                app.speechEngine.addTrailingDanda = settings.voiceAutoPunctuation
                app.speechEngine.setModelSpec(SpeechModelCatalog.findById(settings.selectedModelId))
                controller.updateSettings(settings)
            }
        }

        serviceScope.launch {
            app.repository.personalWordsFlow.collectLatest { words ->
                val map = words.groupBy({ it.phonetic.lowercase() }, { it.bengali })
                controller.updatePersonalWords(map)
            }
        }

        serviceScope.launch {
            app.repository.shortcutsFlow.collectLatest { shortcuts ->
                val map = shortcuts.associate { it.trigger.lowercase() to it.expansion }
                controller.updateShortcuts(map)
            }
        }

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        runCatching { clipboardManager?.addPrimaryClipChangedListener(clipboardListener) }
    }

    override fun onCreateInputView(): View {
        val app = application as LipiApplication
        val settingsFlow = app.repository.settingsFlow.stateIn(
            serviceScope, SharingStarted.Eagerly, KeyboardSettings()
        )
        val clipboardFlow = app.repository.clipboardItemsFlow.stateIn(
            serviceScope, SharingStarted.Eagerly, emptyList()
        )
        val emojiFlow = app.repository.recentEmojisFlow.stateIn(
            serviceScope, SharingStarted.Eagerly, emptyList()
        )

        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@BengaliInputMethodService)
            setViewTreeViewModelStoreOwner(this@BengaliInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@BengaliInputMethodService)
            setContent {
                val uiState by controller.uiState.collectAsState()
                val settings by settingsFlow.collectAsState()
                val speechState by controller.speechState.collectAsState()
                val voiceAmp by controller.voiceAmplitude.collectAsState()
                val clipboardItems by clipboardFlow.collectAsState()
                val recentEmojis by emojiFlow.collectAsState()
                val darkTheme = when (settings.themeMode) {
                    KeyboardThemeMode.DARK -> true
                    KeyboardThemeMode.LIGHT -> false
                    KeyboardThemeMode.SYSTEM -> isSystemInDarkTheme()
                }

                LipiTheme(darkTheme = darkTheme) {
                    LipiKeyboardSurface(
                        state = uiState,
                        settings = settings,
                        isDark = darkTheme,
                        speechState = speechState,
                        voiceAmplitude = voiceAmp,
                        clipboardItems = clipboardItems,
                        recentEmojis = recentEmojis,
                        onKeyPress = controller::onKeyPress,
                        onAlternativeSelected = controller::onAlternativeSelected,
                        onBackspaceRepeat = { controller.handleBackspace() },
                        onSuggestionSelected = controller::onSuggestionSelected,
                        onEmojiSelected = controller::onEmojiSelected,
                        onClipboardSelected = controller::onClipboardItemSelected,
                        onClipboardPinToggle = { item ->
                            serviceScope.launch(Dispatchers.IO) {
                                app.repository.setClipboardPinned(item.id, !item.isPinned)
                            }
                        },
                        onClipboardDelete = { id ->
                            serviceScope.launch(Dispatchers.IO) {
                                app.repository.deleteClipboardItem(id)
                            }
                        },
                        onClipboardClearUnpinned = {
                            serviceScope.launch(Dispatchers.IO) {
                                app.repository.clearUnpinnedClipboard()
                            }
                        },
                        onPanelSelected = controller::onPanelSelected,
                        onModeSelected = controller::setMode,
                        onSpacebarSwipe = controller::switchModeBySwipe,
                        onCursorSwipe = controller::moveCursorBy,
                        onToggleVoice = controller::toggleVoiceTyping,
                        onInsertVoicePunctuation = controller::insertVoicePunctuation,
                        onRequestMicPermission = controller::requestMicPermission,
                        onOpenModelsManager = controller::openModelsManager,
                        onToggleTheme = controller::toggleThemeQuick,
                        onOpenSettings = controller::openSettings
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        controller.onStartInputView(currentInputConnection, info)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        controller.onFinishInputView()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipboardListener) }
        controller.stopVoiceTyping()
        serviceScope.cancel()
        store.clear()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }
}
