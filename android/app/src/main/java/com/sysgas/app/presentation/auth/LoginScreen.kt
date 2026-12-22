package com.sysgas.app.presentation.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sysgas.app.R
import com.sysgas.app.ui.components.SysgasPrimaryButton
import com.sysgas.app.ui.components.SysgasSecondaryButton
import com.sysgas.app.ui.components.SysgasTextButton
import com.sysgas.app.ui.theme.Danger
import com.sysgas.app.ui.theme.DangerSoft
import com.sysgas.app.ui.theme.InkMuted
import com.sysgas.app.ui.theme.InkSoft
import com.sysgas.app.ui.theme.JadeBright
import com.sysgas.app.ui.theme.JadeDark
import com.sysgas.app.ui.theme.JadeDeepest
import com.sysgas.app.ui.theme.JadeMint
import com.sysgas.app.ui.theme.SysgasTheme

@Composable
fun LoginScreen(viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onPhoneChange = viewModel::onPhoneChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onModeChange = viewModel::setMode,
        onSubmit = viewModel::submit,
        onGoogle = viewModel::signInWithGoogle,
    )
}

@Composable
fun LoginContent(
    state: LoginUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onModeChange: (LoginMode) -> Unit,
    onSubmit: () -> Unit,
    onGoogle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SysgasTheme.spacing
    Box(modifier.fillMaxSize().background(JadeDeepest)) {
        // Foto del lago arriba, fundida con el verde oscuro.
        Box(Modifier.fillMaxWidth().height(340.dp)) {
            Image(
                painter = painterResource(R.drawable.fondo_app),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(JadeDeepest.copy(alpha = 0.35f), JadeDeepest))),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = JadeBright, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("SYSGAS", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                }
                Spacer(Modifier.height(72.dp))
                Text(
                    "Tu gas, pesado\nen tu puerta.",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    "Pide en Puno y paga al recibir, después de verificar el peso.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }

            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md)
                    .padding(bottom = spacing.lg),
            ) {
                AnimatedContent(
                    targetState = state.mode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "loginMode",
                ) { mode ->
                    LoginForm(
                        mode = mode,
                        state = state,
                        onNameChange = onNameChange,
                        onPhoneChange = onPhoneChange,
                        onEmailChange = onEmailChange,
                        onPasswordChange = onPasswordChange,
                        onModeChange = onModeChange,
                        onSubmit = onSubmit,
                        onGoogle = onGoogle,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginForm(
    mode: LoginMode,
    state: LoginUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onModeChange: (LoginMode) -> Unit,
    onSubmit: () -> Unit,
    onGoogle: () -> Unit,
) {
    var showPassword by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            when (mode) {
                LoginMode.SIGN_IN -> "Inicia sesión"
                LoginMode.SIGN_UP -> "Crea tu cuenta"
                LoginMode.RESET -> "Recupera tu contraseña"
            },
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        if (mode == LoginMode.RESET) {
            Text(
                "Escribe tu correo y te enviaremos un enlace para crear una nueva contraseña.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
            )
        }

        if (mode == LoginMode.SIGN_UP) {
            OutlinedTextField(
                value = state.fullName,
                onValueChange = onNameChange,
                label = { Text("Nombre completo") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.phone,
                onValueChange = onPhoneChange,
                label = { Text("Celular (opcional)") },
                prefix = { Text("+51 ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = { Text("Correo electrónico") },
            singleLine = true,
            isError = state.email.isNotEmpty() && !state.emailValid,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = if (mode == LoginMode.RESET) ImeAction.Done else ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.fillMaxWidth(),
        )

        if (mode != LoginMode.RESET) {
            OutlinedTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = { Text("Contraseña") },
                singleLine = true,
                supportingText = if (mode == LoginMode.SIGN_UP) ({ Text("Mínimo 6 caracteres") }) else null,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (showPassword) "Ocultar contraseña" else "Mostrar contraseña",
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        AnimatedVisibility(visible = state.error != null) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = DangerSoft,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(state.error.orEmpty(), color = Danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }
        AnimatedVisibility(visible = state.info != null) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = JadeMint,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = JadeDark, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(state.info.orEmpty(), color = JadeDark, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        SysgasPrimaryButton(
            text = when (mode) {
                LoginMode.SIGN_IN -> "Ingresar"
                LoginMode.SIGN_UP -> "Crear cuenta"
                LoginMode.RESET -> "Enviar enlace"
            },
            onClick = onSubmit,
            enabled = state.canSubmit,
            loading = state.loading,
        )

        when (mode) {
            LoginMode.SIGN_IN -> {
                SysgasTextButton(
                    text = "¿Olvidaste tu contraseña?",
                    onClick = { onModeChange(LoginMode.RESET) },
                    modifier = Modifier.align(Alignment.End),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HorizontalDivider(Modifier.weight(1f))
                    Text("  o  ", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                    HorizontalDivider(Modifier.weight(1f))
                }
                SysgasSecondaryButton(text = "Continuar con Google", onClick = onGoogle, enabled = !state.loading)
                SysgasTextButton(
                    text = "¿No tienes cuenta? Regístrate gratis",
                    onClick = { onModeChange(LoginMode.SIGN_UP) },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            LoginMode.SIGN_UP, LoginMode.RESET -> SysgasTextButton(
                text = "Ya tengo cuenta · Iniciar sesión",
                onClick = { onModeChange(LoginMode.SIGN_IN) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Icons.Outlined.Scale, contentDescription = null, tint = InkSoft, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "Garantía de peso en cada entrega",
                style = MaterialTheme.typography.labelSmall,
                color = InkSoft,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LoginPreview() {
    SysgasTheme {
        LoginContent(
            state = LoginUiState(email = "rosa@correo.pe", password = "secreto1"),
            onNameChange = {}, onPhoneChange = {}, onEmailChange = {}, onPasswordChange = {},
            onModeChange = {}, onSubmit = {}, onGoogle = {},
        )
    }
}
