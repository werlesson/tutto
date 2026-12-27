package com.ultratv.tv.nativeapp.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StationRegionTest {
    @Test fun emissorasDaFoto() {
        val expected = mapOf("GLOBO AMAPA" to "AP", "GLOBO BAGE" to "RS", "GLOBO BAHIA" to "BA", "GLOBO BELEM" to "PA", "GLOBO CENTRO AMERICA" to "MT")
        expected.forEach { (n, uf) -> assertEquals(n, uf, StationRegion.ufOf(n)) }
    }

    @Test fun nomeMaisLongoVence_eAcentos() {
        assertEquals("MS", StationRegion.ufOf("Globo Mato Grosso do Sul"))
        assertEquals("MT", StationRegion.ufOf("Globo Mato Grosso"))
        assertEquals("BA", StationRegion.ufOf("SBT Vitória da Conquista"))
        assertEquals("CE", StationRegion.ufOf("Globo TV Verdes Mares"))
        assertEquals("MG", StationRegion.ufOf("Globo EPTV Sul de Minas"))
        assertEquals("PA", StationRegion.ufOf("Globo Pará"))
        assertEquals("RJ", StationRegion.ufOf("Record TV Rio"))
        assertEquals("SP", StationRegion.ufOf("Band SP Capital"))
    }

    @Test fun oQueNaoERegional_ficaComOLogo() {
        for (n in listOf("Globo", "GloboNews", "Globo News", "Band Sports", "Record News", "Santos FC", "Rio de Janeiro", "ESPN 2", "Globo Rio Claro")) {
            assertNull(n, StationRegion.ufOf(n))
        }
    }

    @Test fun fuso() {
        assertEquals("CE", StationRegion.ufOfZone("America/Fortaleza"))
        assertNull(StationRegion.ufOfZone("America/Sao_Paulo"))
    }
}
