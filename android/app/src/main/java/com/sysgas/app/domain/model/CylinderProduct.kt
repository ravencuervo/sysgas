package com.sysgas.app.domain.model

/** Producto del catálogo oficial (tabla productos_catalogo). El precio es referencial: el servidor fija el final. */
data class CylinderProduct(
    val id: String,
    val capacity: GasCapacity,
    val commercialName: String,
    val netGasKg: Double,
    val tareKg: Double,
    val pricePen: Double,
    val dimensions: String,
    val description: String,
) {
    val formattedPrice: String get() = formatPen(pricePen)
}
