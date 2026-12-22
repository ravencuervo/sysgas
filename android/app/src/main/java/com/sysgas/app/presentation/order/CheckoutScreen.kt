package com.sysgas.app.presentation.order

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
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
import com.sysgas.app.data.repository.PlacedOrder
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.PaymentMethod
import com.sysgas.app.domain.model.formatPen
import com.sysgas.app.ui.components.PaymentOptionSelector
import com.sysgas.app.ui.components.SysgasCard
import com.sysgas.app.ui.components.SysgasPrimaryButton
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

/** Conecta la pantalla de pedido con su ViewModel. */
@Composable
fun CheckoutScreen(
    onOrderPlaced: (ticketCode: String) -> Unit,
    onBack: () -> Unit,
    viewModel: CheckoutViewModel = viewModel(factory = CheckoutViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CheckoutContent(
        state = state,
        actions = CheckoutActions(
            onBack = onBack,
            onNameChange = viewModel::onNameChange,
            onPhoneChange = viewModel::onPhoneChange,
            onAddressChange = viewModel::onAddressChange,
            onReferenceChange = viewModel::onReferenceChange,
            onQuantityChange = viewModel::onQuantityChange,
            onPaymentChange = viewModel::onPaymentChange,
            onCashAmountChange = viewModel::onCashAmountChange,
            onSubmit = viewModel::submit,
            onTrackOrder = { ticket ->
                viewModel.onPlacedOrderShown()
                onOrderPlaced(ticket)
            },
        ),
    )
}

/** Acciones de la pantalla agrupadas, para no pasar diez lambdas sueltas. */
class CheckoutActions(
    val onBack: () -> Unit = {},
    val onNameChange: (String) -> Unit = {},
    val onPhoneChange: (String) -> Unit = {},
    val onAddressChange: (String) -> Unit = {},
    val onReferenceChange: (String) -> Unit = {},
    val onQuantityChange: (Int) -> Unit = {},
    val onPaymentChange: (PaymentMethod) -> Unit = {},
    val onCashAmountChange: (String) -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onTrackOrder: (String) -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutContent(
    state: CheckoutUiState,
    actions: CheckoutActions,
    modifier: Modifier = Modifier,
) {
    val spacing = SysgasTheme.spacing
    val form = state.form

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        // Cabecera
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = spacing.xs, vertical = spacing.xs),
        ) {
            IconButton(onClick = actions.onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text(
                "Confirmar pedido",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(spacing.lg),
        ) {
            // Producto + cantidad
            SysgasCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .background(JadeMint, MaterialTheme.shapes.medium),
                    ) {
                        Text(state.capacity.kg.toString(), style = MaterialTheme.typography.titleLarge, color = JadeDark)
                    }
                    Spacer(Modifier.width(spacing.md))
                    Column(Modifier.weight(1f)) {
                        Text("Balón de ${state.capacity.label}", style = MaterialTheme.typography.titleMedium, color = Ink)
                        Text(
                            state.unitPrice?.let { "${formatPen(it)} c/u · ${state.capacity.useHint}" } ?: state.capacity.useHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                        )
                    }
                    QuantityStepper(
                        quantity = form.quantity,
                        onChange = actions.onQuantityChange,
                    )
                }
            }

            // Datos de entrega
            SysgasCard(title = "¿Dónde lo entregamos?") {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = actions.onNameChange,
                    label = { Text("Nombre de quien recibe") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.phone,
                    onValueChange = actions.onPhoneChange,
                    label = { Text("Celular") },
                    prefix = { Text("+51 ") },
                    singleLine = true,
                    isError = state.phoneError != null,
                    supportingText = state.phoneError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.address,
                    onValueChange = actions.onAddressChange,
                    label = { Text("Dirección") },
                    placeholder = { Text("Jr. Lima 342, Cercado") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.reference,
                    onValueChange = actions.onReferenceChange,
                    label = { Text("Referencia (opcional)") },
                    placeholder = { Text("Portón verde, frente al parque") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Pago contra entrega
            SysgasCard(title = "¿Cómo pagarás al recibir?") {
                PaymentOptionSelector(
                    options = PaymentMethod.OnDelivery,
                    selected = form.payment,
                    onSelect = actions.onPaymentChange,
                )
                AnimatedVisibility(
                    visible = form.payment == PaymentMethod.CASH,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        OutlinedTextField(
                            value = form.cashAmount,
                            onValueChange = actions.onCashAmountChange,
                            label = { Text("¿Con cuánto pagarás? (opcional)") },
                            prefix = { Text("S/ ") },
                            singleLine = true,
                            isError = state.cashError != null,
                            supportingText = {
                                val change = state.change
                                Text(
                                    when {
                                        state.cashError != null -> state.cashError!!
                                        change != null -> "El repartidor llevará ${formatPen(change)} de vuelto"
                                        else -> "Así el repartidor lleva el vuelto exacto"
                                    },
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Garantía de peso
            Surface(shape = MaterialTheme.shapes.medium, color = AmberSoft) {
                Row(Modifier.padding(spacing.lg), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Scale, contentDescription = null, tint = Amber, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(spacing.md))
                    Text(
                        "No pagas nada ahora. El repartidor pesa el balón en tu puerta y recién pagas si el peso es correcto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft,
                    )
                }
            }

            state.errorMessage?.let { message ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = DangerSoft,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                ) {
                    Row(Modifier.padding(spacing.lg), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Danger)
                        Spacer(Modifier.width(spacing.md))
                        Text(message, style = MaterialTheme.typography.bodyMedium, color = Danger)
                    }
                }
            }
        }

        // Resumen fijo abajo
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Column(Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Total a pagar al recibir", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                        Text("Envío gratis · ${form.payment.displayName}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Text(
                        state.estimatedTotal?.let(::formatPen) ?: "—",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ink,
                    )
                }
                SysgasPrimaryButton(
                    text = "Confirmar pedido",
                    onClick = actions.onSubmit,
                    enabled = state.canSubmit,
                    loading = state.submitting,
                )
            }
        }
    }

    state.placedOrder?.let { placed ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { actions.onTrackOrder(placed.ticketCode) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            OrderPlacedSheet(
                placed = placed,
                payment = form.payment,
                onTrack = { actions.onTrackOrder(placed.ticketCode) },
            )
        }
    }
}

@Composable
private fun QuantityStepper(quantity: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.semantics(mergeDescendants = false) { contentDescription = "Cantidad: $quantity" },
    ) {
        FilledTonalIconButton(onClick = { onChange(quantity - 1) }, enabled = quantity > 1) {
            Icon(Icons.Filled.Remove, contentDescription = "Quitar uno")
        }
        Text(
            quantity.toString(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        FilledTonalIconButton(
            onClick = { onChange(quantity + 1) },
            enabled = quantity < CheckoutViewModel.MAX_QUANTITY,
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Agregar uno")
        }
    }
}

@Composable
private fun OrderPlacedSheet(placed: PlacedOrder, payment: PaymentMethod, onTrack: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .background(JadeMint, CircleShape),
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = JadePrimary, modifier = Modifier.size(44.dp))
        }
        Text("¡Pedido recibido!", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Text("Ticket ${placed.ticketCode}", style = MaterialTheme.typography.titleMedium, color = JadeDark)
        HorizontalDivider()
        Row(Modifier.fillMaxWidth()) {
            Text("Pagarás al recibir", style = MaterialTheme.typography.bodyMedium, color = InkMuted, modifier = Modifier.weight(1f))
            Text(formatPen(placed.totalPen), style = MaterialTheme.typography.titleMedium, color = Ink)
        }
        Row(Modifier.fillMaxWidth()) {
            Text("Forma de pago", style = MaterialTheme.typography.bodyMedium, color = InkMuted, modifier = Modifier.weight(1f))
            Text(payment.displayName, style = MaterialTheme.typography.titleSmall, color = Ink)
        }
        Spacer(Modifier.size(4.dp))
        SysgasPrimaryButton(text = "Seguir mi pedido", onClick = onTrack)
    }
}

// ─── Vista previa ───
@Preview(showBackground = true, widthDp = 390, heightDp = 1100)
@Composable
private fun CheckoutPreview() {
    SysgasTheme {
        CheckoutContent(
            state = CheckoutUiState(
                capacity = GasCapacity.KG10,
                form = CheckoutForm(
                    name = "Rosa Mamani",
                    phone = "951234567",
                    address = "Jr. Lima 342, Cercado",
                    quantity = 1,
                    payment = PaymentMethod.CASH,
                    cashAmount = "50",
                ),
                unitPrice = 48.0,
            ),
            actions = CheckoutActions(),
        )
    }
}
