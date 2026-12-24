package com.ultratv.tv.nativeapp.data.sport

import com.ultratv.tv.nativeapp.data.extmeta.ExtMetaApi
import com.ultratv.tv.nativeapp.data.extmeta.ExtResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Estaduais e Copa do Nordeste lidos da ESPN, e o que acontece quando ela não responde (não há servidor de reserva). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RegionalLeaguesTest {
    private class NoServer : ExtMetaApi {
        override fun isEnabled() = false
        override suspend fun get(pathAndQuery: String): ExtResponse? = throw AssertionError("não há servidor: $pathAndQuery")
    }
    private class Espn(var code: Int = 200) : EspnApi {
        val asked = mutableListOf<String>()
        override suspend fun get(pathAndQuery: String): ExtResponse { asked += pathAndQuery; return ExtResponse(code, if (code == 200) BODY else null) }
    }

    private val jan = java.time.Instant.parse("2027-01-20T12:00:00Z").toEpochMilli()

    @Test fun cada_competicao_tem_o_seu_endereco() = runBlocking {
        for ((key, slug) in mapOf("paulista" to "bra.camp.paulista", "carioca" to "bra.camp.carioca", "mineiro" to "bra.camp.mineiro", "gaucho" to "bra.camp.gaucho", "nordeste" to "bra.copa_do_nordeste")) {
            val espn = Espn()
            val r = LeagueRepository(NoServer(), espn).schedule(key, jan) as LeagueResult.Ok
            assertTrue(espn.asked.toString(), espn.asked.isNotEmpty() && espn.asked.all { it.startsWith("/apis/site/v2/sports/soccer/$slug/scoreboard") })
            assertEquals("Santos", r.value.single().home)
            assertEquals("a ficha do jogo é a mesma das outras competições de futebol", "es-55", r.value.single().id)
        }
    }

    @Test fun toda_competicao_mostrada_tem_fonte() = runBlocking {
        for (l in LeagueCatalog.all) {
            val espn = Espn()
            assertTrue(l.key, LeagueRepository(NoServer(), espn).schedule(l.key, jan) is LeagueResult.Ok)
        }
    }

    @Test fun espn_fora_do_ar_nunca_pede_para_associar() = runBlocking {
        val espn = Espn(code = 500)
        val repo = LeagueRepository(NoServer(), espn)
        assertEquals(LeagueResult.Unavailable, repo.live("paulista", jan))
        assertEquals("também na pausa depois da falha", LeagueResult.Unavailable, repo.live("paulista", jan + 1_000))
        assertEquals(LeagueResult.Unavailable, repo.table("paulista", jan))
    }

    @Test fun depois_de_ter_lido_uma_falha_mostra_o_ultimo_placar() = runBlocking {
        val espn = Espn()
        val repo = LeagueRepository(NoServer(), espn)
        assertTrue(repo.live("paulista", jan) is LeagueResult.Ok)
        espn.code = 500
        val r = repo.live("paulista", jan + LeagueRepository.LIVE_MS + 1) as LeagueResult.Ok
        assertTrue(r.stale); assertEquals(1, r.value.size)
    }

    @Test fun inicio_consulta_os_regionais_so_na_temporada() {
        val all = LeaguePrefs.DEFAULT.visible()
        val jan = GameOfDayLogic.leagues(all, null, 1).map { it.key }
        assertEquals(listOf("brasileirao", "brasileiraob", "copadobrasil", "libertadores", "sudamericana", "paulista", "carioca", "mineiro", "gaucho", "nordeste"), jan)
        assertEquals(jan.take(5), GameOfDayLogic.leagues(all, null, 8).map { it.key })
        // O time foi escolhido pelo Brasileirão e joga o estadual: os dois são lidos. Escondido, o regional não é.
        assertTrue("carioca" in GameOfDayLogic.leagues(all, MyTeam("Flamengo", "brasileirao"), 2).map { it.key })
        assertTrue("carioca" !in GameOfDayLogic.leagues(LeaguePrefs.DEFAULT.withHidden("carioca", true).visible(), null, 2).map { it.key })
        assertEquals("nba", GameOfDayLogic.leagues(all, MyTeam("Miami Heat", "nba"), 8).last().key)
    }

    private companion object {
        const val BODY = """{"events":[{"id":"55","date":"2027-01-20T22:00Z","status":{"type":{"state":"pre","name":"STATUS_SCHEDULED"}},
          "competitions":[{"competitors":[{"homeAway":"home","team":{"shortDisplayName":"Santos"}},{"homeAway":"away","team":{"shortDisplayName":"Palmeiras"}}]}]}]}"""
    }
}
