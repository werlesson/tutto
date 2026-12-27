package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.EpisodeEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchRulesTest {
    private val min = 60_000L
    private fun ep(rid: String, s: Int, e: Int) =
        EpisodeEntity(seriesId = 9, remoteId = rid, season = s, episode = e, title = "t", streamUrl = "u", container = null, plot = null)

    @Test fun terminado_volta_do_comeco() {
        assertEquals(0L, WatchRules.resumeMs("EPISODE", 45 * min, 45 * min))
        assertEquals("nos créditos", 0L, WatchRules.resumeMs("EPISODE", 43 * min, 45 * min))
        assertEquals(0L, WatchRules.resumeMs("MOVIE", 120 * min, 120 * min))
    }

    @Test fun parado_no_meio_continua() {
        assertEquals(20 * min, WatchRules.resumeMs("EPISODE", 20 * min, 45 * min))
        assertEquals("filme a 4 min do fim ainda continua", 116 * min, WatchRules.resumeMs("MOVIE", 116 * min, 120 * min))
        assertEquals("sem duração", 20 * min, WatchRules.resumeMs("MOVIE", 20 * min, 0))
    }

    @Test fun corte_no_meio() {
        assertTrue(WatchRules.cutShort(20 * min, 45 * min))
        assertFalse(WatchRules.cutShort(44 * min, 45 * min))
        assertFalse(WatchRules.cutShort(20 * min, -1))
        assertFalse(WatchRules.cutShort(0, 45 * min))
    }

    @Test fun vizinho_pula_a_copia_do_mesmo_episodio() {
        val all = listOf(ep("1", 1, 1), ep("2", 1, 2), ep("2b", 1, 2), ep("3", 2, 1))
        assertEquals("3", WatchRules.neighbor(all, "2", true)?.remoteId)
        assertEquals("1", WatchRules.neighbor(all, "2b", false)?.remoteId)
        assertNull(WatchRules.neighbor(all, "3", true))
        assertNull(WatchRules.neighbor(all, "1", false))
        assertNull(WatchRules.neighbor(all, "x", true))
    }

    @Test fun sem_numero_vale_a_posicao() {
        val all = listOf(ep("a", 1, 0), ep("b", 1, 0))
        assertEquals("b", WatchRules.neighbor(all, "a", true)?.remoteId)
    }
}
