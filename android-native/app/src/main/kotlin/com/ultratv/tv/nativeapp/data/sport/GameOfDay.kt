package com.ultratv.tv.nativeapp.data.sport

import com.ultratv.tv.nativeapp.data.db.ChannelEntity

/** Jogo em destaque no Início: [channel] = canal da lista que passa o jogo (null = nenhum encontrado no guia). */
data class GameOfDay(val match: LeagueMatch, val league: String, val channel: ChannelEntity?, val live: Boolean)

/** Escolha do jogo do dia: função pura, testada na JVM. */
object GameOfDayLogic {
    /** Só jogos que começam nas próximas 12 h; mais longe que isso não é « de hoje ». */
    const val AHEAD_MS = 12L * 3_600_000L
    /** Competições consultadas: as primeiras da ordem escolhida em Esportes. */
    const val LEAGUES = 5

    /**
     * Ordem de preferência: ao vivo com canal, próximo com canal, ao vivo sem canal, próximo sem canal. Entre jogos ao vivo,
     * vale a ordem das competições; entre os próximos, o que começa antes.
     */
    fun pick(byLeague: List<Pair<String, List<LeagueMatch>>>, entries: List<SportEntry>, nowMs: Long): GameOfDay? {
        val games = byLeague.flatMap { (league, list) -> list.map { it to league } }.filter { (m, _) -> m.home != null && m.away != null }
        val live = games.filter { (m, _) -> m.state == MatchState.LIVE }
        val soon = games.filter { (m, _) -> m.state == MatchState.PRE && (m.startMs ?: 0L) in nowMs..(nowMs + AHEAD_MS) }.sortedBy { (m, _) -> m.startMs }
        for ((m, league) in live + soon) {
            val channel = LeagueChannels.channelsFor(m, entries).firstOrNull()?.channel ?: continue
            return GameOfDay(m, league, channel, m.state == MatchState.LIVE)
        }
        val (m, league) = live.firstOrNull() ?: soon.firstOrNull() ?: return null
        return GameOfDay(m, league, null, m.state == MatchState.LIVE)
    }
}
