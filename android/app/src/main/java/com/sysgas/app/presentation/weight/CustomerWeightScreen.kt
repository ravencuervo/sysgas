package com.sysgas.app.presentation.weight

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.WeightCheck
import com.sysgas.app.domain.model.WeightVerdict
import com.sysgas.app.ui.components.CapacityOption
import com.sysgas.app.ui.components.CapacitySelector
import com.sysgas.app.ui.components.SysgasCard
import com.sysgas.app.ui.theme.Amber
import com.sysgas.app.ui.theme.AmberSoft
import com.sysgas.app.ui.theme.Danger
import com.sysgas.app.ui.theme.DangerSoft
import com.sysgas.app.ui.theme.Ink
import com.sysgas.app.ui.theme.InkMuted
import com.sysgas.app.ui.theme.InkSoft
import com.sysgas.app.ui.theme.JadeDark
import com.sysgas.app.ui.theme.JadeMint
import com.sysgas.app.ui.theme.JadePrimary
import com.sysgas.app.ui.theme.SysgasTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class WeightUiState(
    val capacity: GasCapacity = GasCapacity.Default,
    val tare: String = "",
    val scale: String = "",
) {
    val check: WeightCheck? get() = WeightCheck.from(capacity, tare, scale)
}

/** Guarda lo escrito (sobrevive a giros). Puede llegar precargado desde el pasaporte QR. */
class WeightViewModel(private val savedState: SavedStateHandle) : ViewModel() {

    // Estado síncrono (los TextField no deben esperar a un flujo asíncrono). Se copia a
    // SavedStateHandle para sobrevivir a giros; llega precargado desde el pasaporte QR.
    private val _uiState = MutableStateFlow(
        WeightUiState(
            capacity = GasCapacity.parseOrDefault(savedState.get<String>(ARG_CAPACITY)),
            tare = savedState.get<String>(ARG_TARE).orEmpty(),
            scale = savedState.get<String>(KEY_SCALE).orEmpty(),
        ),
    )
    val uiState: StateFlow<WeightUiState> = _uiState.asStateFlow()

    fun onCapacity(c: GasCapacity) {
        _uiState.update { it.copy(capacity = c) }
        savedState[ARG_CAPACITY] = c.dbValue
    }

    fun onTare(v: String) {
        _uiState.update { it.copy(tare = cleanNumber(v)) }
        savedState[ARG_TARE] = _uiState.value.tare
    }

    fun onScale(v: String) {
        _uiState.update { it.copy(scale = cleanNumber(v)) }
        savedState[KEY_SCALE] = _uiState.value.scale
    }

    private fun cleanNumber(v: String) = v.replace(',', '.').filter { it.isDigit() || it == '.' }.take(6)

    companion object {
        const val ARG_CAPACITY = "capacity"
        const val ARG_TARE = "tare"
        private const val KEY_SCALE = "scale"
        val Factory = viewModelFactory { initializer { WeightViewModel(createSavedStateHandle()) } }
    }
}

@Composable
fun CustomerWeightScreen(
    onNavigateBack: () -> Unit,
    viewModel: WeightViewModel = viewModel(factory = WeightViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WeightContent(state, onNavigateBack, viewModel::onCapacity, viewModel::onTare, viewModel::onScale)
}

@Composable
fun WeightContent(
    state: WeightUiState,
    onBack: () -> Unit,
    onCapacity: (GasCapacity) -> Unit,
    onTare: (String) -> Unit,
    onScale: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SysgasTheme.spacing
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
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
            Text("Verificar el peso", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(spacing.lg),
        ) {
            Surface(shape = MaterialTheme.shapes.medium, color = JadeMint) {
                Row(Modifier.padding(spacing.lg), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = JadeDark, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(spacing.md))
                    Text(
                        "Pide al repartidor que ponga el balón en su balanza. La tara (peso del balón vacío) está " +
                            "grabada en el cuello del balón o en su pasaporte QR.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft,
                    )
                }
            }

            SysgasCard(title = "1. ¿Qué balón recibes?") {
                CapacitySelector(
                    options = GasCapacity.entries.map { CapacityOption(it, it.useHint) },
                    selected = state.capacity,
                    onSelect = onCapacity,
                )
            }

            SysgasCard(title = "2. Escribe los pesos") {
                OutlinedTextField(
                    value = state.tare,
                    onValueChange = onTare,
                    label = { Text("Tara del balón") },
                    suffix = { Text("kg") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.scale,
                    onValueChange = onScale,
                    label = { Text("Lo que marca la balanza") },
                    suffix = { Text("kg") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AnimatedContent(
                targetState = state.check,
                contentKey = { it?.verdict },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "verdict",
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) { check ->
                if (check == null) {
                    Text(
                        "Completa la tara y el peso de la balanza para ver el resultado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                    )
                } else {
                    VerdictCard(check)
                }
            }
        }
    }
}

@Composable
private fun VerdictCard(check: WeightCheck) {
    val (bg, tint, title, advice) = when (check.verdict) {
        WeightVerdict.OK -> Quad(JadeMint, JadePrimary, "Peso correcto", "Puedes recibir y pagar tranquilo.")
        WeightVerdict.SHORT -> Quad(
            DangerSoft, Danger, "Le falta gas",
            "Faltan ${kg(-check.differenceKg)}. No lo recibas: pide otro balón o reporta la entrega.",
        )
        WeightVerdict.OVER -> Quad(
            AmberSoft, Amber, "Pesa más de lo esperado",
            "Revisa que la tara escrita sea la del balón y que la balanza marque cero sin peso.",
        )
    }
    Surface(shape = MaterialTheme.shapes.large, color = bg, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White, CircleShape),
                ) {
                    Icon(
                        if (check.verdict == WeightVerdict.OK) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = tint,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = Ink)
            }
            Text("Gas neto: ${kg(check.netGasKg)}", style = MaterialTheme.typography.headlineSmall, color = Ink)
            Text(
                "Debería tener ${check.capacity.kg} kg (margen ±${kg(check.toleranceKg)})",
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft,
            )
            Text(advice, style = MaterialTheme.typography.bodyMedium, color = Ink)
        }
    }
}

private data class Quad(val bg: Color, val tint: Color, val title: String, val advice: String)

private fun kg(v: Double) = String.format(Locale.US, "%.2f kg", v)

@Preview(showBackground = true, widthDp = 390, heightDp = 1000)
@Composable
private fun WeightPreview() {
    SysgasTheme {
        WeightContent(WeightUiState(GasCapacity.KG10, "11.5", "21.0"), {}, {}, {}, {})
    }
}
