package com.ultratv.tv.nativeapp.ui.design

import android.view.View
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.ultratv.tv.nativeapp.ui.common.design
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Movimento da interface na TV : contorno do foco que desliza ([FocusGlide]), capa que vira tela ([PosterZoom]) e entrada dos
 * textos da ficha ([riseIn]). Tudo é desenhado numa camada por cima ou só mexe em camadas já desenhadas : nenhuma tela é
 * montada de novo por quadro, então serve também para um Firestick. Só não roda com as animações desligadas nos Ajustes ou no
 * aparelho ([Animations.motion]).
 */
object MotionMath {
    /** Avanço máximo por quadro. Uma travada (tela nova sendo montada) atrasa a animação em vez de fazê-la pular para o fim. */
    const val MAX_STEP_MS = 34f

    /** Contorno, zoom e rolagem andam juntos : a fileira desliza e o contorno parece parado. */
    const val SLIDE_MS = 280
    /** O item que perde o foco volta ao tamanho dele. */
    const val SHRINK_MS = 220
    /** A tela nova clareia a partir do fundo. */
    const val SCREEN_MS = 180
    const val SHEEN_DELAY_MS = 130L
    const val SHEEN_MS = 560
    const val OPEN_MS = 470
    const val CLOSE_MS = 360
    /** Além desta parte da largura da tela o contorno aparece no lugar novo, sem atravessar a tela. */
    const val REACH = 0.62f

    /** Sai rápido e pousa devagar, sem passar do ponto. */
    val Slide: Easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    val Out: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val InOut: Easing = CubicBezierEasing(0.7f, 0f, 0.2f, 1f)

    fun step(dtNanos: Long): Float = min(max(dtNanos, 0L) / 1_000_000f, MAX_STEP_MS)

    /** Parte [from]..[to] de um avanço geral, de 0 a 1. */
    fun part(p: Float, from: Float, to: Float): Float = ((p - from) / (to - from)).coerceIn(0f, 1f)

    fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k
    fun lerp(a: Rect, b: Rect, k: Float) = Rect(lerp(a.left, b.left, k), lerp(a.top, b.top, k), lerp(a.right, b.right, k), lerp(a.bottom, b.bottom, k))

    /** Retângulo do contorno : o do item, já com o zoom dele e a folga em volta. */
    fun ring(item: Rect, scale: Float, outset: Float): Rect {
        val dx = item.width * (scale - 1f) / 2f + outset * scale
        val dy = item.height * (scale - 1f) / 2f + outset * scale
        return Rect(item.left - dx, item.top - dy, item.right + dx, item.bottom + dy)
    }

    fun near(a: Rect, b: Rect, screenWidth: Float): Boolean =
        screenWidth <= 0f || hypot(a.center.x - b.center.x, a.center.y - b.center.y) <= screenWidth * REACH
}

/** Conta o tempo de uma animação quadro a quadro, de 0 a 1 ; respeita a escala de animação do aparelho. */
internal suspend fun runMotion(ms: Int, onStep: (Float) -> Unit) {
    val scale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
    if (scale <= 0f || ms <= 0) { onStep(1f); return }
    var p = 0f
    var last = withFrameNanos { it }
    while (p < 1f) withFrameNanos { now ->
        p = min(1f, p + MotionMath.step(now - last) / (ms * scale)); last = now
        onStep(p)
    }
}

/** Contorno de um item em foco. [outset] : folga entre o item e o contorno ; [sheen] : reflexo de luz que passa uma vez (capas). */
@Immutable
data class RingSpec(val shape: Shape, val width: Dp, val outset: Dp = 0.dp, val scale: Float = 1f, val sheen: Boolean = false)

/**
 * O contorno verde do foco, um só para a janela inteira. O item em foco diz onde está ([place]) a cada mudança de posição ;
 * quando o foco troca de item, o contorno parte de onde estava e chega ao novo, mesmo com a lista rolando no meio.
 */
@Stable
class FocusGlide internal constructor(private val scope: CoroutineScope, internal val view: View?) {
    internal var host: LayoutCoordinates? = null
    /** Algo cobre o app inteiro (descanso de tela): o contorno, que fica por cima de tudo, espera. */
    var hidden by mutableStateOf(false)
    private var owner: Any? = null
    internal var spec by mutableStateOf<RingSpec?>(null)
        private set
    private var live by mutableStateOf(Rect.Zero)
    /** Distância inicial de cada lado até o item novo ; vai a zero durante o deslize. */
    private var delta by mutableStateOf(Rect.Zero)
    private var t by mutableFloatStateOf(1f)
    internal var shine by mutableFloatStateOf(1f)
        private set
    private var outsetPx = 0f
    private var from: Rect? = null
    private var waiting = false
    private var job: Job? = null

    /** Zoom do item em foco : cresce junto com a chegada do contorno. */
    val grow: Float get() = MotionMath.Slide.transform(t)

    /** Onde o contorno está agora, no sistema da camada. */
    fun visual(): Rect {
        val k = 1f - MotionMath.Slide.transform(t)
        val l = live; val d = delta
        return if (k == 0f) l else Rect(l.left + d.left * k, l.top + d.top * k, l.right + d.right * k, l.bottom + d.bottom * k)
    }

    /** Capa em foco, sem a folga do contorno ; null se o foco não está numa capa. */
    internal fun posterRect(): Rect? = if (owner != null && spec?.sheen == true) live.deflate(outsetPx) else null

    internal fun enter(key: Any, s: RingSpec, outset: Float) {
        from = if (spec != null) visual() else null
        owner = key; spec = s; outsetPx = outset; waiting = true
    }

    internal fun update(key: Any, s: RingSpec, outset: Float) { if (owner === key) { if (spec != s) spec = s; outsetPx = outset } }

    /** O item saiu de foco. O próximo costuma chegar no mesmo instante : o contorno espera dois quadros antes de sumir. */
    internal fun leave(key: Any) {
        if (owner !== key) return
        owner = null
        scope.launch { withFrameNanos { }; withFrameNanos { }; if (owner == null) spec = null }
    }

    internal fun place(key: Any, c: LayoutCoordinates) {
        if (owner !== key || !c.isAttached) return
        val h = host?.takeIf { it.isAttached } ?: return
        val a = h.localPositionOf(c, Offset.Zero)
        val b = h.localPositionOf(c, Offset(c.size.width.toFloat(), c.size.height.toFloat()))
        val r = MotionMath.ring(Rect(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y)), spec?.scale ?: 1f, outsetPx)
        if (waiting) { waiting = false; start(r, h.size.width.toFloat()) }
        live = r
    }

    private fun start(to: Rect, screenWidth: Float) {
        job?.cancel()
        val f = from?.takeIf { MotionMath.near(it, to, screenWidth) }
        from = null; shine = 1f
        delta = if (f != null) Rect(f.left - to.left, f.top - to.top, f.right - to.right, f.bottom - to.bottom) else Rect.Zero
        t = 0f   // longe demais, o contorno já nasce no lugar (delta zero), mas o item cresce do mesmo jeito
        val glint = spec?.sheen == true
        job = scope.launch {
            launch { runMotion(MotionMath.SLIDE_MS) { t = it } }
            // Com a seta apertada o foco segue adiante antes disto : o reflexo só passa onde ele para.
            if (glint) { delay(MotionMath.SHEEN_DELAY_MS); runMotion(MotionMath.SHEEN_MS) { shine = it } }
        }
    }
}

/** null fora da TV, com as animações desligadas ou numa janela à parte : cada item desenha então o próprio contorno. */
val LocalFocusGlide = staticCompositionLocalOf<FocusGlide?> { null }
val LocalPosterZoom = staticCompositionLocalOf<PosterZoom?> { null }

/** O contorno deslizante que serve a este ponto da tela (a mesma janela), ou null. */
@Composable
internal fun glideHere(): FocusGlide? = LocalFocusGlide.current?.takeIf { it.view == null || it.view === LocalView.current }

/**
 * Zoom de um item, lido só na camada dele : cresce junto com o contorno e, ao perder o foco, encolhe aos poucos em vez de saltar
 * para o tamanho normal. Parte sempre do tamanho em que o item está, mesmo com a seta apertada.
 */
@Composable
internal fun rememberFocusZoom(focused: Boolean, full: Float, glide: FocusGlide?): () -> Float {
    val now = remember { floatArrayOf(1f) }
    val from = remember(focused) { now[0] }
    val back = remember(focused) { mutableFloatStateOf(0f) }
    val moving = LocalAnimations.current.motion && !com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    if (!focused && moving && from > 1f) LaunchedEffect(Unit) { runMotion(MotionMath.SHRINK_MS) { back.floatValue = it } }
    return {
        val s = when {
            focused -> if (glide != null) MotionMath.lerp(from, full, glide.grow) else full
            moving && from > 1f -> MotionMath.lerp(from, 1f, MotionMath.Slide.transform(back.floatValue))
            else -> 1f
        }
        now[0] = s
        s
    }
}

/** Uma tela que abre clareia a partir do fundo, por cima do que já está desenhado : nada é medido nem montado de novo. */
@Composable
internal fun Modifier.screenAppear(): Modifier {
    if (!LocalAnimations.current.motion || com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) return this
    val p = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { runMotion(MotionMath.SCREEN_MS) { p.floatValue = it } }
    val bg = Ux.Bg
    return drawWithContent {
        drawContent()
        val a = 1f - MotionMath.Out.transform(p.floatValue)
        if (a > 0f) drawRect(bg, alpha = a)
    }
}

/** A pôr só enquanto o item está em foco ; a posição vem de [Modifier.glideTarget]. */
@Composable
internal fun GlideTo(glide: FocusGlide, key: Any, spec: RingSpec) {
    val outset = with(LocalDensity.current) { spec.outset.toPx() }
    DisposableEffect(glide, key) { glide.enter(key, spec, outset); onDispose { glide.leave(key) } }
    SideEffect { glide.update(key, spec, outset) }
}

internal fun Modifier.glideTarget(glide: FocusGlide, key: Any, onPlaced: (LayoutCoordinates) -> Unit = {}): Modifier = onGloballyPositioned { onPlaced(it); glide.place(key, it) }

/** Envolve o app : guarda o contorno e a capa em movimento, desenhados por cima de tudo. */
@Composable
fun MotionHost(on: Boolean = LocalAnimations.current.motion && !com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val glide = remember(view) { FocusGlide(scope, view) }
    val zoom = remember(view) { PosterZoom(scope) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { glide.host = it; zoom.host = it }) {
        CompositionLocalProvider(LocalFocusGlide provides if (on) glide else null, LocalPosterZoom provides if (on) zoom else null) { content() }
        if (on) {
            FocusGlideLayer(glide)
            PosterZoomLayer(zoom, glide)
        }
    }
}

@Composable
private fun FocusGlideLayer(glide: FocusGlide) {
    if (glide.hidden) return
    val spec = glide.spec ?: return
    val color = Ux.Accent
    Box(
        Modifier
            // Margem em volta para o brilho ; só este retângulo é redesenhado a cada quadro.
            .layout { m, c ->
                val r = glide.visual(); val pad = GLOW.design.roundToPx()
                val w = (r.width.roundToInt() + 2 * pad).coerceAtLeast(0); val h = (r.height.roundToInt() + 2 * pad).coerceAtLeast(0)
                val p = m.measure(Constraints.fixed(w, h))
                layout(c.maxWidth, c.maxHeight) { val q = glide.visual(); p.placeWithLayer(q.left.roundToInt() - pad, q.top.roundToInt() - pad) { clip = true } }
            }
            .testTag("focus-glide")
            .drawBehind { drawRing(spec, color, GLOW.design.roundToPx().toFloat(), glide.shine) },
    )
}

private const val GLOW = 18

private fun DrawScope.drawRing(spec: RingSpec, color: Color, pad: Float, shine: Float) {
    val box = Size(size.width - 2 * pad, size.height - 2 * pad)
    if (box.width <= 0f || box.height <= 0f) return
    val w = spec.width.toPx()
    val o = spec.outset.toPx() * spec.scale
    when (val outline = spec.shape.createOutline(Size(box.width - 2 * o, box.height - 2 * o), layoutDirection, this)) {
        is Outline.Rounded -> {
            val corner = outline.roundRect.topLeftCornerRadius.x * spec.scale + o
            if (spec.sheen && shine > 0f && shine < 1f) drawSheen(Offset(pad + o, pad + o), Size(box.width - 2 * o, box.height - 2 * o), corner - o, shine)
            // Traços largos e fracos, só para fora do contorno, fazem o brilho sem desfoque.
            for ((k, a) in GLOWS) { val e = w * k; stroke(color.copy(alpha = a), Offset(pad, pad), box, corner, e, w - e / 2f) }
            stroke(color, Offset(pad, pad), box, corner, w, w / 2f)
        }
        is Outline.Rectangle -> drawRect(color, Offset(pad + w / 2f, pad + w / 2f), Size(box.width - w, box.height - w), style = Stroke(w))
        else -> drawOutline(outline, color, style = Stroke(w))
    }
}

private val GLOWS = listOf(3.9f to 0.035f, 3.3f to 0.05f, 2.7f to 0.07f, 2.1f to 0.1f, 1.6f to 0.13f)

private fun DrawScope.stroke(color: Color, at: Offset, box: Size, corner: Float, width: Float, inset: Float) =
    drawRoundRect(color, Offset(at.x + inset, at.y + inset), Size(box.width - 2 * inset, box.height - 2 * inset), CornerRadius(max(0f, corner - inset)), style = Stroke(width))

/** Faixa de luz inclinada que atravessa a capa uma vez. */
private fun DrawScope.drawSheen(at: Offset, box: Size, corner: Float, p: Float) {
    val band = box.width * 0.55f
    val x = at.x - band + (box.width + 2 * band) * MotionMath.Out.transform(p)
    drawRoundRect(
        Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color.Transparent), Offset(x - band / 2f, at.y), Offset(x + band / 2f, at.y + band * 0.45f)),
        at, box, CornerRadius(max(0f, corner)),
    )
}

/**
 * Capa que vira tela. No OK, a capa cresce do lugar dela até encher a tela e se dissolve na ficha, que se monta por trás ; no
 * Voltar, encolhe para o lugar de onde saiu. Não depende da navegação para terminar : se a ficha não abrir, ela só se dissolve.
 */
@Stable
class PosterZoom internal constructor(private val scope: CoroutineScope) {
    internal class Shot(val url: String, val rect: Rect, val decode: DpSize?, val corner: Dp)
    private class Opened(val detail: String, val origin: String?, val shot: Shot)

    internal var host: LayoutCoordinates? = null
    internal var shot by mutableStateOf<Shot?>(null)
        private set
    internal var closing by mutableStateOf(false)
        private set
    internal var p by mutableFloatStateOf(0f)
        private set
    private var fresh: Shot? = null
    private var freshAt = 0L
    private var current: String? = null
    private val opened = ArrayDeque<Opened>()
    private var job: Job? = null

    /** OK numa capa que abre uma ficha. */
    fun open(c: LayoutCoordinates?, url: String?, decode: DpSize? = null, corner: Dp = Radius.ROW.design) {
        val h = host?.takeIf { it.isAttached } ?: return
        if (url.isNullOrBlank() || c == null || !c.isAttached) return
        val a = h.localPositionOf(c, Offset.Zero); val b = h.localPositionOf(c, Offset(c.size.width.toFloat(), c.size.height.toFloat()))
        val s = Shot(url, Rect(a.x, a.y, b.x, b.y), decode, corner)
        fresh = s; freshAt = System.nanoTime()
        play(s, back = false)
    }

    /**
     * Troca de tela. [entry] : identificador da tela que apareceu ; [detail] : ela é uma ficha de filme ou de série. A volta
     * só encolhe a capa quando se cai na mesma tela de onde ela saiu.
     */
    fun onScreen(entry: String?, detail: Boolean) {
        val before = current
        current = entry
        if (entry == null || entry == before) return
        val f = fresh
        fresh = null
        val last = opened.lastOrNull()
        if (detail && f != null && System.nanoTime() - freshAt < FRESH_NS) {
            opened.addLast(Opened(entry, before, f)); if (opened.size > KEEP) opened.removeFirst()
        } else if (last != null && last.detail == before && last.origin == entry) {
            opened.removeLast(); play(last.shot, back = true)
        } else while (opened.isNotEmpty() && opened.last().origin == entry) opened.removeLast()
    }

    private fun play(s: Shot, back: Boolean) {
        job?.cancel()
        p = 0f; closing = back; shot = s
        job = scope.launch {
            // No Voltar o primeiro quadro já cobre a tela : a lista é montada por trás dele.
            runMotion(if (back) MotionMath.CLOSE_MS else MotionMath.OPEN_MS) { p = it }
            shot = null
        }
    }

    /** Janela da capa neste instante. */
    internal fun window(s: Shot, full: Rect, landing: Rect?): Rect =
        if (closing) MotionMath.lerp(full, landing ?: s.rect, MotionMath.InOut.transform(MotionMath.part(p, 0f, 0.92f)))
        else MotionMath.lerp(s.rect, full, MotionMath.InOut.transform(MotionMath.part(p, 0f, 0.74f)))

    /** Fundo escuro em volta da capa. */
    internal val scrim: Float get() = if (closing) 1f - MotionMath.part(p, 0f, 0.55f) else MotionMath.part(p, 0f, 0.14f)
    internal val poster: Float get() = if (closing) MotionMath.part(p, 0.06f, 0.42f) else 1f
    internal val layer: Float get() = if (closing) 1f - MotionMath.part(p, 0.9f, 1f) else 1f - MotionMath.part(p, 0.64f, 1f)

    private companion object { const val FRESH_NS = 2_000_000_000L; const val KEEP = 8 }
}

@Composable
private fun PosterZoomLayer(z: PosterZoom, glide: FocusGlide) {
    val s = z.shot ?: return
    val bg = Ux.Bg
    val corner = with(LocalDensity.current) { s.corner.toPx() }
    Box(
        Modifier.fillMaxSize().testTag("poster-zoom")
            .graphicsLayer { alpha = z.layer; compositingStrategy = CompositingStrategy.ModulateAlpha }
            .drawBehind { val a = z.scrim; if (a > 0f) drawRect(bg, alpha = a) },
    ) {
        Box(
            Modifier
                .layout { m, c ->
                    val r = z.window(s, Rect(0f, 0f, c.maxWidth.toFloat(), c.maxHeight.toFloat()), if (z.closing) glide.posterRect() else null)
                    val p = m.measure(Constraints.fixed(r.width.roundToInt().coerceAtLeast(1), r.height.roundToInt().coerceAtLeast(1)))
                    layout(c.maxWidth, c.maxHeight) { p.place(r.left.roundToInt(), r.top.roundToInt()) }
                }
                .graphicsLayer {
                    val k = if (z.closing) z.p else 1f - z.p
                    shape = RoundedCornerShape(corner * k.coerceIn(0f, 1f)); clip = true
                }
                .drawBehind { drawRect(bg) },
        ) {
            SlotImage(s.url, "", Modifier.fillMaxSize().graphicsLayer { alpha = z.poster }, RectangleShape, SlotFit.Crop, Color.Transparent, decodeSize = s.decode, alignment = FACES)
        }
    }
}

/** Entrada da ficha : os textos sobem e aparecem uma vez ; voltar do player não repete. */
@Composable
fun Modifier.riseIn(): Modifier {
    if (!LocalAnimations.current.motion || com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) return this
    var played by rememberSaveable { mutableStateOf(false) }
    val p = remember { mutableFloatStateOf(if (played) 1f else 0f) }
    LaunchedEffect(Unit) {
        // O começo fica vazio : é o tempo de a capa terminar de crescer.
        if (!played) { played = true; runMotion(560) { p.floatValue = MotionMath.part(it, 0.25f, 1f) } }
        p.floatValue = 1f
    }
    return graphicsLayer {
        val e = MotionMath.Out.transform(p.floatValue)
        alpha = e; translationY = (1f - e) * 34.design.toPx(); compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}
