package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.EpisodeEntity

/** O que conta como terminado, de onde continuar e qual é o episódio vizinho. Regras puras, as mesmas em todas as telas. */
object WatchRules {
    private const val MIN_LEFT_MS = 60_000L

    /** Falta menos de um minuto ou, em episódio, menos de 5% (os créditos). Sem duração conhecida, não dá para dizer. */
    fun finished(kind: String, positionMs: Long, durationMs: Long): Boolean =
        durationMs > 0 && positionMs >= durationMs - maxOf(MIN_LEFT_MS, if (kind == "EPISODE") durationMs / 20 else 0L)

    /** Ponto de retomada: o que já terminou volta do começo, senão abriria no fim e acabaria na hora. */
    fun resumeMs(kind: String, positionMs: Long, durationMs: Long): Long = if (finished(kind, positionMs, durationMs)) 0L else positionMs

    /** A transmissão « acabou » bem antes do fim: foi cortada. Posição ou duração desconhecida: não dá para dizer. */
    fun cutShort(positionMs: Long, durationMs: Long): Boolean = durationMs > 0 && positionMs > 0 && positionMs < durationMs / 10 * 9

    /**
     * Episódio antes ou depois de [currentRemoteId]; [all] em ordem de temporada e número. Pula outra cópia do mesmo episódio (algumas
     * listas o repetem com outro identificador). Sem número, vale a posição na lista.
     */
    fun neighbor(all: List<EpisodeEntity>, currentRemoteId: String, forward: Boolean): EpisodeEntity? {
        val i = all.indexOfFirst { it.remoteId == currentRemoteId }
        if (i < 0) return null
        val cur = all[i]
        val rest = if (forward) all.drop(i + 1) else all.take(i).asReversed()
        return rest.firstOrNull { cur.episode <= 0 || it.season != cur.season || it.episode != cur.episode }
    }
}
