package com.ultratv.tv.nativeapp.ui.player.zap

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.MotionMath
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.runMotion
import com.ultratv.tv.nativeapp.ui.design.spx
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Medidas da cortina, sem desenho : ver [ZapCurtain]. */
object CurtainMath {
    const val CLOSE_MS = 180
    const val SETTLE_MS = 220
    const val WAKE_MS = 110
    const val OPEN_MS = 440
    /** Parte da largura ocupada pela linha enquanto o canal carrega. */
    const val REST = 0.09f
    /** O canal trocou mas nada começou a carregar neste prazo : a cortina abre assim mesmo. */
    const val WAIT_MS = 1_800L

    /** Altura da fresta por onde se vê a imagem. */
    fun slit(height: Float, open: Float): Float = height * open.coerceIn(0f, 1f)

    /** Barra [i] do símbolo em movimento, de 0,28 a 1 da altura dela ; [t] dá uma volta inteira em 1. */
    fun bar(i: Int, t: Float): Float = 0.28f + 0.72f * abs(sin((t * (2 + i % 3) + i * 0.23f) * PI.toFloat()))
}

/**
 * Troca de canal. A imagem se fecha numa linha de luz, as barras do símbolo pulsam com o nome do canal enquanto ele carrega, e
 * a linha se abre na imagem nova. São só faixas pretas por cima do vídeo : ele não é tocado, e a troca não espera por elas.
 * [zapKey] muda no instante do pedido ; [loading], quando o fluxo novo está sendo aberto.
 */
@Composable
fun ZapCurtain(zapKey: Any?, loading: Boolean, name: String, detail: String?, modifier: Modifier = Modifier) {
    val loadingNow by rememberUpdatedState(loading)
    var waiting by remember { mutableStateOf(false) }
    val seen = remember { arrayOf(zapKey) }
    LaunchedEffect(zapKey) {
        if (seen[0] == zapKey) return@LaunchedEffect
        seen[0] = zapKey; waiting = true
        withTimeoutOrNull(CurtainMath.WAIT_MS) { snapshotFlow { loadingNow }.first { it } }
        waiting = false
    }
    val closed = loading || waiting
    val open = remember { mutableFloatStateOf(if (loading) 0f else 1f) }
    val line = remember { mutableFloatStateOf(if (loading) CurtainMath.REST else 0f) }
    val glow = remember { mutableFloatStateOf(if (loading) 1f else 0f) }
    val info = remember { mutableFloatStateOf(if (loading) 1f else 0f) }
    LaunchedEffect(closed) {
        val o = open.floatValue; val l = line.floatValue; val i = info.floatValue
        if (closed) {
            if (o > 0f) {
                glow.floatValue = 1f
                runMotion(CurtainMath.CLOSE_MS) { p -> open.floatValue = o * (1f - p * p); line.floatValue = MotionMath.lerp(l, 1f, MotionMath.Out.transform(p)) }
            }
            val from = line.floatValue
            if (from != CurtainMath.REST || i < 1f) runMotion(CurtainMath.SETTLE_MS) { p ->
                line.floatValue = MotionMath.lerp(from, CurtainMath.REST, MotionMath.InOut.transform(p)); info.floatValue = MotionMath.lerp(i, 1f, p)
            }
        } else if (o < 1f) {
            runMotion(CurtainMath.WAKE_MS) { p -> line.floatValue = MotionMath.lerp(l, 1f, MotionMath.Out.transform(p)); info.floatValue = i * (1f - p) }
            runMotion(CurtainMath.OPEN_MS) { p -> open.floatValue = MotionMath.lerp(o, 1f, MotionMath.Out.transform(p)); glow.floatValue = 1f - p }
            line.floatValue = 0f
        }
    }
    val showing by remember { derivedStateOf { open.floatValue < 1f } }
    if (!showing) return
    val dark = Ux.Bg
    val green = Ux.Accent
    Box(modifier.fillMaxSize().testTag("zap-curtain").drawBehind { curtain(dark, green, open.floatValue, line.floatValue, glow.floatValue) }, contentAlignment = Alignment.Center) {
        val talk by remember { derivedStateOf { info.floatValue > 0f } }
        // As barras ficam em cima da linha, que está no meio da tela ; o nome, embaixo dela.
        if (talk) Column(
            Modifier.fillMaxSize().graphicsLayer { alpha = info.floatValue; compositingStrategy = CompositingStrategy.ModulateAlpha },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.design),
        ) {
            Box(Modifier.weight(1f).padding(bottom = 6.design), contentAlignment = Alignment.BottomCenter) { Bars(green, Modifier.width(140.design).height(96.design)) }
            Column(Modifier.weight(1f).padding(top = 28.design), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.design)) {
            Text(name, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, lineHeight = Txt.line(Txt.TITLE).spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 1200.design))
            if (!detail.isNullOrBlank()) Text(detail, color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 1)
            }
        }
    }
}

private fun DrawScope.curtain(dark: Color, green: Color, open: Float, line: Float, glow: Float) {
    val slit = CurtainMath.slit(size.height, open)
    val lid = (size.height - slit) / 2f
    if (lid > 0f) {
        drawRect(dark, Offset.Zero, Size(size.width, lid + 1f))
        drawRect(dark, Offset(0f, size.height - lid - 1f), Size(size.width, lid + 1f))
    }
    if (glow <= 0f || line <= 0f) return
    val w = size.width * line
    val x = (size.width - w) / 2f
    val h = 6.design.toPx()
    val halo = 150.design.toPx()
    val core = Brush.horizontalGradient(listOf(Color.Transparent, green, Color.White, green, Color.Transparent), x, x + w)
    // Com a fresta aberta, a luz acompanha as duas bordas dela.
    for (y in if (slit < h) floatArrayOf(size.height / 2f) else floatArrayOf(lid, size.height - lid)) {
        // Brilho em volta da linha : um círculo suave achatado até a altura do halo.
        val c = Offset(size.width / 2f, y)
        withTransform({ scale(w / halo, 1f, c) }) {
            drawCircle(Brush.radialGradient(0f to green.copy(alpha = 0.5f), 0.4f to green.copy(alpha = 0.2f), 1f to Color.Transparent, center = c, radius = halo / 2f), halo / 2f, c, alpha = glow)
        }
        drawRect(core, Offset(x, y - h / 2f), Size(w, h), alpha = glow)
    }
}

/** As barras do símbolo, com uma clara, subindo e descendo. */
@Composable
private fun Bars(green: Color, modifier: Modifier) {
    val t by rememberInfiniteTransition(label = "barras").animateFloat(0f, 1f, infiniteRepeatable(tween(1_700, easing = LinearEasing), RepeatMode.Restart), label = "volta")
    Canvas(modifier) {
        val gap = size.width * 0.07f
        val w = (size.width - gap * 4) / 5f
        repeat(5) { i ->
            val h = size.height * CurtainMath.bar(i, t)
            drawRoundRect(if (i == 3) Color.White else green, Offset(i * (w + gap), size.height - h), Size(w, h), CornerRadius(w * 0.18f))
        }
    }
}
