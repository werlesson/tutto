package com.ultratv.tv.nativeapp.ui.detail

import org.junit.Assert.assertEquals
import org.junit.Test

class LogoInkLogicTest {
    private val dark = 0xFF0A0E0D.toInt(); private val light = 0xFFF5F5F5.toInt()
    /** Metade transparente, metade nas cores dadas. */
    private fun logo(vararg colors: Long) = IntArray(400) { i -> if (i % 2 == 0) 0 else colors[(i / 2) % colors.size].toInt() }

    @Test fun claroOuColorido_ficaComoEsta() {
        assertEquals(LogoInk.KEEP, LogoInkLogic.decide(logo(0xFFFFFFFF), dark))
        assertEquals(LogoInk.KEEP, LogoInkLogic.decide(logo(0xFFE50914), dark))
        assertEquals("letra branca com contorno preto", LogoInk.KEEP, LogoInkLogic.decide(logo(0xFFFFFFFF, 0xFF000000), dark))
    }

    @Test fun pretoNoEscuro_eBrancoNoClaro_ganhamACorDoTexto() {
        assertEquals(LogoInk.TINT, LogoInkLogic.decide(logo(0xFF000000), dark))
        assertEquals(LogoInk.TINT, LogoInkLogic.decide(logo(0xFFFFFFFF), light))
    }

    @Test fun semContrasteColorido_retangulo_eVazio_viramTexto() {
        assertEquals(LogoInk.TEXT, LogoInkLogic.decide(logo(0xFF300000), dark))
        assertEquals(LogoInk.TEXT, LogoInkLogic.decide(IntArray(100) { -1 }, dark))
        assertEquals(LogoInk.TEXT, LogoInkLogic.decide(IntArray(100), dark))
    }
}
