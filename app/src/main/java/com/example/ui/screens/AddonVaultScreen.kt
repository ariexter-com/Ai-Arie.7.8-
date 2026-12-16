package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupResult
import com.example.data.local.BlenderAddonEntity
import com.example.data.model.AddonForgeState
import com.example.data.model.BlenderCategory
import com.example.data.model.ForgeTargetType
import com.example.data.model.UiLanguage
import com.example.data.model.UserPreferences
import com.example.ui.theme.MonoFontFamily

@Composable
fun AddonVaultScreen(
    preferences: UserPreferences,
    forgeState: AddonForgeState,
    savedAddons: List<BlenderAddonEntity>,
    lastBackupResult: BackupResult?,
    onForgeArtifact: (String, ForgeTargetType, BlenderCategory, String, String) -> Unit,
    onDismissForgeStatus: () -> Unit,
    onCopyCode: (String) -> Unit,
    onExportFile: (String, String, String) -> Unit,
    onSpeakSummary: (String) -> Unit,
    onDeleteAddon: (Long) -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onSelectBackupFolder: (Uri) -> Unit,
    onRunBackupNow: () -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val isId = preferences.uiLanguage == UiLanguage.INDONESIAN
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onSelectBackupFolder(uri)
        }
    }
    val restorePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onRestoreBackup(uri)
        }
    }
    var targetType by rememberSaveable { mutableStateOf(ForgeTargetType.BLENDER_ADDON) }
    var titleName by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(BlenderCategory.MESH_MODELING) }
    var runtimeVersion by rememberSaveable { mutableStateOf("4.2.0") }
    var goalDescription by rememberSaveable { mutableStateOf("") }
    var vaultFilter by rememberSaveable { mutableStateOf("all") }
    var inspectedItem by remember { mutableStateOf<BlenderAddonEntity?>(null) }

    val availableCategories = when (targetType) {
        ForgeTargetType.BLENDER_ADDON -> listOf(
            BlenderCategory.MESH_MODELING,
            BlenderCategory.OBJECT_TOOLS,
            BlenderCategory.SHADER_NODES,
            BlenderCategory.GEOMETRY_NODES,
            BlenderCategory.RIGGING_ANIM,
            BlenderCategory.IMPORT_EXPORT
        )
        ForgeTargetType.PYTHON_SCRIPT -> listOf(BlenderCategory.PYTHON_AUTO, BlenderCategory.IMPORT_EXPORT)
        ForgeTargetType.JAVA_CLASS -> listOf(BlenderCategory.JAVA_BACKEND)
    }

    val versionOptions = when (targetType) {
        ForgeTargetType.BLENDER_ADDON -> listOf("4.3.0", "4.2.0", "4.0.0", "3.6.0", "3.3.0", "2.93.0", "2.83.0", "2.79", "5.0.0")
        ForgeTargetType.PYTHON_SCRIPT -> listOf("Python 3.12", "Python 3.11", "Python 3.10")
        ForgeTargetType.JAVA_CLASS -> listOf("Java 21", "Java 17", "Java 11")
    }

    val filteredVault = remember(savedAddons, vaultFilter) {
        if (vaultFilter == "all") savedAddons
        else savedAddons.filter { it.targetType == vaultFilter }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = if (isId) "Arie.7.8 Code & Add-on Forge" else "Arie.7.8 Code & Add-on Forge",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isId) {
                            "Bangun & ekspor Add-on Blender versi berapa pun (.py), Skrip Python (.py), atau Kelas Java (.java)."
                        } else {
                            "Build & export Blender Add-ons for any version (.py), Python Scripts (.py), or Java Classes (.java)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                AutoBackupFolderCard(
                    preferences = preferences,
                    lastBackupResult = lastBackupResult,
                    isId = isId,
                    onToggleAutoBackup = onToggleAutoBackup,
                    onPickFolder = { folderPickerLauncher.launch(null) },
                    onBackupNow = onRunBackupNow,
                    onRestoreJson = { restorePickerLauncher.launch(arrayOf("application/json", "*/*")) }
                )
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isId) "Target Generator" else "Target Artifact",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ForgeTargetType.entries.forEach { target ->
                                FilterChip(
                                    selected = targetType == target,
                                    onClick = {
                                        targetType = target
                                        selectedCategory = when (target) {
                                            ForgeTargetType.BLENDER_ADDON -> BlenderCategory.MESH_MODELING
                                            ForgeTargetType.PYTHON_SCRIPT -> BlenderCategory.PYTHON_AUTO
                                            ForgeTargetType.JAVA_CLASS -> BlenderCategory.JAVA_BACKEND
                                        }
                                        runtimeVersion = when (target) {
                                            ForgeTargetType.BLENDER_ADDON -> "4.2.0"
                                            ForgeTargetType.PYTHON_SCRIPT -> "Python 3.12"
                                            ForgeTargetType.JAVA_CLASS -> "Java 21"
                                        }
                                    },
                                    label = {
                                        Text("${if (isId) target.labelId else target.labelEn} (${target.extension})")
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("forge_target_${target.id}")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = titleName,
                            onValueChange = { titleName = it },
                            label = {
                                Text(
                                    when (targetType) {
                                        ForgeTargetType.JAVA_CLASS -> if (isId) "Nama Kelas / Modul Java" else "Java Class / Module Name"
                                        ForgeTargetType.PYTHON_SCRIPT -> if (isId) "Nama Skrip Python" else "Python Script Name"
                                        ForgeTargetType.BLENDER_ADDON -> if (isId) "Nama Add-on Blender" else "Blender Add-on Name"
                                    }
                                )
                            },
                            placeholder = {
                                Text(
                                    when (targetType) {
                                        ForgeTargetType.JAVA_CLASS -> "ArieMeshAnalyzer"
                                        ForgeTargetType.PYTHON_SCRIPT -> "Arie Batch Converter"
                                        ForgeTargetType.BLENDER_ADDON -> "Arie Auto Bevel Pro"
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forge_addon_name_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(if (isId) cat.labelId else cat.labelEn) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isId) {
                                    "Versi Target (Pilih cepat atau ketik bebas)"
                                } else {
                                    "Target Version (Quick pick or type any version)"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                versionOptions.forEach { ver ->
                                    FilterChip(
                                        selected = runtimeVersion == ver,
                                        onClick = { runtimeVersion = ver },
                                        label = { Text(ver) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = runtimeVersion,
                                onValueChange = { runtimeVersion = it },
                                label = {
                                    Text(
                                        if (isId) "Versi Kustom (contoh: 2.79, 3.6.5, 4.3, 5.0)"
                                        else "Custom Version (e.g. 2.79, 3.6.5, 4.3, 5.0)"
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("forge_custom_version_input")
                            )
                        }

                        OutlinedTextField(
                            value = goalDescription,
                            onValueChange = { goalDescription = it },
                            label = {
                                Text(if (isId) "Spesifikasi & Fitur" else "Features & Specification")
                            },
                            placeholder = {
                                Text(
                                    if (isId) {
                                        "Jelaskan fungsi, kelas, panel, atau logika yang diinginkan..."
                                    } else {
                                        "Describe functions, classes, UI panel, or logic..."
                                    }
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forge_goal_input")
                        )

                        val isGenerating = forgeState is AddonForgeState.Generating
                        Button(
                            onClick = {
                                onForgeArtifact(
                                    titleName,
                                    targetType,
                                    selectedCategory,
                                    runtimeVersion,
                                    goalDescription
                                )
                            },
                            enabled = titleName.isNotBlank() && goalDescription.isNotBlank() && !isGenerating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("forge_generate_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    if (isId) "Merakit ${targetType.extension}..." else "Forging ${targetType.extension}..."
                                )
                            } else {
                                Icon(Icons.Default.Build, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (isId) {
                                        "Buat ${targetType.labelId} (${targetType.extension})"
                                    } else {
                                        "Forge ${targetType.labelEn} (${targetType.extension})"
                                    }
                                )
                            }
                        }

                        if (forgeState is AddonForgeState.Error) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = forgeState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onDismissForgeStatus) {
                                        Text("OK")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isId) "Vault Kode & Add-on (${filteredVault.size})" else "Code & Add-on Vault (${filteredVault.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filters = listOf(
                            "all" to (if (isId) "Semua" else "All"),
                            ForgeTargetType.BLENDER_ADDON.id to "Blender",
                            ForgeTargetType.PYTHON_SCRIPT.id to "Python",
                            ForgeTargetType.JAVA_CLASS.id to "Java"
                        )
                        filters.forEach { (key, label) ->
                            FilterChip(
                                selected = vaultFilter == key,
                                onClick = { vaultFilter = key },
                                label = { Text(label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (filteredVault.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Extension,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (isId) {
                                    "Belum ada kode tersimpan di kategori ini. Gunakan Forge di atas atau simpan kode dari obrolan Agen!"
                                } else {
                                    "No saved artifacts in this filter yet. Use Forge above or save code from Agent chat!"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredVault, key = { it.id }) { item ->
                    SavedArtifactCard(
                        item = item,
                        isId = isId,
                        onInspect = { inspectedItem = item },
                        onCopy = { onCopyCode(item.pythonCode) },
                        onExport = { onExportFile(item.title, item.fileName, item.pythonCode) },
                        onSpeak = { onSpeakSummary("${item.title}. ${item.summary}") },
                        onDelete = { onDeleteAddon(item.id) }
                    )
                }
            }
        }
    }

    inspectedItem?.let { item ->
        val ext = if (item.targetType == ForgeTargetType.JAVA_CLASS.id) ".java" else ".py"
        AlertDialog(
            onDismissRequest = { inspectedItem = null },
            title = {
                Column {
                    Text(item.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${item.fileName} • ${item.blenderVersion}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (item.summary.isNotBlank()) {
                        Text(item.summary, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (item.installSteps.isNotBlank()) {
                        Text(
                            text = if (isId) "Cara Pasang / Jalankan:" else "Install / Run Steps:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(item.installSteps, style = MaterialTheme.typography.bodySmall)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.pythonCode,
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onExportFile(item.title, item.fileName, item.pythonCode) }) {
                    Text(if (isId) "Ekspor $ext" else "Export $ext")
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedItem = null }) {
                    Text(if (isId) "Tutup" else "Close")
                }
            }
        )
    }
}

@Composable
private fun SavedArtifactCard(
    item: BlenderAddonEntity,
    isId: Boolean,
    onInspect: () -> Unit,
    onCopy: () -> Unit,
    onExport: () -> Unit,
    onSpeak: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = if (item.targetType == ForgeTargetType.JAVA_CLASS.id) ".java" else ".py"
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(18.dp)
            )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${item.category} • ${item.blenderVersion} • ${item.fileName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onSpeak,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vault_speak_button_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = if (isId) "Bacakan ringkasan" else "Speak summary",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (item.summary.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onInspect,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isId) "Lihat Kode" else "View Code")
                }

                Button(
                    onClick = onExport,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(ext)
                }

                Spacer(Modifier.weight(1f))

                IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = if (isId) "Salin" else "Copy")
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
}

@Composable
private fun AutoBackupFolderCard(
    preferences: UserPreferences,
    lastBackupResult: BackupResult?,
    isId: Boolean,
    onToggleAutoBackup: (Boolean) -> Unit,
    onPickFolder: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreJson: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isId) "Auto-Backup Terformat ke Folder" else "Formatted Auto-Backup to Folder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isId) {
                            "Otomatis simpan ke subfolder rapi saat kode/skill baru dibuat."
                        } else {
                            "Automatically saves into organized subfolders when new code or skills are created."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = preferences.autoBackupEnabled,
                    onCheckedChange = onToggleAutoBackup,
                    modifier = Modifier.testTag("auto_backup_switch")
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val activeFolder = preferences.backupFolderLabel.ifBlank {
                        if (isId) "Folder Aplikasi (ArieBackup)" else "App Folder (ArieBackup)"
                    }
                    Text(
                        text = if (isId) "Folder Aktif: $activeFolder" else "Active Folder: $activeFolder",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Blender_Addons/*.py • Python_Scripts/*.py • Java_Classes/*.java • Backups_JSON/arie_7_8_backup.json",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (lastBackupResult != null) {
                        Spacer(Modifier.height(2.dp))
                        val statusText = if (lastBackupResult.success) {
                            if (isId) {
                                "Terakhir dibackup: ${lastBackupResult.timestampLabel} (${lastBackupResult.artifactFilesWritten} file ke ${lastBackupResult.destinationLabel})"
                            } else {
                                "Last backup: ${lastBackupResult.timestampLabel} (${lastBackupResult.artifactFilesWritten} files to ${lastBackupResult.destinationLabel})"
                            }
                        } else {
                            if (isId) {
                                "Backup gagal: ${lastBackupResult.errorMessage ?: "Error"}"
                            } else {
                                "Backup failed: ${lastBackupResult.errorMessage ?: "Error"}"
                            }
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lastBackupResult.success) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickFolder,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pick_backup_folder_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CreateNewFolder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isId) "Pilih Folder" else "Pick Folder")
                }

                Button(
                    onClick = onBackupNow,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("backup_now_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Backup,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isId) "Backup Sekarang" else "Backup Now")
                }

                OutlinedButton(
                    onClick = onRestoreJson,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("restore_backup_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isId) "Restore JSON" else "Restore JSON")
                }
            }
        }
    }
}

