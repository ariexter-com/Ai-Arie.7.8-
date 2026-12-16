package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppThemeId
import com.example.data.model.ArieVoiceProfile
import com.example.data.model.TtsLanguageMode
import com.example.data.model.UiLanguage
import com.example.data.model.UserPreferences
import com.example.data.model.VoiceVisualizerStyle
import com.example.tts.TtsPlaybackState
import com.example.ui.components.ArieCinematic995Background
import com.example.ui.components.TtsLiveBanner
import com.example.ui.theme.colorSchemeForTheme
import java.util.Locale

@Composable
fun ThemeTtsScreen(
    preferences: UserPreferences,
    ttsState: TtsPlaybackState,
    onSelectTheme: (AppThemeId) -> Unit,
    onSelectUiLanguage: (UiLanguage) -> Unit,
    onSelectTtsLanguage: (TtsLanguageMode) -> Unit,
    onSelectVisualizerStyle: (VoiceVisualizerStyle) -> Unit,
    onSelectVoiceProfile: (ArieVoiceProfile) -> Unit,
    onToggleNeuralTts: (Boolean) -> Unit,
    onChangeSpeechRate: (Float) -> Unit,
    onChangePitch: (Float) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onPlayReferenceSample: () -> Unit,
    onSpeakSample: (String, TtsLanguageMode) -> Unit,
    onStopSpeak: () -> Unit,
    onLockApp: () -> Unit,
    onPickCustomCutscene: (Uri) -> Unit,
    onResetCustomCutscene: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isId = preferences.uiLanguage == UiLanguage.INDONESIAN
    val isPlayingRef = ttsState.isSpeaking && ttsState.activeUtteranceId == "avatar_reference_sample"
    var showBgPreview by remember { mutableStateOf(false) }
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickCustomCutscene(uri)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = if (isId) "Tema & Suara Avatar Arie.7.8" else "Themes & Arie.7.8 Avatar Voice",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isId) {
                            "Atur tampilan visual, suara avatar AI natural (Neural TTS), serta auto-baca Bahasa Indonesia atau Inggris."
                        } else {
                            "Customize visual themes, natural Neural AI avatar voice, and Indonesian / English auto-read TTS."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                TtsLiveBanner(
                    isSpeaking = ttsState.isSpeaking,
                    isSynthesizing = ttsState.isSynthesizing,
                    isUsingNeuralVoice = ttsState.isUsingNeuralVoice,
                    localeTag = ttsState.detectedLocaleTag,
                    visualizerStyle = preferences.voiceVisualizerStyle,
                    uiLanguage = preferences.uiLanguage,
                    onStop = onStopSpeak
                )
            }

            // 1. Arie.7.8 Avatar Voice & Reference Sample
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isId) "Suara Avatar AI Arie.7.8" else "Arie.7.8 AI Avatar Voice",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Reference Voice Preview Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isId) "Contoh Suara Avatar Referensi" else "Reference Avatar Voice Clip",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isId) {
                                            "Gaya suara pria Indonesia hangat & natural"
                                        } else {
                                            "Warm conversational Indonesian male reference"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { if (isPlayingRef) onStopSpeak() else onPlayReferenceSample() },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("play_reference_voice_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingRef) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (isPlayingRef) {
                                            if (isId) "Stop" else "Stop"
                                        } else {
                                            if (isId) "Putar Contoh" else "Play Sample"
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isId) "Suara Anime Pria Neural (Non-Robot)" else "Neural Male Anime Voice (Natural)",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (isId) {
                                        "100% suara pria bergaya anime tanpa suara robot & tanpa suara wanita"
                                    } else {
                                        "100% male anime-style voice (no female or robotic TTS)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.neuralTtsEnabled,
                                onCheckedChange = onToggleNeuralTts,
                                modifier = Modifier.testTag("neural_tts_switch")
                            )
                        }

                        Text(
                            text = if (isId) "Pilih Karakter Suara Anime Pria (Full Male)" else "Select Male Anime Voice Character",
                            style = MaterialTheme.typography.labelLarge
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ArieVoiceProfile.entries.forEach { profile ->
                                val selected = preferences.voiceProfile == profile
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectVoiceProfile(profile) }
                                        .testTag("voice_profile_${profile.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isId) profile.labelId else profile.labelEn,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (isId) profile.subtitleId else profile.subtitleEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. UI & AI Language
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isId) "Bahasa Antarmuka & AI" else "Interface & AI Language",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            UiLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = preferences.uiLanguage == lang,
                                    onClick = { onSelectUiLanguage(lang) },
                                    label = { Text(lang.label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ui_lang_${lang.code}")
                                )
                            }
                        }
                    }
                }
            }

            // 3. Bilingual TTS Engine Settings
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isId) "Pengaturan Auto-Baca TTS (EN / ID)" else "Auto-Read TTS Settings (EN / ID)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = if (isId) "Bahasa Suara TTS" else "TTS Speech Language",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TtsLanguageMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.ttsLanguageMode == mode,
                                    onClick = { onSelectTtsLanguage(mode) },
                                    label = { Text(if (isId) mode.labelId else mode.labelEn) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("tts_mode_${mode.code}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isId) "Auto-Baca Balasan AI" else "Auto-Read AI Replies",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (isId) {
                                        "Suara avatar langsung membacakan jawaban Arie.7.8 secara otomatis"
                                    } else {
                                        "Avatar voice automatically reads Arie.7.8 answers aloud"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.autoSpeakReplies,
                                onCheckedChange = onToggleAutoSpeak,
                                modifier = Modifier.testTag("auto_speak_switch")
                            )
                        }

                        Column {
                            Text(
                                text = (if (isId) "Kecepatan Suara Offline: " else "Offline Speed: ") +
                                    String.format(Locale.US, "%.2fx", preferences.ttsSpeechRate),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Slider(
                                value = preferences.ttsSpeechRate,
                                onValueChange = onChangeSpeechRate,
                                valueRange = 0.6f..1.6f,
                                modifier = Modifier.testTag("tts_rate_slider")
                            )
                        }

                        Column {
                            Text(
                                text = (if (isId) "Nada Suara Pria (Pitch): " else "Male Voice Pitch: ") +
                                    String.format(Locale.US, "%.2fx", preferences.ttsPitch),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Slider(
                                value = preferences.ttsPitch.coerceIn(0.65f, 1.0f),
                                onValueChange = onChangePitch,
                                valueRange = 0.65f..1.0f,
                                modifier = Modifier.testTag("tts_pitch_slider")
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isId) "Tema Visualizer Suara TTS" else "TTS Voice Visualizer Theme",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VoiceVisualizerStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = preferences.voiceVisualizerStyle == style,
                                    onClick = { onSelectVisualizerStyle(style) },
                                    label = { Text(if (isId) style.labelId else style.labelEn) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        Text(
                            text = if (isId) "Uji Suara Avatar (Indo & Inggris)" else "Test Avatar Voice (ID & EN)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSpeakSample(
                                        "Halo, ini aku Arie. Add-on Blender dan kode Java Python kamu sudah siap jalan.",
                                        TtsLanguageMode.INDONESIAN
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("test_tts_id_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tes Indo")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSpeakSample(
                                        "Hey there, I am Arie 7.8. Your Blender add-on, Java, and Python scripts are ready to run.",
                                        TtsLanguageMode.ENGLISH
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("test_tts_en_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Test EN")
                            }
                        }
                    }
                }
            }

            // 4. Visual Themes
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isId) "Tema Tampilan Arie.7.8" else "Arie.7.8 Visual Themes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        AppThemeId.entries.forEach { theme ->
                            val isSelected = preferences.themeId == theme
                            val previewColors = colorSchemeForTheme(theme)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = previewColors.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) previewColors.primary else previewColors.outline,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectTheme(theme) }
                                    .testTag("theme_card_${theme.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(previewColors.primary)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(previewColors.secondary)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(previewColors.background)
                                                    .border(1.dp, previewColors.outline, CircleShape)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = if (isId) theme.titleId else theme.titleEn,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = previewColors.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (isId) theme.subtitleId else theme.subtitleEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = previewColors.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = previewColors.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isId) "Kunci Aplikasi & Auto-Lock 20 Detik" else "App Lock & 20s Auto-Lock",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isId) {
                                "Aplikasi selalu meminta akun dan kata sandi saat dibuka serta mengunci otomatis setelah keluar/ditutup selama 20 detik."
                            } else {
                                "The app requires your account and password on launch and auto-locks 20 seconds after leaving."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { showBgPreview = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("preview_9_95s_bg_button")
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isId) "Tonton Video Katsin 9.95 Detik" else "Watch 9.95s Cutscene Video")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pick_custom_cutscene_button")
                            ) {
                                Text(if (isId) "Pilih Video Sendiri" else "Pick Video")
                            }
                            if (preferences.customCutsceneUri.isNotBlank()) {
                                OutlinedButton(
                                    onClick = onResetCustomCutscene,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("reset_cutscene_button")
                                ) {
                                    Text(if (isId) "Reset 9.95d" else "Reset 9.95s")
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onLockApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("lock_app_now_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isId) "Kunci Aplikasi Sekarang" else "Lock App Now")
                        }
                    }
                }
            }
        }
    }

    if (showBgPreview) {
        Dialog(
            onDismissRequest = { showBgPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ArieCinematic995Background(
                    isId = isId,
                    customCutsceneUri = preferences.customCutsceneUri,
                    showTimelineHud = true,
                    showLetterboxBars = true
                )
                IconButton(
                    onClick = { showBgPreview = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f), CircleShape)
                        .testTag("close_bg_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isId) "Tutup pratinjau" else "Close preview",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
