package com.ultratv.tv.nativeapp.ui.player.after

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** « Ainda está assistindo? » : no terceiro episódio seguido sem ninguém mexer, ou depois de 90 minutos parados. */
class StillWatchingTest {
    private val min = 60_000L

    @Test fun terceiroEpisodioSeguido() {
        val s = StillWatching(0)
        assertFalse(s.shouldAsk(22 * min)); s.advanced()
        assertFalse(s.shouldAsk(44 * min)); s.advanced()
        assertTrue(s.shouldAsk(66 * min))
    }

    @Test fun episodiosLongos_contamPeloTempo() {
        val s = StillWatching(0)
        assertFalse(s.shouldAsk(50 * min)); s.advanced()
        assertTrue(s.shouldAsk(100 * min))
    }

    @Test fun qualquerBotaoRecomecaAConta() {
        val s = StillWatching(0)
        s.advanced(); s.advanced(); s.touched(60 * min)
        assertFalse(s.shouldAsk(66 * min)); s.advanced()
        assertFalse(s.shouldAsk(88 * min))
    }
}
