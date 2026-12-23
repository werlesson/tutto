package com.ultratv.tv.nativeapp.data.sport

import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.db.EpgEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Jogo do dia no Início: o que dá para assistir vem antes do que só dá para acompanhar. */
class GameOfDayTest {
    private val h = 3_600_000L
    private val now = 1_800_000_000_000L

    private fun match(id: String, home: String, away: String, state: MatchState, start: Long) = LeagueMatch(id, start, null, home, away, null, null, null, null, state, null, null)
    private fun entry(id: Long, title: String, start: Long) = SportEntry(
        ChannelEntity(id = id, providerId = 1, remoteId = "$id", name = "Canal $id", logo = null, categoryId = null, streamUrl = "u"),
        EpgEntity(channelId = id, title = title, description = null, startMs = start, endMs = start + 2 * h), sportChannel = true, strict = true,
    )

    private val vivoSemCanal = match("1", "Bahia", "Vitória", MatchState.LIVE, now - h)
    private val vivoComCanal = match("2", "Flamengo", "Palmeiras", MatchState.LIVE, now - h)
    private val maisTarde = match("3", "Grêmio", "Internacional", MatchState.PRE, now + 3 * h)

    @Test fun aoVivoComCanal_ganhaDeTudo_mesmoEmOutraCompeticao() {
        val g = GameOfDayLogic.pick(listOf("A" to listOf(vivoSemCanal, maisTarde), "B" to listOf(vivoComCanal)), listOf(entry(9, "Flamengo x Palmeiras", now - h)), now)!!
        assertEquals("2", g.match.id); assertEquals("B", g.league); assertEquals(9L, g.channel?.id); assertTrue(g.live)
    }

    @Test fun proximoComCanal_ganhaDeAoVivoSemCanal() {
        val g = GameOfDayLogic.pick(listOf("A" to listOf(vivoSemCanal, maisTarde)), listOf(entry(5, "Grêmio x Internacional", now + 3 * h)), now)!!
        assertEquals("3", g.match.id); assertEquals(5L, g.channel?.id); assertEquals(false, g.live)
    }

    @Test fun semCanal_aoVivoAntesDoProximo() {
        val g = GameOfDayLogic.pick(listOf("A" to listOf(maisTarde, vivoSemCanal)), emptyList(), now)!!
        assertEquals("1", g.match.id); assertNull(g.channel)
    }

    @Test fun jogoDeAmanhaOuEncerrado_naoConta() {
        val longe = match("4", "Santos", "Ceará", MatchState.PRE, now + 13 * h)
        val acabou = match("5", "Santos", "Ceará", MatchState.POST, now - 5 * h)
        assertNull(GameOfDayLogic.pick(listOf("A" to listOf(longe, acabou)), emptyList(), now))
        assertNull(GameOfDayLogic.pick(emptyList(), emptyList(), now))
    }

    // ── Meu time ──

    private val fla = MyTeam("CR Flamengo", "brasileirao")

    @Test fun meuTime_oProximoJogoAparece_diasAntes_eComOPrograma() {
        val sabado = match("7", "Fluminense", "Flamengo", MatchState.PRE, now + 72 * h)
        val hoje = match("8", "Grêmio", "Internacional", MatchState.LIVE, now - h)
        val g = GameOfDayLogic.ofTeam(fla, listOf("A" to listOf(hoje, sabado)), emptyList(), now)!!
        assertEquals("7", g.match.id); assertTrue(g.mine); assertNull(g.channel)
        val amanha = match("9", "Flamengo", "Bahia", MatchState.PRE, now + 24 * h)
        val g2 = GameOfDayLogic.ofTeam(fla, listOf("A" to listOf(sabado), "B" to listOf(amanha)), listOf(entry(4, "Flamengo x Bahia", now + 24 * h)), now)!!
        assertEquals("9", g2.match.id); assertEquals(4L, g2.entry?.channel?.id)
    }

    @Test fun meuTime_noAr_ganhaDoProximo() {
        val g = GameOfDayLogic.ofTeam(fla, listOf("A" to listOf(match("7", "Flamengo", "Bahia", MatchState.PRE, now + 24 * h), vivoComCanal)), emptyList(), now)!!
        assertEquals("2", g.match.id); assertTrue(g.live)
    }

    @Test fun meuTime_semJogoPerto_deixaOJogoDoDia() {
        assertNull(GameOfDayLogic.ofTeam(fla, listOf("A" to listOf(vivoSemCanal, match("7", "Flamengo", "Bahia", MatchState.PRE, now + 24 * 9 * h), match("6", "Flamengo", "Santos", MatchState.POST, now - 24 * h))), emptyList(), now))
    }

    @Test fun meuTime_nomes_e_gravacao() {
        assertTrue(MyTeam("AS Roma", "seriea").plays(match("1", "Roma", "Lazio", MatchState.PRE, now)))
        assertEquals(false, MyTeam("Atlético-MG", "brasileirao").plays(match("1", "Atlético-GO", "Bahia", MatchState.PRE, now)))
        assertEquals(fla, MyTeam.decode(fla.encode()))
        for (r in listOf(null, "", "semseparador", "|time", "liga|")) assertNull(MyTeam.decode(r))
    }
}
