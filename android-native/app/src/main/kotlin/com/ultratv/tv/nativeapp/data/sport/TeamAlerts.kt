package com.ultratv.tv.nativeapp.data.sport

import com.ultratv.tv.nativeapp.data.db.ChannelEntity

/** Aviso do time seguido: gol dele ou jogo que está para começar. [minutes] só vale para [Kind.SOON]. */
data class TeamAlert(val kind: Kind, val team: String, val match: LeagueMatch, val minutes: Int = 0, val channel: ChannelEntity? = null) {
    enum class Kind { GOAL, SOON }
}

/**
 * Compara cada leitura dos placares com a anterior e diz o que merece aviso. Sem rede nem relógio próprios, para ser testada na JVM.
 * A primeira leitura de um jogo só serve de base: quem abre o app com 2 a 0 não recebe dois avisos.
 */
class TeamWatch {
    private val goals = HashMap<String, Int>()
    private val told = HashSet<String>()
    private var lastMs = 0L

    /** [games] sem placar (fonte fora do ar) não mudam a base. */
    fun check(team: MyTeam, games: List<LeagueMatch>, nowMs: Long): List<TeamAlert> {
        // Muito tempo sem olhar (app em segundo plano): o que aconteceu nesse meio não é novidade.
        if (nowMs - lastMs !in 0..STALE_MS) goals.clear()
        lastMs = nowMs
        val out = mutableListOf<TeamAlert>()
        for (m in games) {
            val start = m.startMs
            if (m.state == MatchState.PRE && start != null && start - nowMs in 1..SOON_MS && told.add(m.id))
                out += TeamAlert(TeamAlert.Kind.SOON, team.name, m, minutes = ((start - nowMs + 59_999) / 60_000).toInt())
            if (m.state != MatchState.LIVE && m.state != MatchState.POST) continue
            val mine = (if (team.plays(m.copy(away = null))) m.homeScore else m.awayScore) ?: continue
            val before = goals.put(m.id, mine)      // gol anulado: a base desce, e o próximo volta a avisar
            if (before != null && mine > before) out += TeamAlert(TeamAlert.Kind.GOAL, team.name, m)
        }
        return out
    }

    /** Espera até a próxima leitura: um minuto com jogo no ar, senão até a hora do aviso, no máximo cinco minutos. */
    fun waitMs(games: List<LeagueMatch>, nowMs: Long): Long {
        if (LeagueLogic.mayBeLive(games, nowMs)) return LeagueRepository.LIVE_MS
        val next = games.filter { it.state == MatchState.PRE }.mapNotNull { it.startMs }.filter { it > nowMs }.minOrNull() ?: return IDLE_MS
        return (next - SOON_MS - nowMs).coerceIn(15_000L, IDLE_MS)
    }

    companion object {
        const val SOON_MS = 10 * 60_000L
        const val STALE_MS = 3 * 60_000L
        const val IDLE_MS = 5 * 60_000L
    }
}
