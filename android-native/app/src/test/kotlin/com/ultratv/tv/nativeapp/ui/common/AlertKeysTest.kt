package com.ultratv.tv.nativeapp.ui.common

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertKeysTest {
    private val ok = KeyEvent.KEYCODE_DPAD_CENTER

    @Test fun ok_logoQueAparece_continuaSendoDoVideo() {
        var n = 0
        val k = AlertKeys().apply { arm(1_000) { n++ } }
        assertFalse(k.handle(ok, true, 0, 1_400)); assertFalse(k.handle(ok, false, 0, 1_450))
        assertEquals(0, n)
        assertTrue(k.handle(ok, true, 0, 3_000)); assertTrue(k.handle(ok, true, 1, 3_400)); assertTrue(k.handle(ok, false, 0, 3_500))
        assertEquals(1, n)
        assertFalse("o próximo OK volta a ser da tela", k.handle(ok, true, 0, 4_000))
    }

    @Test fun outrasTeclas_eAvisoFechado() {
        val k = AlertKeys().apply { arm(0) { error("não devia") } }
        assertFalse(k.handle(KeyEvent.KEYCODE_BACK, true, 0, 5_000))
        k.disarm()
        assertFalse(k.handle(ok, true, 0, 5_000))
    }
}
