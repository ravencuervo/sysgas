package com.sysgas.app.domain

import com.sysgas.app.domain.model.GasCapacity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GasCapacityTest {

    @Test
    fun `45 kg nunca se confunde con 5 kg`() {
        assertEquals(GasCapacity.KG45, GasCapacity.parse("45kg"))
        assertEquals(GasCapacity.KG45, GasCapacity.parse("45 KG"))
        assertEquals(GasCapacity.KG5, GasCapacity.parse("5kg"))
    }

    @Test
    fun `acepta variantes de texto`() {
        assertEquals(GasCapacity.KG10, GasCapacity.parse("10"))
        assertEquals(GasCapacity.KG10, GasCapacity.parse("Balón 10 kg"))
    }

    @Test
    fun `capacidad desconocida devuelve null o el valor por defecto`() {
        assertNull(GasCapacity.parse("15kg"))
        assertNull(GasCapacity.parse(null))
        assertEquals(GasCapacity.KG10, GasCapacity.parseOrDefault("raro"))
    }

    @Test
    fun `dbValue coincide con el enum de Supabase`() {
        assertEquals(listOf("5kg", "10kg", "45kg"), GasCapacity.entries.map { it.dbValue })
    }
}
