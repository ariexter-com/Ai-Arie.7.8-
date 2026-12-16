package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.SkillEntity
import com.example.data.model.UiLanguage
import com.example.data.model.UserPreferences

@Composable
fun SkillsScreen(
    preferences: UserPreferences,
    skills: List<SkillEntity>,
    onSelectSkill: (Long) -> Unit,
    onSaveCustomSkill: (Long?, String, String, String, String, String) -> Unit,
    onDeleteCustomSkill: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val isId = preferences.uiLanguage == UiLanguage.INDONESIAN
    var showSkillDialog by remember { mutableStateOf(false) }
    var editingSkill by remember { mutableStateOf<SkillEntity?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = if (isId) "Skill Arie AI & Blender" else "Arie AI & Blender Skills",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isId) {
                            "Pilih keahlian aktif untuk mengarahkan gaya kode Blender Python & gaya suara TTS Arie AI, atau buat skill kustom sendiri."
                        } else {
                            "Pick the active specialization to shape Arie AI's Blender Python architecture and TTS explanation style, or craft your own skill."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(skills, key = { it.id }) { skill ->
                val isActive = skill.id == preferences.activeSkillId
                SkillCard(
                    skill = skill,
                    isActive = isActive,
                    isId = isId,
                    onSelect = { onSelectSkill(skill.id) },
                    onEdit = {
                        editingSkill = skill
                        showSkillDialog = true
                    },
                    onDelete = { onDeleteCustomSkill(skill.id) }
                )
            }
        }

        FloatingActionButton(
            onClick = {
                editingSkill = null
                showSkillDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_custom_skill_fab"),
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = if (isId) "Tambah Skill Kustom" else "Create Custom Skill"
            )
        }
    }

    if (showSkillDialog) {
        SkillEditorDialog(
            initialSkill = editingSkill,
            isId = isId,
            onDismiss = { showSkillDialog = false },
            onSave = { id, name, category, desc, prompt, lang ->
                onSaveCustomSkill(id, name, category, desc, prompt, lang)
                showSkillDialog = false
            }
        )
    }
}

@Composable
private fun SkillCard(
    skill: SkillEntity,
    isActive: Boolean,
    isId: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val borderColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        tonalElevation = if (isActive) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(if (isActive) 2.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .testTag("skill_card_${skill.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Default.CheckCircle else Icons.Default.Psychology,
                        contentDescription = null,
                        tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = skill.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = skill.category,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (skill.isBuiltIn) {
                                    if (isId) "• Bawaan" else "• Built-in"
                                } else {
                                    if (isId) "• Kustom" else "• Custom"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!skill.isBuiltIn) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = if (isId) "Ubah" else "Edit")
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = if (isId) "Hapus" else "Delete",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isId) skill.descriptionId else skill.descriptionEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SkillEditorDialog(
    initialSkill: SkillEntity?,
    isId: Boolean,
    onDismiss: () -> Unit,
    onSave: (Long?, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialSkill?.name ?: "") }
    var category by remember { mutableStateOf(initialSkill?.category ?: "Blender Custom") }
    var description by remember {
        mutableStateOf(
            if (isId) initialSkill?.descriptionId.orEmpty() else initialSkill?.descriptionEn.orEmpty()
        )
    }
    var systemPrompt by remember { mutableStateOf(initialSkill?.systemPrompt ?: "") }
    var preferredLang by remember { mutableStateOf(initialSkill?.preferredLanguage ?: "auto") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialSkill == null) {
                    if (isId) "Buat Skill Arie Baru" else "Create New Arie Skill"
                } else {
                    if (isId) "Ubah Skill Kustom" else "Edit Custom Skill"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isId) "Nama Skill" else "Skill Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("skill_name_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(if (isId) "Kategori" else "Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isId) "Deskripsi Singkat" else "Short Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    label = { Text(if (isId) "Instruksi Sistem AI" else "AI System Prompt") },
                    placeholder = {
                        Text(
                            if (isId) {
                                "Misal: Fokus buat add-on Blender untuk baking tekstur PBR otomatis..."
                            } else {
                                "e.g. Focus on Blender add-ons for automated PBR texture baking..."
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("skill_prompt_input")
                )

                Text(
                    text = if (isId) "Bahasa Respons & TTS" else "Response & TTS Language",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("auto" to "Auto", "id" to "Indonesia", "en" to "English").forEach { (code, label) ->
                        FilterChip(
                            selected = preferredLang == code,
                            onClick = { preferredLang = code },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialSkill?.id,
                        name,
                        category,
                        description,
                        systemPrompt,
                        preferredLang
                    )
                },
                enabled = name.isNotBlank() && systemPrompt.isNotBlank(),
                modifier = Modifier.testTag("save_skill_button")
            ) {
                Text(if (isId) "Simpan" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isId) "Batal" else "Cancel")
            }
        }
    )
}
