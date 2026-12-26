package com.ultratv.tv.nativeapp.ui.design

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.tuttoSideBack
import com.ultratv.tv.nativeapp.i18n.tuttoSideEnter
import com.ultratv.tv.nativeapp.i18n.tuttoSideKey
import com.ultratv.tv.nativeapp.i18n.tuttoSideOpen
import com.ultratv.tv.nativeapp.i18n.tuttoSidePick
import com.ultratv.tv.nativeapp.i18n.tuttoSideSection
import com.ultratv.tv.nativeapp.i18n.tuttoSideSwitch
import com.ultratv.tv.nativeapp.ui.common.LocalFirstFocusSlot
import com.ultratv.tv.nativeapp.ui.common.LocalScreenEntry
import com.ultratv.tv.nativeapp.ui.common.ModalOpener
import com.ultratv.tv.nativeapp.ui.common.design
import kotlinx.coroutines.launch

/** Uma escolha ou ação no painel da direita. [color] mostra uma bolinha (cor de destaque). */
class SideOption(val label: String, val selected: Boolean = false, val icon: String? = null, val color: Color? = null, val end: String? = null, val onPick: () -> Unit)

/** O que o painel mostra da linha em foco. [ok] = o que OK faz ali ; [preview] recebe a posição da escolha em foco. */
class SideItem(
    val title: String, val text: String? = null, val status: String? = null, val ok: String,
    val options: List<SideOption> = emptyList(), val preview: (@Composable (Int) -> Unit)? = null,
)

/**
 * Terceira coluna de Configurações (TV): explica a linha em foco e traz as escolhas dela, no lugar das janelas.
 * A linha se apresenta ao receber o foco ([rememberSideLink]) ; Direita ou OK entram no painel, OK escolhe, Esquerda ou Voltar
 * devolvem o foco à linha sem mudar nada. Sem painel (celular, tablet, páginas), [LocalSettingsSide] é nulo e tudo fica como antes.
 */
@Stable
class SettingsSide {
    internal var owner by mutableStateOf<Any?>(null)
    internal var item by mutableStateOf<SideItem?>(null)
    /** O foco está no painel (ou a caminho dele). */
    internal var inside by mutableStateOf(false)
    internal var ownerFocus: FocusRequester? = null
    internal var optionFocus: List<FocusRequester> = emptyList()

    internal fun show(token: Any, focus: FocusRequester, i: SideItem) { if (owner !== token) optionFocus = emptyList(); owner = token; ownerFocus = focus; item = i; inside = false }
    internal fun update(token: Any, i: SideItem) { if (owner === token) item = i }
    internal fun blur(token: Any) { if (owner === token && !inside) { owner = null; item = null } }
    internal fun drop(token: Any) { if (owner === token) { owner = null; item = null; inside = false } }

    internal fun enter(): Boolean {
        val i = item ?: return false
        if (i.options.isEmpty()) return false
        val at = i.options.indexOfFirst { it.selected }.coerceAtLeast(0)
        inside = true
        val ok = optionFocus.getOrNull(at)?.let { r -> runCatching { r.requestFocus() }.getOrDefault(false) } ?: false
        if (!ok) inside = false
        return ok
    }

    internal fun leave() { ownerFocus?.let { r -> runCatching { r.requestFocus() } }; inside = false }
}

val LocalSettingsSide = compositionLocalOf<SettingsSide?> { null }

/** Ligação de uma linha com o painel. [open] : o painel aberto é o dela, então a linha fica marcada. */
class SideLink internal constructor(val modifier: Modifier, val open: Boolean, val enter: () -> Boolean)

private val NO_LINK = SideLink(Modifier, false) { false }

private fun towardsPanel(rtl: Boolean) = if (rtl) Key.DirectionLeft else Key.DirectionRight

@Composable
fun rememberSideLink(item: () -> SideItem): SideLink {
    val side = LocalSettingsSide.current ?: return NO_LINK
    val now = item()
    val token = remember { Any() }
    val focus = remember { FocusRequester() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    SideEffect { side.update(token, now) }
    DisposableEffect(side) { onDispose { side.drop(token) } }
    val m = Modifier.focusRequester(focus)
        .onFocusChanged { if (it.hasFocus) side.show(token, focus, now) else side.blur(token) }
        .onPreviewKeyEvent { e -> e.type == KeyEventType.KeyDown && e.key == towardsPanel(rtl) && side.enter() }
    return SideLink(m, side.inside && side.owner === token) { side.enter() }
}

/** Modificador para as linhas com desenho próprio (cartão da lista, conteúdo a baixar). */
@Composable
fun Modifier.sideItem(title: String, text: String? = null, status: String? = null, switch: Boolean = false): Modifier {
    if (LocalSettingsSide.current == null) return this
    val D = LocalDs.current
    return then(rememberSideLink { SideItem(title, text, status, if (switch) D.tuttoSideSwitch else D.tuttoSideOpen) }.modifier)
}

internal const val SIDE_TAG = "settings-side"

/** O painel. Sem linha em foco, apresenta a seção ([title], [about]). */
@Composable
fun SettingsSidePanel(side: SettingsSide, title: String, about: String, modifier: Modifier = Modifier) {
    val D = LocalDs.current
    val item = side.item
    val scope = rememberCoroutineScope()
    val screen = LocalScreenEntry.current
    BackHandler(enabled = side.inside) { side.leave() }
    Row(modifier.fillMaxHeight().background(Ux.SurfaceDeep).testTag(SIDE_TAG)) {
        Box(Modifier.width(2.design).fillMaxHeight().background(Ux.Line))
        Column(Modifier.fillMaxSize().padding(start = 40.design, end = 40.design, top = 54.design, bottom = 40.design)) {
            Text(item?.title ?: title, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, lineHeight = Txt.line(Txt.TITLE).spx, maxLines = 3, overflow = TextOverflow.Ellipsis)
            val text = if (item == null) about else item.text
            if (!text.isNullOrBlank()) Text(text, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 7, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 14.design))
            if (!item?.status.isNullOrBlank()) Text(item?.status.orEmpty(), color = Ux.AccentInk, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 14.design))
            if (item != null && item.options.isNotEmpty()) key(side.owner) {
                val chosen = item.options.indexOfFirst { it.selected }.coerceAtLeast(0)
                var at by remember { mutableStateOf(-1) }
                item.preview?.let { Box(Modifier.padding(top = 24.design)) { it(if (at in item.options.indices) at else chosen) } }
                val focus = remember(item.options.size) { List(item.options.size) { FocusRequester() } }
                SideEffect { side.optionFocus = focus }
                val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                // As setas são tratadas aqui : o foco nunca escapa do painel para uma linha qualquer.
                fun keys(e: KeyEvent, i: Int): Boolean {
                    val down = e.type == KeyEventType.KeyDown
                    when (e.key) {
                        Key.DirectionUp -> if (down && i > 0) focus[i - 1].requestFocus()
                        Key.DirectionDown -> if (down && i < focus.lastIndex) focus[i + 1].requestFocus()
                        towardsPanel(rtl) -> Unit
                        towardsPanel(!rtl) -> if (down) side.leave()
                        Key.Back -> if (!down) side.leave()
                        else -> return false
                    }
                    return true
                }
                Column(
                    Modifier.padding(top = 24.design).weight(1f).fillMaxWidth()
                        .onFocusChanged { if (it.hasFocus) side.inside = true else { if (at >= 0) side.inside = false; at = -1 } }
                        .verticalScroll(rememberScrollState()).padding(6.design),
                    verticalArrangement = Arrangement.spacedBy(12.design),
                ) {
                    // As escolhas não são a primeira linha da seção.
                    androidx.compose.runtime.CompositionLocalProvider(LocalFirstFocusSlot provides null, LocalSettingsCard provides false) {
                        item.options.forEachIndexed { i, o ->
                            FocusSurface(
                                onClick = {
                                    // O foco volta à linha antes da ação : a janela ou a tela que ela abrir devolve o foco à linha, não a uma escolha que já saiu.
                                    scope.launch {
                                        val back = side.ownerFocus
                                        side.leave()
                                        repeat(3) { withFrameNanos { } }
                                        screen?.openedHere(); back?.let { ModalOpener.mark(it) }
                                        o.onPick()
                                    }
                                },
                                shape = RoundedCornerShape(Radius.ROW.design), bg = Ux.Surface2, ringWidth = 5.design, focusedScale = 1f,
                                modifier = Modifier.fillMaxWidth().height(72.designT).focusRequester(focus[i]).onFocusChanged { if (it.isFocused) at = i }.onPreviewKeyEvent { keys(it, i) },
                            ) { f ->
                                Row(Modifier.fillMaxSize().padding(horizontal = 24.design), verticalAlignment = Alignment.CenterVertically) {
                                    if (o.icon != null) { DIcon(o.icon, 28.design, if (f) Ux.TextOnLight else Ux.AccentInk); Spacer(Modifier.width(18.design)) }
                                    if (o.color != null) { Box(Modifier.size(30.design).clip(CircleShape).background(o.color).border(2.design, Ux.LineKey, CircleShape)); Spacer(Modifier.width(18.design)) }
                                    Text(o.label, color = if (f) Ux.TextOnLight else if (o.selected) Ux.AccentInk else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    if (o.end != null) Text(o.end, color = if (f) Ux.OnFocus2 else Ux.Text3, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1)
                                    if (o.selected) DIcon(Icons.Check, 30.design, if (f) Ux.TextOnLight else Ux.AccentInk, strokeWidth = 3f)
                                }
                            }
                        }
                    }
                }
            } else Spacer(Modifier.weight(1f))
            Row(Modifier.padding(top = 20.design), horizontalArrangement = Arrangement.spacedBy(24.design), verticalAlignment = Alignment.CenterVertically) {
                when {
                    item == null -> KeyHint(if (LocalLayoutDirection.current == LayoutDirection.Rtl) "◀" else "▶", D.tuttoSideSection)
                    side.inside -> { KeyHint("OK", D.tuttoSidePick); KeyHint(D.tuttoSideKey, D.tuttoSideBack) }
                    else -> KeyHint("OK", if (item.options.size > 1) D.tuttoSideEnter else item.ok)
                }
            }
        }
    }
}

@Composable
private fun KeyHint(k: String, what: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.design)) {
    Box(Modifier.widthIn(min = 48.design).border(2.design, Ux.LineKey, RoundedCornerShape(Radius.BADGE.design)).padding(horizontal = 12.design, vertical = 4.design), contentAlignment = Alignment.Center) {
        Text(k, color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1)
    }
    Text(what, color = Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
