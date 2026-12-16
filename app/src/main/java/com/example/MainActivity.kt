package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AppThemeId
import com.example.data.model.UiLanguage
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AddonVaultScreen
import com.example.ui.screens.AnimeWelcomeLockScreen
import com.example.ui.screens.SkillsScreen
import com.example.ui.screens.StudioChatScreen
import com.example.ui.screens.ThemeTtsScreen
import com.example.ui.theme.ArieAiTheme
import com.example.ui.viewmodel.ArieViewModel

private enum class ArieRoute(
    val route: String,
    val labelId: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    STUDIO(
        route = "studio_chat",
        labelId = "Agen AI",
        labelEn = "AI Agent",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    ),
    VAULT(
        route = "addon_vault",
        labelId = "Forge",
        labelEn = "Forge",
        selectedIcon = Icons.Filled.Extension,
        unselectedIcon = Icons.Outlined.Extension
    ),
    SKILLS(
        route = "skills",
        labelId = "Skill",
        labelEn = "Skills",
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune
    ),
    THEME_TTS(
        route = "theme_tts",
        labelId = "Tema & TTS",
        labelEn = "Theme & TTS",
        selectedIcon = Icons.Filled.Palette,
        unselectedIcon = Icons.Outlined.Palette
    )
}

class MainActivity : ComponentActivity() {
    private val viewModel: ArieViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val lockState by viewModel.lockState.collectAsStateWithLifecycle()
            val activeTheme = if (!lockState.isUnlocked && !preferences.themeId.isDark) {
                AppThemeId.BLENDER_STUDIO
            } else {
                preferences.themeId
            }
            ArieAiTheme(themeId = activeTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AnimatedContent(
                        targetState = lockState.isUnlocked,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(320)) togetherWith
                                fadeOut(animationSpec = tween(240))
                        },
                        label = "app_lock_transition"
                    ) { unlocked ->
                        if (!unlocked) {
                            val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
                            AnimeWelcomeLockScreen(
                                lockState = lockState,
                                uiLanguage = preferences.uiLanguage,
                                customCutsceneUri = preferences.customCutsceneUri,
                                ttsState = ttsState,
                                onSelectLanguage = viewModel::setUiLanguage,
                                onAutoPlayWelcomeVoice = viewModel::playAutoAnimeWelcomeVoice,
                                onUnlockAttempt = viewModel::attemptUnlock,
                                onClearError = viewModel::clearLockError
                            )
                        } else {
                            ArieAiApp(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            viewModel.onAppBackgrounded()
        }
        super.onStop()
    }
}

@Composable
private fun ArieAiApp(viewModel: ArieViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val skills by viewModel.skills.collectAsStateWithLifecycle()
    val activeSkill by viewModel.activeSkill.collectAsStateWithLifecycle()
    val savedAddons by viewModel.savedAddons.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val streamState by viewModel.streamState.collectAsStateWithLifecycle()
    val forgeState by viewModel.forgeState.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val lastBackupResult by viewModel.lastBackupResult.collectAsStateWithLifecycle()

    val isId = preferences.uiLanguage == UiLanguage.INDONESIAN

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ArieRoute.STUDIO.route

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val copyToClipboard: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Arie.7.8 Code", text))
    }

    val exportCodeFile: (String, String, String) -> Unit = { title, langOrFile, code ->
        val intent = viewModel.buildExportCodeIntent(title, langOrFile, code)
        context.startActivity(intent)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        ArieRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = if (isId) dest.labelId else dest.labelEn
                                    )
                                },
                                label = {
                                    Text(if (isId) dest.labelId else dest.labelEn)
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        ArieRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = if (isId) dest.labelId else dest.labelEn
                                    )
                                },
                                label = {
                                    Text(if (isId) dest.labelId else dest.labelEn)
                                },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ArieRoute.STUDIO.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ArieRoute.STUDIO.route) {
                        StudioChatScreen(
                            preferences = preferences,
                            activeSkill = activeSkill,
                            messages = messages,
                            streamState = streamState,
                            ttsState = ttsState,
                            onSendMessage = viewModel::sendChatMessage,
                            onToggleDeepThinking = viewModel::setDeepThinking,
                            onToggleAgentMode = viewModel::setAgentMode,
                            onToggleAutoSpeak = viewModel::setAutoSpeak,
                            onNavigateToSkills = { navigateTo(ArieRoute.SKILLS.route) },
                            onCopyCode = copyToClipboard,
                            onSaveSnippet = viewModel::saveSnippetToVault,
                            onExportCode = exportCodeFile,
                            onSpeak = viewModel::speakText,
                            onStopSpeak = viewModel::stopSpeaking,
                            onClearChat = viewModel::clearChat
                        )
                    }

                    composable(ArieRoute.VAULT.route) {
                        AddonVaultScreen(
                            preferences = preferences,
                            forgeState = forgeState,
                            savedAddons = savedAddons,
                            lastBackupResult = lastBackupResult,
                            onForgeArtifact = viewModel::forgeArtifact,
                            onDismissForgeStatus = viewModel::resetForgeState,
                            onCopyCode = copyToClipboard,
                            onExportFile = exportCodeFile,
                            onSpeakSummary = { text -> viewModel.speakText(text) },
                            onDeleteAddon = viewModel::deleteAddon,
                            onToggleAutoBackup = viewModel::setAutoBackupEnabled,
                            onSelectBackupFolder = viewModel::onBackupFolderSelected,
                            onRunBackupNow = viewModel::runBackupNow,
                            onRestoreBackup = viewModel::restoreBackupFromUri
                        )
                    }

                    composable(ArieRoute.SKILLS.route) {
                        SkillsScreen(
                            preferences = preferences,
                            skills = skills,
                            onSelectSkill = viewModel::selectSkill,
                            onSaveCustomSkill = viewModel::saveCustomSkill,
                            onDeleteCustomSkill = viewModel::deleteCustomSkill
                        )
                    }

                    composable(ArieRoute.THEME_TTS.route) {
                        ThemeTtsScreen(
                            preferences = preferences,
                            ttsState = ttsState,
                            onSelectTheme = viewModel::setTheme,
                            onSelectUiLanguage = viewModel::setUiLanguage,
                            onSelectTtsLanguage = viewModel::setTtsLanguageMode,
                            onSelectVisualizerStyle = viewModel::setVoiceVisualizerStyle,
                            onSelectVoiceProfile = viewModel::setVoiceProfile,
                            onToggleNeuralTts = viewModel::setNeuralTtsEnabled,
                            onChangeSpeechRate = viewModel::setTtsSpeechRate,
                            onChangePitch = viewModel::setTtsPitch,
                            onToggleAutoSpeak = viewModel::setAutoSpeak,
                            onPlayReferenceSample = viewModel::playAvatarReferenceSample,
                            onSpeakSample = viewModel::speakWithExplicitLocale,
                            onStopSpeak = viewModel::stopSpeaking,
                            onLockApp = viewModel::lockAppNow,
                            onPickCustomCutscene = viewModel::setCustomCutsceneVideo,
                            onResetCustomCutscene = viewModel::resetCutsceneVideo
                        )
                    }
                }
            }
        }
    }
}
