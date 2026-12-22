package com.sysgas.app.core

import android.content.Context
import com.sysgas.app.core.network.SupabaseClientProvider
import com.sysgas.app.data.repository.CatalogRepository
import com.sysgas.app.data.repository.OrderRepository
import com.sysgas.app.data.repository.PassportRepository
import io.github.jan.supabase.auth.auth
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Dependencias compartidas de la app (inyección manual, sin librerías extra).
 * Una sola instancia de cada repositorio: así todas las pantallas ven los mismos pedidos.
 */
object AppContainer {
    private lateinit var appContext: Context

    /** Se llama una vez desde [com.sysgas.app.SysgasApp.onCreate]. */
    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val catalogRepository by lazy { CatalogRepository(appContext.filesDir) }
    val orderRepository by lazy { OrderRepository(appContext.filesDir) }
    val passportRepository by lazy { PassportRepository() }
}

/**
 * Datos de contacto y entrega que el cliente guardó en su perfil. Vienen de user_metadata: sirven
 * para MOSTRAR y precargar formularios, nunca para decidir permisos (el usuario puede editarlos).
 */
data class CustomerProfile(
    val fullName: String,
    val email: String,
    val phone: String,
    val address: String,
    val reference: String,
    val latitude: Double?,
    val longitude: Double?,
) {
    companion object {
        fun current(): CustomerProfile {
            val user = SupabaseClientProvider.client.auth.currentUserOrNull()
            val meta: JsonObject? = user?.userMetadata
            fun text(key: String): String = (meta?.get(key) as? JsonPrimitive)?.content?.takeIf { it != "null" }.orEmpty()
            val fullName = text("full_name").ifBlank { listOf(text("nombres"), text("apellidos")).joinToString(" ").trim() }
            return CustomerProfile(
                fullName = fullName,
                email = user?.email.orEmpty(),
                phone = text("telefono"),
                address = text("direccion"),
                reference = text("referencia"),
                latitude = text("latitud").toDoubleOrNull(),
                longitude = text("longitud").toDoubleOrNull(),
            )
        }
    }
}
