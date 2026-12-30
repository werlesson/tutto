package com.ultratv.tv.nativeapp.ui.common

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import com.ultratv.tv.nativeapp.data.remote.PointerMath
import com.ultratv.tv.nativeapp.data.remote.RemoteAction
import com.ultratv.tv.nativeapp.data.remote.RemoteBus
import com.ultratv.tv.nativeapp.data.remote.RemotePointer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Leva o cursor do celular ao conteúdo do app: passar por cima, clicar e rolar. Só dentro da janela [root], nunca no sistema. */
class RemoteHand(private val root: View, private val bus: RemoteBus) {
    private var hovering = false

    suspend fun run() = coroutineScope {
        launch { bus.actions.collect { if (it is RemoteAction.Tap) tap(it.x, it.y) } }
        launch { bus.pointer.collect { if (it.shown) used() } }
        // Destaque do item sob o cursor: 30 vezes por segundo basta, e poupa o aparelho.
        launch { bus.pointer.collect { hover(it); delay(33) } }
        launch { bus.scrolls.collect { used(); scroll(bus.pointer.value, it.dx, it.dy) } }
        // A tela andou debaixo do cursor parado: o destaque passa para o item que ficou ali.
        launch { bus.scrolls.collectLatest { delay(120); hover(bus.pointer.value) } }
        // Cursor encostado na borda com o dedo segurando: a tela anda sozinha.
        launch {
            bus.pointer.map(PointerMath::edge).distinctUntilChanged().collectLatest { edge ->
                if (edge == null) return@collectLatest
                delay(PointerMath.EDGE_WAIT_MS)
                val start = SystemClock.uptimeMillis(); var last = start
                while (true) {
                    delay(16)
                    val now = SystemClock.uptimeMillis()
                    val step = PointerMath.edgeSpeed(now - start) * (now - last) / 1000f; last = now
                    used(); scroll(bus.pointer.value, -edge.first * step, -edge.second * step)
                }
            }
        }
    }

    /** Conta como uso do controle, e fecha o descanso de tela. */
    private fun used() {
        InputClock.lastKeyMs = SystemClock.uptimeMillis()
        val saver = com.ultratv.tv.nativeapp.ui.saver.SaverKeys.shared
        if (saver.handle(android.view.KeyEvent.KEYCODE_BACK, true, 0)) saver.handle(android.view.KeyEvent.KEYCODE_BACK, false, 0)
    }

    private fun tap(x: Float, y: Float) {
        if (root.width == 0 || root.height == 0) return
        val t = SystemClock.uptimeMillis()
        fun send(action: Int, at: Long) {
            val e = MotionEvent.obtain(t, at, action, x * (root.width - 1), y * (root.height - 1), 0)
            e.source = InputDevice.SOURCE_TOUCHSCREEN
            root.dispatchTouchEvent(e); e.recycle()
        }
        send(MotionEvent.ACTION_DOWN, t)
        root.postDelayed({ send(MotionEvent.ACTION_UP, SystemClock.uptimeMillis()) }, 40)
    }

    private fun hover(p: RemotePointer) {
        CursorTrail.shared.showing = p.shown
        if (!p.shown && !hovering) return
        hovering = p.shown
        mouse(if (p.shown) MotionEvent.ACTION_HOVER_MOVE else MotionEvent.ACTION_HOVER_EXIT, p.x, p.y)
    }

    /** Como a roda de um mouse. Perto da borda, vale o que está um pouco para dentro (o menu lateral não rola). */
    private fun scroll(p: RemotePointer, dx: Float, dy: Float) {
        CursorTrail.shared.onScroll(SystemClock.uptimeMillis())
        val unit = 64 * root.resources.displayMetrics.density
        mouse(MotionEvent.ACTION_SCROLL, p.x.coerceIn(0.12f, 0.9f), p.y.coerceIn(0.1f, 0.9f), -dx * root.width / unit, dy * root.width / unit)
    }

    private fun mouse(action: Int, x: Float, y: Float, h: Float = 0f, v: Float = 0f) {
        if (root.width == 0 || root.height == 0) return
        val t = SystemClock.uptimeMillis()
        val prop = MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_MOUSE }
        val at = MotionEvent.PointerCoords().apply {
            this.x = x * (root.width - 1); this.y = y * (root.height - 1)
            setAxisValue(MotionEvent.AXIS_HSCROLL, h); setAxisValue(MotionEvent.AXIS_VSCROLL, v)
        }
        val e = MotionEvent.obtain(t, t, action, 1, arrayOf(prop), arrayOf(at), 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0)
        root.dispatchGenericMotionEvent(e); e.recycle()
    }
}
