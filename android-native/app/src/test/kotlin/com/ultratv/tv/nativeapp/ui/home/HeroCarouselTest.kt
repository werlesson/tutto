package com.ultratv.tv.nativeapp.ui.home

import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.heroPageOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Logique pure du carrousel « À la une » (pas, touches média, balayage). */
class HeroCarouselLogicTest {
    @Test fun `pas en boucle dans les deux sens`() {
        assertEquals(1, heroStep(0, 3, 1))
        assertEquals(0, heroStep(2, 3, 1))
        assertEquals(2, heroStep(0, 3, -1))
        assertEquals(1, heroStep(2, 3, -1))
        assertEquals(0, heroStep(0, 0, 1))
        // Saut direct vers une pastille (pas = cible − page affichée).
        assertEquals(2, heroStep(0, 5, 2 - 0))
        assertEquals(0, heroStep(4, 5, 0 - 4))
    }

    @Test fun `touches media precedente et suivante, fleches ignorees`() {
        assertEquals(-1, heroKeyStep(KeyEvent.KEYCODE_MEDIA_REWIND))
        assertEquals(-1, heroKeyStep(KeyEvent.KEYCODE_MEDIA_PREVIOUS))
        assertEquals(1, heroKeyStep(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD))
        assertEquals(1, heroKeyStep(KeyEvent.KEYCODE_MEDIA_NEXT))
        assertNull(heroKeyStep(KeyEvent.KEYCODE_DPAD_LEFT))
        assertNull(heroKeyStep(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertNull(heroKeyStep(KeyEvent.KEYCODE_DPAD_CENTER))
    }

    @Test fun `balayage - gauche suivante, droite precedente, inverse en arabe`() {
        assertEquals(1, heroSwipeStep(-120f, rtl = false, threshold = 50f))
        assertEquals(-1, heroSwipeStep(120f, rtl = false, threshold = 50f))
        assertEquals(-1, heroSwipeStep(-120f, rtl = true, threshold = 50f))
        assertEquals(1, heroSwipeStep(120f, rtl = true, threshold = 50f))
        assertNull(heroSwipeStep(30f, rtl = false, threshold = 50f))
    }
}

/** Celular: rótulo da página em algarismos latinos. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HeroPageLabelTest {
    @Test fun `libelles des pastilles en chiffres latins`() {
        I18n.init(ApplicationProvider.getApplicationContext())
        assertEquals("الصفحة 2 من 5", DesignStrings(AppLang.Arabic).heroPageOf(2, 5))
        assertEquals("Page 2 sur 5", DesignStrings(AppLang.French).heroPageOf(2, 5))
    }
}
