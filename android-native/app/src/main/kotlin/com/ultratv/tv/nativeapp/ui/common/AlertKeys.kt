package com.ultratv.tv.nativeapp.ui.common

import android.view.KeyEvent

/**
 * OK do controle enquanto um aviso está por cima do vídeo. O aviso nunca pega o foco; quem apertar OK logo que ele aparece queria
 * mexer no vídeo, então o começo ([GRACE_MS]) não conta.
 */
class AlertKeys {
    private var go: (() -> Unit)? = null
    private var armedAt = 0L
    private var swallow = false

    fun arm(nowMs: Long, action: () -> Unit) { go = action; armedAt = nowMs }
    fun disarm() { go = null }

    /** true = a tecla era do aviso e não segue para a tela. */
    fun handle(code: Int, down: Boolean, repeat: Int, nowMs: Long): Boolean {
        if (code != KeyEvent.KEYCODE_DPAD_CENTER && code != KeyEvent.KEYCODE_ENTER && code != KeyEvent.KEYCODE_NUMPAD_ENTER) return false
        if (down && repeat == 0) {
            swallow = false
            val action = go
            if (action != null && nowMs - armedAt >= GRACE_MS) { go = null; swallow = true; action(); return true }
        }
        val mine = swallow
        if (!down) swallow = false
        return mine
    }

    companion object {
        const val GRACE_MS = 1_500L
        val shared = AlertKeys()
    }
}
