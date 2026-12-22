package com.sysgas.app.data.repository

import com.sysgas.app.core.network.SupabaseClientProvider
import com.sysgas.app.domain.model.CylinderProduct
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.GasDistributor
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class RemoteProductDto(
    val id: String,
    val capacidad: String,
    @SerialName("nombre_comercial") val nombreComercial: String,
    @SerialName("peso_neto_gas_kg") val pesoNetoGasKg: Double,
    @SerialName("tara_promedio_kg") val taraPromedioKg: Double,
    @SerialName("precio_venta_pen") val precioVentaPen: Double,
    val dimensiones: String = "",
    val descripcion: String = "",
)

@Serializable
internal data class RemoteDistributorDto(
    val id: String,
    @SerialName("razon_social") val razonSocial: String,
    @SerialName("nombre_comercial") val nombreComercial: String? = null,
    val ciudad: String? = null,
    val direccion: String? = null,
    @SerialName("telefono_contacto") val telefonoContacto: String? = null,
)

/**
 * Catálogo y distribuidoras. Expone funciones suspend: quien llama decide el ciclo de vida.
 * Los precios se guardan en una copia local: sin internet se muestran los últimos conocidos.
 */
class CatalogRepository(private val cacheDir: File) {

    private val json = Json { ignoreUnknownKeys = true }
    private val cacheFile get() = File(cacheDir, "catalog_cache.json")

    suspend fun getCatalog(): List<CylinderProduct> = withContext(Dispatchers.IO) {
        val remote = try {
            SupabaseClientProvider.client.from("productos_catalogo")
                .select { filter { eq("disponible_en_puno", true) } }
                .decodeList<RemoteProductDto>()
                .also { list -> runCatching { cacheFile.writeText(json.encodeToString(ListSerializer(RemoteProductDto.serializer()), list)) } }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin conexión: usar la copia local si existe; si no, avisar el error original.
            runCatching { json.decodeFromString(ListSerializer(RemoteProductDto.serializer()), cacheFile.readText()) }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?: throw e
        }
        remote
            .mapNotNull { dto ->
                val capacity = GasCapacity.parse(dto.capacidad) ?: return@mapNotNull null
                CylinderProduct(
                    id = dto.id,
                    capacity = capacity,
                    commercialName = dto.nombreComercial,
                    netGasKg = dto.pesoNetoGasKg,
                    tareKg = dto.taraPromedioKg,
                    pricePen = dto.precioVentaPen,
                    dimensions = dto.dimensiones,
                    description = dto.descripcion,
                )
            }
            .sortedBy { it.capacity.kg }
    }

    suspend fun getDistributors(): List<GasDistributor> = withContext(Dispatchers.IO) {
        SupabaseClientProvider.client.from("empresas_distribuidoras")
            .select { filter { eq("estado", "activo") } }
            .decodeList<RemoteDistributorDto>()
            .map { dto ->
                GasDistributor(
                    id = dto.id,
                    name = dto.nombreComercial?.takeIf { it.isNotBlank() } ?: dto.razonSocial,
                    city = dto.ciudad.orEmpty().ifBlank { "Puno" },
                    address = dto.direccion.orEmpty(),
                    phone = dto.telefonoContacto.orEmpty(),
                )
            }
    }
}
