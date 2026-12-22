package com.sysgas.app.presentation.navigation

import com.sysgas.app.domain.model.GasCapacity

sealed class SysgasScreen(val route: String, val title: String) {
    data object Login : SysgasScreen("login", "Iniciar sesión")
    data object Home : SysgasScreen("home", "Inicio")
    data object Checkout : SysgasScreen("checkout/{capacity}", "Confirmar pedido") {
        fun createRoute(capacity: GasCapacity) = "checkout/${capacity.dbValue}"
    }
    data object Tracking : SysgasScreen("tracking", "Seguimiento")
    data object Weight : SysgasScreen("weight?capacity={capacity}&tare={tare}", "Verificar peso") {
        fun createRoute(capacity: GasCapacity? = null, tareKg: Double? = null): String =
            "weight?capacity=${capacity?.dbValue ?: GasCapacity.Default.dbValue}&tare=${tareKg?.toString().orEmpty()}"
    }
    data object Scanner : SysgasScreen("scanner", "Pasaporte QR")
    data object History : SysgasScreen("history", "Mis pedidos")
    data object Profile : SysgasScreen("profile", "Mi cuenta")
}
