package com.ultratv.tv.nativeapp.ui.player.engine

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DecoderGateTest {
    @Test fun livre_naoEspera() = runTest {
        val g = DecoderGate { currentTime }
        assertFalse(g.busy); assertTrue(g.awaitFree()); assertEquals(0L, currentTime); assertEquals(0, g.stats.waits)
    }

    @Test fun esperaTodasAsLiberacoes() = runTest {
        val g = DecoderGate { currentTime }
        val a = g.begin(); val b = g.begin()
        val r = async { g.awaitFree() }
        runCurrent(); advanceTimeBy(400); a.done(); runCurrent()
        assertFalse(r.isCompleted)
        advanceTimeBy(300); b.done(); b.done(); runCurrent()
        assertTrue(r.await()); assertFalse(g.busy)
        assertEquals(DecoderGate.Stats(1, 700, 0), g.stats)
    }

    @Test fun presoPassaDoLimite_eNaoAtrasaAsProximas() = runTest {
        val g = DecoderGate { currentTime }
        val preso = g.begin()
        assertFalse(g.awaitFree()); assertEquals(3_000L, currentTime)
        assertTrue(g.stuck); assertFalse(g.busy)
        assertFalse(g.awaitFree()); assertEquals(3_000L, currentTime)
        // Um player novo continua sendo esperado, mesmo com o antigo preso.
        val novo = g.begin(); assertTrue(g.busy)
        val r = async { g.awaitFree() }
        runCurrent(); novo.done(); runCurrent(); assertTrue(r.isCompleted)
        assertEquals(1, g.stats.stuck)
        preso.done(); assertFalse(g.stuck); assertTrue(g.awaitFree())
    }
}
