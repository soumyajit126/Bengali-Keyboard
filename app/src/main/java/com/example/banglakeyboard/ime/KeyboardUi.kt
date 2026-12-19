package com.example.banglakeyboard.ime

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.example.R
import com.example.banglakeyboard.data.ClipboardItemEntity
import com.example.banglakeyboard.data.InputMode
import com.example.banglakeyboard.data.KeyboardSettings
import com.example.banglakeyboard.data.RecentEmojiEntity
import com.example.banglakeyboard.speech.SpeechState
import com.example.ui.theme.HindSiliguri
import com.example.ui.theme.LocalKeyboardPalette
import com.example.ui.theme.PlusJakartaSans
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

@Composable
fun LipiKeyboardSurface(
    state: KeyboardUiState,
    settings: KeyboardSettings,
    isDark: Boolean,
    speechState: SpeechState,
    voiceAmplitude: Float,
    clipboardItems: List<ClipboardItemEntity>,
    recentEmojis: List<RecentEmojiEntity>,
    onKeyPress: (KeySpec) -> Unit,
    onAlternativeSelected: (String) -> Unit,
    onBackspaceRepeat: () -> Unit,
    onSuggestionSelected: (String) -> Unit,
    onEmojiSelected: (String) -> Unit,
    onClipboardSelected: (String) -> Unit,
    onClipboardPinToggle: (ClipboardItemEntity) -> Unit,
    onClipboardDelete: (Int) -> Unit,
    onClipboardClearUnpinned: () -> Unit,
    onPanelSelected: (KeyboardPanel) -> Unit,
    onModeSelected: (InputMode) -> Unit,
    onSpacebarSwipe: (Int) -> Unit,
    onCursorSwipe: (Int) -> Unit,
    onToggleVoice: () -> Unit,
    onInsertVoicePunctuation: (String) -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenModelsManager: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKeyboardPalette.current
    val bodyHeight = settings.keyboardHeightDp.dp
    val spacing = settings.keySpacingDp.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .navigationBarsPadding()
            .padding(bottom = 4.dp)
    ) {
        // Top toolbar & suggestion strip
        if (state.panel == KeyboardPanel.KEYS && (state.composingRaw.isNotEmpty() || state.suggestions.isNotEmpty())) {
            SuggestionBar(
                composingRaw = state.composingRaw,
                mode = state.mode,
                suggestions = state.suggestions,
                isPasswordField = state.isPasswordField,
                onSuggestionSelected = onSuggestionSelected,
                onOpenEmoji = { onPanelSelected(KeyboardPanel.EMOJI) },
                onToggleVoice = onToggleVoice,
                isVoiceActive = speechState is SpeechState.Listening
            )
        } else {
            ToolbarBar(
                activeMode = state.mode,
                activePanel = state.panel,
                isDark = isDark,
                isVoiceActive = speechState is SpeechState.Listening,
                onModeSelected = onModeSelected,
                onPanelSelected = onPanelSelected,
                onToggleVoice = onToggleVoice,
                onToggleTheme = onToggleTheme,
                onOpenSettings = onOpenSettings
            )
        }

        AnimatedContent(
            targetState = state.panel,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "keyboard_panel"
        ) { panel ->
            when (panel) {
                KeyboardPanel.KEYS -> {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AnimatedContent(
                            targetState = Triple(state.mode, state.directLayoutStyle, state.layer),
                            transitionSpec = {
                                val dir = if (state.lastSwitchDirection >= 0) 1 else -1
                                (slideInHorizontally(animationSpec = tween(190)) { fullWidth ->
                                    dir * (fullWidth / 5)
                                } + fadeIn(animationSpec = tween(170))) togetherWith
                                    (slideOutHorizontally(animationSpec = tween(170)) { fullWidth ->
                                        -dir * (fullWidth / 5)
                                    } + fadeOut(animationSpec = tween(140)))
                            },
                            label = "keyboard_mode_layout"
                        ) { (mode, layoutStyle, layer) ->
                            KeyboardKeyGrid(
                                state = state.copy(mode = mode, directLayoutStyle = layoutStyle, layer = layer),
                                settings = settings,
                                bodyHeight = bodyHeight,
                                spacing = spacing,
                                onKeyPress = onKeyPress,
                                onAlternativeSelected = onAlternativeSelected,
                                onBackspaceRepeat = onBackspaceRepeat,
                                onSpacebarSwipe = onSpacebarSwipe,
                                onCursorSwipe = onCursorSwipe
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = state.modeSwitchBanner != null,
                            enter = fadeIn(tween(120)),
                            exit = fadeOut(tween(240)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.voiceSurface.copy(alpha = 0.94f),
                                shadowElevation = 6.dp,
                                modifier = Modifier.testTag("mode_switch_banner")
                            ) {
                                Text(
                                    text = state.modeSwitchBanner.orEmpty(),
                                    fontFamily = HindSiliguri,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                KeyboardPanel.EMOJI -> {
                    EmojiPanelView(
                        recentEmojis = recentEmojis,
                        height = bodyHeight,
                        onEmojiSelected = onEmojiSelected,
                        onBackspace = onBackspaceRepeat,
                        onClose = { onPanelSelected(KeyboardPanel.KEYS) }
                    )
                }

                KeyboardPanel.CLIPBOARD -> {
                    ClipboardPanelView(
                        items = clipboardItems,
                        isPasswordField = state.isPasswordField,
                        height = bodyHeight,
                        onSelect = onClipboardSelected,
                        onTogglePin = onClipboardPinToggle,
                        onDelete = onClipboardDelete,
                        onClearUnpinned = onClipboardClearUnpinned,
                        onClose = { onPanelSelected(KeyboardPanel.KEYS) }
                    )
                }

                KeyboardPanel.VOICE -> {
                    VoiceTypingPanelView(
                        height = bodyHeight,
                        speechState = speechState,
                        amplitude = voiceAmplitude,
                        partialText = state.activeVoicePartial,
                        committedText = state.activeVoiceCommitted,
                        statusMessage = state.voiceStatusMessage,
                        onStopOrToggle = onToggleVoice,
                        onInsertPunctuation = onInsertVoicePunctuation,
                        onBackspace = onBackspaceRepeat,
                        onRequestMicPermission = onRequestMicPermission,
                        onOpenModelsManager = onOpenModelsManager,
                        onClose = { onPanelSelected(KeyboardPanel.KEYS) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolbarBar(
    activeMode: InputMode,
    activePanel: KeyboardPanel,
    isDark: Boolean,
    isVoiceActive: Boolean,
    onModeSelected: (InputMode) -> Unit,
    onPanelSelected: (KeyboardPanel) -> Unit,
    onToggleVoice: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalKeyboardPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(palette.toolbar)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Compact input mode switcher pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(palette.keyFnSurface)
                .padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InputMode.entries.forEach { mode ->
                val selected = mode == activeMode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) palette.accent else Color.Transparent)
                        .clickable { onModeSelected(mode) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("mode_pill_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.shortLabel,
                        fontFamily = HindSiliguri,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = if (selected) palette.onAccent else palette.keyText
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onPanelSelected(KeyboardPanel.EMOJI) },
                modifier = Modifier.testTag("toolbar_emoji_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (activePanel == KeyboardPanel.EMOJI) palette.accent.copy(alpha = 0.2f)
                            else Color.Transparent
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val emojiCd = stringResource(R.string.cd_emoji)
                    Text(
                        text = "😊",
                        fontSize = 19.sp,
                        modifier = Modifier.semantics { contentDescription = emojiCd }
                    )
                }
            }
            IconButton(
                onClick = { onPanelSelected(KeyboardPanel.CLIPBOARD) },
                modifier = Modifier.testTag("toolbar_clipboard_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentPaste,
                    contentDescription = stringResource(R.string.cd_clipboard),
                    tint = if (activePanel == KeyboardPanel.CLIPBOARD) palette.accent else palette.keyHintText,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("toolbar_theme_button")
            ) {
                Icon(
                    imageVector = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = stringResource(R.string.cd_theme_toggle),
                    tint = palette.keyHintText,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("toolbar_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = palette.keyHintText,
                    modifier = Modifier.size(19.dp)
                )
            }
            // Prominent Offline Voice Mic Button (48dp touch target)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onToggleVoice)
                    .testTag("toolbar_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isVoiceActive) palette.voiceActive else palette.voiceSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = stringResource(R.string.cd_mic_button),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionBar(
    composingRaw: String,
    mode: InputMode,
    suggestions: List<String>,
    isPasswordField: Boolean,
    onSuggestionSelected: (String) -> Unit,
    onOpenEmoji: () -> Unit,
    onToggleVoice: () -> Unit,
    isVoiceActive: Boolean
) {
    val palette = LocalKeyboardPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(palette.toolbar)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isPasswordField) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Secure field",
                tint = palette.offlineBadge,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Password mode — privacy protected",
                fontSize = 12.sp,
                color = palette.keyHintText,
                modifier = Modifier.weight(1f)
            )
        } else {
            if (composingRaw.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.keyFnSurface)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = composingRaw,
                        fontFamily = PlusJakartaSans,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.accent,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestions.forEachIndexed { index, suggestion ->
                    val isPrimary = index == 0 && composingRaw.isNotEmpty()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isPrimary) palette.accent.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { onSuggestionSelected(suggestion) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = suggestion,
                            fontFamily = if (mode == InputMode.ENGLISH) PlusJakartaSans else HindSiliguri,
                            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 15.sp,
                            color = if (isPrimary) palette.accent else palette.keyText,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(2.dp))
        IconButton(
            onClick = onOpenEmoji,
            modifier = Modifier.testTag("suggestion_emoji_button")
        ) {
            val emojiCd = stringResource(R.string.cd_emoji)
            Text(
                text = "😊",
                fontSize = 19.sp,
                modifier = Modifier.semantics { contentDescription = emojiCd }
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable(onClick = onToggleVoice)
                .testTag("suggestion_mic_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isVoiceActive) palette.voiceActive else palette.voiceSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = stringResource(R.string.cd_mic_button),
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun KeyboardKeyGrid(
    state: KeyboardUiState,
    settings: KeyboardSettings,
    bodyHeight: Dp,
    spacing: Dp,
    onKeyPress: (KeySpec) -> Unit,
    onAlternativeSelected: (String) -> Unit,
    onBackspaceRepeat: () -> Unit,
    onSpacebarSwipe: (Int) -> Unit,
    onCursorSwipe: (Int) -> Unit
) {
    val rows = remember(
        state.mode,
        state.layer,
        state.shifted,
        settings.convertPeriodToDanda,
        state.directLayoutStyle,
        settings.spacebarSwipeEnabled
    ) {
        KeyboardLayouts.getRows(
            mode = state.mode,
            layer = state.layer,
            shifted = state.shifted,
            convertPeriodToDanda = settings.convertPeriodToDanda,
            directLayoutStyle = state.directLayoutStyle,
            spacebarSwipeEnabled = settings.spacebarSwipeEnabled
        )
    }
    val showNumbers = settings.showNumberRow && state.layer == KeyboardLayer.ALPHA
    val numberRow = remember(state.mode) {
        if (state.mode == InputMode.ENGLISH) KeyboardLayouts.NUMBER_ROW_EN else KeyboardLayouts.NUMBER_ROW_BN
    }
    val totalRows = rows.size + if (showNumbers) 1 else 0
    val rowHeight = ((bodyHeight - spacing * (totalRows + 1)) / totalRows).coerceAtLeast(40.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing, vertical = spacing),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        if (showNumbers) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((rowHeight * 0.86f).coerceAtLeast(36.dp)),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                numberRow.forEach { key ->
                    KeyCap(
                        key = key,
                        isShifted = false,
                        isCapsLock = false,
                        imeActionLabel = state.imeActionLabel,
                        spacebarSwipeEnabled = settings.spacebarSwipeEnabled,
                        onPress = { onKeyPress(key) },
                        onAlternative = onAlternativeSelected,
                        onBackspaceRepeat = onBackspaceRepeat,
                        onSpacebarSwipe = onSpacebarSwipe,
                        onCursorSwipe = onCursorSwipe,
                        modifier = Modifier
                            .weight(key.weight)
                            .fillMaxHeight()
                    )
                }
            }
        }

        rows.forEachIndexed { rowIndex, rowKeys ->
            val horizontalPad = if (state.layer == KeyboardLayer.ALPHA && rowIndex == 1 && rowKeys.size == 9) 14.dp else 0.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .padding(horizontal = horizontalPad),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                rowKeys.forEach { key ->
                    KeyCap(
                        key = key,
                        isShifted = state.shifted,
                        isCapsLock = state.capsLock,
                        imeActionLabel = state.imeActionLabel,
                        spacebarSwipeEnabled = settings.spacebarSwipeEnabled,
                        onPress = { onKeyPress(key) },
                        onAlternative = onAlternativeSelected,
                        onBackspaceRepeat = onBackspaceRepeat,
                        onSpacebarSwipe = onSpacebarSwipe,
                        onCursorSwipe = onCursorSwipe,
                        modifier = Modifier
                            .weight(key.weight)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyCap(
    key: KeySpec,
    isShifted: Boolean,
    isCapsLock: Boolean,
    imeActionLabel: String,
    spacebarSwipeEnabled: Boolean,
    onPress: () -> Unit,
    onAlternative: (String) -> Unit,
    onBackspaceRepeat: () -> Unit,
    onSpacebarSwipe: (Int) -> Unit,
    onCursorSwipe: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKeyboardPalette.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var showAlternatives by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.6f),
        label = "key_scale"
    )

    val bgColor = when {
        key.type == KeyType.ENTER -> palette.accent
        key.type == KeyType.SHIFT && (isShifted || isCapsLock) -> palette.accent.copy(alpha = 0.22f)
        isPressed -> palette.keyPressed
        key.type == KeyType.CHAR || key.type == KeyType.SPACE || key.type == KeyType.PERIOD -> palette.keySurface
        else -> palette.keyFnSurface
    }

    val textColor = when {
        key.type == KeyType.ENTER -> palette.onAccent
        key.type == KeyType.SHIFT && (isShifted || isCapsLock) -> palette.accent
        else -> palette.keyText
    }

    val swipeThresholdPx = with(density) { 42.dp.toPx() }
    val tapCancelPx = with(density) { 16.dp.toPx() }
    val cursorStepPx = with(density) { 14.dp.toPx() }

    val gestureModifier = if (key.type == KeyType.SPACE) {
        Modifier
            .testTag("spacebar_key")
            .pointerInput(spacebarSwipeEnabled, swipeThresholdPx, tapCancelPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val press = androidx.compose.foundation.interaction.PressInteraction.Press(down.position)
                    interactionSource.tryEmit(press)
                    val startX = down.position.x
                    var maxAbsDx = 0f
                    var cursorAccum = 0f
                    var lastX = startX
                    var didSwitch = false
                    var pointerId = down.id

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            val releasedCleanly = !didSwitch && maxAbsDx < tapCancelPx
                            interactionSource.tryEmit(
                                if (releasedCleanly) {
                                    androidx.compose.foundation.interaction.PressInteraction.Release(press)
                                } else {
                                    androidx.compose.foundation.interaction.PressInteraction.Cancel(press)
                                }
                            )
                            if (releasedCleanly) {
                                onPress()
                            }
                            break
                        }

                        val totalDx = change.position.x - startX
                        val deltaX = change.position.x - lastX
                        lastX = change.position.x
                        val absDx = kotlin.math.abs(totalDx)
                        if (absDx > maxAbsDx) maxAbsDx = absDx

                        if (spacebarSwipeEnabled) {
                            if (!didSwitch && absDx >= swipeThresholdPx) {
                                didSwitch = true
                                change.consume()
                                interactionSource.tryEmit(
                                    androidx.compose.foundation.interaction.PressInteraction.Cancel(press)
                                )
                                onSpacebarSwipe(if (totalDx > 0f) 1 else -1)
                            } else if (absDx >= tapCancelPx) {
                                change.consume()
                            }
                        } else {
                            if (absDx >= tapCancelPx) {
                                change.consume()
                                cursorAccum += deltaX
                                if (cursorAccum >= cursorStepPx) {
                                    onCursorSwipe(1)
                                    cursorAccum = 0f
                                } else if (cursorAccum <= -cursorStepPx) {
                                    onCursorSwipe(-1)
                                    cursorAccum = 0f
                                }
                            }
                        }
                    }
                }
            }
    } else {
        Modifier.pointerInput(key.type, key.output, key.alternatives) {
            detectTapGestures(
                onPress = { offset ->
                    val press = androidx.compose.foundation.interaction.PressInteraction.Press(offset)
                    interactionSource.tryEmit(press)
                    val released = tryAwaitRelease()
                    interactionSource.tryEmit(
                        if (released) androidx.compose.foundation.interaction.PressInteraction.Release(press)
                        else androidx.compose.foundation.interaction.PressInteraction.Cancel(press)
                    )
                },
                onTap = { onPress() },
                onLongPress = {
                    if (key.type == KeyType.BACKSPACE) {
                        scope.launch {
                            repeat(18) {
                                onBackspaceRepeat()
                                delay(55L)
                            }
                        }
                    } else if (key.alternatives.isNotEmpty()) {
                        showAlternatives = true
                    }
                }
            )
        }
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(0.6.dp, palette.keyBorder.copy(alpha = if (key.type == KeyType.ENTER) 0f else 0.5f), RoundedCornerShape(10.dp))
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        // Subtle phonetic or shift hint in top-right corner
        if (!key.hint.isNullOrEmpty() && key.type == KeyType.CHAR) {
            Text(
                text = key.hint,
                fontFamily = HindSiliguri,
                fontSize = 9.sp,
                color = palette.keyHintText,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }

        when (key.type) {
            KeyType.BACKSPACE -> Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = stringResource(R.string.cd_backspace),
                tint = textColor,
                modifier = Modifier.size(20.dp)
            )
            KeyType.SHIFT -> Icon(
                imageVector = Icons.Filled.KeyboardCapslock,
                contentDescription = stringResource(R.string.cd_shift),
                tint = textColor,
                modifier = Modifier.size(22.dp)
            )
            KeyType.LANGUAGE -> Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = stringResource(R.string.cd_language_switch),
                tint = textColor,
                modifier = Modifier.size(19.dp)
            )
            KeyType.EMOJI -> {
                val emojiCd = stringResource(R.string.cd_emoji)
                Text(
                    text = key.label,
                    fontSize = 19.sp,
                    maxLines = 1,
                    modifier = Modifier.semantics { contentDescription = emojiCd }
                )
            }
            KeyType.ENTER -> {
                if (imeActionLabel == "↵") {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = stringResource(R.string.cd_enter),
                        tint = textColor,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = imeActionLabel,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }
            KeyType.SPACE -> Text(
                text = key.label,
                fontFamily = HindSiliguri,
                fontSize = 12.sp,
                color = palette.keyHintText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            else -> Text(
                text = key.label,
                fontFamily = if (key.type == KeyType.SYMBOLS) PlusJakartaSans else HindSiliguri,
                fontSize = if (key.label.length > 2) 11.sp else 19.sp,
                fontWeight = if (key.type == KeyType.CHAR) FontWeight.Medium else FontWeight.SemiBold,
                color = textColor,
                maxLines = 1
            )
        }

        // Long-press alternative character popup
        if (showAlternatives && key.alternatives.isNotEmpty()) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -140),
                onDismissRequest = { showAlternatives = false }
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.voiceSurface,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        key.alternatives.forEach { alt ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onAlternative(alt)
                                        showAlternatives = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = alt,
                                    fontFamily = HindSiliguri,
                                    fontSize = 18.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceTypingPanelView(
    height: Dp,
    speechState: SpeechState,
    amplitude: Float,
    partialText: String,
    committedText: String,
    statusMessage: String?,
    onStopOrToggle: () -> Unit,
    onInsertPunctuation: (String) -> Unit,
    onBackspace: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenModelsManager: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalKeyboardPalette.current
    val isListening = speechState is SpeechState.Listening
    val isLoading = speechState is SpeechState.LoadingModel || speechState is SpeechState.Processing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(palette.canvas)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isListening) palette.voiceActive else palette.offlineBadge)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (speechState) {
                        is SpeechState.Listening -> "SK Keyboard · Listening offline (বাংলা)"
                        is SpeechState.LoadingModel -> "SK Keyboard · Loading Sherpa-ONNX model…"
                        is SpeechState.Processing -> "SK Keyboard · Finalizing transcript…"
                        is SpeechState.ModelMissing -> "Offline speech model needed"
                        is SpeechState.PermissionRequired -> "Microphone permission needed"
                        is SpeechState.Error -> "Voice recognition issue"
                        else -> "SK Keyboard · Offline Bengali Voice"
                    },
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.keyText
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("voice_panel_close")) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_close_panel),
                    tint = palette.keyHintText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Center content based on speech state
        when (speechState) {
            is SpeechState.ModelMissing -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Install the offline Bengali Zipformer model (~88 MB) once to transcribe speech completely offline.",
                        fontFamily = HindSiliguri,
                        fontSize = 13.sp,
                        color = palette.keyHintText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenModelsManager,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.testTag("voice_download_model_btn")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download Offline Model")
                    }
                }
            }

            is SpeechState.PermissionRequired -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Allow microphone access for on-device Bengali voice typing. Audio never leaves your phone.",
                        fontFamily = HindSiliguri,
                        fontSize = 13.sp,
                        color = palette.keyHintText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRequestMicPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.testTag("voice_grant_permission_btn")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Grant Microphone Access")
                    }
                }
            }

            is SpeechState.Error -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = speechState.message,
                        fontFamily = HindSiliguri,
                        fontSize = 13.sp,
                        color = palette.accent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onStopOrToggle,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.voiceSurface)
                        ) {
                            Text("Retry")
                        }
                        Button(
                            onClick = onOpenModelsManager,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Text("Check Model")
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val displayText = when {
                        partialText.isNotEmpty() -> partialText
                        committedText.isNotEmpty() -> committedText.takeLast(80)
                        statusMessage != null -> statusMessage
                        isLoading -> "Preparing local Zipformer2 engine…"
                        else -> "বলুন… উদাহরণ: \"আজকে আমার কলেজ যেতে হবে\""
                    }
                    Text(
                        text = displayText,
                        fontFamily = HindSiliguri,
                        fontSize = if (partialText.isNotEmpty()) 17.sp else 14.sp,
                        fontWeight = if (partialText.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (partialText.isNotEmpty()) palette.keyText else palette.keyHintText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AudioWaveformBars(
                        amplitude = if (isListening) amplitude else 0.08f,
                        barColor = if (isListening) palette.voiceActive else palette.keyBorder,
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(34.dp)
                    )
                }
            }
        }

        // Bottom controls: quick Bengali punctuation + Stop/Mic button + Backspace
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("।", ",", "?").forEach { punct ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.keySurface)
                            .clickable { onInsertPunctuation(punct) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = punct,
                            fontFamily = HindSiliguri,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.keyText
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(if (isListening) palette.voiceActive else palette.voiceSurface)
                    .clickable(onClick = onStopOrToggle)
                    .testTag("voice_stop_toggle_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (isListening) stringResource(R.string.cd_stop_voice) else stringResource(R.string.cd_mic_button),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            IconButton(onClick = onBackspace) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = palette.keyText,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun AudioWaveformBars(
    amplitude: Float,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barCount = 19
        val spacing = size.width / barCount
        val barWidth = spacing * 0.45f
        val centerY = size.height / 2f
        val maxHeight = size.height * 0.92f
        for (i in 0 until barCount) {
            val wave = kotlin.math.abs(sin((i + 1) * 0.65f)).toFloat()
            val dynamic = (0.18f + amplitude * (0.4f + 0.6f * wave)).coerceIn(0.12f, 1f)
            val h = maxHeight * dynamic
            val x = i * spacing + (spacing - barWidth) / 2f
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun EmojiPanelView(
    recentEmojis: List<RecentEmojiEntity>,
    height: Dp,
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalKeyboardPalette.current
    var selectedTab by remember { mutableStateOf(if (recentEmojis.isNotEmpty()) "recent" else "smileys") }
    val emojis = remember(selectedTab, recentEmojis) {
        if (selectedTab == "recent") {
            recentEmojis.map { it.emoji }
        } else {
            EmojiData.CATEGORIES.firstOrNull { it.id == selectedTab }?.emojis ?: EmojiData.CATEGORIES.first().emojis
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(palette.canvas)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(palette.toolbar)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (recentEmojis.isNotEmpty()) {
                    EmojiTabButton("🕘", selectedTab == "recent") { selectedTab = "recent" }
                }
                EmojiData.CATEGORIES.forEach { cat ->
                    EmojiTabButton(cat.icon, selectedTab == cat.id) { selectedTab = cat.id }
                }
            }
            IconButton(onClick = onBackspace) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = stringResource(R.string.cd_backspace), tint = palette.keyText, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_panel), tint = palette.keyHintText, modifier = Modifier.size(19.dp))
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 48.dp),
            contentPadding = PaddingValues(4.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(emojis) { emoji ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onEmojiSelected(emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 24.sp)
                }
            }
        }
    }
}

@Composable
private fun EmojiTabButton(icon: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalKeyboardPalette.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = icon, fontSize = 18.sp)
    }
}

@Composable
private fun ClipboardPanelView(
    items: List<ClipboardItemEntity>,
    isPasswordField: Boolean,
    height: Dp,
    onSelect: (String) -> Unit,
    onTogglePin: (ClipboardItemEntity) -> Unit,
    onDelete: (Int) -> Unit,
    onClearUnpinned: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalKeyboardPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(palette.canvas)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(palette.toolbar)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Clipboard (local only)",
                fontFamily = PlusJakartaSans,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.keyText
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (items.any { !it.isPinned }) {
                    Text(
                        text = "Clear",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearUnpinned)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_panel), tint = palette.keyHintText, modifier = Modifier.size(19.dp))
                }
            }
        }

        if (isPasswordField) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Clipboard disabled in password fields for your security.",
                    fontFamily = HindSiliguri,
                    fontSize = 13.sp,
                    color = palette.keyHintText
                )
            }
        } else if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Copied text will appear here locally.",
                    fontFamily = HindSiliguri,
                    fontSize = 13.sp,
                    color = palette.keyHintText
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.keySurface)
                            .clickable { onSelect(item.text) }
                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.text,
                            fontFamily = HindSiliguri,
                            fontSize = 14.sp,
                            color = palette.keyText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onTogglePin(item) }) {
                            Icon(
                                imageVector = if (item.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = stringResource(R.string.cd_pin_item),
                                tint = if (item.isPinned) palette.accent else palette.keyHintText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                tint = palette.keyHintText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
