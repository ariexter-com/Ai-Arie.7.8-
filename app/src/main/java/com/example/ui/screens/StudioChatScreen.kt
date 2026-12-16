package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.local.SkillEntity
import com.example.data.model.AiStreamState
import com.example.data.model.UiLanguage
import com.example.data.model.UserPreferences
import com.example.tts.TtsPlaybackState
import com.example.ui.components.AgentProgressCard
import com.example.ui.components.CodeArtifactCard
import com.example.ui.components.MessageSegment
import com.example.ui.components.TtsLiveBanner
import com.example.ui.components.splitMarkdownCodeBlocks

@Composable
fun StudioChatScreen(
    preferences: UserPreferences,
    activeSkill: SkillEntity?,
    messages: List<ChatMessageEntity>,
    streamState: AiStreamState,
    ttsState: TtsPlaybackState,
    onSendMessage: (String) -> Unit,
    onToggleDeepThinking: (Boolean) -> Unit,
    onToggleAgentMode: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onNavigateToSkills: () -> Unit,
    onCopyCode: (String) -> Unit,
    onSaveSnippet: (String, String, String) -> Unit,
    onExportCode: (String, String, String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onStopSpeak: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isId = preferences.uiLanguage == UiLanguage.INDONESIAN
    var promptInput by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = if (isId) {
        listOf(
            "Buat add-on Blender 4.2 N-Panel untuk auto bevel & mirror objek terpilih",
            "Buat kelas Java 21 thread-safe TaskQueue & WorkerPool lengkap dengan demo main()",
            "Buat skrip Python otomasi batch resize & konversi folder gambar ke WebP",
            "Buat add-on Geometry Nodes scatter batu prosedural di atas mesh"
        )
    } else {
        listOf(
            "Build a Blender 4.2 N-Panel add-on for one-click auto bevel & mirror",
            "Write a Java 21 thread-safe TaskQueue & WorkerPool class with main() demo",
            "Create a Python automation script to batch resize & convert folders to WebP",
            "Create a Geometry Nodes procedural rock scatter add-on on target mesh"
        )
    }

    LaunchedEffect(messages.size, streamState) {
        val hasExtra = streamState !is AiStreamState.Idle
        val total = messages.size + if (hasExtra) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            StudioHeroHeader(
                preferences = preferences,
                activeSkill = activeSkill,
                hasMessages = messages.isNotEmpty(),
                onToggleDeepThinking = onToggleDeepThinking,
                onToggleAgentMode = onToggleAgentMode,
                onToggleAutoSpeak = onToggleAutoSpeak,
                onNavigateToSkills = onNavigateToSkills,
                onClearChat = onClearChat
            )

            TtsLiveBanner(
                isSpeaking = ttsState.isSpeaking,
                isSynthesizing = ttsState.isSynthesizing,
                isUsingNeuralVoice = ttsState.isUsingNeuralVoice,
                localeTag = ttsState.detectedLocaleTag,
                visualizerStyle = preferences.voiceVisualizerStyle,
                uiLanguage = preferences.uiLanguage,
                onStop = onStopSpeak
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && streamState is AiStreamState.Idle) {
                    item {
                        EmptyStudioWelcomeCard(
                            isId = isId,
                            quickPrompts = quickPrompts,
                            onSelectPrompt = { promptInput = it }
                        )
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    val utteranceId = "msg_${msg.id}"
                    val isThisSpeaking = ttsState.isSpeaking && ttsState.activeUtteranceId == utteranceId
                    ChatMessageBubble(
                        message = msg,
                        uiLanguage = preferences.uiLanguage,
                        isThisSpeaking = isThisSpeaking,
                        onCopyCode = onCopyCode,
                        onSaveSnippet = { lang, code -> onSaveSnippet(msg.skillName, lang, code) },
                        onExportCode = { lang, code -> onExportCode(msg.skillName, lang, code) },
                        onSpeak = { onSpeak(msg.text, utteranceId) },
                        onStopSpeak = onStopSpeak
                    )
                }

                when (streamState) {
                    is AiStreamState.Loading -> {
                        item {
                            StreamingStatusCard(
                                isDeepThinking = preferences.deepThinkingEnabled,
                                isAgentMode = preferences.agentModeEnabled,
                                isId = isId
                            )
                        }
                    }
                    is AiStreamState.AgentRunning -> {
                        item {
                            AgentProgressCard(
                                phase = streamState.phase,
                                planPreview = streamState.planPreview,
                                liveOutput = streamState.liveOutput,
                                isId = isId
                            )
                        }
                    }
                    is AiStreamState.Streaming -> {
                        item {
                            ChatMessageBubble(
                                message = ChatMessageEntity(
                                    id = -1L,
                                    role = "model",
                                    text = streamState.text,
                                    skillName = activeSkill?.name ?: "Arie.7.8",
                                    usedDeepThinking = preferences.deepThinkingEnabled
                                ),
                                uiLanguage = preferences.uiLanguage,
                                isThisSpeaking = false,
                                onCopyCode = onCopyCode,
                                onSaveSnippet = { lang, code -> onSaveSnippet("Arie.7.8 Snippet", lang, code) },
                                onExportCode = { lang, code -> onExportCode("Arie.7.8 Snippet", lang, code) },
                                onSpeak = {},
                                onStopSpeak = onStopSpeak,
                                isStreaming = true
                            )
                        }
                    }
                    is AiStreamState.Error -> {
                        item {
                            ErrorBannerCard(
                                message = streamState.message,
                                isId = isId
                            )
                        }
                    }
                    AiStreamState.Idle -> Unit
                }
            }

            AnimatedVisibility(visible = messages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { sample ->
                        AssistChip(
                            onClick = { promptInput = sample },
                            label = {
                                Text(
                                    text = sample.take(34) + if (sample.length > 34) "…" else "",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_prompt_input"),
                        placeholder = {
                            Text(
                                text = if (isId) {
                                    "Perintah ke Agen Arie.7.8 (Java, Python, Blender)..."
                                } else {
                                    "Task Arie.7.8 Agent (Java, Python, Blender)..."
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(18.dp)
                    )

                    val isBusy = streamState is AiStreamState.Loading ||
                        streamState is AiStreamState.Streaming ||
                        streamState is AiStreamState.AgentRunning
                    Button(
                        onClick = {
                            val toSend = promptInput
                            promptInput = ""
                            onSendMessage(toSend)
                        },
                        enabled = promptInput.isNotBlank() && !isBusy,
                        modifier = Modifier
                            .height(56.dp)
                            .testTag("send_message_button"),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.cd_send_message)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioHeroHeader(
    preferences: UserPreferences,
    activeSkill: SkillEntity?,
    hasMessages: Boolean,
    onToggleDeepThinking: (Boolean) -> Unit,
    onToggleAgentMode: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onNavigateToSkills: () -> Unit,
    onClearChat: () -> Unit
) {
    val isId = preferences.uiLanguage == UiLanguage.INDONESIAN
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                RoundedCornerShape(22.dp)
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_hero),
            contentDescription = stringResource(R.string.cd_studio_hero),
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xD90E111A),
                            Color(0xF0111420)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_arie_avatar),
                        contentDescription = stringResource(R.string.cd_arie_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Arie.7.8",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isId) "Permanen • No Token" else "Permanent • No Token",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isId) {
                                "Agen AI • Skill Java, Python & Add-on Blender"
                            } else {
                                "AI Agent • Java, Python & Blender Add-ons"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                if (hasMessages) {
                    IconButton(
                        onClick = onClearChat,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = if (isId) "Bersihkan chat" else "Clear chat",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = preferences.agentModeEnabled,
                    onClick = { onToggleAgentMode(!preferences.agentModeEnabled) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (preferences.agentModeEnabled) {
                                if (isId) "Agen: Aktif" else "Agent: ON"
                            } else {
                                if (isId) "Chat Biasa" else "Direct Chat"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("agent_mode_toggle")
                )

                FilterChip(
                    selected = preferences.deepThinkingEnabled,
                    onClick = { onToggleDeepThinking(!preferences.deepThinkingEnabled) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (preferences.deepThinkingEnabled) {
                                if (isId) "Deep Think: Tinggi" else "Deep Think: HIGH"
                            } else {
                                if (isId) "Mode Cepat" else "Fast Mode"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("deep_thinking_toggle")
                )

                FilterChip(
                    selected = preferences.autoSpeakReplies,
                    onClick = { onToggleAutoSpeak(!preferences.autoSpeakReplies) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (preferences.autoSpeakReplies) {
                                if (isId) "Auto-Suara: ON" else "Auto-Voice: ON"
                            } else {
                                if (isId) "Suara Manual" else "Manual Voice"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("auto_voice_header_toggle")
                )

                FilterChip(
                    selected = true,
                    onClick = onNavigateToSkills,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = activeSkill?.name ?: "Arie.7.8 Agent",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("active_skill_chip")
                )
            }
        }
    }
}

@Composable
private fun EmptyStudioWelcomeCard(
    isId: Boolean,
    quickPrompts: List<String>,
    onSelectPrompt: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isId) "Agen Arie.7.8 Siap Bekerja!" else "Arie.7.8 Agent Ready!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isId) {
                    "Aktif permanen tanpa token. Agen AI ini merencanakan, menulis, dan mengaudit kode Java, Python, serta add-on Blender secara otonom:"
                } else {
                    "Permanent and zero-token. Arie.7.8 autonomously plans, writes, and audits Java, Python, and Blender add-on code:"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            quickPrompts.forEach { prompt ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectPrompt(prompt) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    uiLanguage: UiLanguage,
    isThisSpeaking: Boolean,
    onCopyCode: (String) -> Unit,
    onSaveSnippet: (String, String) -> Unit,
    onExportCode: (String, String) -> Unit,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    isStreaming: Boolean = false
) {
    val isUser = message.role == "user"
    val isId = uiLanguage == UiLanguage.INDONESIAN

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            tonalElevation = if (isUser) 0.dp else 2.dp,
            modifier = Modifier.widthIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Arie.7.8 • ${message.skillName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (message.usedAgentMode) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "AGENT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        if (!isStreaming) {
                            IconButton(
                                onClick = { if (isThisSpeaking) onStopSpeak() else onSpeak() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("speak_message_button")
                            ) {
                                Icon(
                                    imageVector = if (isThisSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_speak_message),
                                    tint = if (isThisSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    if (message.agentPlanSummary.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (isId) "Rencana Agen:" else "Agent Plan:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = message.agentPlanSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (isUser) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    val segments = splitMarkdownCodeBlocks(message.text)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        segments.forEach { seg ->
                            when (seg) {
                                is MessageSegment.Prose -> {
                                    Text(
                                        text = seg.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                is MessageSegment.CodeBlock -> {
                                    CodeArtifactCard(
                                        code = seg.code,
                                        languageLabel = seg.language,
                                        uiLanguage = uiLanguage,
                                        onCopy = { onCopyCode(seg.code) },
                                        onSaveToVault = { onSaveSnippet(seg.language, seg.code) },
                                        onExportFile = { onExportCode(seg.language, seg.code) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isStreaming) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isId) "Menyusun kode..." else "Streaming code...",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamingStatusCard(isDeepThinking: Boolean, isAgentMode: Boolean, isId: Boolean) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = when {
                    isAgentMode && isId -> "Agen Arie.7.8 sedang menganalisis tugas..."
                    isAgentMode -> "Arie.7.8 Agent is analyzing the task..."
                    isDeepThinking && isId -> "Arie.7.8 sedang berpikir mendalam (Carbon HIGH)..."
                    isDeepThinking -> "Arie.7.8 is deep-thinking (Carbon HIGH)..."
                    isId -> "Arie.7.8 sedang menyusun kode..."
                    else -> "Arie.7.8 is generating code..."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ErrorBannerCard(message: String, isId: Boolean) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = if (isId) "Kendala Koneksi / AI" else "AI / Connection Error",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
