package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "skills")
data class SkillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val descriptionEn: String,
    val descriptionId: String,
    val systemPrompt: String,
    val preferredLanguage: String = "auto", // "auto", "id", "en"
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "blender_addons")
data class BlenderAddonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val blIdname: String,
    val targetType: String = "blender_py", // "blender_py", "python", "java"
    val fileName: String = "arie_script.py",
    val category: String,
    val blenderVersion: String,
    val summary: String,
    val installSteps: String,
    val pythonCode: String,
    val skillUsed: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model"
    val text: String,
    val skillName: String,
    val usedDeepThinking: Boolean,
    val usedAgentMode: Boolean = false,
    val agentPlanSummary: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
