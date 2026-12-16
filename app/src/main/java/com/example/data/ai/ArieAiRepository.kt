package com.example.data.ai

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.local.SkillEntity
import com.example.data.model.AgentPhase
import com.example.data.model.BlenderCategory
import com.example.data.model.ForgeTargetType
import com.example.data.model.GeneratedAddonPackage
import com.example.data.model.UiLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ArieAiRepo"

// Deep thinking model and timing per platform requirements
private const val MODEL_DEEP_THINK = "gemini-4-carbon"
private const val MODEL_FAST_PRIMARY = "gemini-4-hydrogen"
private const val MODEL_FALLBACK = "gemini-3.5-flash-lite"

private const val DEEP_PRIMARY_TIMEOUT_MS = 35_000L
private const val DEEP_FALLBACK_TIMEOUT_MS = 25_000L
private const val FAST_PRIMARY_TIMEOUT_MS = 25_000L
private const val FAST_FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AgentResult(
    val planSummary: String,
    val finalResponse: String
)

class ArieAiRepository {

    private val artifactSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Human readable title for the Java class, Python script, or Blender add-on"),
                "identifier" to Schema.string(description = "Blender bl_idname, Python module name, or Java fully-qualified ClassName"),
                "file_name" to Schema.string(description = "Valid filename ending in .py or .java, e.g. arie_bevel_addon.py or ArieSolver.java"),
                "category" to Schema.string(description = "Category such as Object, Mesh, Shader, Geometry Nodes, Java Core, Python Auto"),
                "runtime_version" to Schema.string(description = "Target runtime e.g. Blender 4.2.0, Python 3.12, Java 21"),
                "summary" to Schema.string(description = "Short natural explanation suitable for TTS playback in the user's language"),
                "install_steps" to Schema.array(
                    items = Schema.string(),
                    description = "Step-by-step instructions to install, compile, or run the generated artifact"
                ),
                "source_code" to Schema.string(description = "Complete, self-contained, runnable Python, Blender bpy, or Java source code")
            )
        )
    }

    private fun buildSystemInstructionText(skill: SkillEntity, uiLanguage: UiLanguage): String {
        val langDirective = when (skill.preferredLanguage) {
            "id" -> "Always respond in natural, clear Bahasa Indonesia (keep Java, Python, and Blender API identifiers in English)."
            "en" -> "Always respond in clear, natural English."
            else -> if (uiLanguage == UiLanguage.INDONESIAN) {
                "Respond in the user's language (default to clear Bahasa Indonesia if unsure, or English if the user writes in English). Keep code identifiers in English."
            } else {
                "Respond in the user's language (default to clear English if unsure, or Bahasa Indonesia if the user writes in Indonesian)."
            }
        }
        return buildString {
            appendLine("Active Arie.7.8 Agent Skill: ${skill.name} (${skill.category})")
            appendLine(skill.systemPrompt)
            appendLine()
            appendLine("Multi-Language & Universal Blender Mastery: You are fluent in Java (17/21), Python (3.12+), and ALL Blender versions (2.79, 2.8x, 2.9x, 3.x, 4.x, 5.0+).")
            appendLine("Blender Version Rule: Whenever a user specifies any Blender version (even older 2.79/2.83/2.93/3.6 or newer 4.x/5.x), strictly match bl_info['blender'] and use APIs valid for that exact Blender version.")
            appendLine("Language & Human Voice Style Rule: $langDirective Write explanations in warm, natural conversational phrasing suitable for human speech (never robotic lists).")
            appendLine("Wrap code inside ```python or ```java blocks so Arie.7.8 can export .py or .java files directly.")
        }
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel {
        // Note: Do NOT set maxOutputTokens when using gemini-4-carbon with ThinkingLevel.HIGH.
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemInstructionText) }
        )
    }

    private fun createForgeModel(
        modelName: String,
        level: ThinkingLevel,
        includeMaxOutputTokens: Boolean,
        systemInstructionText: String
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = artifactSchema
                if (includeMaxOutputTokens) {
                    maxOutputTokens = 8192
                }
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemInstructionText) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long,
        fallbackTimeoutMs: Long,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeoutMs}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    suspend fun streamChatReply(
        userMessage: String,
        historyEntities: List<ChatMessageEntity>,
        skill: SkillEntity,
        uiLanguage: UiLanguage,
        deepThinkingEnabled: Boolean,
        onChunk: (String) -> Unit
    ): String {
        val systemText = buildSystemInstructionText(skill, uiLanguage)

        val primary = if (deepThinkingEnabled) {
            createChatModel(MODEL_DEEP_THINK, ThinkingLevel.HIGH, systemText)
        } else {
            createChatModel(MODEL_FAST_PRIMARY, ThinkingLevel.LOW, systemText)
        }
        val fallback = createChatModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, systemText)

        val historyContent: List<Content> = historyEntities
            .takeLast(10)
            .map { msg ->
                content(role = if (msg.role == "user") "user" else "model") {
                    text(msg.text)
                }
            }

        val primaryTimeout = if (deepThinkingEnabled) DEEP_PRIMARY_TIMEOUT_MS else FAST_PRIMARY_TIMEOUT_MS
        val fallbackTimeout = if (deepThinkingEnabled) DEEP_FALLBACK_TIMEOUT_MS else FAST_FALLBACK_TIMEOUT_MS

        return runWithFallback(
            primary = primary,
            fallback = fallback,
            primaryTimeoutMs = primaryTimeout,
            fallbackTimeoutMs = fallbackTimeout
        ) { model ->
            val chat = model.startChat(history = historyContent)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    /**
     * Arie.7.8 Autonomous Agent Pipeline:
     * 1. Plan & Architecture (fast structured analysis)
     * 2. Code Synthesis (Java / Python / Blender Add-on using Deep Think HIGH when enabled)
     * 3. Self-Audit & Summary (concise verification notes & run guide)
     */
    suspend fun runAutonomousAgent(
        userGoal: String,
        historyEntities: List<ChatMessageEntity>,
        skill: SkillEntity,
        uiLanguage: UiLanguage,
        deepThinkingEnabled: Boolean,
        onPhaseUpdate: (AgentPhase, String, String) -> Unit
    ): AgentResult {
        val systemText = buildSystemInstructionText(skill, uiLanguage)
        val langLabel = if (uiLanguage == UiLanguage.INDONESIAN) "Bahasa Indonesia" else "English"

        val plannerPrimary = createChatModel(MODEL_FAST_PRIMARY, ThinkingLevel.LOW, systemText)
        val plannerFallback = createChatModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, systemText)

        val builderPrimary = if (deepThinkingEnabled) {
            createChatModel(MODEL_DEEP_THINK, ThinkingLevel.HIGH, systemText)
        } else {
            createChatModel(MODEL_FAST_PRIMARY, ThinkingLevel.LOW, systemText)
        }
        val builderFallback = createChatModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, systemText)

        // Step 1: Agent Planning
        onPhaseUpdate(AgentPhase.PLANNING, "", "")
        val planPrompt = """
            As Arie.7.8 Agent, analyze this request and produce a crisp 3-bullet execution plan in $langLabel (no code yet):
            - Target stack/language (Java / Python / Blender Add-on)
            - Core classes/operators/functions to build
            - Edge cases to guard against
            Request: $userGoal
        """.trimIndent()

        val planText = runWithFallback(
            primary = plannerPrimary,
            fallback = plannerFallback,
            primaryTimeoutMs = 15_000L,
            fallbackTimeoutMs = 20_000L
        ) { model ->
            val buf = StringBuilder()
            model.generateContentStream(planPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onPhaseUpdate(AgentPhase.PLANNING, buf.toString(), "")
                }
            }
            buf.toString().trim()
        }

        // Step 2: Autonomous Code Execution
        onPhaseUpdate(AgentPhase.CODING, planText, "")
        val historyContext = historyEntities.takeLast(6).joinToString("\n") {
            "${it.role}: ${it.text.take(350)}"
        }
        val buildPrompt = """
            Execute the following Arie.7.8 Agent plan and build the complete, self-contained solution in $langLabel.
            Recent context:
            $historyContext

            Plan:
            $planText

            User Request:
            $userGoal

            Deliver:
            1. Brief, TTS-friendly explanation of how the code works.
            2. Complete runnable code in ```java or ```python block(s) — if Blender add-on, include full bl_info, Operator, Panel, and register()/unregister().
        """.trimIndent()

        val primaryTimeout = if (deepThinkingEnabled) DEEP_PRIMARY_TIMEOUT_MS else FAST_PRIMARY_TIMEOUT_MS
        val fallbackTimeout = if (deepThinkingEnabled) DEEP_FALLBACK_TIMEOUT_MS else FAST_FALLBACK_TIMEOUT_MS

        val codeOutput = runWithFallback(
            primary = builderPrimary,
            fallback = builderFallback,
            primaryTimeoutMs = primaryTimeout,
            fallbackTimeoutMs = fallbackTimeout
        ) { model ->
            val buf = StringBuilder()
            model.generateContentStream(buildPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onPhaseUpdate(AgentPhase.CODING, planText, buf.toString())
                }
            }
            buf.toString().trim()
        }

        // Step 3: Self-Audit & Verification Check
        onPhaseUpdate(AgentPhase.VERIFYING, planText, codeOutput)
        val auditPrompt = """
            As Arie.7.8 Agent QA Reviewer, quickly verify the code below for missing imports, Blender 4.x API mismatches, or Java/Python syntax errors.
            Reply in 2 concise bullet points in $langLabel confirming readiness or listing any quick caveat for the user.
            Code:
            ${codeOutput.take(3500)}
        """.trimIndent()

        val auditNotes = runWithFallback(
            primary = plannerPrimary,
            fallback = plannerFallback,
            primaryTimeoutMs = 15_000L,
            fallbackTimeoutMs = 15_000L
        ) { model ->
            val buf = StringBuilder()
            model.generateContentStream(auditPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                }
            }
            buf.toString().trim()
        }

        val combined = buildString {
            append(codeOutput)
            if (auditNotes.isNotBlank()) {
                appendLine()
                appendLine()
                appendLine(if (uiLanguage == UiLanguage.INDONESIAN) "Audit Agen Arie.7.8:" else "Arie.7.8 Agent Audit:")
                append(auditNotes)
            }
        }

        onPhaseUpdate(AgentPhase.COMPLETED, planText, combined)
        return AgentResult(planSummary = planText, finalResponse = combined)
    }

    suspend fun forgeStructuredArtifact(
        titleName: String,
        targetType: ForgeTargetType,
        category: BlenderCategory,
        runtimeVersion: String,
        goalDescription: String,
        skill: SkillEntity,
        uiLanguage: UiLanguage,
        deepThinkingEnabled: Boolean
    ): GeneratedAddonPackage {
        val systemText = buildSystemInstructionText(skill, uiLanguage)

        val primary = if (deepThinkingEnabled) {
            // Do NOT set maxOutputTokens when using gemini-4-carbon with ThinkingLevel.HIGH.
            createForgeModel(MODEL_DEEP_THINK, ThinkingLevel.HIGH, includeMaxOutputTokens = false, systemText)
        } else {
            createForgeModel(MODEL_FAST_PRIMARY, ThinkingLevel.LOW, includeMaxOutputTokens = true, systemText)
        }
        val fallback = createForgeModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, includeMaxOutputTokens = true, systemText)

        val langLabel = if (uiLanguage == UiLanguage.INDONESIAN) "Bahasa Indonesia" else "English"
        val targetInstruction = when (targetType) {
            ForgeTargetType.BLENDER_ADDON ->
                "Build a complete, ready-to-install Blender Python add-on (.py file) strictly compatible with Blender version $runtimeVersion (set bl_info['blender'] tuple and all bpy/bmesh/node APIs specifically for Blender $runtimeVersion), including properties, Operator(s), Panel(s) in the 3D Viewport sidebar, and register()/unregister()."
            ForgeTargetType.PYTHON_SCRIPT ->
                "Build a complete, clean, runnable Python script (.py file) for $runtimeVersion with type hints, docstrings, error handling, and if __name__ == '__main__': entry point."
            ForgeTargetType.JAVA_CLASS ->
                "Build a complete, compilable Java source file (.java) for $runtimeVersion with proper imports, public class matching file_name, Javadoc, clean OOP methods, and a main() demo."
        }

        val prompt = """
            $targetInstruction
            Title: $titleName
            Target Type: ${targetType.labelEn} (${targetType.extension})
            Category: ${category.id}
            Runtime Version: $runtimeVersion
            Requirements: $goalDescription

            Write summary and install_steps in $langLabel so Arie.7.8 can speak them aloud via TTS.
            Ensure file_name ends with ${targetType.extension}.
        """.trimIndent()

        val primaryTimeout = if (deepThinkingEnabled) DEEP_PRIMARY_TIMEOUT_MS else FAST_PRIMARY_TIMEOUT_MS
        val fallbackTimeout = if (deepThinkingEnabled) DEEP_FALLBACK_TIMEOUT_MS else FAST_FALLBACK_TIMEOUT_MS

        val jsonString = runWithFallback(
            primary = primary,
            fallback = fallback,
            primaryTimeoutMs = primaryTimeout,
            fallbackTimeoutMs = fallbackTimeout
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        val stepsArray = json.optJSONArray("install_steps")
        val steps = if (stepsArray != null) {
            (0 until stepsArray.length()).map { stepsArray.getString(it) }
        } else {
            emptyList()
        }

        val fallbackFileName = titleName.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "arie_artifact" } + targetType.extension

        val rawFileName = json.optString("file_name", fallbackFileName).ifBlank { fallbackFileName }
        val normalizedFileName = if (rawFileName.endsWith(targetType.extension)) rawFileName else "$rawFileName${targetType.extension}"

        return GeneratedAddonPackage(
            title = json.optString("title", titleName),
            identifier = json.optString(
                "identifier",
                if (targetType == ForgeTargetType.JAVA_CLASS) "com.arie.ArieTool" else "object.arie_custom_tool"
            ),
            targetType = targetType,
            category = json.optString("category", category.id),
            runtimeVersion = json.optString("runtime_version", runtimeVersion),
            fileName = normalizedFileName,
            summary = json.optString("summary", ""),
            installSteps = steps,
            sourceCode = json.optString("source_code", "")
        )
    }
}
