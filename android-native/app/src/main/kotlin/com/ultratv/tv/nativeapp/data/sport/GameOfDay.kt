package com.ultratv.tv.nativeapp.data.sport

import com.ultratv.tv.nativeapp.data.db.ChannelEntity

/**
 * Jogo em destaque no Início: [channel] = canal da lista que passa o jogo (null = nenhum encontrado no guia); [entry] = o
 * programa do guia, para lembrar; [mine] = é do time que a pessoa segue.
 */
data class GameOfDay(val match: LeagueMatch, val league: String, val channel: ChannelEntity?, val live: Boolean, val entry: SportEntry? = null, val mine: Boolean = false)

/** Escolha do jogo do dia: função pura, testada na JVM. */
object GameOfDayLogic {
    /** Só jogos que começam nas próximas 12 h; mais longe que isso não é « de hoje ». */
    const val AHEAD_MS = 12L * 3_600_000L
    /** Competições consultadas: as primeiras da ordem escolhida em Esportes. */
    const val LEAGUES = 5
    /**
     * O que o Início consulta: as [LEAGUES] primeiras competições nacionais ou de fora, os regionais visíveis enquanto são jogados
     * (janeiro a junho) e a competição do time seguido, mesmo escondida. [month] de 1 a 12.
     */
    fun leagues(visible: List<League>, team: MyTeam?, month: Int): List<League> {
        val (regional, others) = visible.partition { it.key in LeagueCatalog.regional }
        val base = others.take(LEAGUES) + if (month in 1..6) regional else emptyList()
        val mine = team?.let { LeagueCatalog.of(it.league) }?.takeIf { l -> base.none { it.key == l.key } }
        return base + listOfNotNull(mine)
    }

    /** Jogo do time seguido: aparece desde 4 dias antes, o intervalo comum entre dois jogos. */
    const val TEAM_AHEAD_MS = 4L * 86_400_000L

    /**
     * Ordem de preferência: ao vivo com canal, próximo com canal, ao vivo sem canal, próximo sem canal. Entre jogos ao vivo,
     * vale a ordem das competições; entre os próximos, o que começa antes.
     */
    fun pick(byLeague: List<Pair<String, List<LeagueMatch>>>, entries: List<SportEntry>, nowMs: Long): GameOfDay? {
        val games = byLeague.flatMap { (league, list) -> list.map { it to league } }.filter { (m, _) -> m.home != null && m.away != null }
        val live = games.filter { (m, _) -> m.state == MatchState.LIVE }
        val soon = games.filter { (m, _) -> m.state == MatchState.PRE && (m.startMs ?: 0L) in nowMs..(nowMs + AHEAD_MS) }.sortedBy { (m, _) -> m.startMs }
        for ((m, league) in live + soon) {
            val entry = LeagueChannels.channelsFor(m, entries).firstOrNull() ?: continue
            return GameOfDay(m, league, entry.channel, m.state == MatchState.LIVE, entry)
        }
        val (m, league) = live.firstOrNull() ?: soon.firstOrNull() ?: return null
        return GameOfDay(m, league, null, m.state == MatchState.LIVE)
    }

    /** Jogo do time seguido: o que está no ar, senão o próximo em até [TEAM_AHEAD_MS]; null = nenhum. */
    fun ofTeam(team: MyTeam, byLeague: List<Pair<String, List<LeagueMatch>>>, entries: List<SportEntry>, nowMs: Long): GameOfDay? {
        val games = byLeague.flatMap { (league, list) -> list.map { it to league } }.filter { (m, _) -> team.plays(m) }
        val (m, league) = games.firstOrNull { (m, _) -> m.state == MatchState.LIVE }
            ?: games.filter { (m, _) -> m.state == MatchState.PRE && (m.startMs ?: 0L) in nowMs..(nowMs + TEAM_AHEAD_MS) }.minByOrNull { (m, _) -> m.startMs ?: Long.MAX_VALUE }
            ?: return null
        val entry = LeagueChannels.channelsFor(m, entries).firstOrNull()
        return GameOfDay(m, league, entry?.channel, m.state == MatchState.LIVE, entry, mine = true)
    }
}
