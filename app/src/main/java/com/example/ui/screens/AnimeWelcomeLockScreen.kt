package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.UiLanguage
import com.example.security.AppLockState
import com.example.security.LockReason
import com.example.tts.TtsPlaybackState
import com.example.ui.components.ArieCinematic995Background
import kotlin.math.roundToInt

@Composable
fun AnimeWelcomeLockScreen(
    lockState: AppLockState,
    uiLanguage: UiLanguage,
    customCutsceneUri: String,
    ttsState: TtsPlaybackState,
    onSelectLanguage: (UiLanguage) -> Unit,
    onAutoPlayWelcomeVoice: () -> Unit,
    onUnlockAttempt: (String, String) -> Boolean,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isId = uiLanguage == UiLanguage.INDONESIAN
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var emailInput by rememberSaveable { mutableStateOf("") }
    var passwordInput by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var cinemaOnlyMode by rememberSaveable { mutableStateOf(false) }

    // Automatically trigger the natural Male Anime welcome voice whenever the app opens or re-locks
    LaunchedEffect(lockState.isUnlocked, lockState.lockReason) {
        if (!lockState.isUnlocked) {
            onAutoPlayWelcomeVoice()
        }
    }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(lockState.failedAttempts) {
        if (lockState.failedAttempts > 0) {
            val pattern = listOf(-18f, 18f, -12f, 12f, -6f, 0f)
            pattern.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(45))
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "anime_lock_accents")
    val neonFlicker by infiniteTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "neon_flicker"
    )
    val avatarHalo by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_halo"
    )

    val colors = MaterialTheme.colorScheme
    val blenderOrange = colors.primary
    val cyberCyan = colors.secondary
    val animeViolet = colors.tertiary
    val backdropBase = colors.background
    val cardSurface = colors.surfaceContainer.copy(alpha = 0.86f)
    val pillSurface = colors.surfaceContainerHigh.copy(alpha = 0.74f)
    val primaryText = colors.onSurface
    val secondaryText = colors.onSurfaceVariant

    val submitUnlock: () -> Unit = {
        keyboardController?.hide()
        val ok = onUnlockAttempt(emailInput, passwordInput)
        if (ok) {
            passwordInput = ""
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed 9.95-second PC -> Blender -> 3D MP4 Cutscene Background
        ArieCinematic995Background(
            isId = isId,
            customCutsceneUri = customCutsceneUri,
            showTimelineHud = true,
            showLetterboxBars = cinemaOnlyMode,
            hudModifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
        )

        // Top quick bar always accessible (Cinema toggle + Welcome Voice + Language)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = pillSurface,
                modifier = Modifier
                    .border(
                        1.dp,
                        cyberCyan.copy(alpha = if (ttsState.isSpeaking || ttsState.isSynthesizing) 0.9f else 0.45f),
                        RoundedCornerShape(50)
                    )
                    .heightIn(min = 48.dp)
                    .testTag("lock_auto_voice_status")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = if (ttsState.isSpeaking) blenderOrange else cyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            ttsState.isSynthesizing -> if (isId) "Menyiapkan..." else "Loading..."
                            ttsState.isSpeaking -> if (isId) "Suara Anime Pria" else "Anime Male Voice"
                            else -> if (isId) "Auto Suara Pria" else "Auto Male Voice"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryText
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = if (cinemaOnlyMode) blenderOrange.copy(alpha = 0.28f) else pillSurface,
                modifier = Modifier
                    .border(
                        1.dp,
                        blenderOrange.copy(alpha = 0.65f),
                        RoundedCornerShape(50)
                    )
                    .clickable { cinemaOnlyMode = !cinemaOnlyMode }
                    .heightIn(min = 48.dp)
                    .testTag("lock_cinema_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = null,
                        tint = blenderOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (cinemaOnlyMode) {
                            if (isId) "Masuk Akun" else "Show Login"
                        } else {
                            "9.95s"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = pillSurface,
                modifier = Modifier
                    .border(1.dp, animeViolet.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .clickable {
                        onSelectLanguage(
                            if (isId) UiLanguage.ENGLISH else UiLanguage.INDONESIAN
                        )
                    }
                    .heightIn(min = 48.dp)
                    .testTag("lock_language_toggle")
            ) {
                Text(
                    text = if (isId) "ID" else "EN",
                    style = MaterialTheme.typography.labelMedium,
                    color = animeViolet,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        // Foreground Welcome + Account/Password Form (can be hidden in cinemaOnlyMode to watch full 9.95s scene)
        AnimatedVisibility(
            visible = !cinemaOnlyMode,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 56.dp, bottom = 58.dp)
                .imePadding()
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .scale(avatarHalo)
                                .clip(CircleShape)
                                .background(
                                    Brush.sweepGradient(
                                        listOf(
                                            blenderOrange.copy(alpha = neonFlicker),
                                            cyberCyan.copy(alpha = neonFlicker),
                                            animeViolet.copy(alpha = neonFlicker),
                                            blenderOrange.copy(alpha = neonFlicker)
                                        )
                                    )
                                )
                        )
                        Image(
                            painter = painterResource(id = R.drawable.img_arie_avatar),
                            contentDescription = stringResource(R.string.cd_arie_avatar),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .border(2.dp, backdropBase, CircleShape)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = blenderOrange.copy(alpha = 0.16f + 0.10f * neonFlicker),
                        modifier = Modifier.border(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    blenderOrange.copy(alpha = neonFlicker),
                                    cyberCyan.copy(alpha = neonFlicker)
                                )
                            ),
                            RoundedCornerShape(50)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = blenderOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ANIME WELCOME • PC → BLENDER 3D",
                                style = MaterialTheme.typography.labelMedium,
                                color = primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isId) "ようこそ • Selamat Datang!" else "ようこそ • Welcome Back!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = primaryText,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Arie.7.8 AI Studio • 9.95s 3D Motion Loop",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (lockState.lockReason == LockReason.TIMEOUT_20S) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cyberCyan.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, cyberCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = cyberCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isId) {
                                        "Sesi dikunci otomatis karena aplikasi ditutup/ditinggal ≥ 20 detik."
                                    } else {
                                        "Auto-locked after leaving the app for ≥ 20 seconds."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = primaryText
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = cardSurface,
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        blenderOrange.copy(alpha = 0.35f + 0.55f * neonFlicker),
                                        cyberCyan.copy(alpha = 0.35f + 0.55f * (1f - neonFlicker * 0.4f)),
                                        animeViolet.copy(alpha = 0.45f + 0.45f * neonFlicker)
                                    )
                                ),
                                shape = RoundedCornerShape(26.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isId) "Masuk ke Akun Arie.7.8" else "Sign In to Arie.7.8",
                                style = MaterialTheme.typography.titleMedium,
                                color = primaryText,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = {
                                    emailInput = it
                                    onClearError()
                                },
                                label = {
                                    Text(if (isId) "Akun / Email" else "Account / Email")
                                },
                                placeholder = { Text("email@domain.com") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AlternateEmail,
                                        contentDescription = null,
                                        tint = cyberCyan
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = primaryText,
                                    unfocusedTextColor = primaryText,
                                    focusedBorderColor = cyberCyan,
                                    unfocusedBorderColor = colors.outline,
                                    focusedLabelColor = cyberCyan,
                                    unfocusedLabelColor = secondaryText,
                                    cursorColor = blenderOrange
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_email_input")
                            )

                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = {
                                    passwordInput = it
                                    onClearError()
                                },
                                label = {
                                    Text(if (isId) "Kata Sandi (PW)" else "Password (PW)")
                                },
                                placeholder = {
                                    Text(if (isId) "Masukkan kata sandi..." else "Enter password...")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = blenderOrange
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { passwordVisible = !passwordVisible },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("lock_password_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (passwordVisible) {
                                                Icons.Default.VisibilityOff
                                            } else {
                                                Icons.Default.Visibility
                                            },
                                            contentDescription = if (isId) {
                                                "Tampilkan atau sembunyikan kata sandi"
                                            } else {
                                                "Show or hide password"
                                            },
                                            tint = secondaryText
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { submitUnlock() }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = primaryText,
                                    unfocusedTextColor = primaryText,
                                    focusedBorderColor = blenderOrange,
                                    unfocusedBorderColor = colors.outline,
                                    focusedLabelColor = blenderOrange,
                                    unfocusedLabelColor = secondaryText,
                                    cursorColor = cyberCyan
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_password_input")
                            )

                            AnimatedVisibility(visible = lockState.errorMessage != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.errorContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            colors.error.copy(alpha = 0.6f),
                                            RoundedCornerShape(12.dp)
                                        )
                                ) {
                                    Text(
                                        text = lockState.errorMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = submitUnlock,
                                enabled = emailInput.isNotBlank() && passwordInput.isNotBlank(),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = blenderOrange,
                                    contentColor = colors.onPrimary,
                                    disabledContainerColor = colors.surfaceContainerHighest,
                                    disabledContentColor = secondaryText
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("lock_submit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isId) "Buka Arie.7.8" else "Unlock Arie.7.8",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = cyberCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isId) {
                                        "Auto-lock 20 detik aktif • Latar video 9.95 detik"
                                    } else {
                                        "20s auto-lock active • 9.95s 3D motion background"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
