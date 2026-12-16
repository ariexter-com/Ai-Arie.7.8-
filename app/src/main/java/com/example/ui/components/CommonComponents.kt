package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AgentPhase
import com.example.data.model.UiLanguage
import com.example.data.model.VoiceVisualizerStyle
import com.example.ui.theme.MonoFontFamily

sealed interface MessageSegment {
    data class Prose(val text: String) : MessageSegment
    data class CodeBlock(val language: String, val code: String) : MessageSegment
}

fun splitMarkdownCodeBlocks(markdown: String): List<MessageSegment> {
    val regex = Regex("```([a-zA-Z0-9_]*)\\n([\\s\\S]*?)```")
    val segments = mutableListOf<MessageSegment>()
    var lastIndex = 0

    for (match in regex.findAll(markdown)) {
        if (match.range.first > lastIndex) {
            val prose = markdown.substring(lastIndex, match.range.first).trim()
            if (prose.isNotEmpty()) segments.add(MessageSegment.Prose(prose))
        }
        val lang = match.groupValues[1].ifBlank { "python" }
        val code = match.groupValues[2].trimEnd()
        if (code.isNotEmpty()) segments.add(MessageSegment.CodeBlock(lang, code))
        lastIndex = match.range.last + 1
    }

    if (lastIndex < markdown.length) {
        val tail = markdown.substring(lastIndex).trim()
        if (tail.isNotEmpty()) segments.add(MessageSegment.Prose(tail))
    }

    if (segments.isEmpty() && markdown.isNotBlank()) {
        segments.add(MessageSegment.Prose(markdown))
    }
    return segments
}

@Composable
fun CodeArtifactCard(
    code: String,
    languageLabel: String = "python",
    uiLanguage: UiLanguage,
    onCopy: () -> Unit,
    onSaveToVault: () -> Unit,
    onExportFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val normalized = languageLabel.lowercase()
    val isJava = normalized.contains("java")
    val isBlender = !isJava && ("import bpy" in code || "bl_info" in code)
    val badgeTitle = when {
        isJava -> "JAVA"
        isBlender -> "BLENDER PYTHON"
        else -> languageLabel.uppercase()
    }
    val extLabel = if (isJava) ".java" else ".py"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            ),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = null,
                        tint = if (isJava) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = badgeTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isJava) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("copy_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_code),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onSaveToVault,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("save_vault_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = stringResource(R.string.cd_save_addon),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onExportFile,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("export_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.IosShare,
                            contentDescription = stringResource(R.string.cd_export_py),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = code,
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onSaveToVault,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (uiLanguage == UiLanguage.INDONESIAN) "Simpan ke Vault" else "Save to Vault",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(Modifier.width(4.dp))
                TextButton(
                    onClick = onExportFile,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (uiLanguage == UiLanguage.INDONESIAN) "Ekspor $extLabel" else "Export $extLabel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
fun AgentProgressCard(
    phase: AgentPhase,
    planPreview: String,
    liveOutput: String,
    isId: Boolean,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        AgentPhase.PLANNING to (if (isId) "1. Rencana" else "1. Plan"),
        AgentPhase.CODING to (if (isId) "2. Rakit Kode" else "2. Code"),
        AgentPhase.VERIFYING to (if (isId) "3. Audit" else "3. Audit")
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                RoundedCornerShape(18.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isId) "Agen Arie.7.8 Berjalan..." else "Arie.7.8 Agent Executing...",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                steps.forEach { (stepPhase, label) ->
                    val isDone = phase.ordinal > stepPhase.ordinal
                    val isCurrent = phase == stepPhase
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            isDone -> MaterialTheme.colorScheme.primaryContainer
                            isCurrent -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            } else if (isCurrent) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (planPreview.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (isId) "Rencana Arsitektur:" else "Architecture Plan:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = planPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (liveOutput.isNotBlank()) {
                Text(
                    text = liveOutput,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun TtsLiveBanner(
    isSpeaking: Boolean,
    isSynthesizing: Boolean = false,
    isUsingNeuralVoice: Boolean = true,
    localeTag: String,
    visualizerStyle: VoiceVisualizerStyle,
    uiLanguage: UiLanguage,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isSpeaking && !isSynthesizing) return

    val transition = rememberInfiniteTransition(label = "tts_wave")
    val bar1 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f, targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f, targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(290, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )

    val langBadge = if (localeTag.startsWith("id", ignoreCase = true)) "ID" else "EN"
    val engineBadge = if (isUsingNeuralVoice) "Neural AI" else "Device TTS"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (isSynthesizing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (visualizerStyle == VoiceVisualizerStyle.MINIMAL_PILL) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                } else {
                    val heights = if (visualizerStyle == VoiceVisualizerStyle.EQUALIZER) {
                        listOf(bar1, bar2, bar3, bar2, bar1)
                    } else {
                        listOf(bar2, bar1, bar3, bar1)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(22.dp)
                    ) {
                        heights.forEach { frac ->
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height((6 + 16 * frac).dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = when {
                            isSynthesizing && uiLanguage == UiLanguage.INDONESIAN ->
                                "Menyiapkan suara avatar Arie ($langBadge)..."
                            isSynthesizing ->
                                "Synthesizing Arie avatar voice ($langBadge)..."
                            uiLanguage == UiLanguage.INDONESIAN ->
                                "Arie.7.8 berbicara ($langBadge • $engineBadge)"
                            else ->
                                "Arie.7.8 speaking ($langBadge • $engineBadge)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = visualizerStyle.let {
                            if (uiLanguage == UiLanguage.INDONESIAN) it.labelId else it.labelEn
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    )
                }
            }

            FilledTonalIconButton(
                onClick = onStop,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("stop_tts_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = stringResource(R.string.cd_stop_tts)
                )
            }
        }
    }
}
