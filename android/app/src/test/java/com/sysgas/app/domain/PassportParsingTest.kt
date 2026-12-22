package com.sysgas.app.domain

import com.sysgas.app.domain.model.extractCylinderCode
import com.sysgas.app.domain.model.parseKg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PassportParsingTest {

    @Test
    fun `codigo directo`() = assertEquals("CIL-PU-10-00042", extractCylinderCode("  CIL-PU-10-00042 "))

    @Test
    fun `enlace web del pasaporte`() =
        assertEquals("CIL-PU-10-00042", extractCylinderCode("https://sysgas.pe/pasaporte/CIL-PU-10-00042"))

    @Test
    fun `enlace de la app`() = assertEquals("CIL-9", extractCylinderCode("sysgas://balon/CIL-9"))

    @Test
    fun `parametro de consulta`() = assertEquals("ABC-1", extractCylinderCode("https://x.pe/qr?codigo=ABC-1"))

    @Test
    fun `pesos en texto`() {
        assertEquals(11.5, parseKg("11.5 kg")!!, 0.0)
        assertEquals(11.5, parseKg("11,5 KG")!!, 0.0)
        assertNull(parseKg("Sin registro"))
        assertNull(parseKg(null))
    }
}
