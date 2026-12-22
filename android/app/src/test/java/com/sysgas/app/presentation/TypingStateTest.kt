package com.sysgas.app.presentation

import androidx.lifecycle.SavedStateHandle
import com.sysgas.app.presentation.auth.LoginViewModel
import com.sysgas.app.presentation.weight.WeightViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Regresión: al escribir rápido se perdían letras porque el texto pasaba por un flujo asíncrono.
 * Aquí el despachador NO avanza entre teclas: si el estado no es síncrono, el test falla.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TypingStateTest {

    @Before fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `login no pierde letras al escribir rapido`() {
        val vm = LoginViewModel(SavedStateHandle())
        val email = "prueba.sysgas@example.com"
        email.indices.forEach { i -> vm.onEmailChange(email.substring(0, i + 1)) }
        assertEquals(email, vm.uiState.value.email)
    }

    @Test
    fun `balanza no pierde digitos al escribir rapido`() {
        val vm = WeightViewModel(SavedStateHandle(mapOf("capacity" to "10kg")))
        "21.45".let { v -> v.indices.forEach { i -> vm.onScale(v.substring(0, i + 1)) } }
        assertEquals("21.45", vm.uiState.value.scale)
    }

    @Test
    fun `balanza llega precargada desde el pasaporte`() {
        val vm = WeightViewModel(SavedStateHandle(mapOf("capacity" to "45kg", "tare" to "38.0")))
        assertEquals(45, vm.uiState.value.capacity.kg)
        assertEquals("38.0", vm.uiState.value.tare)
    }
}
