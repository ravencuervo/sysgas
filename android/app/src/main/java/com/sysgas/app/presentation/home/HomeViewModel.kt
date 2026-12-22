package com.sysgas.app.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sysgas.app.core.AppContainer
import com.sysgas.app.core.CustomerProfile
import com.sysgas.app.core.UiState
import com.sysgas.app.core.runCatchingCancellable
import com.sysgas.app.core.toUserMessage
import com.sysgas.app.data.repository.CatalogRepository
import com.sysgas.app.data.repository.OrderRepository
import com.sysgas.app.domain.model.CylinderProduct
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.GasDistributor
import com.sysgas.app.domain.model.Order
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val profile: CustomerProfile,
    val catalog: UiState<List<CylinderProduct>>,
    val distributors: List<GasDistributor>,
    val activeOrder: Order?,
    val selected: GasCapacity,
)

class HomeViewModel(
    private val catalogRepository: CatalogRepository = AppContainer.catalogRepository,
    private val orderRepository: OrderRepository = AppContainer.orderRepository,
) : ViewModel() {

    private val catalog = MutableStateFlow<UiState<List<CylinderProduct>>>(UiState.Loading)
    private val distributors = MutableStateFlow<List<GasDistributor>>(emptyList())
    private val selected = MutableStateFlow(GasCapacity.Default)
    private val profile = MutableStateFlow(CustomerProfile.current())

    val uiState: StateFlow<HomeUiState> =
        combine(catalog, distributors, orderRepository.orders, selected, profile) { cat, dist, orders, sel, prof ->
            HomeUiState(
                profile = prof,
                catalog = cat,
                distributors = dist,
                activeOrder = orders.firstOrNull { it.status.isActive },
                selected = sel,
            )
        }
            // Carga la primera vez que la pantalla empieza a observar (no en el constructor).
            .onStart { if (catalog.value !is UiState.Success) refresh() }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HomeUiState(profile.value, UiState.Loading, emptyList(), null, GasCapacity.Default),
            )

    fun refresh() {
        viewModelScope.launch {
            profile.value = CustomerProfile.current()
            catalog.value = UiState.Loading
            catalog.value = runCatchingCancellable { catalogRepository.getCatalog() }.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.toUserMessage("No pudimos cargar los precios.")) },
            )
        }
        viewModelScope.launch {
            runCatchingCancellable { catalogRepository.getDistributors() }.onSuccess { distributors.value = it }
        }
        viewModelScope.launch {
            // Los pedidos se muestran desde el repositorio compartido; un fallo aquí no bloquea Inicio.
            runCatchingCancellable { orderRepository.refresh() }
        }
    }

    fun select(capacity: GasCapacity) {
        selected.value = capacity
    }
}
