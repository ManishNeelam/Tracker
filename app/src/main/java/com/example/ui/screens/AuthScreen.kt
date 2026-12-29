package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AuthScreenMode
import com.example.ui.ClassTrackUiState
import com.example.ui.components.ClassTrackLogoMark
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors

@Composable
fun AuthScreen(
    uiState: ClassTrackUiState,
    onSwitchMode: (AuthScreenMode) -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onResetPassword: (String) -> Unit,
    onEnterDemoMode: () -> Unit,
    onToggleTheme: () -> Unit,
    onSaveSupabaseConfig: (String, String) -> Unit,
    onClearSupabaseConfig: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val isWide = maxWidth >= 760.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                AuthHeroPanel(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                )
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AuthFormContainer(
                        uiState = uiState,
                        showCompactHeader = false,
                        onSwitchMode = onSwitchMode,
                        onSignIn = onSignIn,
                        onSignUp = onSignUp,
                        onResetPassword = onResetPassword,
                        onEnterDemoMode = onEnterDemoMode,
                        onToggleTheme = onToggleTheme,
                        onSaveSupabaseConfig = onSaveSupabaseConfig,
                        onClearSupabaseConfig = onClearSupabaseConfig,
                        modifier = Modifier.widthIn(max = 460.dp),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AuthCompactBanner(onToggleTheme = onToggleTheme, isDarkMode = uiState.isDarkMode)
                Spacer(modifier = Modifier.height(16.dp))
                AuthFormContainer(
                    uiState = uiState,
                    showCompactHeader = true,
                    onSwitchMode = onSwitchMode,
                    onSignIn = onSignIn,
                    onSignUp = onSignUp,
                    onResetPassword = onResetPassword,
                    onEnterDemoMode = onEnterDemoMode,
                    onToggleTheme = onToggleTheme,
                    onSaveSupabaseConfig = onSaveSupabaseConfig,
                    onClearSupabaseConfig = onClearSupabaseConfig,
                    modifier = Modifier.widthIn(max = 480.dp),
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun AuthHeroPanel(modifier: Modifier = Modifier) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_auth_hero)
    } else null

    Box(modifier = modifier.background(Color(0xFF0B1120))) {
        AsyncImage(
            model = R.drawable.img_auth_hero,
            contentDescription = "ClassTrack twilight academic workspace illustration",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0B1120).copy(alpha = 0.72f),
                            Color(0xFF0B1120).copy(alpha = 0.45f),
                            Color(0xFF0B1120).copy(alpha = 0.92f),
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(36.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClassTrackLogoMark(size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Your entire semester,\nengineered into one calm hub.",
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                )
                Text(
                    text = "Track daily periods, protect your 75% attendance target, never miss a lab sign-off, and sync securely with Supabase Row-Level Security.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFCBD5E1),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusPill("7 Academic Modules", Color.White.copy(alpha = 0.14f), Color.White)
                    StatusPill("Supabase RLS Schema", Color(0xFF059669).copy(alpha = 0.35f), Color(0xFFA7F3D0))
                }
            }
        }
    }
}

@Composable
private fun AuthCompactBanner(
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_auth_hero)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.large),
    ) {
        AsyncImage(
            model = R.drawable.img_auth_hero,
            contentDescription = "ClassTrack banner artwork",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0B1120).copy(alpha = 0.38f),
                            Color(0xFF0B1120).copy(alpha = 0.88f),
                        )
                    )
                )
        )
        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .testTag("auth_theme_toggle"),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF0F172A).copy(alpha = 0.65f),
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = if (isDarkMode) {
                        stringResource(R.string.theme_toggle_light)
                    } else {
                        stringResource(R.string.theme_toggle_dark)
                    },
                    tint = Color.White,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClassTrackLogoMark(size = 36.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE2E8F0),
            )
        }
    }
}

@Composable
private fun AuthFormContainer(
    uiState: ClassTrackUiState,
    showCompactHeader: Boolean,
    onSwitchMode: (AuthScreenMode) -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onResetPassword: (String) -> Unit,
    onEnterDemoMode: () -> Unit,
    onToggleTheme: () -> Unit,
    onSaveSupabaseConfig: (String, String) -> Unit,
    onClearSupabaseConfig: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var showSupabaseDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!showCompactHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("auth_theme_toggle_wide"),
                ) {
                    Icon(
                        imageVector = if (uiState.isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (uiState.isDarkMode) {
                            stringResource(R.string.theme_toggle_light)
                        } else {
                            stringResource(R.string.theme_toggle_dark)
                        },
                    )
                }
            }
        }

        // Instant Demo / Local Mode Fallback Card
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.auth_demo_banner_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    StatusPill(
                        text = if (uiState.isSupabaseConfigured) "Supabase Ready" else "Offline Ready",
                        containerColor = if (uiState.isSupabaseConfigured) semantic.successContainer else semantic.warningContainer,
                        contentColor = if (uiState.isSupabaseConfigured) semantic.onSuccessContainer else semantic.onWarningContainer,
                    )
                }
                Text(
                    text = stringResource(R.string.auth_demo_banner_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onEnterDemoMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("launch_demo_mode_button"),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.auth_enter_demo))
                }
            }
        }

        // Auth Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (uiState.isSupabaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (uiState.isSupabaseConfigured) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = uiState.supabaseStatusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.isSupabaseConfigured) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { showSupabaseDialog = true },
                        modifier = Modifier.testTag("configure_supabase_button"),
                    ) {
                        Text(if (uiState.isSupabaseConfigured) "Key" else "Configure")
                    }
                }

                AnimatedContent(
                    targetState = uiState.authMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_mode_header",
                ) { mode ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val (title, subtitle) = when (mode) {
                            AuthScreenMode.LOGIN -> stringResource(R.string.auth_welcome_back) to stringResource(R.string.auth_login_subtitle)
                            AuthScreenMode.SIGNUP -> stringResource(R.string.auth_create_account) to stringResource(R.string.auth_signup_subtitle)
                            AuthScreenMode.FORGOT_PASSWORD -> stringResource(R.string.auth_reset_password) to stringResource(R.string.auth_forgot_subtitle)
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (uiState.authMode == AuthScreenMode.SIGNUP) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(stringResource(R.string.auth_full_name_label)) },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_name_input"),
                        shape = MaterialTheme.shapes.small,
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.auth_email_label)) },
                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input"),
                    shape = MaterialTheme.shapes.small,
                )

                if (uiState.authMode != AuthScreenMode.FORGOT_PASSWORD) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.auth_password_label)) },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input"),
                        shape = MaterialTheme.shapes.small,
                    )
                }

                if (uiState.authError != null) {
                    Surface(
                        color = semantic.dangerContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = semantic.onDangerContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = uiState.authError,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.onDangerContainer,
                            )
                        }
                    }
                }

                if (uiState.authSuccessMessage != null) {
                    Surface(
                        color = semantic.successContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = semantic.onSuccessContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = uiState.authSuccessMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.onSuccessContainer,
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        when (uiState.authMode) {
                            AuthScreenMode.LOGIN -> onSignIn(email, password)
                            AuthScreenMode.SIGNUP -> onSignUp(fullName, email, password)
                            AuthScreenMode.FORGOT_PASSWORD -> onResetPassword(email)
                        }
                    },
                    enabled = !uiState.isAuthLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("auth_submit_button"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                ) {
                    if (uiState.isAuthLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = when (uiState.authMode) {
                            AuthScreenMode.LOGIN -> stringResource(R.string.auth_sign_in)
                            AuthScreenMode.SIGNUP -> stringResource(R.string.auth_sign_up)
                            AuthScreenMode.FORGOT_PASSWORD -> stringResource(R.string.auth_send_reset)
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (uiState.authMode) {
                        AuthScreenMode.LOGIN -> {
                            TextButton(
                                onClick = { onSwitchMode(AuthScreenMode.FORGOT_PASSWORD) },
                                modifier = Modifier.testTag("auth_forgot_button"),
                            ) {
                                Text(stringResource(R.string.auth_forgot_link))
                            }
                            TextButton(
                                onClick = { onSwitchMode(AuthScreenMode.SIGNUP) },
                                modifier = Modifier.testTag("auth_goto_signup_button"),
                            ) {
                                Text("Create account")
                            }
                        }
                        AuthScreenMode.SIGNUP, AuthScreenMode.FORGOT_PASSWORD -> {
                            TextButton(
                                onClick = { onSwitchMode(AuthScreenMode.LOGIN) },
                                modifier = Modifier.testTag("auth_back_to_login_button"),
                            ) {
                                Text("Back to Sign In")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSupabaseDialog) {
        var urlInput by rememberSaveable {
            mutableStateOf(
                uiState.effectiveSupabaseUrl.takeIf { it.startsWith("https://") && !it.contains("YOUR_SUPABASE") }
                    ?: "https://"
            )
        }
        var keyInput by rememberSaveable { mutableStateOf("") }
        var showKey by rememberSaveable { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showSupabaseDialog = false },
            title = { Text("Connect Supabase") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste your Supabase Project URL and Publishable/Anon key. Saved only on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Supabase Project URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("supabase_url_input"),
                    )
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("Anon / Publishable Key") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showKey) "Hide key" else "Show key",
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("supabase_key_input"),
                    )
                    if (uiState.hasCustomSupabaseConfig) {
                        TextButton(
                            onClick = {
                                onClearSupabaseConfig()
                                showSupabaseDialog = false
                            },
                        ) {
                            Text("Reset to build defaults")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSupabaseConfig(urlInput, keyInput)
                        showSupabaseDialog = false
                    },
                    enabled = urlInput.isNotBlank() && keyInput.isNotBlank(),
                    modifier = Modifier.testTag("save_supabase_config_button"),
                ) {
                    Text("Save & Connect")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSupabaseDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
