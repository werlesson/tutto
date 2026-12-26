package com.ultratv.tv.nativeapp.data.tmdb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TitleMatchTest {
    private fun hit(id: Int, title: String, year: Int?, original: String? = null, votes: Int = 0) = SearchHit(id, title, original, year, votes)
    private fun best(name: String, year: Int?, vararg h: SearchHit) = TitleMatch.best(h.toList(), TmdbQuery(name, year))?.id

    @Test fun nome_diferente_nao_serve_nem_com_o_ano_certo() {
        assertNull(best("O Farol", 2019, hit(1, "O Farol da Ilha", 2019), hit(2, "Farol Vermelho", 2019)))
        assertNull(best("O Farol", null, hit(1, "O Farol da Ilha", 2019)))
    }
    @Test fun homonimo_de_outro_ano_nao_serve() {
        assertNull(best("Costa Norte", 2024, hit(1, "Costa Norte", 1987)))
        assertEquals(2, best("Costa Norte", 2024, hit(1, "Costa Norte", 1987), hit(2, "Costa Norte", 2024)))
    }
    @Test fun o_ano_mais_proximo_ganha_e_sem_ano_vale_a_ordem_do_tmdb() {
        assertEquals(2, best("Costa Norte", 2024, hit(1, "Costa Norte", 2023), hit(2, "Costa Norte", 2024)))
        assertEquals(1, best("Costa Norte", null, hit(1, "Costa Norte", 1987), hit(2, "Costa Norte", 2024)))
        assertEquals(2, best("Costa Norte", 2024, hit(1, "Costa Norte", null), hit(2, "Costa Norte", 2023)))
    }
    @Test fun titulo_original_acentos_pontuacao_e_numeros() {
        assertEquals(1, best("North Shore", 2024, hit(1, "Costa Norte", 2024, "North Shore")))
        assertEquals(1, best("Missao Mare Parte 2", 2024, hit(1, "Missão: Maré - Parte Dois", 2024)))
        assertEquals(1, best("Vento & Sal III", 2020, hit(1, "Vento e Sal 3", 2020)))
        assertEquals("v", TitleMatch.key("V")); assertEquals("e", TitleMatch.key("E"))
    }
    @Test fun parte_do_titulo_so_com_o_ano_e_a_mais_votada() {
        val a = hit(1, "Os Navegantes: Bastidores", 2012, votes = 3); val b = hit(2, "The Sailors: Os Navegantes", 2012, "The Sailors", votes = 900)
        assertEquals(2, best("Os Navegantes", 2012, a, b))
        assertNull(best("Os Navegantes", null, a, b))
    }
    @Test fun resultado_unico_achado_por_outro_nome() {
        assertEquals(1, best("Parasite", 2019, hit(1, "Parasita", 2019, "기생충")))
        assertNull(best("Parasite", 2019, hit(1, "Parasita", 2019), hit(2, "Outro", 2019)))
        assertNull(best("Parasite", null, hit(1, "Parasita", 2019)))
        assertNull(best("Parasite", 2019, hit(1, "The Making of Parasite", 2019)))
    }
    @Test fun le_filmes_e_series_e_ignora_o_que_nao_serve() {
        val l = TitleMatch.parse("""{"results":[{"id":1,"name":"Vale","original_name":"Valley","first_air_date":"2020-02-01","vote_count":7,"poster_path":"/v.jpg"},{"id":0,"title":"x"},{"id":3}]}""")
        assertEquals(listOf(SearchHit(1, "Vale", "Valley", 2020, 7, "/v.jpg")), l)
        assertEquals(emptyList<SearchHit>(), TitleMatch.parse("nada"))
    }
    @Test fun comparacao_antes_e_agora() {
        var r = ListCheckResult()
        r = ListCheckLogic.add(r, TmdbQuery("O Farol", 2019), listOf(hit(1, "O Farol", 2019)))
        r = ListCheckLogic.add(r, TmdbQuery("O Farol", 2019), listOf(hit(1, "Farol Vermelho", 2019), hit(2, "O Farol", 2019)))
        r = ListCheckLogic.add(r, TmdbQuery("O Farol", 2019), listOf(hit(1, "Farol Vermelho", 1950), hit(2, "Outro", 1951)))
        r = ListCheckLogic.add(r, TmdbQuery("Zzz", null), emptyList())
        assertEquals(listOf(4, 1, 1, 1, 1), listOf(r.checked, r.same, r.fixed, r.dropped, r.none))
        assertEquals(SheetChange("O Farol (2019)", "Farol Vermelho (2019)", "O Farol (2019)"), r.changes[0])
        assertNull(r.changes[1].now)
    }
}
