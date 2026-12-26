package com.ultratv.tv.nativeapp.data.sport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Avisos do time seguido: só o que é novidade, uma vez. */
class TeamAlertsTest {
    private val min = 60_000L
    private val now = 1_800_000_000_000L
    private val team = MyTeam("Flamengo", "brasileirao")
    private fun game(h: Int?, a: Int?, state: MatchState = MatchState.LIVE, start: Long = now, home: String = "Flamengo", away: String = "Palmeiras") =
        LeagueMatch("1", start, null, home, away, null, null, h, a, state, null, null)
    private fun kinds(l: List<TeamAlert>) = l.map { it.kind }

    @Test fun primeiraLeitura_naoAvisa_eGolNovoAvisaUmaVez() {
        val w = TeamWatch()
        assertTrue(w.check(team, listOf(game(2, 0)), now).isEmpty())
        assertEquals(listOf(TeamAlert.Kind.GOAL), kinds(w.check(team, listOf(game(3, 0)), now + min)))
        assertTrue(w.check(team, listOf(game(3, 0)), now + 2 * min).isEmpty())
    }

    @Test fun golDoAdversario_naoAvisa_eVisitanteContaCerto() {
        val w = TeamWatch()
        w.check(team, listOf(game(0, 0, home = "Palmeiras", away = "Flamengo")), now)
        assertTrue(w.check(team, listOf(game(1, 0, home = "Palmeiras", away = "Flamengo")), now + min).isEmpty())
        assertEquals(1, w.check(team, listOf(game(1, 1, home = "Palmeiras", away = "Flamengo")), now + 2 * min).size)
    }

    @Test fun golAnulado_eFonteForaDoAr() {
        val w = TeamWatch()
        w.check(team, listOf(game(1, 0)), now)
        assertTrue(w.check(team, listOf(game(null, null)), now + min).isEmpty())
        assertTrue(w.check(team, listOf(game(0, 0)), now + 2 * min).isEmpty())
        assertEquals(1, w.check(team, listOf(game(1, 0)), now + 3 * min).size)
    }

    @Test fun depoisDeMuitoTempoFora_golVelhoNaoEhNovidade() {
        val w = TeamWatch()
        w.check(team, listOf(game(0, 0)), now)
        assertTrue(w.check(team, listOf(game(2, 0)), now + 30 * min).isEmpty())
    }

    @Test fun antesDoJogo_umaVez_noPrazo() {
        val w = TeamWatch()
        val g = game(null, null, MatchState.PRE, now + 12 * min)
        assertTrue(w.check(team, listOf(g), now).isEmpty())
        assertEquals(2 * min, w.waitMs(listOf(g), now))
        val a = w.check(team, listOf(g), now + 2 * min)
        assertEquals(listOf(TeamAlert.Kind.SOON), kinds(a)); assertEquals(10, a.single().minutes)
        assertTrue(w.check(team, listOf(g), now + 3 * min).isEmpty())
        assertEquals(LeagueRepository.LIVE_MS, w.waitMs(listOf(g), now + 3 * min))
    }
}
