package com.sysgas.app.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sysgas.app.core.CustomerProfile
import com.sysgas.app.core.UiState
import com.sysgas.app.domain.model.CylinderProduct
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.GasDistributor
import com.sysgas.app.domain.model.Order
import com.sysgas.app.domain.model.formatPen
import com.sysgas.app.ui.components.CapacityOption
import com.sysgas.app.ui.components.CapacitySelector
import com.sysgas.app.ui.components.ErrorState
import com.sysgas.app.ui.components.SkeletonBlock
import com.sysgas.app.ui.components.SysgasCard
import com.sysgas.app.ui.components.SysgasPrimaryButton
import com.sysgas.app.ui.theme.Amber
import com.sysgas.app.ui.theme.Ink
import com.sysgas.app.ui.theme.InkMuted
import com.sysgas.app.ui.theme.InkSoft
import com.sysgas.app.ui.theme.JadeBright
import com.sysgas.app.ui.theme.JadeDark
import com.sysgas.app.ui.theme.JadeDeepest
import com.sysgas.app.ui.theme.JadeMint
import com.sysgas.app.ui.theme.JadePrimary
import com.sysgas.app.ui.theme.SysgasTheme

/** Conecta Inicio con su ViewModel. */
@Composable
fun HomeScreen(
    onNavigateToCheckout: (GasCapacity) -> Unit,
    onNavigateToTracking: () -> Unit,
    onNavigateToScanner: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToProfile: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onSelectCapacity = viewModel::select,
        onOrder = { onNavigateToCheckout(state.selected) },
        onRetry = viewModel::refresh,
        onOpenTracking = onNavigateToTracking,
        onOpenScanner = onNavigateToScanner,
        onOpenHistory = onNavigateToHistory,
        onOpenProfile = onNavigateToProfile,
    )
}

/** Inicio, solo dibujo: recibe estado y acciones. Se puede previsualizar sin internet. */
@Composable
fun HomeContent(
    state: HomeUiState,
    onSelectCapacity: (GasCapacity) -> Unit,
    onOrder: () -> Unit,
    onRetry: () -> Unit,
    onOpenTracking: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SysgasTheme.spacing
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        item(key = "header") { HomeHeader(profile = state.profile, onOpenProfile = onOpenProfile) }

        item(key = "order") {
            SysgasCard(
                title = "¿Qué balón necesitas?",
                modifier = Modifier
                    .padding(horizontal = spacing.lg)
                    .offset(y = (-40).dp),
            ) {
                when (val catalog = state.catalog) {
                    UiState.Loading -> SkeletonBlock(height = 108.dp)
                    is UiState.Error -> ErrorState(message = catalog.message, onRetry = onRetry)
                    is UiState.Success -> {
                        val options = catalog.data.map { CapacityOption(it.capacity, it.formattedPrice) }
                        val price = catalog.data.firstOrNull { it.capacity == state.selected }?.pricePen
                        CapacitySelector(options = options, selected = state.selected, onSelect = onSelectCapacity)
                        SysgasPrimaryButton(
                            text = if (price != null) "Pedir balón de ${state.selected.label} · ${formatPen(price)}"
                            else "Pedir balón de ${state.selected.label}",
                            onClick = onOrder,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Payments, contentDescription = null, tint = JadePrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pagas al recibir · Envío sin costo en Puno", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                }
            }
        }

        state.activeOrder?.let { order ->
            item(key = "active") {
                ActiveOrderBanner(
                    order = order,
                    onClick = onOpenTracking,
                    modifier = Modifier
                        .padding(horizontal = spacing.lg)
                        .offset(y = (-40).dp),
                )
            }
        }

        item(key = "actions") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                modifier = Modifier
                    .padding(horizontal = spacing.lg)
                    .offset(y = (-40).dp),
            ) {
                QuickAction(Icons.Outlined.QrCodeScanner, "Verificar balón", onOpenScanner, Modifier.weight(1f))
                QuickAction(Icons.Outlined.History, "Mis pedidos", onOpenHistory, Modifier.weight(1f))
                QuickAction(Icons.Outlined.LocalShipping, "Seguimiento", onOpenTracking, Modifier.weight(1f))
            }
        }

        item(key = "guarantee") {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .padding(horizontal = spacing.lg)
                    .offset(y = (-40).dp),
            ) {
                Row(modifier = Modifier.padding(spacing.lg), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Scale, contentDescription = null, tint = Amber, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(spacing.md))
                    Text(
                        "Garantía de peso. El repartidor pesa tu balón frente a ti. Si falta gas, no lo aceptes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft,
                    )
                }
            }
        }

        if (state.distributors.isNotEmpty()) {
            item(key = "distTitle") {
                Text(
                    "Distribuidoras activas en Puno",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier
                        .padding(horizontal = spacing.lg)
                        .offset(y = (-32).dp)
                        .semantics { heading() },
                )
            }
            items(state.distributors.take(3), key = { it.id }) { dist ->
                DistributorRow(
                    distributor = dist,
                    modifier = Modifier
                        .padding(horizontal = spacing.lg)
                        .offset(y = (-32).dp),
                )
            }
        }
    }
}

@Composable
private fun HomeHeader(profile: CustomerProfile, onOpenProfile: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(JadeDeepest)
            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 60.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = JadeBright, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(8.dp))
            Text("SYSGAS", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onOpenProfile) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = "Mi perfil", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
        val greeting = profile.fullName.substringBefore(" ").ifBlank { null }
        Text(
            text = if (greeting != null) "Hola, $greeting.\nTu gas, pesado en tu puerta." else "Tu gas, pesado\nen tu puerta.",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clickable(role = Role.Button, onClickLabel = "Editar dirección", onClick = onOpenProfile),
        ) {
            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = JadeBright, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = profile.address.ifBlank { "Agrega tu dirección de entrega" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ActiveOrderBanner(order: Order, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = JadeMint,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(JadePrimary, MaterialTheme.shapes.small),
            ) {
                Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Pedido ${order.ticketCode} · ${order.status.label}", style = MaterialTheme.typography.labelMedium, color = InkSoft)
                Text(
                    text = order.etaMinutes?.let { "Llega en ~$it min" } ?: "Toca para ver el avance",
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                )
            }
            Text("Ver", style = MaterialTheme.typography.labelLarge, color = JadeDark)
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        onClick = onClick,
        modifier = modifier.heightIn(min = 88.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = JadePrimary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = Ink)
        }
    }
}

@Composable
private fun DistributorRow(distributor: GasDistributor, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .background(JadeMint, CircleShape),
            ) {
                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = JadeDark, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(distributor.name, style = MaterialTheme.typography.titleSmall, color = Ink)
                Text(
                    distributor.address.ifBlank { "Sede ${distributor.city}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
            }
        }
    }
}

// ─── Vista previa (datos de ejemplo, solo para Android Studio) ───
@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomePreview() {
    val products = listOf(
        CylinderProduct("1", GasCapacity.KG5, "Balón 5 kg", 5.0, 6.0, 28.5, "", ""),
        CylinderProduct("2", GasCapacity.KG10, "Balón 10 kg", 10.0, 11.5, 48.0, "", ""),
        CylinderProduct("3", GasCapacity.KG45, "Balón 45 kg", 45.0, 38.0, 185.0, "", ""),
    )
    SysgasTheme {
        HomeContent(
            state = HomeUiState(
                profile = CustomerProfile("Rosa Mamani", "", "", "Jr. Lima 342, Cercado de Puno", "", null, null),
                catalog = UiState.Success(products),
                distributors = listOf(GasDistributor("d1", "Distribuidora ejemplo", "Puno", "Av. El Sol 120", "")),
                activeOrder = null,
                selected = GasCapacity.KG10,
            ),
            onSelectCapacity = {}, onOrder = {}, onRetry = {},
            onOpenTracking = {}, onOpenScanner = {}, onOpenHistory = {}, onOpenProfile = {},
        )
    }
}
