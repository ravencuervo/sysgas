package com.sysgas.app.domain.model

/** Un movimiento registrado del balón (envasado, despacho, entrega...). */
data class PassportEvent(
    val date: String,
    val event: String,
    val ok: Boolean,
)

/**
 * Pasaporte público de un balón, tal como lo devuelve `pasaporte_publico`.
 * Solo datos reales de la base: si algo no está registrado, se muestra "Sin registro".
 */
data class PassportData(
    val cylinderCode: String,
    val capacity: GasCapacity?,
    val tareKg: Double?,
    val grossWeightKg: Double?,
    val status: String,
    val plant: String,
    val lastFilledAt: String?,
    val events: List<PassportEvent>,
) {
    /** Peso que debería marcar la balanza con el balón lleno (tara + gas). */
    val expectedFullKg: Double? get() = if (tareKg != null && capacity != null) tareKg + capacity.kg else null
}

/**
 * Extrae el código del balón de lo que lea la cámara: acepta el código solo,
 * un enlace `.../pasaporte/CODIGO` o `sysgas://balon/CODIGO`.
 */
fun extractCylinderCode(raw: String): String {
    val clean = raw.trim()
    val fromLink = Regex("""(?:pasaporte|balon)/([A-Za-z0-9\-_.]+)""").find(clean)?.groupValues?.get(1)
    val fromQuery = Regex("""[?&](?:codigo|code)=([A-Za-z0-9\-_.]+)""").find(clean)?.groupValues?.get(1)
    return (fromQuery ?: fromLink ?: clean).take(80)
}

/** "11.5 kg" → 11.5 ; "Sin registro" → null */
fun parseKg(raw: String?): Double? =
    raw?.replace("kg", "", ignoreCase = true)?.replace(",", ".")?.trim()?.toDoubleOrNull()
