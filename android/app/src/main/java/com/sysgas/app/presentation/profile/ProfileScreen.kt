package com.sysgas.app.presentation.profile

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sysgas.app.core.DeviceLocation
import com.sysgas.app.ui.components.MapPin
import com.sysgas.app.ui.components.OsmMap
import com.sysgas.app.ui.components.SysgasCard
import com.sysgas.app.ui.components.SysgasPrimaryButton
import com.sysgas.app.ui.components.SysgasSecondaryButton
import com.sysgas.app.ui.theme.Danger
import com.sysgas.app.ui.theme.Ink
import com.sysgas.app.ui.theme.InkMuted
import com.sysgas.app.ui.theme.JadeDark
import com.sysgas.app.ui.theme.JadeMint
import com.sysgas.app.ui.theme.SysgasTheme
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val locate: () -> Unit = {
        viewModel.onLocating(true)
        scope.launch {
            val loc = DeviceLocation.current(context)
            if (loc != null) {
                viewModel.onHousePicked(loc.latitude, loc.longitude)
                viewModel.onLocating(false)
            } else {
                viewModel.onLocationUnavailable()
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.any { it }) locate() else viewModel.onLocationUnavailable()
    }

    ProfileContent(
        state = state,
        actions = ProfileActions(
            onBack = onBack,
            onOpenHistory = onOpenHistory,
            onNameChange = viewModel::onNameChange,
            onPhoneChange = viewModel::onPhoneChange,
            onAddressChange = viewModel::onAddressChange,
            onReferenceChange = viewModel::onReferenceChange,
            onHousePicked = viewModel::onHousePicked,
            onUseMyLocation = {
                permissionLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                )
            },
            onSave = viewModel::save,
            onLogout = viewModel::logout,
        ),
        // El mapa necesita Android real; en la vista previa se reemplaza por un recuadro.
        mapSlot = { pin, onPick ->
            OsmMap(
                pins = listOfNotNull(pin),
                onTap = onPick,
                description = "Mapa para marcar tu casa. Toca donde vives.",
                modifier = Modifier.fillMaxSize(),
            )
        },
    )
}

class ProfileActions(
    val onBack: () -> Unit = {},
    val onOpenHistory: () -> Unit = {},
    val onNameChange: (String) -> Unit = {},
    val onPhoneChange: (String) -> Unit = {},
    val onAddressChange: (String) -> Unit = {},
    val onReferenceChange: (String) -> Unit = {},
    val onHousePicked: (Double, Double) -> Unit = { _, _ -> },
    val onUseMyLocation: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onLogout: () -> Unit = {},
)

@Composable
fun ProfileContent(
    state: ProfileUiState,
    actions: ProfileActions,
    mapSlot: @Composable (pin: MapPin?, onPick: (Double, Double) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SysgasTheme.spacing
    var confirmLogout by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(spacing.xs),
        ) {
            IconButton(onClick = actions.onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text("Mi cuenta", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(spacing.lg),
        ) {
            // Identidad
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .background(JadeMint, CircleShape),
                ) {
                    Text(
                        state.name.trim().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "S" },
                        style = MaterialTheme.typography.titleLarge,
                        color = JadeDark,
                    )
                }
                Spacer(Modifier.width(spacing.md))
                Column {
                    Text(state.name.ifBlank { "Cliente SYSGAS" }, style = MaterialTheme.typography.titleMedium, color = Ink)
                    Text(state.email, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }

            SysgasCard(title = "Datos de contacto") {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = actions.onNameChange,
                    label = { Text("Nombre completo") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.phone,
                    onValueChange = actions.onPhoneChange,
                    label = { Text("Celular") },
                    prefix = { Text("+51 ") },
                    singleLine = true,
                    isError = state.phoneError != null,
                    supportingText = state.phoneError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SysgasCard(title = "Dirección de entrega") {
                OutlinedTextField(
                    value = state.address,
                    onValueChange = actions.onAddressChange,
                    label = { Text("Dirección") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.reference,
                    onValueChange = actions.onReferenceChange,
                    label = { Text("Referencia") },
                    placeholder = { Text("Portón verde, frente al parque") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    if (state.latitude != null) "Casa marcada en el mapa. Toca otro punto para corregirla."
                    else "Toca el mapa donde está tu casa, así el repartidor llega directo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(MaterialTheme.shapes.medium),
                ) {
                    val pin = if (state.latitude != null && state.longitude != null) MapPin(state.latitude, state.longitude, "Mi casa") else null
                    mapSlot(pin, actions.onHousePicked)
                }
                SysgasSecondaryButton(
                    text = if (state.locating) "Buscando tu ubicación…" else "Usar mi ubicación actual",
                    onClick = actions.onUseMyLocation,
                    enabled = !state.locating,
                    leadingIcon = { Icon(Icons.Outlined.MyLocation, contentDescription = null) },
                )
            }

            state.message?.let {
                Text(
                    it,
                    color = if (state.messageIsError) Danger else JadeDark,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }

            SysgasSecondaryButton(
                text = "Mis pedidos",
                onClick = actions.onOpenHistory,
                leadingIcon = { Icon(Icons.Outlined.History, contentDescription = null) },
            )
            TextButton(onClick = { confirmLogout = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = Danger)
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión", color = Danger)
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            SysgasPrimaryButton(
                text = if (state.dirty) "Guardar cambios" else "Todo guardado",
                onClick = actions.onSave,
                enabled = state.canSave,
                loading = state.saving,
                modifier = Modifier.padding(spacing.lg),
            )
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("Tendrás que ingresar tu correo y contraseña para volver a pedir.") },
            confirmButton = {
                TextButton(onClick = { confirmLogout = false; actions.onLogout() }) { Text("Cerrar sesión", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancelar") } },
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 1200)
@Composable
private fun ProfilePreview() {
    SysgasTheme {
        ProfileContent(
            state = ProfileUiState(
                email = "rosa@correo.pe", name = "Rosa Mamani", phone = "951234567",
                address = "Jr. Lima 342", reference = "Portón verde", latitude = -15.84, longitude = -70.02, dirty = true,
            ),
            actions = ProfileActions(),
            mapSlot = { _, _ -> Box(Modifier.fillMaxSize().background(JadeMint)) },
        )
    }
}
