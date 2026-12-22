package com.sysgas.app.presentation.tracking

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.core.content.ContextCompat
import com.sysgas.app.ui.components.MapPin
import com.sysgas.app.ui.components.OsmMap
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sysgas.app.core.UiState
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.Order
import com.sysgas.app.domain.model.OrderStatus
import com.sysgas.app.domain.model.PaymentMethod
import com.sysgas.app.ui.components.EmptyState
import com.sysgas.app.ui.components.SkeletonBlock
import com.sysgas.app.ui.components.StateContent
import com.sysgas.app.ui.components.SysgasCard
import com.sysgas.app.ui.components.SysgasSecondaryButton
import com.sysgas.app.ui.theme.Amber
import com.sysgas.app.ui.theme.AmberSoft
import com.sysgas.app.ui.theme.Danger
import com.sysgas.app.ui.theme.Ink
import com.sysgas.app.ui.theme.InkMuted
import com.sysgas.app.ui.theme.InkSoft
import com.sysgas.app.ui.theme.JadeBright
import com.sysgas.app.ui.theme.JadeDark
import com.sysgas.app.ui.theme.JadeDeepest
import com.sysgas.app.ui.theme.JadeMint
import com.sysgas.app.ui.theme.JadeNight
import com.sysgas.app.ui.theme.JadePrimary
import com.sysgas.app.ui.theme.Line
import com.sysgas.app.ui.theme.SysgasTheme

/**
 * Número de la central SYSGAS (formato +519XXXXXXXX). Vacío = no se muestra el botón "Llamar".
 * PENDIENTE: completar con el número real de atención.
 */
private const val SUPPORT_PHONE = ""

@Composable
fun OrderTrackingScreen(
    onNavigateToWeight: (GasCapacity) -> Unit,
    onOrderNow: () -> Unit,
    viewModel: TrackingViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Pedir permiso de notificaciones (Android 13+) solo cuando hay un pedido que seguir.
    val hasActiveOrder = (state.order as? UiState.Success)?.data?.status?.isActive == true
    var askedNotifications by rememberSaveable { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(hasActiveOrder) {
        if (hasActiveOrder && !askedNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askedNotifications = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    TrackingContent(
        state = state,
        onRetry = viewModel::retry,
        onOpenWeight = onNavigateToWeight,
        mapSlot = { pin ->
            OsmMap(pins = listOf(pin), zoom = 16.5, description = "Mapa con tu punto de entrega", modifier = Modifier.fillMaxSize())
        },
        onOrderNow = onOrderNow,
        onCall = if (SUPPORT_PHONE.isBlank()) null else {
            { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$SUPPORT_PHONE"))) }
        },
    )
}

@Composable
fun TrackingContent(
    state: TrackingUiState,
    onRetry: () -> Unit,
    onOpenWeight: (GasCapacity) -> Unit,
    onOrderNow: () -> Unit,
    onCall: (() -> Unit)?,
    modifier: Modifier = Modifier,
    mapSlot: @Composable (MapPin) -> Unit = {},
) {
    StateContent(
        state = state.order,
        onRetry = onRetry,
        loading = {
            Column(Modifier.padding(SysgasTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SkeletonBlock(height = 220.dp)
                SkeletonBlock(height = 160.dp)
            }
        },
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) { order ->
        if (order == null) {
            EmptyState(
                title = "Aún no tienes pedidos",
                body = "Pide tu balón y aquí verás cuándo llega.",
                action = { SysgasSecondaryButton(text = "Pedir un balón", onClick = onOrderNow) },
                modifier = Modifier.padding(SysgasTheme.spacing.lg),
            )
        } else {
            TrackingDetails(order, state.offline, state.lastSyncedAt, onOpenWeight, onCall, onOrderNow, mapSlot)
        }
    }
}

@Composable
private fun TrackingDetails(
    order: Order,
    offline: Boolean,
    lastSyncedAt: Long?,
    onOpenWeight: (GasCapacity) -> Unit,
    onCall: (() -> Unit)?,
    onOrderNow: () -> Unit,
    mapSlot: @Composable (MapPin) -> Unit,
) {
    val spacing = SysgasTheme.spacing
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.md),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = spacing.xxl),
    ) {
        if (offline) OfflineBanner(lastSyncedAt)
        RouteHero(order)

        Column(Modifier.padding(horizontal = spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            if (order.deliveryLat != null && order.deliveryLng != null && order.status.isActive) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(MaterialTheme.shapes.large),
                ) {
                    mapSlot(MapPin(order.deliveryLat, order.deliveryLng, "Punto de entrega"))
                }
            }

            SysgasCard(title = "Avance del pedido") {
                StatusSteps(order.status)
            }

            SysgasCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .background(JadeMint, CircleShape),
                    ) {
                        Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = JadeDark)
                    }
                    Spacer(Modifier.width(spacing.md))
                    Column(Modifier.weight(1f)) {
                        Text("Central SYSGAS Puno", style = MaterialTheme.typography.titleSmall, color = Ink)
                        Text("Te avisamos cuando el repartidor salga", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                }
                if (onCall != null) SysgasSecondaryButton(
                    text = "Llamar",
                    onClick = onCall,
                    leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                )
            }

            Surface(shape = MaterialTheme.shapes.medium, color = AmberSoft) {
                Row(Modifier.padding(spacing.lg), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Payments, contentDescription = null, tint = Amber, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(spacing.md))
                    Column {
                        Text(
                            "Ten listo ${order.formattedTotal} · ${order.paymentMethod.displayName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Ink,
                        )
                        Text(
                            "Pagas solo después de verificar el peso en tu puerta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSoft,
                        )
                    }
                }
            }

            SysgasSecondaryButton(
                text = "Verificar el peso con la balanza",
                onClick = { onOpenWeight(order.capacity) },
                leadingIcon = { Icon(Icons.Outlined.Scale, contentDescription = null) },
            )
            if (!order.status.isActive) {
                SysgasSecondaryButton(text = "Pedir otra vez", onClick = onOrderNow)
            }
        }
    }
}

@Composable
private fun OfflineBanner(lastSyncedAt: Long?) {
    val time = lastSyncedAt?.let { java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(it)) }
    Surface(color = AmberSoft, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = Amber, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (time != null) "Sin conexión · datos de las $time" else "Sin conexión · mostrando lo último guardado",
                style = MaterialTheme.typography.labelMedium,
                color = Ink,
            )
        }
    }
}

/** Cabecera oscura con el recorrido dibujado (sin depender de una clave de mapas). */
@Composable
private fun RouteHero(order: Order) {
    val progress = when (order.status) {
        OrderStatus.PENDING -> 0.08f
        OrderStatus.CONFIRMED -> 0.25f
        OrderStatus.IN_TRANSIT -> 0.6f
        OrderStatus.ARRIVING, OrderStatus.DELIVERED -> 1f
        OrderStatus.CANCELLED -> 0f
    }
    val pulse = rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Restart),
        label = "pulseValue",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(JadeDeepest)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "Pedido ${order.ticketCode}",
            style = MaterialTheme.typography.labelMedium,
            color = JadeBright,
        )
        Text(
            text = when {
                order.status == OrderStatus.CANCELLED -> "Pedido cancelado"
                order.status == OrderStatus.DELIVERED -> "Entregado"
                order.etaMinutes != null -> "Llega en ~${order.etaMinutes} min"
                else -> order.status.label
            },
            style = MaterialTheme.typography.headlineMedium,
            color = if (order.status == OrderStatus.CANCELLED) Danger.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            "${order.quantity} × balón ${order.capacity.label} · ${order.addressText}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .semantics { contentDescription = "Recorrido del repartidor: ${order.status.label}" },
        ) {
            val start = Offset(size.width * 0.08f, size.height * 0.75f)
            val end = Offset(size.width * 0.92f, size.height * 0.3f)
            val path = Path().apply {
                moveTo(start.x, start.y)
                cubicTo(size.width * 0.35f, size.height * 0.95f, size.width * 0.55f, size.height * 0.05f, end.x, end.y)
            }
            // Calles de fondo
            for (i in 1..4) {
                val y = size.height * i / 5f
                drawLine(JadeNight, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
            }
            drawPath(
                path,
                color = JadeBright.copy(alpha = 0.35f),
                style = Stroke(width = 6f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 14f))),
            )
            val measure = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
            val traveled = Path()
            measure.getSegment(0f, measure.length * progress, traveled, true)
            drawPath(traveled, color = JadeBright, style = Stroke(width = 8f, cap = StrokeCap.Round))

            // Casa del cliente
            drawCircle(color = AmberSoft, radius = 14f, center = end)
            drawCircle(color = Amber, radius = 8f, center = end)

            // Camión con pulso (la animación se lee solo en la fase de dibujo)
            val truck = measure.getPosition(measure.length * progress)
            val p = pulse.value
            drawCircle(color = JadeBright.copy(alpha = (1f - p) * 0.5f), radius = 12f + 24f * p, center = truck)
            drawCircle(color = JadeBright, radius = 11f, center = truck)
            drawCircle(color = JadeDeepest, radius = 4f, center = truck)
        }
    }
}

@Composable
private fun StatusSteps(status: OrderStatus) {
    val steps = listOf(
        OrderStatus.PENDING to "Pedido recibido",
        OrderStatus.CONFIRMED to "Confirmado por la distribuidora",
        OrderStatus.IN_TRANSIT to "Repartidor en camino",
        OrderStatus.ARRIVING to "En tu puerta · pesaje",
        OrderStatus.DELIVERED to "Entregado y pagado",
    )
    val currentIndex = steps.indexOfFirst { it.first == status }
    if (status == OrderStatus.CANCELLED) {
        Text("Este pedido fue cancelado. Si no lo pediste cancelar, llámanos.", color = Danger, style = MaterialTheme.typography.bodyMedium)
        return
    }
    Column {
        steps.forEachIndexed { index, (_, label) ->
            val done = index < currentIndex || status == OrderStatus.DELIVERED
            val current = index == currentIndex && status != OrderStatus.DELIVERED
            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(24.dp)
                            .background(
                                when {
                                    done -> JadePrimary
                                    current -> JadeMint
                                    else -> Line
                                },
                                CircleShape,
                            ),
                    ) {
                        if (done) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                        if (current) Box(Modifier.size(10.dp).background(JadePrimary, CircleShape))
                    }
                    if (index < steps.lastIndex) {
                        Box(
                            Modifier
                                .width(2.dp)
                                .height(22.dp)
                                .background(if (done) JadePrimary else Line),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    label,
                    style = if (current) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                    color = if (done || current) Ink else InkMuted,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .semantics {
                            contentDescription = label + when {
                                done -> ", completado"
                                current -> ", en curso"
                                else -> ", pendiente"
                            }
                        },
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 1000)
@Composable
private fun TrackingPreview() {
    SysgasTheme {
        TrackingContent(
            state = TrackingUiState(
                UiState.Success(
                    Order(
                        id = "1", ticketCode = "TK-261221-AB12CD", customerName = "Rosa", customerPhone = "951234567",
                        addressText = "Jr. Lima 342", addressReference = "", city = "Puno",
                        capacity = GasCapacity.KG10, quantity = 1, totalPen = 48.0,
                        paymentMethod = PaymentMethod.CASH, status = OrderStatus.IN_TRANSIT,
                        createdAt = "2026-12-21 10:30", deliveryLat = null, deliveryLng = null, etaMinutes = 12,
                    ),
                ),
            ),
            onRetry = {}, onOpenWeight = {}, onOrderNow = {}, onCall = {},
            mapSlot = { Box(Modifier.fillMaxSize().background(JadeMint)) },
        )
    }
}
