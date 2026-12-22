package com.sysgas.app.domain.model

import kotlin.math.max

enum class WeightVerdict { OK, SHORT, OVER }

/**
 * Verificación del peso en la puerta: el cliente mira la balanza del repartidor y compara.
 * gas neto = peso en balanza − tara (la tara viene grabada en el balón o en su pasaporte QR).
 */
data class WeightCheck(
    val capacity: GasCapacity,
    val tareKg: Double,
    val scaleKg: Double,
) {
    val netGasKg: Double get() = scaleKg - tareKg
    val differenceKg: Double get() = netGasKg - capacity.kg

    /** Margen de lectura aceptado: 1.5 % del contenido, mínimo 0.10 kg (criterio SYSGAS). */
    val toleranceKg: Double get() = max(0.10, capacity.kg * 0.015)

    val verdict: WeightVerdict
        get() = when {
            differenceKg < -toleranceKg -> WeightVerdict.SHORT
            differenceKg > toleranceKg -> WeightVerdict.OVER
            else -> WeightVerdict.OK
        }

    companion object {
        /** Devuelve null si faltan datos o no tienen sentido físico. */
        fun from(capacity: GasCapacity, tareText: String, scaleText: String): WeightCheck? {
            val tare = tareText.replace(',', '.').toDoubleOrNull() ?: return null
            val scale = scaleText.replace(',', '.').toDoubleOrNull() ?: return null
            if (tare <= 0.0 || scale <= tare || scale > 200.0) return null
            return WeightCheck(capacity, tare, scale)
        }
    }
}
