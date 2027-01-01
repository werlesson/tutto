package com.ultratv.tv.nativeapp.ui.player.osd

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.locale
import com.ultratv.tv.nativeapp.i18n.tuttoApplyAllChannels
import com.ultratv.tv.nativeapp.i18n.tuttoAudioSubs
import com.ultratv.tv.nativeapp.i18n.tuttoNextAt
import com.ultratv.tv.nativeapp.i18n.tuttoPicture
import com.ultratv.tv.nativeapp.i18n.tuttoPictureFill
import com.ultratv.tv.nativeapp.i18n.tuttoPictureFillSub
import com.ultratv.tv.nativeapp.i18n.tuttoPictureFit
import com.ultratv.tv.nativeapp.i18n.tuttoPictureFitSub
import com.ultratv.tv.nativeapp.i18n.tuttoPictureSize
import com.ultratv.tv.nativeapp.i18n.tuttoPictureZoom
import com.ultratv.tv.nativeapp.i18n.tuttoPictureZoomSub
import com.ultratv.tv.nativeapp.i18n.tuttoRecordNext
import com.ultratv.tv.nativeapp.i18n.tuttoRemindNext
import com.ultratv.tv.nativeapp.ui.common.LocalLowRam
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.DarkPalette
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.LocalAnimations
import com.ultratv.tv.nativeapp.ui.design.LogoBox
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.player.engine.AspectMode
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Radius

/**
 * Barra do player ao vivo na TV (Tutto+): canal e relógio no alto; embaixo, o programa, o andamento e poucos botões
 * com nome. O tamanho da imagem abre logo acima do botão; o que é menos usado fica em « Mais ».
 * A barra fica em cima do vídeo: usa SEMPRE a paleta escura. As teclas continuam em [LiveOsdLogic].
 * Textos: nada abaixo de 24 px (tela vista do sofá).
 */
private val P = DarkPalette

private val BAR_BG: Color get() = Ux.VeilStrong
private val PANEL_BG: Color get() = P.card
private val OPEN_BG: Color get() = P.nowTint
private val TRACK: Color get() = P.line
private val PILL_EDGE: Color get() = Ux.GlassEdge
private val RIBBON_FILL: Color get() = P.accent.copy(alpha = 0.2f)

private enum class TvPanel { NONE, PICTURE, MORE }

@Composable
internal fun TvOsd(
    state: LiveOsdState, focus: LiveOsdFocus, onAction: (OsdActionId) -> Unit, onRecent: (String) -> Unit, onStage: (OsdStage) -> Unit,
    onNextAction: (OsdNextAction) -> Unit = {}, moreLabel: String = "", onAspect: (AspectMode) -> Unit = {},
    /** Abre já com « Mais » (foco pedido nos canais recentes). */
    startOnMore: Boolean = false,
) {
    var panel by remember { mutableStateOf(if (startOnMore) TvPanel.MORE else TvPanel.NONE) }
    val keepFocus = remember { booleanArrayOf(startOnMore) }
    val pictureButton = remember { FocusRequester() }
    val moreButton = remember { FocusRequester() }
    val panelFirst = remember { FocusRequester() }
    // Ao abrir um painel, o foco vai para dentro dele (os itens só existem depois da primeira medida).
    LaunchedEffect(panel) {
        if (panel == TvPanel.NONE) return@LaunchedEffect
        if (keepFocus[0]) { keepFocus[0] = false; return@LaunchedEffect }
        repeat(30) { if (runCatching { panelFirst.requestFocus() }.getOrDefault(false)) return@LaunchedEffect; withFrameNanos { } }
    }
    // Comandos escondidos (só o aviso de troca de canal): da próxima vez a barra abre sem painel.
    LaunchedEffect(state.expanded) { if (!state.expanded) panel = TvPanel.NONE }
    // Fechar devolve o foco ao botão que abriu.
    val close: () -> Unit = {
        val opener = if (panel == TvPanel.PICTURE) pictureButton else moreButton
        runCatching { opener.requestFocus() }
        panel = TvPanel.NONE
    }
    val toggle: (TvPanel) -> Unit = { p -> if (panel == p) close() else panel = p }

    Box(Modifier.fillMaxSize()) {
        ChannelChip(state, Modifier.align(Alignment.TopStart).padding(start = 72.design, top = 54.design))
        ClockChip(state, Modifier.align(Alignment.TopEnd).padding(end = 72.design, top = 54.design))
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().onPreviewKeyEvent { ev ->
                // Voltar fecha primeiro o painel aberto; com nenhum aberto, segue a regra do player.
                if (panel != TvPanel.NONE && (ev.key == Key.Back || ev.key == Key.Escape)) {
                    if (ev.type == KeyEventType.KeyUp) close()
                    true
                } else false
            },
        ) {
            if (state.expanded) when (panel) {
                TvPanel.PICTURE -> PicturePanel(state.aspect, panelFirst, onAspect, Modifier.align(Alignment.End).padding(end = 72.design, bottom = 24.design))
                TvPanel.MORE -> MorePanel(state, focus, panelFirst, onAction, onRecent, onStage, onNextAction, Modifier.padding(start = 72.design, end = 72.design, bottom = 24.design))
                TvPanel.NONE -> Unit
            }
            Column(
                Modifier.fillMaxWidth().background(BAR_BG).padding(start = 72.design, end = 72.design, top = 36.design, bottom = 48.design),
                verticalArrangement = Arrangement.spacedBy(26.design),
            ) {
                ProgrammeHeader(state)
                state.programme?.progress?.let { ProgressRow(it) }
                if (state.expanded) ButtonBar(state, focus, panel, pictureButton, moreButton, moreLabel, onAction, onStage, toggle)
                else state.hint?.let { Text(it, color = P.text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}

// ───────────────────────── Canal e relógio ─────────────────────────

@Composable
private fun ChannelChip(state: LiveOsdState, modifier: Modifier) {
    val ch = state.channel
    Row(
        modifier.clip(RoundedCornerShape(Radius.ROW.design)).background(BAR_BG).padding(start = 18.design, end = 26.design, top = 14.design, bottom = 14.design),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.design),
    ) {
        if (state.badge.timeshift) OutlinePill(state.badge.text) else LivePill(state.badge.text)
        if (!ch.logo.isNullOrBlank()) LogoBox(ch.logo, ch.name, Modifier.size(width = 84.design, height = 48.design), radius = Radius.TILE, pad = 4, bg = P.text)
        // Número e nome em dois textos: o nome sozinho continua localizável (acessibilidade, testes).
        ch.number?.takeIf { it > 0 }?.let { Text(it.toString(), color = P.text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false) }
        Text(ch.name, color = P.text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 640.design))
        listOfNotNull(ch.quality, OsdText.hdrLabel(ch.hdr), ch.badge).forEach { OutlinePill(it) }
    }
}

@Composable
private fun ClockChip(state: LiveOsdState, modifier: Modifier) {
    val locale = LocalDs.current.locale
    val date = remember(state.clock, locale) { osdDate(locale, System.currentTimeMillis()) }
    Row(
        modifier.clip(RoundedCornerShape(Radius.ROW.design)).background(BAR_BG).padding(horizontal = 26.design, vertical = 14.design),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.design),
    ) {
        if (date.isNotBlank()) Text(date, color = P.text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
        Text(state.clock, color = P.text, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.TITLE.spx, maxLines = 1, softWrap = false)
    }
}

/** « AO VIVO »: vermelho só aqui, para não competir com o verde do foco e do andamento. */
@Composable
private fun LivePill(text: String) {
    Row(
        Modifier.clip(RoundedCornerShape(Radius.TILE.design)).background(Ux.Live).padding(horizontal = 14.design, vertical = 6.design),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.design),
    ) {
        LiveDot(10.design, Color.White)
        Text(text, color = Color.White, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun OutlinePill(text: String) {
    val shape = RoundedCornerShape(Radius.TILE.design)
    Text(
        text, color = P.text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1, softWrap = false,
        modifier = Modifier.border(2.design, PILL_EDGE, shape).padding(horizontal = 12.design, vertical = 5.design),
    )
}

/**
 * Point « en direct » qui respire. État d'animation lu uniquement dans la couche graphique (graphicsLayer) : aucune
 * recomposition, seul le dessin de ce point est relancé. Fixe si les animations sont coupées ou sur une box à faible mémoire.
 */
@Composable
internal fun LiveDot(size: Dp, color: Color, modifier: Modifier = Modifier) {
    val still = LocalAnimations.current.off || LocalLowRam.current
    if (still) {
        Box(modifier.size(size).clip(CircleShape).background(color))
        return
    }
    val alpha = rememberInfiniteTransition(label = "liveDot").animateFloat(
        initialValue = 1f, targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse), label = "liveDotAlpha",
    )
    Box(modifier.size(size).graphicsLayer { this.alpha = alpha.value }.clip(CircleShape).background(color))
}

// ───────────────────────── Programa e andamento ─────────────────────────

@Composable
private fun ProgrammeHeader(state: LiveOsdState) {
    val D = LocalDs.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(48.design)) {
        // Sem guia, o nome do canal é o título.
        Text(
            state.programme?.title?.takeIf { it.isNotBlank() } ?: state.channel.name, color = P.text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.HEADLINE.spx,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).alignByBaseline(),
        )
        val next = state.next
        val line = if (next != null) (if (next.start.isNotBlank()) D.tuttoNextAt(next.start, next.title) else next.title) else state.programme?.thenLine
        if (!line.isNullOrBlank()) Text(
            line, color = P.text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 720.design).alignByBaseline(),
        )
    }
}

@Composable
private fun ProgressRow(p: OsdProgress) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.design)) {
        TimeText(p.startLabel)
        Box(Modifier.weight(1f).height(8.design).clip(CircleShape).background(TRACK)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(p.fraction.coerceIn(0f, 1f)).background(Ux.Accent))
        }
        TimeText(p.directMark ?: p.remainingLabel ?: p.endLabel)
    }
}

@Composable
private fun TimeText(text: String) {
    if (text.isNotBlank()) Text(text, color = P.text2, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
}

// ───────────────────────── Botões ─────────────────────────

@Composable
private fun ButtonBar(
    state: LiveOsdState, focus: LiveOsdFocus, panel: TvPanel, pictureButton: FocusRequester, moreButton: FocusRequester, moreLabel: String,
    onAction: (OsdActionId) -> Unit, onStage: (OsdStage) -> Unit, toggle: (TvPanel) -> Unit,
) {
    val D = LocalDs.current
    val main = remember(state.actions) { TvBar.main(state.actions) }
    Row(
        Modifier.fillMaxWidth().onFocusChanged { if (it.hasFocus) onStage(OsdStage.CONTROLS) }.horizontalScroll(rememberScrollState()).focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(18.design),
    ) {
        main.forEachIndexed { i, a ->
            if (i > 0 && TvBar.groupOf(a.id) != TvBar.groupOf(main[i - 1].id)) Spacer(Modifier.width(GROUP_GAP.design))
            val mod = if (i == 0) Modifier.focusRequester(focus.bar) else Modifier
            when (a.id) {
                OsdActionId.ASPECT -> BarButton(D.tuttoPicture, a.icon, mod.focusRequester(pictureButton), open = panel == TvPanel.PICTURE) { toggle(TvPanel.PICTURE) }
                OsdActionId.AUDIO -> BarButton(D.tuttoAudioSubs, a.icon, mod) { onAction(a.id) }
                OsdActionId.FAVORITE -> BarButton(state.favoriteWord.ifBlank { a.label }, a.icon, mod, fill = a.fillIcon, active = a.active) { onAction(a.id) }
                else -> BarButton(a.label, a.icon, mod, fill = a.fillIcon, active = a.active) { onAction(a.id) }
            }
        }
        BarButton(moreLabel.ifBlank { "+" }, MORE_ICON, Modifier.focusRequester(moreButton), open = panel == TvPanel.MORE, stroke = 3.4f) { toggle(TvPanel.MORE) }
    }
}

/** Espaço a mais entre dois grupos de botões. */
private const val GROUP_GAP = 30

private const val MORE_ICON = "M5 12h.01M12 12h.01M19 12h.01"

/** Botão com nome sempre visível. [open] = o painel dele está aberto; [active] = ligado (favorito, timer…). */
@Composable
private fun BarButton(
    label: String, icon: String, modifier: Modifier = Modifier, fill: Boolean = false, active: Boolean = false, open: Boolean = false,
    stroke: Float = 2.2f, onClick: () -> Unit,
) {
    FocusSurface(
        onClick = onClick, shape = RoundedCornerShape(Radius.CARD.design), bg = if (open) OPEN_BG else P.button, focusedBg = P.focusFill, focusedScale = 1f, ringWidth = 5.design,
        modifier = modifier.height(84.design),
    ) { f ->
        Row(Modifier.height(84.design).padding(horizontal = 30.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.design)) {
            val ink = if (f) P.focusText else P.text
            if (icon.isNotEmpty()) DIcon(icon, 32.design, if (!f && active) P.accentText else ink, strokeWidth = stroke, fill = fill)
            Text(label, color = ink, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
        }
    }
}

// ───────────────────────── Tamanho da imagem ─────────────────────────

/** Três opções com desenho; OK aplica na hora e o painel fica aberto para comparar. 16:9 e 4:3 seguem no painel « Player ». */
@Composable
private fun PicturePanel(current: AspectMode, first: FocusRequester, onAspect: (AspectMode) -> Unit, modifier: Modifier) {
    val D = LocalDs.current
    val options = listOf(
        Triple(AspectMode.FIT, D.tuttoPictureFit, D.tuttoPictureFitSub),
        Triple(AspectMode.FILL, D.tuttoPictureFill, D.tuttoPictureFillSub),
        Triple(AspectMode.ZOOM, D.tuttoPictureZoom, D.tuttoPictureZoomSub),
    )
    // Foco inicial na opção em uso.
    val start = options.indexOfFirst { it.first == current }.coerceAtLeast(0)
    val initial = remember { start }
    Column(
        modifier.width(900.design).clip(RoundedCornerShape(Radius.CARD.design)).background(PANEL_BG).padding(28.design).focusGroup(),
        verticalArrangement = Arrangement.spacedBy(22.design),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.design)) {
            Text(D.tuttoPictureSize, color = P.text, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.SUBTITLE.spx, maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.weight(1f))
            Text(D.tuttoApplyAllChannels, color = P.text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.alignByBaseline())
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.design)) {
            options.forEachIndexed { i, (mode, title, sub) ->
                PictureOption(mode, title, sub, mode == current, Modifier.weight(1f).then(if (i == initial) Modifier.focusRequester(first) else Modifier)) { onAspect(mode) }
            }
        }
    }
}

@Composable
private fun PictureOption(mode: AspectMode, title: String, sub: String, chosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    FocusSurface(
        onClick = onClick, shape = RoundedCornerShape(Radius.ROW.design), bg = if (chosen) OPEN_BG else P.button, focusedBg = P.focusFill, focusedScale = 1f, ringWidth = 5.design,
        modifier = modifier.semantics { selected = chosen },
    ) { f ->
        Column(Modifier.fillMaxWidth().padding(18.design), verticalArrangement = Arrangement.spacedBy(12.design)) {
            Canvas(Modifier.fillMaxWidth().height(130.design).clip(RoundedCornerShape(Radius.TILE.design)).background(P.bg)) {
                val field = P.accent.copy(alpha = 0.55f)
                val lines = Ux.OnImage
                val c = Offset(size.width / 2, size.height / 2)
                val pen = Stroke(size.height * 0.035f)
                when (mode) {
                    // Original: imagem 4:3 inteira, com sobras dos lados.
                    AspectMode.FIT -> {
                        val h = size.height * 0.9f
                        val w = h * 4f / 3f
                        drawRect(field, Offset(c.x - w / 2, c.y - h / 2), Size(w, h))
                        drawCircle(lines, h * 0.24f, c, style = pen)
                    }
                    // Preencher: a mesma imagem esticada (o círculo vira oval).
                    AspectMode.FILL -> {
                        drawRect(field)
                        val rh = size.height * 0.24f
                        val rw = rh * (size.width / (size.height * 4f / 3f)).coerceAtLeast(1.25f)
                        drawOval(lines, Offset(c.x - rw, c.y - rh), Size(rw * 2, rh * 2), style = pen)
                    }
                    // Zoom: ampliada sem deformar, com as bordas cortadas.
                    else -> {
                        drawRect(field)
                        drawCircle(lines, size.height * 0.36f, c, style = pen)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = if (f) P.focusText else P.text, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (chosen) DIcon("M5 12l5 5 9-10", 28.design, if (f) P.focusText else Ux.Accent, strokeWidth = 3f)
            }
            Text(sub, color = if (f) P.focusText2 else P.text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ───────────────────────── Mais ─────────────────────────

/** Sinopse, próximos programas, canais recentes e os comandos menos usados. */
@Composable
private fun MorePanel(
    state: LiveOsdState, focus: LiveOsdFocus, first: FocusRequester, onAction: (OsdActionId) -> Unit, onRecent: (String) -> Unit,
    onStage: (OsdStage) -> Unit, onNextAction: (OsdNextAction) -> Unit, modifier: Modifier,
) {
    val D = LocalDs.current
    val more = remember(state.actions) { TvBar.more(state.actions) }
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.CARD.design)).background(PANEL_BG).padding(28.design),
        verticalArrangement = Arrangement.spacedBy(22.design),
    ) {
        state.programme?.description?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = P.text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (state.ribbon.isNotEmpty()) TvRibbon(state.ribbon)
        if (state.recents.isNotEmpty()) TvRecents(state, focus, onRecent, onStage)
        Row(
            Modifier.fillMaxWidth().onFocusChanged { if (it.hasFocus) onStage(OsdStage.CONTROLS) }.horizontalScroll(rememberScrollState()).focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(14.design),
        ) {
            more.forEachIndexed { i, a -> SmallButton(a.label, a.icon, a.active, if (i == 0) Modifier.focusRequester(first) else Modifier) { onAction(a.id) } }
            if (state.next != null) {
                SmallButton(D.tuttoRemindNext, REMIND_ICON, false, Modifier) { onNextAction(OsdNextAction.REMIND) }
                SmallButton(D.tuttoRecordNext, OsdIcons.RECORD, false, Modifier) { onNextAction(OsdNextAction.RECORD) }
            }
        }
    }
}

private const val REMIND_ICON = "M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4"

@Composable
private fun SmallButton(label: String, icon: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    FocusSurface(
        onClick = onClick, shape = RoundedCornerShape(Radius.ROW.design), bg = P.button, focusedBg = P.focusFill, focusedScale = 1f, ringWidth = 5.design,
        modifier = modifier.height(72.design),
    ) { f ->
        Row(Modifier.height(72.design).padding(horizontal = 24.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.design)) {
            val ink = if (f) P.focusText else P.text
            if (icon.isNotEmpty()) DIcon(icon, 28.design, if (!f && active) P.accentText else ink, strokeWidth = 2.2f)
            Text(label, color = ink, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun TvRecents(state: LiveOsdState, focus: LiveOsdFocus, onRecent: (String) -> Unit, onStage: (OsdStage) -> Unit) {
    val shown = state.recents.take(OsdText.RECENTS_SHOWN)
    Column(Modifier.fillMaxWidth().onFocusChanged { if (it.hasFocus) onStage(OsdStage.RECENTS) }, verticalArrangement = Arrangement.spacedBy(12.design)) {
        Text(state.recentsTitle, color = P.text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1)
        Row(Modifier.fillMaxWidth().focusGroup(), horizontalArrangement = Arrangement.spacedBy(14.design)) {
            shown.forEachIndexed { i, r -> RecentChip(r, if (i == 0) Modifier.focusRequester(focus.recents) else Modifier) { onRecent(r.key) } }
            // Espaços vazios: cada canal guarda a mesma largura.
            repeat(OsdText.RECENTS_SHOWN - shown.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun RowScope.RecentChip(r: OsdRecent, modifier: Modifier, onClick: () -> Unit) {
    FocusSurface(
        onClick = onClick, shape = RoundedCornerShape(Radius.ROW.design), bg = P.button, focusedBg = P.focusFill, focusedScale = 1f, ringWidth = 5.design,
        modifier = modifier.weight(1f),
    ) { f ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.design, vertical = 12.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.design)) {
            LogoBox(r.logo, r.name, Modifier.size(56.design), radius = Radius.TILE, pad = 6, bg = if (f) P.focusText else P.tile)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.design)) {
                Text(r.name, color = if (f) P.focusText else P.text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!r.now.isNullOrBlank()) Text(r.now, color = if (f) P.focusText2 else P.text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ───────────────────────── Programação do canal ─────────────────────────

@Composable
private fun TvRibbon(slots: List<OsdRibbonSlot>) {
    // O que já passou não ajuda a escolher: só o atual e os próximos.
    val shown = remember(slots) { slots.filter { it.kind != RibbonKind.PAST } }
    Row(Modifier.fillMaxWidth().height(92.design), horizontalArrangement = Arrangement.spacedBy(8.design)) {
        for (s in shown) RibbonCell(s, Modifier.weight(s.weight).fillMaxHeight())
    }
}

@Composable
private fun RibbonCell(s: OsdRibbonSlot, modifier: Modifier) {
    val now = s.kind == RibbonKind.NOW
    Box(modifier.clip(RoundedCornerShape(Radius.ROW.design)).background(if (now) OPEN_BG else P.button)) {
        if (now && s.fraction > 0f) Box(Modifier.fillMaxHeight().fillMaxWidth(s.fraction).background(RIBBON_FILL))
        Column(Modifier.align(Alignment.CenterStart).padding(horizontal = 18.design), verticalArrangement = Arrangement.spacedBy(2.design)) {
            Text(s.label, color = if (now) P.accentText else P.text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(s.title, color = P.text, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Date de l'OSD du direct (« ven. 21 nov. ») dans la langue de l'APPLI, chiffres latins : jamais la locale par défaut, que le
 * framework remet sur la langue du système (sans chiffres latins) à chaque changement de configuration. Vide si le format
 * échoue (jamais de plantage de l'OSD).
 */
internal fun osdDate(locale: java.util.Locale, nowMs: Long): String =
    try {
        java.text.SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale).format(java.util.Date(nowMs))
    } catch (e: RuntimeException) {
        com.ultratv.tv.nativeapp.RemoteLog.warn("osd", "date : ${e.javaClass.simpleName}")
        ""
    }
