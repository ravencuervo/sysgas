package com.sysgas.app.domain

import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.WeightCheck
import com.sysgas.app.domain.model.WeightVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightCheckTest {

    @Test
    fun `peso exacto es correcto`() {
        val check = WeightCheck.from(GasCapacity.KG10, "11.5", "21.5")!!
        assertEquals(10.0, check.netGasKg, 0.001)
        assertEquals(WeightVerdict.OK, check.verdict)
    }

    @Test
    fun `dentro del margen sigue siendo correcto`() {
        // 10 kg → margen 0.15 kg
        assertEquals(WeightVerdict.OK, WeightCheck.from(GasCapacity.KG10, "11.5", "21.4")!!.verdict)
    }

    @Test
    fun `falta gas cuando pasa el margen`() {
        val check = WeightCheck.from(GasCapacity.KG10, "11.5", "21.0")!!
        assertEquals(WeightVerdict.SHORT, check.verdict)
        assertEquals(-0.5, check.differenceKg, 0.001)
    }

    @Test
    fun `de mas cuando la tara no corresponde`() {
        assertEquals(WeightVerdict.OVER, WeightCheck.from(GasCapacity.KG5, "6", "12")!!.verdict)
    }

    @Test
    fun `acepta coma decimal`() {
        assertEquals(WeightVerdict.OK, WeightCheck.from(GasCapacity.KG10, "11,5", "21,5")!!.verdict)
    }

    @Test
    fun `datos imposibles no dan resultado`() {
        assertNull(WeightCheck.from(GasCapacity.KG10, "", "21"))
        assertNull(WeightCheck.from(GasCapacity.KG10, "11.5", "10")) // balanza menor que la tara
        assertNull(WeightCheck.from(GasCapacity.KG10, "0", "10"))
        assertNull(WeightCheck.from(GasCapacity.KG10, "11.5", "999"))
    }

    @Test
    fun `margen minimo de 100 gramos`() {
        assertEquals(0.10, WeightCheck(GasCapacity.KG5, 6.0, 11.0).toleranceKg, 0.0001)
        assertEquals(0.675, WeightCheck(GasCapacity.KG45, 38.0, 83.0).toleranceKg, 0.0001)
    }
}
