package com.sysgas.app.presentation.order

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sysgas.app.core.AppContainer
import com.sysgas.app.core.CustomerProfile
import com.sysgas.app.core.runCatchingCancellable
import com.sysgas.app.core.toUserMessage
import com.sysgas.app.data.repository.CatalogRepository
import com.sysgas.app.data.repository.OrderRepository
import com.sysgas.app.data.repository.OrderRequest
import com.sysgas.app.data.repository.PlacedOrder
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.PaymentMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que escribe el cliente. Se guarda en SavedStateHandle: sobrevive a giros y a que Android cierre la app. */
data class CheckoutForm(
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val reference: String = "",
    val quantity: Int = 1,
    val payment: PaymentMethod = PaymentMethod.CASH,
    /** Con cuánto paga en efectivo (para que el repartidor lleve vuelto). Vacío = monto exacto. */
    val cashAmount: String = "",
)

data class CheckoutUiState(
    val capacity: GasCapacity,
    val form: CheckoutForm,
    /** Precio unitario de referencia (el total oficial lo calcula el servidor). */
    val unitPrice: Double?,
    val submitting: Boolean = false,
    val errorMessage: String? = null,
    /** Evento de una sola vez: la pantalla lo muestra y luego llama a [CheckoutViewModel.onPlacedOrderShown]. */
    val placedOrder: PlacedOrder? = null,
) {
    val estimatedTotal: Double? get() = unitPrice?.let { it * form.quantity }

    val phoneError: String?
        get() = form.phone.takeIf { it.isNotEmpty() }?.let {
            if (it.length == 9 && it.startsWith("9")) null else "Celular de 9 dígitos que empiece con 9"
        }

    val cashError: String?
        get() {
            if (form.payment != PaymentMethod.CASH || form.cashAmount.isBlank()) return null
            val amount = form.cashAmount.toDoubleOrNull() ?: return "Monto no válido"
            val total = estimatedTotal ?: return null
            return if (amount < total) "Debe ser mayor o igual al total" else null
        }

    /** Vuelto que llevará el repartidor, si paga en efectivo con un billete mayor. */
    val change: Double?
        get() {
            if (form.payment != PaymentMethod.CASH) return null
            val amount = form.cashAmount.toDoubleOrNull() ?: return null
            val total = estimatedTotal ?: return null
            return (amount - total).takeIf { it > 0.0 }
        }

    val canSubmit: Boolean
        get() = !submitting && form.name.isNotBlank() && form.address.isNotBlank() &&
            form.phone.length == 9 && phoneError == null && cashError == null
}

class CheckoutViewModel(
    private val savedState: SavedStateHandle,
    private val catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    private val capacity = GasCapacity.parseOrDefault(savedState.get<String>(ARG_CAPACITY))
    private val profile = CustomerProfile.current()

    private val initialForm = CheckoutFormSaver.save(
        CheckoutForm(
            name = profile.fullName,
            phone = profile.phone.filter(Char::isDigit).takeLast(9),
            address = profile.address,
            reference = profile.reference,
        ),
    )

    private val form: StateFlow<CheckoutForm> = savedState.getStateFlow(KEY_FORM, initialForm)
        .map(CheckoutFormSaver::restore)
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            CheckoutFormSaver.restore(savedState[KEY_FORM] ?: initialForm),
        )

    private val unitPrice = MutableStateFlow<Double?>(null)
    private val request = MutableStateFlow(RequestState())

    private data class RequestState(
        val submitting: Boolean = false,
        val error: String? = null,
        val placed: PlacedOrder? = null,
    )

    val uiState: StateFlow<CheckoutUiState> = combine(form, unitPrice, request) { f, price, req ->
        CheckoutUiState(capacity, f, price, req.submitting, req.error, req.placed)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CheckoutUiState(capacity, form.value, null),
    )

    init {
        // Precio de referencia; si falla, igual se puede pedir (el servidor da el total oficial).
        viewModelScope.launch {
            runCatchingCancellable { catalogRepository.getCatalog() }
                .onSuccess { list -> unitPrice.value = list.firstOrNull { it.capacity == capacity }?.pricePen }
        }
    }

    private fun edit(transform: (CheckoutForm) -> CheckoutForm) {
        savedState[KEY_FORM] = CheckoutFormSaver.save(transform(form.value))
        request.update { it.copy(error = null) }
    }

    fun onNameChange(value: String) = edit { it.copy(name = value.take(80)) }
    fun onPhoneChange(value: String) = edit { it.copy(phone = value.filter(Char::isDigit).take(9)) }
    fun onAddressChange(value: String) = edit { it.copy(address = value.take(160)) }
    fun onReferenceChange(value: String) = edit { it.copy(reference = value.take(160)) }
    fun onQuantityChange(value: Int) = edit { it.copy(quantity = value.coerceIn(1, MAX_QUANTITY)) }
    fun onPaymentChange(value: PaymentMethod) = edit { it.copy(payment = value) }
    fun onCashAmountChange(value: String) = edit {
        it.copy(cashAmount = value.filter { c -> c.isDigit() || c == '.' }.take(7))
    }

    fun submit() {
        val state = uiState.value
        if (!state.canSubmit) return
        val f = state.form
        request.value = RequestState(submitting = true)
        viewModelScope.launch {
            val result = runCatchingCancellable {
                orderRepository.createOrder(
                    OrderRequest(
                        customerName = f.name,
                        customerPhone = f.phone,
                        addressText = f.address,
                        addressReference = buildString {
                            append(f.reference.trim())
                            if (f.payment == PaymentMethod.CASH && f.cashAmount.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append("Paga con S/ ${f.cashAmount}")
                            }
                        },
                        city = "Puno",
                        capacity = capacity,
                        quantity = f.quantity,
                        paymentMethod = f.payment,
                        latitude = profile.latitude,
                        longitude = profile.longitude,
                    ),
                )
            }
            request.value = result.fold(
                onSuccess = { RequestState(placed = it) },
                onFailure = { RequestState(error = it.toUserMessage("No se pudo registrar el pedido. Intenta de nuevo.")) },
            )
        }
    }

    /** La pantalla ya mostró la confirmación: se limpia el evento para que no se repita. */
    fun onPlacedOrderShown() {
        request.update { it.copy(placed = null) }
    }

    companion object {
        const val ARG_CAPACITY = "capacity"
        const val MAX_QUANTITY = 10
        private const val KEY_FORM = "checkout_form"

        val Factory = viewModelFactory {
            initializer {
                CheckoutViewModel(
                    savedState = createSavedStateHandle(),
                    catalogRepository = AppContainer.catalogRepository,
                    orderRepository = AppContainer.orderRepository,
                )
            }
        }
    }
}

/** Convierte el formulario a tipos que SavedStateHandle puede guardar (strings). */
private object CheckoutFormSaver {
    private const val SEP = '\u001F'

    fun save(f: CheckoutForm): String = listOf(
        f.name, f.phone, f.address, f.reference, f.quantity.toString(), f.payment.name, f.cashAmount,
    ).joinToString(SEP.toString()) { it.replace(SEP, ' ') }

    fun restore(raw: String): CheckoutForm {
        val p = raw.split(SEP)
        if (p.size < 7) return CheckoutForm()
        return CheckoutForm(
            name = p[0],
            phone = p[1],
            address = p[2],
            reference = p[3],
            quantity = p[4].toIntOrNull() ?: 1,
            payment = PaymentMethod.entries.firstOrNull { it.name == p[5] } ?: PaymentMethod.CASH,
            cashAmount = p[6],
        )
    }
}
