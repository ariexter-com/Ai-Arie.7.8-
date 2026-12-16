package com.example.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import com.example.data.local.BlenderAddonEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.SkillEntity
import com.example.data.model.ForgeTargetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "AutoBackupManager"

data class BackupResult(
    val success: Boolean,
    val artifactFilesWritten: Int,
    val timestampLabel: String,
    val destinationLabel: String,
    val errorMessage: String? = null
)

data class ParsedBackupData(
    val skills: List<SkillEntity>,
    val artifacts: List<BlenderAddonEntity>
)

class AutoBackupManager(private val context: Context) {

    suspend fun performAutoBackup(
        addons: List<BlenderAddonEntity>,
        skills: List<SkillEntity>,
        messages: List<ChatMessageEntity>,
        safTreeUriString: String,
        safFolderLabel: String
    ): BackupResult = withContext(Dispatchers.IO) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val jsonPayload = buildFormattedJson(addons, skills, messages, timestamp)

        try {
            // 1. Always write formatted backup into app-owned ArieBackup folder (no permissions needed)
            val baseDir = context.getExternalFilesDir("ArieBackup")
                ?: File(context.filesDir, "ArieBackup")
            val blenderDir = File(baseDir, "Blender_Addons").apply { mkdirs() }
            val pythonDir = File(baseDir, "Python_Scripts").apply { mkdirs() }
            val javaDir = File(baseDir, "Java_Classes").apply { mkdirs() }
            val jsonDir = File(baseDir, "Backups_JSON").apply { mkdirs() }

            var writtenCount = 0
            addons.forEach { item ->
                val targetFolder = when (item.targetType) {
                    ForgeTargetType.JAVA_CLASS.id -> javaDir
                    ForgeTargetType.PYTHON_SCRIPT.id -> pythonDir
                    else -> blenderDir
                }
                val safeName = sanitizeFileName(item.fileName, item.targetType)
                File(targetFolder, safeName).writeText(item.pythonCode)
                writtenCount++
            }
            File(jsonDir, "arie_7_8_backup.json").writeText(jsonPayload)

            // 2. If user selected a custom SAF folder (e.g., Downloads/Arie78), mirror formatted folders there too
            var destination = "Android/data/${context.packageName}/files/ArieBackup"
            if (safTreeUriString.isNotBlank()) {
                val treeUri = Uri.parse(safTreeUriString)
                writeToSafTree(treeUri, addons, jsonPayload)
                destination = safFolderLabel.ifBlank { "Selected Folder" }
            }

            BackupResult(
                success = true,
                artifactFilesWritten = writtenCount,
                timestampLabel = timestamp,
                destinationLabel = destination
            )
        } catch (e: Exception) {
            Log.e(TAG, "Auto-backup failed", e)
            BackupResult(
                success = false,
                artifactFilesWritten = 0,
                timestampLabel = timestamp,
                destinationLabel = safFolderLabel.ifBlank { "ArieBackup" },
                errorMessage = e.localizedMessage ?: "Backup failed"
            )
        }
    }

    fun parseBackupJson(jsonText: String): ParsedBackupData {
        val root = JSONObject(jsonText)
        val parsedSkills = mutableListOf<SkillEntity>()
        val parsedArtifacts = mutableListOf<BlenderAddonEntity>()

        val skillsArr = root.optJSONArray("custom_skills")
        if (skillsArr != null) {
            for (i in 0 until skillsArr.length()) {
                val obj = skillsArr.getJSONObject(i)
                parsedSkills.add(
                    SkillEntity(
                        name = obj.optString("name", "Restored Skill"),
                        category = obj.optString("category", "Custom"),
                        descriptionEn = obj.optString("descriptionEn", ""),
                        descriptionId = obj.optString("descriptionId", ""),
                        systemPrompt = obj.optString("systemPrompt", ""),
                        preferredLanguage = obj.optString("preferredLanguage", "auto"),
                        isBuiltIn = false
                    )
                )
            }
        }

        val artifactsArr = root.optJSONArray("artifacts")
        if (artifactsArr != null) {
            for (i in 0 until artifactsArr.length()) {
                val obj = artifactsArr.getJSONObject(i)
                parsedArtifacts.add(
                    BlenderAddonEntity(
                        title = obj.optString("title", "Restored Artifact"),
                        blIdname = obj.optString("identifier", "arie.restored"),
                        targetType = obj.optString("targetType", ForgeTargetType.BLENDER_ADDON.id),
                        fileName = obj.optString("fileName", "restored_addon.py"),
                        category = obj.optString("category", "Custom"),
                        blenderVersion = obj.optString("runtimeVersion", "4.2.0"),
                        summary = obj.optString("summary", ""),
                        installSteps = obj.optString("installSteps", ""),
                        pythonCode = obj.optString("sourceCode", ""),
                        skillUsed = obj.optString("skillUsed", "Restored Backup")
                    )
                )
            }
        }
        return ParsedBackupData(skills = parsedSkills, artifacts = parsedArtifacts)
    }

    fun readTextFromUri(uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    private fun writeToSafTree(
        treeUri: Uri,
        addons: List<BlenderAddonEntity>,
        jsonPayload: String
    ) {
        val resolver = context.contentResolver
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)

        val blenderFolderUri = findOrCreateSubfolder(treeUri, rootDocUri, "Blender_Addons")
        val pythonFolderUri = findOrCreateSubfolder(treeUri, rootDocUri, "Python_Scripts")
        val javaFolderUri = findOrCreateSubfolder(treeUri, rootDocUri, "Java_Classes")
        val jsonFolderUri = findOrCreateSubfolder(treeUri, rootDocUri, "Backups_JSON")

        addons.forEach { item ->
            val targetParent = when (item.targetType) {
                ForgeTargetType.JAVA_CLASS.id -> javaFolderUri
                ForgeTargetType.PYTHON_SCRIPT.id -> pythonFolderUri
                else -> blenderFolderUri
            }
            val safeName = sanitizeFileName(item.fileName, item.targetType)
            val mime = if (safeName.endsWith(".java")) "text/x-java-source" else "text/x-python"
            upsertSafFile(treeUri, targetParent, safeName, mime, item.pythonCode)
        }

        upsertSafFile(treeUri, jsonFolderUri, "arie_7_8_backup.json", "application/json", jsonPayload)
    }

    private fun findOrCreateSubfolder(treeUri: Uri, parentDocUri: Uri, folderName: String): Uri {
        val existing = findChildDocument(treeUri, parentDocUri, folderName)
        if (existing != null) return existing
        return DocumentsContract.createDocument(
            context.contentResolver,
            parentDocUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            folderName
        ) ?: parentDocUri
    }

    private fun upsertSafFile(
        treeUri: Uri,
        parentDocUri: Uri,
        fileName: String,
        mimeType: String,
        content: String
    ) {
        val targetUri = findChildDocument(treeUri, parentDocUri, fileName)
            ?: DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                mimeType,
                fileName
            )
            ?: return

        context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        }
    }

    private fun findChildDocument(treeUri: Uri, parentDocUri: Uri, targetName: String): Uri? {
        val parentDocId = DocumentsContract.getDocumentId(parentDocUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                if (name == targetName && idIdx >= 0) {
                    val docId = cursor.getString(idIdx)
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                }
            }
        }
        return null
    }

    private fun buildFormattedJson(
        addons: List<BlenderAddonEntity>,
        skills: List<SkillEntity>,
        messages: List<ChatMessageEntity>,
        timestamp: String
    ): String {
        val root = JSONObject()
        root.put("app", "Arie.7.8")
        root.put("exported_at", timestamp)

        val customSkillsArray = JSONArray()
        skills.filter { !it.isBuiltIn }.forEach { s ->
            customSkillsArray.put(
                JSONObject().apply {
                    put("name", s.name)
                    put("category", s.category)
                    put("descriptionEn", s.descriptionEn)
                    put("descriptionId", s.descriptionId)
                    put("systemPrompt", s.systemPrompt)
                    put("preferredLanguage", s.preferredLanguage)
                }
            )
        }
        root.put("custom_skills", customSkillsArray)

        val artifactsArray = JSONArray()
        addons.forEach { a ->
            artifactsArray.put(
                JSONObject().apply {
                    put("title", a.title)
                    put("identifier", a.blIdname)
                    put("targetType", a.targetType)
                    put("fileName", a.fileName)
                    put("category", a.category)
                    put("runtimeVersion", a.blenderVersion)
                    put("summary", a.summary)
                    put("installSteps", a.installSteps)
                    put("skillUsed", a.skillUsed)
                    put("sourceCode", a.pythonCode)
                }
            )
        }
        root.put("artifacts", artifactsArray)

        val chatArray = JSONArray()
        messages.forEach { m ->
            chatArray.put(
                JSONObject().apply {
                    put("role", m.role)
                    put("skillName", m.skillName)
                    put("usedAgentMode", m.usedAgentMode)
                    put("text", m.text)
                }
            )
        }
        root.put("chat_history", chatArray)

        return root.toString(2)
    }

    private fun sanitizeFileName(rawName: String, targetType: String): String {
        val ext = if (targetType == ForgeTargetType.JAVA_CLASS.id) ".java" else ".py"
        val cleaned = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return if (cleaned.endsWith(ext)) cleaned else "$cleaned$ext"
    }
}
