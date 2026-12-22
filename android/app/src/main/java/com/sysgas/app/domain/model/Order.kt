package com.sysgas.app.domain.model

/**
 * Forma de pago CONTRA ENTREGA: la app no cobra nada, solo registra cómo pagará el cliente
 * cuando el repartidor pese el balón en su puerta.
 */
enum class PaymentMethod(val dbValue: String, val displayName: String, val hint: String) {
    CASH("efectivo", "Efectivo", "Paga en soles al recibir"),
    YAPE("yape", "Yape o Plin al repartidor", "Escaneas su QR en tu puerta"),
    PLIN("plin", "Plin al repartidor", "Escaneas su QR en tu puerta"),
    CARD("tarjeta", "Tarjeta (POS)", "El repartidor lleva POS inalámbrico");

    companion object {
        /** Opciones que se muestran al cliente (Plin va junto con Yape). */
        val OnDelivery = listOf(CASH, YAPE, CARD)

        fun fromDb(raw: String?): PaymentMethod = when (val v = raw?.trim()?.lowercase()) {
            // En la BD la tarjeta se guarda como "tarjeta_pos".
            "tarjeta", "tarjeta_pos" -> CARD
            else -> entries.firstOrNull { it.dbValue == v } ?: CASH
        }
    }
}

enum class OrderStatus(val label: String) {
    PENDING("Recibido"),
    CONFIRMED("Confirmado"),
    IN_TRANSIT("En camino"),
    ARRIVING("En tu puerta"),
    DELIVERED("Entregado"),
    CANCELLED("Cancelado");

    val isActive: Boolean get() = this != DELIVERED && this != CANCELLED

    companion object {
        fun fromDb(raw: String?): OrderStatus = when (raw?.trim()?.lowercase()) {
            "pendiente" -> PENDING
            "confirmado", "asignado", "asignado_chofer" -> CONFIRMED
            "en_ruta", "en_camino" -> IN_TRANSIT
            "en_puerta", "en_puerta_pesaje" -> ARRIVING
            "entregado" -> DELIVERED
            "cancelado" -> CANCELLED
            else -> PENDING
        }
    }
}

data class Order(
    val id: String,
    val ticketCode: String,
    val customerName: String,
    val customerPhone: String,
    val addressText: String,
    val addressReference: String,
    val city: String,
    val capacity: GasCapacity,
    val quantity: Int,
    val totalPen: Double,
    val paymentMethod: PaymentMethod,
    val status: OrderStatus,
    val createdAt: String,
    val deliveryLat: Double?,
    val deliveryLng: Double?,
    val etaMinutes: Int?,
) {
    /** Texto de capacidad para pantallas antiguas ("10 kg"). */
    val productCapacity: String get() = capacity.label

    val formattedTotal: String get() = formatPen(totalPen)
}

fun formatPen(amount: Double): String = "S/ %.2f".format(java.util.Locale.US, amount)
