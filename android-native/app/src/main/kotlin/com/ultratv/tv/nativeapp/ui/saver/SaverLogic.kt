package com.ultratv.tv.nativeapp.ui.saver

import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow

/** Regras do descanso de tela. Puras, testadas à parte. */
object SaverRules {
    /** Antes da galeria do Fire TV, que entra aos 5 minutos se ninguém mudou. */
    const val DEFAULT_MINUTES = 4
    val MINUTES = listOf(2, 4, 10, 15, 30)
    /** Depois disso a TV pode dormir: o app para de segurar a tela acesa. */
    const val HOLD_MS = 30 * 60_000L
    const val SLIDE_MS = 20_000L
    const val STRIP_MS = 10_000L

    fun left(nowMs: Long, lastMs: Long, minutes: Int): Long = (minutes * 60_000L - (nowMs - lastMs)).coerceAtLeast(0L)

    /** Os textos andam alguns pixels por minuto, para não marcar a tela. */
    fun shift(minute: Long): Pair<Int, Int> = SHIFTS[Math.floorMod(minute, SHIFTS.size.toLong()).toInt()]
    private val SHIFTS = listOf(0 to 0, 12 to -8, 24 to 0, 24 to 12, 12 to 20, 0 to 12)

    /** Um filme, uma série, um filme… sem repetir título. */
    fun <T> deck(movies: List<T>, series: List<T>, key: (T) -> Any): List<T> = buildList {
        for (i in 0 until maxOf(movies.size, series.size)) { movies.getOrNull(i)?.let(::add); series.getOrNull(i)?.let(::add) }
    }.distinctBy(key)

    /** Só arte deitada e grande o bastante para a tela inteira. */
    fun fits(width: Int, height: Int): Boolean = width >= 960 && width >= height * 1.4f
}

/**
 * Controle remoto com o descanso aberto: a primeira tecla só o fecha (OK abre o título) e não chega à tela de baixo. Volume e som passam.
 */
class SaverKeys {
    private var act: ((ok: Boolean) -> Unit)? = null
    private var mine = 0

    fun arm(action: (ok: Boolean) -> Unit) { act = action }
    fun disarm() { act = null }

    /** true = a tecla era do descanso. */
    fun handle(code: Int, down: Boolean, repeat: Int): Boolean {
        if (mine != 0 && code == mine && (!down || repeat > 0)) { if (!down) mine = 0; return true }
        val a = act ?: return false
        if (code in PASS) return false
        // Fim de um aperto que começou antes de o descanso abrir (« Ver agora »): é da tela de baixo.
        if (!down) return false
        if (repeat > 0) return true
        mine = code; act = null
        a(code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER)
        return true
    }

    companion object {
        private val PASS = setOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_MUTE, KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_SLEEP)
        val shared = SaverKeys()
    }
}

/** Recados das telas para o descanso. */
object SaverSignals {
    /** « Ver agora », em Configurações. */
    val askNow = MutableStateFlow(0)
    /** Trailers abertos: há algo tocando, e o descanso não entra. */
    @Volatile var playing = 0
}
