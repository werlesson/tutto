package com.ultratv.tv.nativeapp.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.BiasAbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ultratv.tv.nativeapp.data.remote.PointerMath
import com.ultratv.tv.nativeapp.data.remote.RemoteAction
import com.ultratv.tv.nativeapp.data.remote.RemoteBus
import com.ultratv.tv.nativeapp.ui.design.Ux
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val IDLE_MS = 5_000L

/**
 * Cursor movido pelo celular: uma seta clara, com a ponta no lugar exato do clique, verde enquanto o dedo segura. O clique abre um
 * anel. Na borda, uma divisa mostra para onde a tela anda. Só a camada dele se move: a tela de baixo não é redesenhada.
 */
@Composable
fun RemoteCursor(bus: RemoteBus) {
    var area by remember { mutableStateOf(IntSize.Zero) }
    val at = remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    val shown by produceState(false, bus) { bus.pointer.map { it.shown }.distinctUntilChanged().collect { value = it } }
    val held by produceState(false, bus) { bus.pointer.map { it.shown && it.held }.distinctUntilChanged().collect { value = it } }
    val edge by produceState<Pair<Int, Int>?>(null, bus) {
        bus.pointer.map(PointerMath::edge).distinctUntilChanged().collectLatest { if (it != null) delay(PointerMath.EDGE_WAIT_MS); value = it }
    }
    // Some depois de um tempo parado, menos com o dedo segurando.
    LaunchedEffect(bus) { bus.pointer.collectLatest { if (it.shown && !it.held) { delay(IDLE_MS); bus.hidePointer() } } }
    // A cada quadro, anda boa parte do que falta até a última posição recebida.
    LaunchedEffect(shown) {
        if (!shown) return@LaunchedEffect
        at.value = bus.pointer.value.let { Offset(it.x, it.y) }
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val p = bus.pointer.value; val from = at.value
            val gap = Offset(p.x - from.x, p.y - from.y)
            val k = PointerMath.glide((now - last) / 1_000_000f, gap.getDistance()); last = now
            if (gap != Offset.Zero) at.value = if (gap.getDistance() < 0.0004f) Offset(p.x, p.y) else from + gap * k
        }
    }
    val ripple = remember { Animatable(1f) }
    LaunchedEffect(bus) {
        bus.actions.map { it is RemoteAction.Tap }.collectLatest { if (it) { ripple.snapTo(0f); ripple.animateTo(1f, tween(380, easing = LinearOutSlowInEasing)) } }
    }
    val fade = animateFloatAsState(if (shown) 1f else 0f, tween(180), label = "cursor")
    val grip = animateFloatAsState(if (held) 1f else 0f, tween(120), label = "cursor-dedo")
    val arrow = remember { Path().apply { moveTo(0f, 0f); lineTo(0.30f, 0.92f); lineTo(0.48f, 0.52f); lineTo(0.88f, 0.34f); close() } }
    Box(Modifier.fillMaxSize().onSizeChanged { area = it }) {
        edge?.let { EdgeHint(it, at.value) }
        // Anel do clique, centrado na ponta da seta.
        Canvas(
            Modifier.align(AbsoluteAlignment.TopLeft).size(64.dp).graphicsLayer {
                translationX = at.value.x * area.width - size.width / 2
                translationY = at.value.y * area.height - size.height / 2
                alpha = (1f - ripple.value) * fade.value
                val s = 0.25f + 0.75f * ripple.value; scaleX = s; scaleY = s
            },
        ) { drawCircle(Ux.Accent, size.minDimension / 2 - 3.dp.toPx(), style = Stroke(3.dp.toPx())) }
        Canvas(
            // A folga em volta deixa caber o contorno ; a ponta fica em (6, 6).
            Modifier.align(AbsoluteAlignment.TopLeft).size(38.dp).graphicsLayer {
                val tip = 6.dp.toPx()
                translationX = at.value.x * area.width - tip
                translationY = at.value.y * area.height - tip
                alpha = fade.value
                transformOrigin = TransformOrigin(tip / size.width, tip / size.height)
                // Afunda um pouco no clique.
                val s = 1f - 0.16f * (1f - ripple.value) ; scaleX = s; scaleY = s
            },
        ) {
            val tip = 6.dp.toPx(); val k = 28.dp.toPx()
            val shape = Path().apply { addPath(arrow); transform(androidx.compose.ui.graphics.Matrix().apply { translate(tip, tip); scale(k, k) }) }
            fun edgeStroke(w: Float) = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(shape, Ux.OnAccent.copy(alpha = 0.28f), style = edgeStroke(9.dp.toPx()))
            drawPath(shape, Ux.OnAccent, style = edgeStroke(5.dp.toPx()))
            val fill = androidx.compose.ui.graphics.lerp(Ux.White, Ux.Accent, grip.value)
            drawPath(shape, fill, style = edgeStroke(1.5.dp.toPx()))
            drawPath(shape, fill)
        }
    }
}

/** Divisa na borda, junto do cursor, para onde a tela está andando. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.EdgeHint(edge: Pair<Int, Int>, at: Offset) {
    // Na quina, o sentido de cima para baixo manda.
    val x = if (edge.second != 0) 0 else edge.first; val y = edge.second
    Canvas(Modifier.align(BiasAbsoluteAlignment(if (x != 0) x.toFloat() else at.x * 2 - 1, if (y != 0) y.toFloat() else at.y * 2 - 1)).padding(14.dp).size(44.dp)) {
        drawCircle(Ux.OnAccent.copy(alpha = 0.72f))
        rotate(if (y > 0) 0f else if (y < 0) 180f else if (x > 0) 270f else 90f) {
            val c = center; val w = size.width * 0.17f
            val v = Path().apply { moveTo(c.x - w, c.y - w / 2); lineTo(c.x, c.y + w / 2); lineTo(c.x + w, c.y - w / 2) }
            drawPath(v, Ux.Accent, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
