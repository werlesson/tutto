package com.ultratv.tv.nativeapp.ui.common

import androidx.compose.ui.focus.FocusRequester
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class CursorTrailTest {
    private val item = FocusRequester()

    @Test fun rolarSeguraATela_ateAProximaTecla() {
        val t = CursorTrail(); assertFalse(t.scrolled)
        t.onScroll(1_000); assertTrue(t.scrolled)
        t.onKey(arrow = true, nowMs = 90_000); t.release(); assertFalse(t.scrolled)
    }

    @Test fun primeiraSeta_vaiAoItemDoCursor_umaVezSo() {
        val t = CursorTrail(); t.onHover(item, 1_000)
        assertSame(item, t.onKey(arrow = true, nowMs = 2_000)); assertNull(t.onKey(arrow = true, nowMs = 2_100))
    }

    @Test fun semRolar_eMuitoDepois_oControleSegueDeOndeEstava() {
        val t = CursorTrail(); t.onHover(item, 1_000); assertNull(t.onKey(arrow = true, nowMs = 20_000))
        t.onHover(item, 30_000); t.onScroll(30_100); assertSame(item, t.onKey(arrow = true, nowMs = 60_000))
    }

    @Test fun okOuItemForaDaTela_naoMexemNoFoco() {
        val t = CursorTrail(); t.onHover(item, 1_000); assertNull(t.onKey(arrow = false, nowMs = 1_100))
        t.onHover(item, 2_000); t.forget(item); assertNull(t.onKey(arrow = true, nowMs = 2_100))
    }
}
