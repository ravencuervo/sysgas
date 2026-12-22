package com.sysgas.app.data.repository

import com.sysgas.app.core.network.SupabaseClientProvider
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.PassportData
import com.sysgas.app.domain.model.PassportEvent
import com.sysgas.app.domain.model.extractCylinderCode
import com.sysgas.app.domain.model.parseKg
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
internal data class RemotePassportEventDto(
    val fecha: String = "",
    val evento: String = "",
    val ok: Boolean? = null,
)

@Serializable
internal data class RemotePublicPassportDto(
    val codigo: String = "",
    val tipo: String? = null,
    val tara: String? = null,
    val pesoBruto: String? = null,
    val estado: String = "",
    val planta: String = "",
    val fechaLlenado: String? = null,
    val eventos: List<RemotePassportEventDto> = emptyList(),
)

class PassportRepository {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    /** Busca el pasaporte de un balón. Devuelve null si el código no existe; lanza si falla la red. */
    suspend fun getPassport(rawScan: String): PassportData? = withContext(Dispatchers.IO) {
        val code = extractCylinderCode(rawScan)
        if (code.isBlank()) return@withContext null

        val result = SupabaseClientProvider.client.postgrest.rpc(
            function = "pasaporte_publico",
            parameters = buildJsonObject { put("p_codigo", code) },
        )
        val text = result.data.trim()
        if (text.isBlank() || text == "null") return@withContext null

        val remote = json.decodeFromString<RemotePublicPassportDto>(text)
        PassportData(
            cylinderCode = remote.codigo.ifBlank { code },
            capacity = GasCapacity.parse(remote.tipo),
            tareKg = parseKg(remote.tara),
            grossWeightKg = parseKg(remote.pesoBruto),
            status = remote.estado.ifBlank { "Sin registro" },
            plant = remote.planta.ifBlank { "Sin registro" },
            lastFilledAt = remote.fechaLlenado?.takeIf { it.isNotBlank() },
            events = remote.eventos.map {
                PassportEvent(date = it.fecha, event = it.evento.replace('_', ' ').replaceFirstChar(Char::uppercase), ok = it.ok != false)
            },
        )
    }
}
