package com.ultratv.tv.nativeapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gravação em curso: o aviso aparece em « Meu espaço », que abriga as gravações. */
class RailBadgeTest {
    private val label: (Int) -> String = { "$it en cours" }

    @Test fun gravacaoEmCurso_avisaEmMeuEspaco() {
        assertEquals("1 en cours", railBadge("my-space", 1, label))
        assertNull(railBadge("my-space", 0, label))
        assertTrue(railDot("my-space", 1))
        assertFalse(railDot("my-space", 0))
    }

    @Test fun outrasEntradas_nada() {
        assertNull(railBadge("home", 2, label))
        assertFalse(railDot("live", 3))
    }
}
