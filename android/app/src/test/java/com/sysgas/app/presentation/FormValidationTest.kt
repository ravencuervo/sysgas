package com.sysgas.app.presentation

import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.PaymentMethod
import com.sysgas.app.presentation.auth.LoginMode
import com.sysgas.app.presentation.auth.LoginUiState
import com.sysgas.app.presentation.order.CheckoutForm
import com.sysgas.app.presentation.order.CheckoutUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormValidationTest {

    private fun checkout(form: CheckoutForm, price: Double? = 48.0) = CheckoutUiState(GasCapacity.KG10, form, price)

    private val valid = CheckoutForm(name = "Rosa", phone = "951234567", address = "Jr. Lima 342")

    @Test
    fun `pedido completo se puede enviar`() = assertTrue(checkout(valid).canSubmit)

    @Test
    fun `celular invalido bloquea el pedido`() {
        val s = checkout(valid.copy(phone = "851234567"))
        assertNotNull(s.phoneError)
        assertFalse(s.canSubmit)
    }

    @Test
    fun `sin direccion no se envia`() = assertFalse(checkout(valid.copy(address = " ")).canSubmit)

    @Test
    fun `total estimado por cantidad`() = assertEquals(144.0, checkout(valid.copy(quantity = 3)).estimatedTotal!!, 0.0)

    @Test
    fun `vuelto en efectivo`() {
        val s = checkout(valid.copy(payment = PaymentMethod.CASH, cashAmount = "50"))
        assertEquals(2.0, s.change!!, 0.001)
        assertNull(s.cashError)
    }

    @Test
    fun `billete menor al total es error`() {
        val s = checkout(valid.copy(payment = PaymentMethod.CASH, cashAmount = "20"))
        assertNotNull(s.cashError)
        assertFalse(s.canSubmit)
    }

    @Test
    fun `con Yape no se pide billete`() {
        val s = checkout(valid.copy(payment = PaymentMethod.YAPE, cashAmount = "20"))
        assertNull(s.cashError)
        assertNull(s.change)
    }

    @Test
    fun `sin precio igual se puede pedir`() = assertTrue(checkout(valid, price = null).canSubmit)

    @Test
    fun `login valida correo y contrasena`() {
        assertTrue(LoginUiState(email = "a@b.pe", password = "123456").canSubmit)
        assertFalse(LoginUiState(email = "a@b", password = "123456").canSubmit)
        assertFalse(LoginUiState(email = "a@b.pe", password = "123").canSubmit)
        assertFalse(LoginUiState(mode = LoginMode.SIGN_UP, email = "a@b.pe", password = "123456").canSubmit)
        assertTrue(LoginUiState(mode = LoginMode.RESET, email = "a@b.pe").canSubmit)
    }
}
