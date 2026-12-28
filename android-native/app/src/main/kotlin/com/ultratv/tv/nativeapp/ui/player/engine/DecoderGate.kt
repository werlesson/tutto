package com.ultratv.tv.nativeapp.ui.player.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Troca de player: o próximo só abre depois que o anterior devolveu de verdade o decodificador de vídeo.
 *
 * `release()` dos dois motores volta quase na hora (50 ms no ExoPlayer, nada no VLC) e a destruição continua em outra thread. Em
 * aparelho com poucos decodificadores por hardware (Firestick), o player novo encontrava o decodificador ocupado e caía
 * para o decodificador por software ou para o VLC: pesado, e cada tentativa era mais uma troca apressada.
 *
 * Cada motor avisa aqui o começo ([begin]) e o fim ([Ticket.done]) da liberação; a sessão espera em [awaitFree], com
 * limite: um decodificador que nunca volta não pode impedir a abertura para sempre.
 */
class DecoderGate(private val nowMs: () -> Long = { android.os.SystemClock.elapsedRealtime() }) {
    /** Liberação em curso. [done] pode ser chamado de qualquer thread, mais de uma vez. */
    inner class Ticket internal constructor() {
        private val finished = AtomicBoolean(false)
        fun done() { if (finished.compareAndSet(false, true)) change { it - this } }
    }

    /** Medidas desde que o app abriu, para o diagnóstico. */
    data class Stats(val waits: Int = 0, val longestMs: Long = 0, val stuck: Int = 0)

    private val pending = MutableStateFlow<Set<Ticket>>(emptySet())
    /** Já esperadas até o limite: não atrasam de novo cada abertura seguinte. */
    private var givenUp: Set<Ticket> = emptySet()

    @Volatile var stats = Stats()
        private set

    private fun change(f: (Set<Ticket>) -> Set<Ticket>) {
        while (true) { val p = pending.value; if (pending.compareAndSet(p, f(p))) return }
    }

    fun begin(): Ticket = Ticket().also { t -> change { it + t } }

    /** Uma liberação ainda em curso, que vale a pena esperar. */
    val busy: Boolean get() = (pending.value - givenUp).isNotEmpty()

    /** Um player antigo passou do limite e continua sem devolver o decodificador. */
    val stuck: Boolean get() = pending.value.any { it in givenUp }

    /** Espera as liberações em curso, no máximo [timeoutMs]. Falso: alguma não terminou. */
    suspend fun awaitFree(timeoutMs: Long = HANDOVER_MAX_MS): Boolean {
        if (!busy) return !stuck
        val from = nowMs()
        val freed = withTimeoutOrNull(timeoutMs) { pending.first { (it - givenUp).isEmpty() } } != null
        val s = stats
        if (!freed) {
            val left = pending.value
            givenUp = givenUp.intersect(left) + left
        }
        stats = Stats(s.waits + 1, maxOf(s.longestMs, nowMs() - from), s.stuck + if (freed) 0 else 1)
        return !stuck
    }

    companion object {
        const val HANDOVER_MAX_MS = 3_000L
        /** Comum a todas as sessões: prévia dos canais, tela cheia, filmes. */
        val app = DecoderGate()
    }
}
