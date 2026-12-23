package com.ultratv.tv.nativeapp.data.sport

import com.ultratv.tv.nativeapp.data.extmeta.ExtMetaApi
import com.ultratv.tv.nativeapp.data.extmeta.ExtResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Futebol brasileiro lido direto da ESPN, sem a nuvem do Ultra TV (que aqui responde como « não pareado »). */
class BrasilTest {
    private object SemNuvem : ExtMetaApi {
        override fun isEnabled() = false
        override suspend fun get(pathAndQuery: String): ExtResponse? = null
    }
    private class Espn(val corpo: String) : EspnApi {
        val pedidos = mutableListOf<String>()
        override suspend fun get(pathAndQuery: String): ExtResponse? { pedidos += pathAndQuery; return ExtResponse(200, corpo) }
    }
    private val nov4 = 1_793_793_600_000L // 2026-11-04T12:00Z
    private val jogos = """{"events":[{"id":"401841299","date":"2026-11-02T23:00Z","status":{"type":{"state":"post","name":"STATUS_FULL_TIME"}},
        "competitions":[{"competitors":[
          {"homeAway":"home","score":"2","team":{"displayName":"Red Bull Bragantino","shortDisplayName":"Bragantino"}},
          {"homeAway":"away","score":"1","team":{"displayName":"Santos","shortDisplayName":"Santos"}}]}]}]}"""
    private fun linha(time: String, rank: Int, v: Int, e: Int, d: Int, sg: Int, pts: Int) =
        """{"team":{"displayName":"$time"},"stats":[{"name":"gamesPlayed","value":${v + e + d}},{"name":"wins","value":$v},{"name":"ties","value":$e},
           {"name":"losses","value":$d},{"name":"pointDifferential","value":$sg},{"name":"points","value":$pts},{"name":"rank","value":$rank}]}"""
    private val tabela = """{"children":[{"name":"2026 Brazilian Serie A","standings":{"entries":[
        ${linha("Segundo", 2, 20, 0, 18, 5, 60)},${linha("Flamengo", 1, 24, 10, 4, 43, 82)}]}}]}"""

    @Test fun calendario_vai_direto_na_espn_e_usa_o_id_do_futebol() = runBlocking {
        val espn = Espn(jogos)
        val r = LeagueRepository(SemNuvem, espn).schedule("brasileirao", nov4) as LeagueResult.Ok
        assertTrue(espn.pedidos.all { it.startsWith("/apis/site/v2/sports/soccer/bra.1/scoreboard?dates=2026") })
        val m = r.value.single()
        assertEquals("es-401841299", m.id); assertEquals("Bragantino", m.home); assertEquals(2, m.homeScore); assertEquals(1, m.awayScore)
    }

    @Test fun classificacao_tem_pontos_empates_e_ordem_sem_grupo() = runBlocking {
        val espn = Espn(tabela)
        val t = (LeagueRepository(SemNuvem, espn).table("brasileirao", nov4) as LeagueResult.Ok).value
        assertEquals("/apis/v2/sports/soccer/bra.1/standings", espn.pedidos.single())
        assertEquals(listOf("Flamengo", "Segundo"), t.map { it.team })
        assertEquals(82, t[0].points); assertEquals(10, t[0].draw); assertEquals(43, t[0].goalDiff); assertEquals(38, t[0].played)
        assertEquals(0, t[1].draw); assertNull(t[0].group)
        assertEquals(Zone.RELEGATION, StandingZones.of("brasileirao", 17, 20))
        assertEquals(Zone.NONE, StandingZones.of("brasileirao", 16, 20))
    }

    @Test fun canais_e_jogos_do_brasil_sao_reconhecidos() {
        for (c in listOf("Premiere 2 FHD", "SporTV 3", "ESPN 4", "CazéTV")) assertTrue(c, SportDetector.isSportChannel(c, null))
        for (t in listOf("Futebol: Bahia x Vitória", "Brasileirão Série A", "Flamengo x Palmeiras", "Copa do Brasil - Final"))
            assertTrue(t, SportDetector.isSportProgramme(t))
        assertEquals("brasileirao", SportMatching.parse("Brasileirão Série A: Flamengo x Palmeiras").competition)
        assertEquals(SportMatching.parse("Flamengo x Palmeiras").key, SportMatching.parse("Palmeiras vs Flamengo").key)
    }
}
