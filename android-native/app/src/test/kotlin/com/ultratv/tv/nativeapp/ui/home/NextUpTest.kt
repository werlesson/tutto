package com.ultratv.tv.nativeapp.ui.home

import com.ultratv.tv.nativeapp.data.db.EpisodeEntity
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.data.prefs.ResumeHiddenStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** « Continuar assistindo » depois que o episódio termina. */
class NextUpTest {
    private val min = 60_000L

    private fun seen(rid: String, pos: Long, dur: Long, at: Long = 100, series: String? = "s1", title: String = "Farol · S01E03 · A volta") =
        WatchHistoryEntity(providerId = 1, kind = "EPISODE", remoteId = rid, title = title, poster = "velho.jpg", streamUrl = "u/$rid", positionMs = pos, durationMs = dur, watchedAt = at, parentRemoteId = series)

    private fun ep(rid: String, s: Int, e: Int, name: String = "Episódio $e", img: String? = null) =
        EpisodeEntity(seriesId = 9, remoteId = rid, season = s, episode = e, title = name, streamUrl = "u/$rid", container = null, plot = null, image = img)

    @Test fun terminado_conta_os_creditos() {
        assertTrue(NextUp.finished(seen("3", 45 * min, 45 * min)))
        assertTrue("faltam 2 min de 45", NextUp.finished(seen("3", 43 * min, 45 * min)))
        assertFalse("faltam 5 min de 45", NextUp.finished(seen("3", 40 * min, 45 * min)))
        assertTrue("episódio curto: falta menos de 1 min", NextUp.finished(seen("3", 9 * min + 30_000, 10 * min)))
        assertFalse("sem duração não dá para dizer", NextUp.finished(seen("3", 45 * min, 0)))
        assertFalse("filme não tem próximo", NextUp.finished(seen("3", 45 * min, 45 * min).copy(kind = "MOVIE")))
    }

    @Test fun o_seguinte_passa_de_temporada_e_acaba_no_ultimo() {
        val all = listOf(ep("a", 1, 1), ep("b", 1, 2), ep("c", 2, 1), ep("d", 2, 2))
        assertEquals("b", NextUp.after(all, "a")?.remoteId)
        assertEquals("c", NextUp.after(all, "b")?.remoteId)
        assertNull(NextUp.after(all, "d"))
        assertNull("fora da lista", NextUp.after(all, "zz"))
        assertNull(NextUp.after(emptyList(), "a"))
    }

    @Test fun episodio_repetido_na_lista_nao_vira_o_proximo() {
        val all = listOf(ep("a", 1, 1), ep("a2", 1, 1), ep("b", 1, 2))
        assertEquals("b", NextUp.after(all, "a")?.remoteId)
    }

    @Test fun uma_entrada_por_serie_a_mais_recente() {
        val l = NextUp.latestPerSeries(listOf(seen("1", 1, 9, at = 10), seen("3", 1, 9, at = 30), seen("2", 1, 9, at = 20), seen("x", 1, 9, at = 5, series = "s2")))
        assertEquals(listOf("3", "x"), l.map { it.remoteId })
    }

    @Test fun a_linha_do_proximo_guarda_a_data_e_o_formato_do_titulo() {
        val e = NextUp.entry(seen("3", 45 * min, 45 * min, at = 777), ep("4", 1, 4, "Maré"), "serie.jpg")
        assertEquals("Farol · S01E04 · Maré", e.title)
        assertEquals("4", e.remoteId); assertEquals("u/4", e.streamUrl); assertEquals("serie.jpg", e.poster); assertEquals("s1", e.parentRemoteId)
        assertEquals(777L, e.watchedAt); assertTrue(NextUp.isNext(e))
        // « Tirar daqui » vale para a série: o próximo episódio não volta sozinho, só quando ela for vista de novo.
        assertFalse(ResumeHiddenStore.shows(e, mapOf(ResumeHiddenStore.keyOf(e) to 800L)))
        assertTrue(ResumeHiddenStore.shows(e, mapOf(ResumeHiddenStore.keyOf(e) to 700L)))
    }

    @Test fun proximo_ja_comecado_continua_do_ponto_e_ja_visto_volta_do_comeco() {
        val done = seen("3", 45 * min, 45 * min)
        val half = NextUp.entry(done, ep("4", 1, 4), null, seen("4", 10 * min, 45 * min, at = 1))
        assertEquals(10 * min, half.positionMs); assertFalse(NextUp.isNext(half))
        assertTrue(NextUp.isNext(NextUp.entry(done, ep("4", 1, 4), null, seen("4", 45 * min, 45 * min, at = 1))))
        assertEquals("sem imagem nenhuma, fica a que já havia", "velho.jpg", half.poster)
    }
}
