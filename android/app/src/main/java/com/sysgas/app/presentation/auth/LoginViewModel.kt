package com.sysgas.app.presentation.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sysgas.app.core.network.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class LoginMode { SIGN_IN, SIGN_UP, RESET }

data class LoginUiState(
    val mode: LoginMode = LoginMode.SIGN_IN,
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
) {
    val emailValid: Boolean get() = EMAIL_REGEX.matches(email.trim())

    val canSubmit: Boolean
        get() = !loading && emailValid && when (mode) {
            LoginMode.SIGN_IN -> password.length >= 6
            LoginMode.SIGN_UP -> password.length >= 6 && fullName.isNotBlank()
            LoginMode.RESET -> true
        }

    private companion object {
        val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}

/**
 * Inicio de sesión y registro. Cuando la sesión queda abierta no navega por su cuenta:
 * la navegación escucha el estado de la sesión y lleva a Inicio (una sola fuente de verdad).
 */
class LoginViewModel(private val savedState: SavedStateHandle) : ViewModel() {

    private val auth get() = SupabaseClientProvider.client.auth

    // Los campos de texto sobreviven a giros; la contraseña NO se guarda en disco.
    private val fields = MutableStateFlow(
        LoginUiState(
            mode = savedState.get<String>(KEY_MODE)?.let { runCatching { LoginMode.valueOf(it) }.getOrNull() } ?: LoginMode.SIGN_IN,
            fullName = savedState[KEY_NAME] ?: "",
            phone = savedState[KEY_PHONE] ?: "",
            email = savedState[KEY_EMAIL] ?: "",
        ),
    )
    private val status = MutableStateFlow(Triple<Boolean, String?, String?>(false, null, null))

    val uiState: StateFlow<LoginUiState> = combine(fields, status) { f, (loading, error, info) ->
        f.copy(loading = loading, error = error, info = info)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), fields.value)

    private fun editFields(transform: (LoginUiState) -> LoginUiState) {
        fields.update(transform)
        val f = fields.value
        savedState[KEY_MODE] = f.mode.name
        savedState[KEY_NAME] = f.fullName
        savedState[KEY_PHONE] = f.phone
        savedState[KEY_EMAIL] = f.email
        status.update { it.copy(second = null) }
    }

    fun onNameChange(v: String) = editFields { it.copy(fullName = v.take(80)) }
    fun onPhoneChange(v: String) = editFields { it.copy(phone = v.filter(Char::isDigit).take(9)) }
    fun onEmailChange(v: String) = editFields { it.copy(email = v.trim().take(120)) }
    fun onPasswordChange(v: String) = editFields { it.copy(password = v.take(72)) }
    fun setMode(mode: LoginMode) {
        editFields { it.copy(mode = mode) }
        status.value = Triple(false, null, null)
    }

    fun submit() {
        val f = uiState.value
        if (!f.canSubmit) return
        perform {
            when (f.mode) {
                LoginMode.SIGN_IN -> {
                    auth.signInWith(Email) {
                        email = f.email.trim()
                        password = f.password
                    }
                    null
                }
                LoginMode.SIGN_UP -> {
                    val name = f.fullName.trim()
                    val parts = name.split(" ", limit = 2)
                    auth.signUpWith(Email) {
                        email = f.email.trim()
                        password = f.password
                        // Solo datos de contacto: el rol lo asigna la base de datos, nunca el cliente.
                        data = buildJsonObject {
                            put("full_name", name)
                            put("nombres", parts.getOrElse(0) { name })
                            put("apellidos", parts.getOrElse(1) { "" })
                            if (f.phone.isNotBlank()) put("telefono", f.phone)
                        }
                    }
                    if (auth.currentUserOrNull() == null) {
                        setMode(LoginMode.SIGN_IN)
                        "Cuenta creada. Revisa tu correo para confirmarla y luego inicia sesión."
                    } else {
                        null
                    }
                }
                LoginMode.RESET -> {
                    auth.resetPasswordForEmail(f.email.trim())
                    setMode(LoginMode.SIGN_IN)
                    "Si el correo está registrado, te enviamos un enlace para cambiar tu contraseña."
                }
            }
        }
    }

    fun signInWithGoogle() = perform {
        auth.signInWith(Google)
        null
    }

    /** Ejecuta una acción de autenticación mostrando carga, error traducido o mensaje informativo. */
    private fun perform(block: suspend () -> String?) {
        if (status.value.first) return
        status.value = Triple(true, null, null)
        viewModelScope.launch {
            status.value = try {
                Triple(false, null, block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Triple(false, translateAuthError(e), null)
            }
        }
    }

    companion object {
        private const val KEY_MODE = "login_mode"
        private const val KEY_NAME = "login_name"
        private const val KEY_PHONE = "login_phone"
        private const val KEY_EMAIL = "login_email"

        val Factory = viewModelFactory {
            initializer { LoginViewModel(createSavedStateHandle()) }
        }
    }
}

internal fun translateAuthError(error: Throwable): String {
    val msg = error.message.orEmpty().lowercase()
    val name = error::class.simpleName.orEmpty()
    return when {
        "invalid login" in msg || "invalid_credentials" in msg -> "Correo o contraseña incorrectos."
        "already registered" in msg || "user_already_exists" in msg -> "Este correo ya está registrado. Inicia sesión."
        "email not confirmed" in msg -> "Confirma tu correo antes de ingresar (revisa tu bandeja y spam)."
        "provider is not enabled" in msg -> "El inicio con Google aún no está habilitado."
        "rate limit" in msg || "over_email_send_rate_limit" in msg -> "Demasiados intentos. Espera un minuto e intenta otra vez."
        "weak" in msg && "password" in msg -> "La contraseña es muy débil. Usa al menos 8 caracteres con números."
        name.contains("HttpRequest") || name.contains("UnknownHost") || name.contains("IOException") ->
            "Sin conexión. Revisa tu internet e intenta de nuevo."
        else -> "No se pudo completar. Intenta de nuevo."
    }
}
