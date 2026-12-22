package com.sysgas.app.domain.model

/** Distribuidora activa (tabla empresas_distribuidoras). Solo datos reales, sin valores inventados. */
data class GasDistributor(
    val id: String,
    val name: String,
    val city: String,
    val address: String,
    val phone: String,
)
