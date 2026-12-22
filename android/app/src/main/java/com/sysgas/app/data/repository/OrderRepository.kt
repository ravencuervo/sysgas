package com.sysgas.app.data.repository

import com.sysgas.app.BuildConfig
import com.sysgas.app.core.UserFacingException
import com.sysgas.app.core.network.SupabaseClientProvider
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.Order
import com.sysgas.app.domain.model.OrderStatus
import com.sysgas.app.domain.model.PaymentMethod
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order as SortOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import java.io.File
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL

@Serializable
internal data class RemoteOrderItemDto(
    val capacidad: String? = null,
    val cantidad: Int? = null,
)

@Serializable
internal data class RemoteOrderDto(
    val id: String,
    @SerialName("codigo_ticket") val codigoTicket: String,
    @SerialName("nombre_destinatario") val nombreDestinatario: String = "",
    @SerialName("telefono_contacto") val telefonoContacto: String = "",
    val ciudad: String? = null,
    @SerialName("direccion_entrega") val direccionEntrega: String = "",
    @SerialName("referencia_direccion") val referenciaDireccion: String? = null,
    val estado: String = "pendiente",
    @SerialName("total_pedido_pen") val totalPedidoPen: Double = 0.0,
    @SerialName("metodo_pago") val metodoPago: String = "efectivo",
    @SerialName("latitud_entrega") val latitudEntrega: Double? = null,
    @SerialName("longitud_entrega") val longitudEntrega: Double? = null,
    @SerialName("tiempo_estimado_minutos") val tiempoEstimadoMinutos: Int? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("pedido_items") val items: List<RemoteOrderItemDto> = emptyList(),
)

/** Datos que el cliente envía al pedir. El precio NO va: lo calcula el servidor. */
data class OrderRequest(
    val customerName: String,
    val customerPhone: String,
    val addressText: String,
    val addressReference: String,
    val city: String,
    val capacity: GasCapacity,
    val quantity: Int,
    val paymentMethod: PaymentMethod,
    val latitude: Double?,
    val longitude: Double?,
)

/** Resultado de crear un pedido: ticket y total oficial calculado por el servidor. */
data class PlacedOrder(val ticketCode: String, val totalPen: Double)

/** Copia local de los pedidos de UN usuario, para verlos sin conexión. */
@Serializable
internal data class OrdersCache(val userId: String, val savedAt: Long, val orders: List<RemoteOrderDto>)

/**
 * Pedidos del cliente. Es la única fuente de verdad de la lista de pedidos (una sola instancia,
 * vía [com.sysgas.app.core.AppContainer]); las pantallas la observan a través de sus ViewModels.
 *
 * - Guarda una copia local: sin internet se muestran los últimos pedidos conocidos.
 * - Avisa en [statusChanges] cuando un pedido cambia de estado (para la notificación).
 * - [realtimeUpdates] escucha cambios de la base en vivo (Supabase Realtime).
 */
class OrderRepository(private val cacheDir: File) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val cacheFile get() = File(cacheDir, "orders_cache.json")
    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _lastSyncedAt = MutableStateFlow<Long?>(null)
    /** Momento de la última descarga correcta (o de la copia local que se está mostrando). */
    val lastSyncedAt: StateFlow<Long?> = _lastSyncedAt.asStateFlow()

    private val _offline = MutableStateFlow(false)
    /** true si la última actualización falló y se muestran datos guardados. */
    val offline: StateFlow<Boolean> = _offline.asStateFlow()

    private val _statusChanges = MutableSharedFlow<Order>(extraBufferCapacity = 8)
    val statusChanges: SharedFlow<Order> = _statusChanges.asSharedFlow()

    private val mutex = Mutex()

    /** Descarga los pedidos del usuario. Lanza la excepción si falla (el ViewModel decide qué mostrar). */
    suspend fun refresh(): List<Order> = withContext(Dispatchers.IO) {
        val client = SupabaseClientProvider.client
        val userId = client.auth.currentUserOrNull()?.id ?: run {
            _orders.value = emptyList()
            return@withContext emptyList()
        }
        mutex.withLock {
            if (_orders.value.isEmpty()) loadCache(userId)
            val remote = try {
                client.from("pedidos")
                    .select(Columns.raw("*,pedido_items(capacidad,cantidad)")) {
                        filter { eq("cliente_id", userId) }
                        order("created_at", SortOrder.DESCENDING)
                        limit(50)
                    }
                    .decodeList<RemoteOrderDto>()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _offline.value = true
                throw e
            }
            val mapped = remote.map { it.toDomain() }
            notifyStatusChanges(previous = _orders.value, current = mapped)
            _orders.value = mapped
            _offline.value = false
            val now = System.currentTimeMillis()
            _lastSyncedAt.value = now
            saveCache(OrdersCache(userId, now, remote))
            mapped
        }
    }

    /**
     * Flujo que emite cada vez que la base avisa un cambio en los pedidos del usuario.
     * Mientras alguien lo recolecta, el canal Realtime queda abierto; al cancelar se cierra.
     */
    fun realtimeUpdates(): Flow<Unit> = flow {
        val client = SupabaseClientProvider.client
        val userId = client.auth.currentUserOrNull()?.id ?: return@flow
        val channel = client.channel("pedidos-$userId")
        try {
            val changes = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "pedidos"
                filter("cliente_id", FilterOperator.EQ, userId)
            }
            channel.subscribe()
            changes.collect { emit(Unit) }
        } finally {
            withContext(NonCancellable) { runCatching { client.realtime.removeChannel(channel) } }
        }
    }

    /** Al cerrar sesión: borra la lista y la copia local (no deben quedar datos de otra persona). */
    suspend fun clear() = withContext(Dispatchers.IO) {
        mutex.withLock {
            _orders.value = emptyList()
            _lastSyncedAt.value = null
            _offline.value = false
            cacheFile.delete()
        }
    }

    private fun notifyStatusChanges(previous: List<Order>, current: List<Order>) {
        if (previous.isEmpty()) return
        val before = previous.associate { it.id to it.status }
        current.forEach { order ->
            val old = before[order.id]
            if (old != null && old != order.status) _statusChanges.tryEmit(order)
        }
    }

    private fun loadCache(userId: String) {
        val cache = runCatching { json.decodeFromString<OrdersCache>(cacheFile.readText()) }.getOrNull() ?: return
        if (cache.userId != userId) return
        _orders.value = cache.orders.map { it.toDomain() }
        _lastSyncedAt.value = cache.savedAt
    }

    private fun saveCache(cache: OrdersCache) {
        runCatching {
            val tmp = File(cacheDir, "orders_cache.json.tmp")
            tmp.writeText(json.encodeToString(OrdersCache.serializer(), cache))
            tmp.renameTo(cacheFile) || run { cacheFile.delete(); tmp.renameTo(cacheFile) }
        }
    }

    suspend fun createOrder(request: OrderRequest): PlacedOrder = withContext(Dispatchers.IO) {
        val token = SupabaseClientProvider.client.auth.currentAccessTokenOrNull()
            ?: throw UserFacingException("Tu sesión expiró. Vuelve a iniciar sesión.")

        val payload = buildJsonObject {
            put("nombre_destinatario", request.customerName.trim())
            put("telefono_contacto", request.customerPhone.trim())
            put("ciudad", request.city)
            put("direccion_entrega", request.addressText.trim())
            put("referencia_direccion", request.addressReference.trim())
            put("capacidad", request.capacity.dbValue)
            put("cantidad", request.quantity)
            put("metodo_pago", request.paymentMethod.dbValue)
            request.latitude?.let { put("latitud_entrega", it) }
            request.longitude?.let { put("longitud_entrega", it) }
        }.toString()

        val endpoint = BuildConfig.BACKEND_API_URL.trimEnd('/') + "/api/mobile/pedidos"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            // El servidor gratuito de Render puede tardar en despertar.
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            val body = (if (status in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()

            if (status !in 200..299) {
                val serverMessage = obj?.get("error")?.jsonPrimitive?.content
                throw UserFacingException(serverMessage ?: "No se pudo registrar el pedido (código $status).")
            }
            val ticket = obj?.get("codigo_ticket")?.jsonPrimitive?.content
                ?: throw UserFacingException("El servidor no devolvió el número de ticket.")
            val total = obj["total_pedido_pen"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            PlacedOrder(ticketCode = ticket, totalPen = total)
        } finally {
            conn.disconnect()
        }.also {
            // El pedido ya existe: un fallo al refrescar la lista no debe ocultar ese éxito.
            try {
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private fun RemoteOrderDto.toDomain(): Order {
        val item = items.firstOrNull()
        return Order(
            id = id,
            ticketCode = codigoTicket,
            customerName = nombreDestinatario,
            customerPhone = telefonoContacto,
            addressText = direccionEntrega,
            addressReference = referenciaDireccion.orEmpty(),
            city = ciudad.orEmpty().ifBlank { "Puno" },
            capacity = GasCapacity.parseOrDefault(item?.capacidad),
            quantity = item?.cantidad ?: 1,
            totalPen = totalPedidoPen,
            paymentMethod = PaymentMethod.fromDb(metodoPago),
            status = OrderStatus.fromDb(estado),
            createdAt = createdAt.take(16).replace("T", " "),
            deliveryLat = latitudEntrega,
            deliveryLng = longitudEntrega,
            etaMinutes = tiempoEstimadoMinutos,
        )
    }
}
