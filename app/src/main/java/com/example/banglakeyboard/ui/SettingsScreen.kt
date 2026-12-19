package com.example.banglakeyboard.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.banglakeyboard.data.DirectBengaliLayoutStyle
import com.example.banglakeyboard.data.InputMode
import com.example.banglakeyboard.data.KeyboardSettings
import com.example.banglakeyboard.data.KeyboardThemeMode
import com.example.ui.theme.DarkKeyboardPalette
import com.example.ui.theme.HindSiliguri
import com.example.ui.theme.LightKeyboardPalette
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: KeyboardSettings,
    isSystemDark: Boolean,
    onThemeModeChange: (KeyboardThemeMode) -> Unit,
    onInputModeChange: (InputMode) -> Unit,
    onDirectLayoutStyleChange: (DirectBengaliLayoutStyle) -> Unit,
    onSpacebarSwipeChange: (Boolean) -> Unit,
    onEnglishAutocorrectChange: (Boolean) -> Unit,
    onHeightChange: (Float) -> Unit,
    onSpacingChange: (Float) -> Unit,
    onShowNumberRowChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onVibrationMsChange: (Int) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onAutoSpaceChange: (Boolean) -> Unit,
    onBengaliDigitsChange: (Boolean) -> Unit,
    onPeriodToDandaChange: (Boolean) -> Unit,
    onVoiceAutoPunctuationChange: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewDark = when (settings.themeMode) {
        KeyboardThemeMode.DARK -> true
        KeyboardThemeMode.LIGHT -> false
        KeyboardThemeMode.SYSTEM -> isSystemDark
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Settings & Appearance",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            // Live miniature keyboard preview reflecting theme, height, spacing, number row
            item {
                KeyboardMiniPreview(settings = settings, isDark = previewDark)
            }

            // Appearance & Layout Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Theme", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyboardThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Default Keyboard Mode", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InputMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.defaultInputMode == mode,
                                    onClick = { onInputModeChange(mode) },
                                    label = { Text(mode.shortLabel, fontFamily = HindSiliguri) },
                                    modifier = Modifier.testTag("default_mode_chip_${mode.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Direct Bengali Layout", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DirectBengaliLayoutStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = settings.directLayoutStyle == style,
                                    onClick = { onDirectLayoutStyleChange(style) },
                                    label = { Text(style.label, fontFamily = HindSiliguri) },
                                    modifier = Modifier.testTag("direct_layout_chip_${style.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Keyboard Height · ${settings.keyboardHeightDp.roundToInt()} dp",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = settings.keyboardHeightDp,
                            onValueChange = onHeightChange,
                            valueRange = 220f..340f
                        )

                        Text(
                            text = "Key Spacing · ${settings.keySpacingDp.roundToInt()} dp",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = settings.keySpacingDp,
                            onValueChange = onSpacingChange,
                            valueRange = 2f..10f
                        )

                        ToggleRow(
                            title = "Number Row",
                            subtitle = "Always display 1–0 / ১–০ row above letters",
                            checked = settings.showNumberRow,
                            onCheckedChange = onShowNumberRowChange
                        )
                    }
                }
            }

            // Typing & Feedback Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Feedback & Typing", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))

                        ToggleRow(
                            title = "Haptic Feedback",
                            subtitle = "Subtle vibration on every keypress",
                            checked = settings.hapticEnabled,
                            onCheckedChange = onHapticChange
                        )
                        if (settings.hapticEnabled) {
                            Text(
                                text = "Vibration Duration · ${settings.vibrationDurationMs} ms",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Slider(
                                value = settings.vibrationDurationMs.toFloat(),
                                onValueChange = { onVibrationMsChange(it.roundToInt()) },
                                valueRange = 5f..60f
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ToggleRow(
                            title = "Keypress Sound",
                            subtitle = "Soft audio click on key taps",
                            checked = settings.soundEnabled,
                            onCheckedChange = onSoundChange
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ToggleRow(
                            title = "Spacebar Swipe Switching",
                            subtitle = "Swipe left/right on spacebar to cycle EN, বাংলা (Phonetic) & বাংলা (Letters)",
                            checked = settings.spacebarSwipeEnabled,
                            onCheckedChange = onSpacebarSwipeChange
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ToggleRow(
                            title = "English Autocorrect",
                            subtitle = "Auto-fix common English typos on space in EN mode",
                            checked = settings.englishAutocorrectEnabled,
                            onCheckedChange = onEnglishAutocorrectChange
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ToggleRow(
                            title = "Bengali Digits in Phonetic Mode",
                            subtitle = "Convert 0–9 to ০–৯ while transliterating",
                            checked = settings.convertBengaliDigits,
                            onCheckedChange = onBengaliDigitsChange
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ToggleRow(
                            title = "Period Key Inserts Danda (।)",
                            subtitle = "Long-press for full stop and extra symbols",
                            checked = settings.convertPeriodToDanda,
                            onCheckedChange = onPeriodToDandaChange
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ToggleRow(
                            title = "Auto-Space After Punctuation",
                            subtitle = "Insert a space automatically after । or .",
                            checked = settings.autoSpaceAfterPunctuation,
                            onCheckedChange = onAutoSpaceChange
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ToggleRow(
                            title = "Voice Auto-Punctuation",
                            subtitle = "Format spoken cues (দাঁড়ি, কমা, প্রশ্নবোধক) & sentence endings",
                            checked = settings.voiceAutoPunctuation,
                            onCheckedChange = onVoiceAutoPunctuationChange
                        )
                    }
                }
            }

            // Privacy Guarantee
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Privacy & Security",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "• Offline voice audio stays strictly in RAM and is never uploaded.\n" +
                                "• Zero analytics, zero crash tracking, zero ad SDKs.\n" +
                                "• Password & sensitive input fields automatically disable clipboard recording, phonetic learning, and voice typing.\n" +
                                "• Android cloud auto-backup is disabled for keyboard data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // Release APK Build Instructions
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Signed Release APK",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Run ./gradlew :app:assembleRelease with KEYSTORE_PATH, STORE_PASSWORD, and KEY_PASSWORD environment variables configured. To run on a real phone: install the APK, enable Soumyajit Khan Keyboard under Settings → System → Keyboard, grant microphone access, and download the Bengali Zipformer model once.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Subtle Developer Credit & About Shortcut
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAbout)
                        .testTag("settings_about_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_sk_foreground_1797663166891),
                            contentDescription = stringResource(R.string.cd_app_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Soumyajit Khan Keyboard",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} · Developed by Soumyajit Khan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Open About",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun KeyboardMiniPreview(settings: KeyboardSettings, isDark: Boolean) {
    val palette = if (isDark) DarkKeyboardPalette else LightKeyboardPalette
    val spacing = (settings.keySpacingDp * 0.7f).dp
    val previewHeight = (settings.keyboardHeightDp * 0.42f).dp

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = palette.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(previewHeight.coerceAtLeast(100.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            if (settings.showNumberRow) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(0.8f),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০").forEach { n ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.keySurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(n, fontFamily = HindSiliguri, fontSize = 10.sp, color = palette.keyText)
                        }
                    }
                }
            }
            val rowLabels = when (settings.defaultInputMode) {
                InputMode.DIRECT -> if (settings.directLayoutStyle == DirectBengaliLayoutStyle.ALPHABETIC) {
                    listOf("ক", "গ", "চ", "জ", "ট", "ড", "ণ", "ত", "দ", "ন")
                } else {
                    listOf("দ", "ূ", "ী", "র", "ট", "ে", "ু", "ি", "ো", "প")
                }
                else -> listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                rowLabels.forEach { k ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.keySurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(k, fontFamily = HindSiliguri, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = palette.keyText)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                Box(
                    modifier = Modifier.weight(1.3f).fillMaxSize().clip(RoundedCornerShape(6.dp)).background(palette.keyFnSurface),
                    contentAlignment = Alignment.Center
                ) { Text("?১২৩", fontSize = 9.sp, color = palette.keyText) }
                Box(
                    modifier = Modifier.weight(4f).fillMaxSize().clip(RoundedCornerShape(6.dp)).background(palette.keySurface),
                    contentAlignment = Alignment.Center
                ) { Text(settings.defaultInputMode.displayName, fontSize = 10.sp, color = palette.keyHintText) }
                Box(
                    modifier = Modifier.weight(1.4f).fillMaxSize().clip(RoundedCornerShape(6.dp)).background(palette.accent),
                    contentAlignment = Alignment.Center
                ) { Text("↵", fontSize = 11.sp, color = palette.onAccent, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
