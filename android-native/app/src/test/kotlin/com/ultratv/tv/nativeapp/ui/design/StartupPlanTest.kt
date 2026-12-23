package com.ultratv.tv.nativeapp.ui.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Abertura : quando aparece, quanto dura, e o desenho começando igual à tela parada do sistema. */
class StartupPlanTest {
    @Test fun soSomeSeAPessoaDesligouAsAnimacoes() {
        assertEquals(StartupMode.NONE, StartupPlan.mode(animationsOff = true))
        assertEquals(StartupMode.FULL, StartupPlan.mode(animationsOff = false))
        assertTrue(StartupPlan.systemAnimationsOff(0f)); assertTrue(!StartupPlan.systemAnimationsOff(0.5f))
    }

    @Test fun duraMenosDeDoisSegundos_eODesenhoTerminaAntesDeSair() {
        assertTrue(StartupPlan.SHOW_MS + StartupPlan.FADE_MS < 2_000)
        val fim = Regex("""startOffset="(\d+)" android:duration="(\d+)"""").findAll(File("src/main/res/drawable/abertura.xml").readText()).maxOf { it.groupValues[1].toInt() + it.groupValues[2].toInt() }
        assertTrue("o desenho termina em $fim ms", fim in 1_000..StartupPlan.SHOW_MS)
    }

    @Test fun brilho() {
        assertEquals(0f, StartupPlan.glow(0f), 0.001f); assertEquals(1f, StartupPlan.glow(1_500f), 0.001f)
        assertTrue(StartupPlan.glow(400f) < StartupPlan.glow(600f))
    }
}
