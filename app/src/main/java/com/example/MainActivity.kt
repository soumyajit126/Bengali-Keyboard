package com.example

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.banglakeyboard.data.KeyboardThemeMode
import com.example.banglakeyboard.settings.MainViewModel
import com.example.banglakeyboard.speech.ModelInstallState
import com.example.banglakeyboard.speech.SpeechModelCatalog
import com.example.banglakeyboard.ui.AboutScreen
import com.example.banglakeyboard.ui.DictionaryScreen
import com.example.banglakeyboard.ui.ModelsScreen
import com.example.banglakeyboard.ui.SettingsScreen
import com.example.banglakeyboard.ui.SetupScreen
import com.example.ui.theme.LipiTheme

enum class LipiDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SETUP("setup", R.string.nav_setup, Icons.Filled.Keyboard, Icons.Outlined.Keyboard),
    MODELS("models", R.string.nav_models, Icons.Filled.Mic, Icons.Outlined.Mic),
    WORDS("words", R.string.nav_dictionary, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
    ABOUT("about", R.string.nav_about, Icons.Filled.Info, Icons.Outlined.Info)
}

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }

    private var initialTabState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initialTabState.value = intent?.getStringExtra(EXTRA_OPEN_TAB)

        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                KeyboardThemeMode.DARK -> true
                KeyboardThemeMode.LIGHT -> false
                KeyboardThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LipiTheme(darkTheme = darkTheme) {
                LipiCompanionApp(
                    viewModel = viewModel,
                    isSystemDark = isSystemInDarkTheme(),
                    requestedTab = initialTabState.value,
                    onConsumeRequestedTab = { initialTabState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        initialTabState.value = intent.getStringExtra(EXTRA_OPEN_TAB)
    }
}

@Composable
private fun LipiCompanionApp(
    viewModel: MainViewModel,
    isSystemDark: Boolean,
    requestedTab: String?,
    onConsumeRequestedTab: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val systemStatus by viewModel.systemStatus.collectAsStateWithLifecycle()
    val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
    val personalWords by viewModel.personalWords.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val sandboxInput by viewModel.sandboxInput.collectAsStateWithLifecycle()
    val sandboxOutput by viewModel.sandboxOutput.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(LipiDestination.SETUP) }

    if (requestedTab != null) {
        val target = when (requestedTab) {
            "models" -> LipiDestination.MODELS
            "words" -> LipiDestination.WORDS
            "settings" -> LipiDestination.SETTINGS
            "about" -> LipiDestination.ABOUT
            else -> LipiDestination.SETUP
        }
        currentDestination = target
        onConsumeRequestedTab()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemStatus()
    }

    val primaryModelState = modelStates[SpeechModelCatalog.BENGALI_STREAMING_ZIPFORMER.id]
        ?: ModelInstallState.NotInstalled

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        LipiDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        LipiDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }

                when (currentDestination) {
                    LipiDestination.SETUP -> SetupScreen(
                        status = systemStatus,
                        primaryModelState = primaryModelState,
                        sandboxInput = sandboxInput,
                        sandboxOutput = sandboxOutput,
                        onSandboxInputChange = viewModel::updateSandboxInput,
                        onRequestMicPermission = {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onNavigateToModels = { currentDestination = LipiDestination.MODELS }
                    )

                    LipiDestination.MODELS -> ModelsScreen(
                        modelStates = modelStates,
                        onDownload = viewModel::startModelDownload,
                        onCancel = viewModel::cancelModelDownload,
                        onDelete = viewModel::deleteModel
                    )

                    LipiDestination.WORDS -> DictionaryScreen(
                        personalWords = personalWords,
                        shortcuts = shortcuts,
                        clipboardItems = clipboardItems,
                        clipboardEnabled = settings.clipboardHistoryEnabled,
                        onAddWord = viewModel::addPersonalWord,
                        onDeleteWord = viewModel::deletePersonalWord,
                        onAddShortcut = viewModel::addShortcut,
                        onDeleteShortcut = viewModel::deleteShortcut,
                        onToggleClipboardEnabled = viewModel::setClipboardHistoryEnabled,
                        onTogglePinClipboard = viewModel::togglePinClipboard,
                        onDeleteClipboard = viewModel::deleteClipboard,
                        onClearClipboard = viewModel::clearAllClipboard
                    )

                    LipiDestination.SETTINGS -> SettingsScreen(
                        settings = settings,
                        isSystemDark = isSystemDark,
                        onThemeModeChange = viewModel::setThemeMode,
                        onInputModeChange = viewModel::setDefaultInputMode,
                        onDirectLayoutStyleChange = viewModel::setDirectLayoutStyle,
                        onSpacebarSwipeChange = viewModel::setSpacebarSwipeEnabled,
                        onEnglishAutocorrectChange = viewModel::setEnglishAutocorrectEnabled,
                        onHeightChange = viewModel::setKeyboardHeight,
                        onSpacingChange = viewModel::setKeySpacing,
                        onShowNumberRowChange = viewModel::setShowNumberRow,
                        onHapticChange = viewModel::setHapticEnabled,
                        onVibrationMsChange = viewModel::setVibrationDurationMs,
                        onSoundChange = viewModel::setSoundEnabled,
                        onAutoSpaceChange = viewModel::setAutoSpace,
                        onBengaliDigitsChange = viewModel::setConvertBengaliDigits,
                        onPeriodToDandaChange = viewModel::setConvertPeriodToDanda,
                        onVoiceAutoPunctuationChange = viewModel::setVoiceAutoPunctuation,
                        onOpenAbout = { currentDestination = LipiDestination.ABOUT }
                    )

                    LipiDestination.ABOUT -> AboutScreen()
                }
            }
        }
    }
}
