package com.ultratv.tv.nativeapp.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ultratv.tv.nativeapp.data.remote.RemoteBus
import com.ultratv.tv.nativeapp.ui.design.Ux
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

private const val IDLE_MS = 5_000L

/** Cursor movido pelo celular, por cima de tudo. Some depois de 5 s parado. Só a camada dele anda: a tela de baixo não é redesenhada. */
@Composable
fun RemoteCursor(bus: RemoteBus) {
    val pointer = bus.pointer.collectAsState()
    var area by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(bus) { bus.pointer.collectLatest { if (it.shown) { delay(IDLE_MS); bus.hidePointer() } } }
    val shown by remember { androidx.compose.runtime.derivedStateOf { pointer.value.shown } }
    val fade = animateFloatAsState(if (shown) 1f else 0f, label = "cursor")
    Box(Modifier.fillMaxSize().onSizeChanged { area = it }) {
        Canvas(
            Modifier.align(AbsoluteAlignment.TopLeft).size(26.dp).graphicsLayer {
                translationX = pointer.value.x * area.width - size.width / 2
                translationY = pointer.value.y * area.height - size.height / 2
                alpha = fade.value
            },
        ) {
            val r = size.minDimension / 2
            drawCircle(Color.Black.copy(alpha = 0.45f), r)
            drawCircle(Ux.Accent.copy(alpha = 0.55f), r * 0.78f)
            drawCircle(Color.White, r * 0.78f, style = Stroke(r * 0.18f))
            drawCircle(Color.White, r * 0.16f)
        }
    }
}
