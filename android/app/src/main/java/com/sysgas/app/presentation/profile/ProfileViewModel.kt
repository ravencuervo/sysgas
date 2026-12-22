package com.sysgas.app.presentation.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sysgas.app.core.AppContainer
import com.sysgas.app.core.CustomerProfile
import com.sysgas.app.core.network.SupabaseClientProvider
import com.sysgas.app.core.runCatchingCancellable
import com.sysgas.app.core.toUserMessage
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class ProfileUiState(
    val email: String,
    val name: String,
    val phone: String,
    val address: String,
    val reference: String,
    val latitude: Double?,
    val longitude: Double?,
    val saving: Boolean = false,
    val locating: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false,
    val dirty: Boolean = false,
) {
    val phoneError: String?
        get() = phone.takeIf { it.isNotEmpty() }?.let {
            if (it.length == 9 && it.startsWith("9")) null else "Celular de 9 dígitos que empiece con 9"
        }
    val canSave: Boolean get() = dirty && !saving && name.isNotBlank() && phoneError == null
}

class ProfileViewModel(private val savedState: SavedStateHandle) : ViewModel() {

    private val _uiState = MutableStateFlow(restoreOrLoad())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private fun restoreOrLoad(): ProfileUiState {
        val p = CustomerProfile.current()
        return ProfileUiState(
            email = p.email,
            name = savedState[K_NAME] ?: p.fullName,
            phone = savedState[K_PHONE] ?: p.phone.filter(Char::isDigit).takeLast(9),
            address = savedState[K_ADDRESS] ?: p.address,
            reference = savedState[K_REF] ?: p.reference,
            latitude = savedState[K_LAT] ?: p.latitude,
            longitude = savedState[K_LNG] ?: p.longitude,
            dirty = savedState[K_DIRTY] ?: false,
        )
    }

    private fun edit(transform: (ProfileUiState) -> ProfileUiState) {
        _uiState.update { transform(it).copy(dirty = true, message = null) }
        val s = _uiState.value
        savedState[K_NAME] = s.name
        savedState[K_PHONE] = s.phone
        savedState[K_ADDRESS] = s.address
        savedState[K_REF] = s.reference
        savedState[K_LAT] = s.latitude
        savedState[K_LNG] = s.longitude
        savedState[K_DIRTY] = true
    }

    fun onNameChange(v: String) = edit { it.copy(name = v.take(80)) }
    fun onPhoneChange(v: String) = edit { it.copy(phone = v.filter(Char::isDigit).take(9)) }
    fun onAddressChange(v: String) = edit { it.copy(address = v.take(160)) }
    fun onReferenceChange(v: String) = edit { it.copy(reference = v.take(160)) }
    fun onHousePicked(lat: Double, lng: Double) = edit { it.copy(latitude = lat, longitude = lng) }

    fun onLocating(active: Boolean) = _uiState.update { it.copy(locating = active) }
    fun onLocationUnavailable() = _uiState.update {
        it.copy(locating = false, message = "No pudimos obtener tu ubicación. Activa el GPS o toca el mapa.", messageIsError = true)
    }

    fun save() {
        val s = _uiState.value
        if (!s.canSave) return
        _uiState.update { it.copy(saving = true, message = null) }
        viewModelScope.launch {
            val result = runCatchingCancellable {
                val client = SupabaseClientProvider.client
                val name = s.name.trim()
                val parts = name.split(" ", limit = 2)
                // Datos de contacto y entrega (no deciden permisos).
                client.auth.updateUser {
                    data = buildJsonObject {
                        put("full_name", name)
                        put("nombres", parts.getOrElse(0) { name })
                        put("apellidos", parts.getOrElse(1) { "" })
                        put("telefono", s.phone)
                        put("direccion", s.address.trim())
                        put("referencia", s.reference.trim())
                        s.latitude?.let { put("latitud", it.toString()) }
                        s.longitude?.let { put("longitud", it.toString()) }
                    }
                }
                client.auth.currentUserOrNull()?.id?.let { uid ->
                    client.from("perfiles").update(
                        buildJsonObject {
                            put("nombres", parts.getOrElse(0) { name })
                            put("apellidos", parts.getOrElse(1) { "" })
                            put("telefono", s.phone)
                        },
                    ) { filter { eq("id", uid) } }
                }
            }
            result.onSuccess { savedState[K_DIRTY] = false }
            _uiState.update {
                result.fold(
                    onSuccess = { _ -> it.copy(saving = false, dirty = false, message = "Datos guardados.", messageIsError = false) },
                    onFailure = { e -> it.copy(saving = false, message = e.toUserMessage("No se pudieron guardar los cambios."), messageIsError = true) },
                )
            }
        }
    }

    /** Cierra la sesión. La navegación escucha el estado de sesión y vuelve sola al login. */
    fun logout() {
        viewModelScope.launch {
            AppContainer.orderRepository.clear()
            runCatchingCancellable { SupabaseClientProvider.client.auth.signOut() }
        }
    }

    companion object {
        private const val K_NAME = "p_name"
        private const val K_PHONE = "p_phone"
        private const val K_ADDRESS = "p_address"
        private const val K_REF = "p_ref"
        private const val K_LAT = "p_lat"
        private const val K_LNG = "p_lng"
        private const val K_DIRTY = "p_dirty"

        val Factory = viewModelFactory { initializer { ProfileViewModel(createSavedStateHandle()) } }
    }
}
