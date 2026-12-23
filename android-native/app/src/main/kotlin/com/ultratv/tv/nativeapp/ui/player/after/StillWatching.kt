package com.ultratv.tv.nativeapp.ui.player.after

/**
 * « Ainda está assistindo? » : só entre um episódio e o próximo, e só se ninguém tocou no controle durante vários episódios
 * seguidos ou por muito tempo. Evita que a TV esquecida ligada ocupe uma tela da assinatura. Puro : o relógio vem de fora.
 */
class StillWatching(startMs: Long) {
    private var lastTouchMs = startMs
    private var autoEpisodes = 0

    /** Qualquer botão do controle (ou do celular) : tem alguém aí. */
    fun touched(nowMs: Long) { lastTouchMs = nowMs; autoEpisodes = 0 }

    /** Um episódio começou sozinho. */
    fun advanced() { autoEpisodes++ }

    /** No fim de um episódio, antes de começar o próximo : já tocaram [EPISODES] sem ninguém mexer (este incluído), ou [QUIET_MS]. */
    fun shouldAsk(nowMs: Long): Boolean = autoEpisodes + 1 >= EPISODES || nowMs - lastTouchMs >= QUIET_MS

    companion object {
        const val EPISODES = 3
        const val QUIET_MS = 90 * 60_000L
        /** Sem resposta : volta para a página da série, com o próximo episódio pronto para continuar. */
        const val GIVE_UP_MS = 5 * 60_000L
    }
}
