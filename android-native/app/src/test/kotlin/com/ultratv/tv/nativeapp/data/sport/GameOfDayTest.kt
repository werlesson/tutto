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
}
