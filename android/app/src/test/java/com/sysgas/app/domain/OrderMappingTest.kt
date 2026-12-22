package com.sysgas.app.domain

import com.sysgas.app.domain.model.OrderStatus
import com.sysgas.app.domain.model.PaymentMethod
import com.sysgas.app.domain.model.formatPen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderMappingTest {

    @Test
    fun `estados de la base`() {
        assertEquals(OrderStatus.PENDING, OrderStatus.fromDb("pendiente"))
        assertEquals(OrderStatus.IN_TRANSIT, OrderStatus.fromDb(" EN_RUTA "))
        assertEquals(OrderStatus.DELIVERED, OrderStatus.fromDb("entregado"))
        assertEquals(OrderStatus.PENDING, OrderStatus.fromDb("desconocido"))
    }

    @Test
    fun `solo entregado y cancelado terminan el seguimiento`() {
        assertTrue(OrderStatus.IN_TRANSIT.isActive)
        assertFalse(OrderStatus.DELIVERED.isActive)
        assertFalse(OrderStatus.CANCELLED.isActive)
    }

    @Test
    fun `pago contra entrega`() {
        assertEquals(PaymentMethod.CASH, PaymentMethod.fromDb("efectivo"))
        assertEquals(PaymentMethod.YAPE, PaymentMethod.fromDb("YAPE"))
        assertEquals(PaymentMethod.CASH, PaymentMethod.fromDb(null))
        assertEquals(listOf("efectivo", "yape", "tarjeta"), PaymentMethod.OnDelivery.map { it.dbValue })
    }

    @Test
    fun `formato en soles`() = assertEquals("S/ 48.00", formatPen(48.0))
}
