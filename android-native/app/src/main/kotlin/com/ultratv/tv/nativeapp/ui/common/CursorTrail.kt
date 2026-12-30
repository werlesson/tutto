package com.ultratv.tv.nativeapp.ui.common

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester

/**
 * Por onde o cursor do celular andou. Ele não mexe no foco do controle remoto ; por isso, depois de rolar com ele, o foco pode ter
 * ficado fora da tela. Até a próxima seta, nenhuma tela volta sozinha para o foco ([scrolled]) ; e essa seta leva o foco ao último
 * item em que o cursor passou, em vez de continuar de onde não se vê.
 */
class CursorTrail {
    /** A tela foi rolada pelo cursor desde a última tecla. Lido em composição. */
    var scrolled by mutableStateOf(false)
        private set
    /** O cursor está na tela: sem ele, nenhum item fica com o contorno de passagem. */
    var showing by mutableStateOf(false)
    private var last: FocusRequester? = null
    private var usedAt = Long.MIN_VALUE / 2

    fun onScroll(nowMs: Long) { scrolled = true; usedAt = nowMs }
    fun onHover(item: FocusRequester, nowMs: Long) { last = item; usedAt = nowMs }
    /** O item saiu da tela. */
    fun forget(item: FocusRequester) { if (last === item) last = null }

    /** Uma tecla chegou. Se for seta logo depois do cursor, devolve o item que deve receber o foco no lugar dela. */
    fun onKey(arrow: Boolean, nowMs: Long): FocusRequester? {
        val target = last.takeIf { arrow && (scrolled || nowMs - usedAt < RECENT_MS) }
        last = null
        return target
    }

    /** Depois de tratar a tecla: as telas voltam a seguir o foco. */
    fun release() { scrolled = false }

    companion object {
        private const val RECENT_MS = 6_000L
        val shared = CursorTrail()
    }
}
