package com.ultratv.tv.nativeapp.ui.design

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Rolagem que acompanha o foco. A do Compose não deixa escolher o tempo (ignora `scrollAnimationSpec`) e faz quase todo o caminho
 * nos primeiros 100 ms : parece um salto. Aqui [base] continua dizendo para onde ir, e a lista vai até lá com a mesma curva e a
 * mesma duração do contorno do foco. Para o Compose a distância é sempre zero : só esta rolagem mexe na lista.
 */
@OptIn(ExperimentalFoundationApi::class)
private class SmoothSpec(private val state: ScrollableState, private val scope: CoroutineScope, private val base: BringIntoViewSpec) : BringIntoViewSpec {
    private var job: Job? = null
    /** O que falta do caminho em curso. */
    private var left = 0f

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        go(base.calculateScrollDistance(offset, size, containerSize))
        return 0f
    }

    private fun go(d: Float) {
        val running = job?.isActive == true
        // O mesmo pedido chega várias vezes ; só um destino novo recomeça o movimento, de onde a lista está.
        if (running && abs(d - left) < SAME_PX) return
        if (running) job?.cancel()
        left = d
        if (abs(d) < 0.5f) return
        job = scope.launch {
            state.scroll {
                var done = 0f
                runMotion(MotionMath.SLIDE_MS) { p ->
                    val want = d * MotionMath.Slide.transform(p)
                    scrollBy(want - done)
                    done = want; left = d - want
                }
            }
        }
    }

    private companion object { const val SAME_PX = 2f }
}

/** [base] com a rolagem suave em [state]. No toque, com as animações desligadas ou numa fileira da direita para a esquerda, a própria [base]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun smoothScroll(state: ScrollableState, base: BringIntoViewSpec = LocalBringIntoViewSpec.current, horizontal: Boolean = false): BringIntoViewSpec {
    val scope = rememberCoroutineScope()
    val on = LocalAnimations.current.motion && !LocalTouch.current && !(horizontal && LocalLayoutDirection.current == LayoutDirection.Rtl)
    return remember(state, scope, base, on) { if (on) SmoothSpec(state, scope, base) else base }
}

/** Fileira de cartões que desliza junto com o foco. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GlideRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: LazyListScope.() -> Unit,
) {
    val state = rememberLazyListState()
    CompositionLocalProvider(LocalBringIntoViewSpec provides smoothScroll(state, horizontal = true)) {
        LazyRow(modifier, state, contentPadding, horizontalArrangement = horizontalArrangement, content = content)
    }
}
