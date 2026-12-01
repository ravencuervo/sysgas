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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysgas.app.core.network.SupabaseClientProvider
import com.sysgas.app.data.repository.CatalogRepository
import com.sysgas.app.data.repository.OrderRepository
import com.sysgas.app.domain.model.CylinderProduct
import com.sysgas.app.domain.model.GasDistributor
import com.sysgas.app.ui.theme.JadeDark
import com.sysgas.app.ui.theme.JadeDeepest
import com.sysgas.app.ui.theme.JadeMint
import com.sysgas.app.ui.theme.JadePrimary
import io.github.jan.supabase.auth.Auth

@Composable
fun HomeScreen(
    onNavigateToCheckout: (String) -> Unit,
    onNavigateToTracking: () -> Unit,
    onNavigateToScanner: () -> Unit,
    onNavigateToHistory: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {}
) {
    val orderRepository = remember { OrderRepository() }
    val catalogRepository = remember { CatalogRepository() }
    val orders by orderRepository.orders.collectAsState()
    var products by remember { mutableStateOf<List<CylinderProduct>>(emptyList()) }
    var distributors by remember { mutableStateOf<List<GasDistributor>>(emptyList()) }
    var selectedCapacity by remember { mutableStateOf("10 kg") }

    val userMeta = remember {
        SupabaseClientProvider.client.pluginManager
            .getPluginOrNull(Auth)
            ?.currentUserOrNull()
            ?.userMetadata
    }
    val userName = userMeta?.get("full_name")?.toString()?.trim('"')?.ifBlank { "Cliente SYSGAS" } ?: "Cliente SYSGAS"
    val savedAddress = userMeta?.get("direccion")?.toString()?.trim('"')?.ifBlank { null }

    LaunchedEffect(Unit) {
        orderRepository.refreshOrders()
        catalogRepository.getCatalog().onSuccess { products = it }
        catalogRepository.getDistributors().onSuccess { distributors = it }
    }

    val totalSpent = orders.sumOf { it.totalPen }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F8F6)),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // ─── 1. Cabecera estilo Yape en Verde Jade ───
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JadeDeepest)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hola, $userName",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFFA3F5DC),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = savedAddress ?: "Agrega tu dirección en el mapa",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color(0xFFD1FAE5)
                                    )
                                )
                            }
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.clickable { onNavigateToProfile() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Editar info",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Tarjeta de Saldo Gastado
                    Surface(
                        color = JadeDark,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Total gastado hasta el momento",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFFA3F5DC)
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "S/ %.2f".format(totalSpent),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Black
                                    )
                                )
                            }
                            Button(
                                onClick = { onNavigateToCheckout(selectedCapacity) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = JadeDeepest
                                )
                            ) {
                                Text(
                                    text = "Pedir Gas",
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ─── 2. Grilla de Botones Rápidos estilo Yape ───
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        YapeActionButton(
                            icon = Icons.Outlined.LocalFireDepartment,
                            label = "Pedir Gas",
                            onClick = { onNavigateToCheckout(selectedCapacity) },
                            modifier = Modifier.weight(1f)
                        )
                        YapeActionButton(
                            icon = Icons.Outlined.Storefront,
                            label = "Ver Empresas",
                            onClick = { onNavigateToCheckout(selectedCapacity) },
                            modifier = Modifier.weight(1f)
                        )
                        YapeActionButton(
                            icon = Icons.Outlined.Payments,
                            label = "Ver Precios",
                            onClick = { onNavigateToCheckout(selectedCapacity) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        YapeActionButton(
                            icon = Icons.Outlined.QrCodeScanner,
                            label = "Escanear QR",
                            onClick = onNavigateToScanner,
                            modifier = Modifier.weight(1f)
                        )
                        YapeActionButton(
                            icon = Icons.Outlined.History,
                            label = "Historial",
                            onClick = onNavigateToHistory,
                            modifier = Modifier.weight(1f)
                        )
                        YapeActionButton(
                            icon = Icons.Outlined.Person,
                            label = "Editar Datos",
                            onClick = onNavigateToProfile,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // ─── 3. Precios rápidos de Balones ───
        if (products.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "Precios de referencia",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F2E22)
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        products.forEach { prod ->
                            val isSelected = selectedCapacity == prod.capacity
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        selectedCapacity = prod.capacity
                                        onNavigateToCheckout(prod.capacity)
                                    },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) JadeMint else Color.White
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) JadePrimary else Color(0xFFE2E8F0)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = prod.capacity,
                                        fontWeight = FontWeight.Black,
                                        color = JadeDeepest,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = prod.commercialName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF475569),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = prod.formattedPrice,
                                        fontWeight = FontWeight.Bold,
                                        color = JadeDark,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        // ─── 4. Empresas disponibles ───
        if (distributors.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "Distribuidoras activas",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F2E22)
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            items(distributors.take(3)) { dist ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { onNavigateToCheckout(selectedCapacity) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dist.name,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F2E22)
                            )
                            Text(
                                text = dist.address.ifBlank { dist.branchName },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF64748B)
                            )
                        }
                        Text(
                            text = "Pedir",
                            color = JadePrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // ─── 5. Últimos pedidos e Historial ───
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Últimos pedidos",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F2E22)
                        )
                    )
                    OutlinedButton(
                        onClick = onNavigateToHistory,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, JadePrimary)
                    ) {
                        Text(
                            text = "Ver historial de pedidos",
                            color = JadeDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (orders.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Text(
                            text = "Aún no tienes pedidos registrados. Toca 'Pedir Gas' para solicitar tu primer balón.",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B)),
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }

        items(orders.take(3)) { ord ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { onNavigateToTracking() },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${ord.ticketCode} · ${ord.status.label}",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F2E22),
                            fontSize = 14.sp
                        )
                        Text(
                            text = ord.addressText,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B)
                        )
                    }
                    Text(
                        text = ord.formattedTotal,
                        fontWeight = FontWeight.Bold,
                        color = JadeDark
                    )
                }
            }
        }
    }
}

@Composable
private fun YapeActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(JadeMint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = JadeDark,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF0F2E22),
                fontSize = 11.sp
            ),
            textAlign = TextAlign.Center
        )
    }
}
