package com.sysgas.app.domain.model

/**
 * Capacidades de balón que maneja SYSGAS. Fuente única de verdad: nunca compares textos con
 * `contains("5")`, porque "45 kg" también contiene "5" (así se registraban pedidos de 45 kg como 5 kg).
 */
enum class GasCapacity(
    /** Valor del enum `capacidad_cilindro` en Supabase. */
    val dbValue: String,
    val kg: Int,
    val label: String,
    val useHint: String,
) {
    KG5("5kg", 5, "5 kg", "Cocina pequeña"),
    KG10("10kg", 10, "10 kg", "Hogar"),
    KG45("45kg", 45, "45 kg", "Negocio");

    companion object {
        val Default = KG10

        /**
         * Interpreta "5kg", "5 kg", "10", "45 KG", etc. comparando el número completo.
         * Devuelve null si el texto no corresponde a ninguna capacidad.
         */
        fun parse(raw: String?): GasCapacity? {
            val digits = raw.orEmpty().filter { it.isDigit() }.toIntOrNull() ?: return null
            return entries.firstOrNull { it.kg == digits }
        }

        fun parseOrDefault(raw: String?): GasCapacity = parse(raw) ?: Default
    }
}
