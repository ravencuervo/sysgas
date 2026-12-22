package com.sysgas.app.presentation.tracking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sysgas.app.core.AppContainer
import com.sysgas.app.core.UiState
import com.sysgas.app.core.runCatchingCancellable
import com.sysgas.app.core.toUserMessage
import com.sysgas.app.data.repository.OrderRepository
import com.sysgas.app.domain.model.Order
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrackingUiState(
    /** Pedido en curso (el más reciente activo), o el último si ninguno está activo. */
    val order: UiState<Order?>,
    val refreshing: Boolean = false,
    /** Sin conexión: se muestra la última copia guardada. */
    val offline: Boolean = false,
    val lastSyncedAt: Long? = null,
)

private data class LoadState(val error: String? = null, val loadedOnce: Boolean = false, val refreshing: Boolean = false)

class TrackingViewModel(
    private val orderRepository: OrderRepository = AppContainer.orderRepository,
) : ViewModel() {

    private val load = MutableStateFlow(LoadState())

    /**
     * Mientras la pantalla está visible:
     * - Realtime: la base avisa al instante cuando cambia un pedido.
     * - Respaldo: consulta cada 30 s (por si Realtime no está activo o se corta la conexión).
     * Al salir, WhileSubscribed cancela ambos y no se gastan datos ni batería.
     */
    private val updates = merge(
        flow {
            while (true) {
                refreshNow()
                emit(Unit)
                delay(POLL_MS)
            }
        },
        orderRepository.realtimeUpdates()
            .onEach { refreshNow() }
            .catch { /* Si Realtime falla, queda la consulta periódica. */ },
    ).onStart { emit(Unit) }

    val uiState: StateFlow<TrackingUiState> = combine(
        orderRepository.orders,
        load,
        orderRepository.offline,
        orderRepository.lastSyncedAt,
        updates,
    ) { orders, l, offline, syncedAt, _ ->
        val chosen = orders.firstOrNull { it.status.isActive } ?: orders.firstOrNull()
        val state: UiState<Order?> = when {
            chosen != null -> UiState.Success(chosen)
            l.error != null -> UiState.Error(l.error)
            l.loadedOnce -> UiState.Success(null)
            else -> UiState.Loading
        }
        TrackingUiState(order = state, refreshing = l.refreshing, offline = offline && chosen != null, lastSyncedAt = syncedAt)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrackingUiState(UiState.Loading),
    )

    fun retry() {
        viewModelScope.launch { refreshNow() }
    }

    private suspend fun refreshNow() {
        load.value = load.value.copy(refreshing = true)
        runCatchingCancellable { orderRepository.refresh() }
            .onSuccess { load.value = LoadState(loadedOnce = true) }
            .onFailure { load.value = load.value.copy(error = it.toUserMessage("No pudimos actualizar tu pedido."), refreshing = false) }
    }

    private companion object {
        const val POLL_MS = 30_000L
    }
}
