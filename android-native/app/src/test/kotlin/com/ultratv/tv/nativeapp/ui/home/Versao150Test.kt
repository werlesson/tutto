package com.ultratv.tv.nativeapp.ui.home

import com.ultratv.tv.nativeapp.data.db.CategoryCount
import com.ultratv.tv.nativeapp.data.db.EpgEntity
import com.ultratv.tv.nativeapp.data.db.EpisodeEntity
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.ui.favorites.FavProgress
import com.ultratv.tv.nativeapp.ui.favorites.FavoriteProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Regras da 1.5.0: programa seguinte, gêneros do Início e andamento dos favoritos. */
class Versao150Test {
    private val min = 60_000L
    private fun p(c: Long, t: String, a: Long, b: Long) = EpgEntity(channelId = c, title = t, description = null, startMs = a, endMs = b)

    @Test fun seguinte_e_o_primeiro_que_comeca_depois_do_atual() {
        val r = onAirOf(listOf(p(1, "Depois", 200, 300), p(1, "Agora", 50, 200), p(1, "Mais tarde", 300, 400), p(2, "Outro", 90, 500)), 100)
        assertEquals("Agora", r[1]?.now?.title); assertEquals("Depois", r[1]?.next?.title)
        assertEquals("Outro", r[2]?.now?.title); assertNull(r[2]?.next)
    }

    @Test fun guia_com_horario_sobreposto_ou_com_buraco() {
        // « Repetido » começa antes de o atual acabar: não é o seguinte.
        assertEquals("Certo", onAirOf(listOf(p(1, "Agora", 0, 200), p(1, "Repetido", 150, 250), p(1, "Certo", 200, 300)), 100)[1]?.next?.title)
        val vazio = onAirOf(listOf(p(1, "Mais tarde", 300, 400)), 100)[1]
        assertNull(vazio?.now); assertEquals("Mais tarde", vazio?.next?.title)
        assertNull(onAirOf(listOf(p(1, "Agora", 0, 200), p(1, " ", 200, 300)), 100)[1]?.next)
    }

    @Test fun generos_com_mais_filmes_sem_outros_nem_quase_vazios() {
        val l = genreTiles(listOf(CategoryCount("DRAMA", 80), CategoryCount("OTHER", 900), CategoryCount("WAR", 3), CategoryCount("ACTION", 200), CategoryCount(null, 50)))
        assertEquals(listOf(GenreTileUi("ACTION", 200), GenreTileUi("DRAMA", 80)), l)
    }

    private fun h(rid: String, pos: Long, dur: Long, kind: String = "EPISODE") =
        WatchHistoryEntity(providerId = 1, kind = kind, remoteId = rid, title = "t", poster = null, streamUrl = "u", positionMs = pos, durationMs = dur, parentRemoteId = "s")
    private fun ep(rid: String, s: Int, e: Int) = EpisodeEntity(seriesId = 9, remoteId = rid, season = s, episode = e, title = "e", streamUrl = "u", container = null, plot = null, image = null)

    @Test fun filme_so_mostra_andamento_se_parou_no_meio() {
        assertEquals(FavProgress(0.75f, 25), FavoriteProgress.movie(h("m", 75 * min, 100 * min, "MOVIE")))
        assertNull("créditos", FavoriteProgress.movie(h("m", 97 * min, 100 * min, "MOVIE")))
        assertNull(FavoriteProgress.movie(h("m", 0, 100 * min, "MOVIE")))
        assertNull("sem duração", FavoriteProgress.movie(h("m", 5 * min, 0, "MOVIE")))
    }

    @Test fun serie_mostra_o_episodio_ou_o_seguinte() {
        val all = listOf(ep("a", 1, 1), ep("b", 2, 1))
        assertEquals(FavProgress(0.5f, season = 1, episode = 1), FavoriteProgress.series(h("a", 20 * min, 40 * min), all))
        assertEquals(FavProgress(season = 2, episode = 1, next = true), FavoriteProgress.series(h("a", 40 * min, 40 * min), all))
        assertNull("fim da série", FavoriteProgress.series(h("b", 40 * min, 40 * min), all))
        assertNull("episódio que saiu da lista", FavoriteProgress.series(h("z", 20 * min, 40 * min), all))
    }
}
