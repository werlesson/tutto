package com.ultratv.tv.nativeapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.tuttoTabChannels
import com.ultratv.tv.nativeapp.i18n.tuttoTabGuide
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.designT
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Radius

/**
 * Topo comum de Ao vivo e do Guia: o título e, logo ao lado, a troca « Canais | Guia ». É a mesma peça nas duas telas, no
 * mesmo ponto: ao trocar, só o conteúdo de baixo muda. A hora fica na ponta. [onSwitch] null = só o título.
 */
@Composable
fun LiveHeader(guide: Boolean, onSwitch: (() -> Unit)?, modifier: Modifier = Modifier, switchFocus: FocusRequester? = null) {
    Row(modifier.fillMaxWidth().height(60.designT), horizontalArrangement = Arrangement.spacedBy(28.design), verticalAlignment = Alignment.CenterVertically) {
        Text(LocalDs.current.directTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1, softWrap = false)
        if (onSwitch != null) LiveGuideSwitch(guide, onSwitch, onSwitch, focus = switchFocus)
        Spacer(Modifier.weight(1f))
        HeaderClock()
    }
}

/** Hora do aparelho; peça à parte, para o tique só recompor este texto. */
@Composable
private fun HeaderClock() {
    val clock = com.ultratv.tv.nativeapp.ui.common.rememberEpgClock()
    Text(com.ultratv.tv.nativeapp.ui.common.EpgClock.wall(clock.value), color = Ux.Text2, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.SUBTITLE.spx, maxLines = 1, softWrap = false)
}

/**
 * Direita (esquerda em árabe), a partir de qualquer canal da lista, chega em [target]. Sem isso, com milhares de canais, só
 * daria para trocar para o Guia subindo a lista inteira.
 */
@Composable
fun Modifier.endGoesTo(target: FocusRequester): Modifier {
    val end = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionLeft else Key.DirectionRight
    return onPreviewKeyEvent { e -> e.type == KeyEventType.KeyDown && e.key == end && runCatching { target.requestFocus() }.getOrDefault(false) }
}

/** Seletor « Canais | Guia »: as duas formas de ver o ao vivo dividem uma só entrada do menu. A tela atual não recebe foco. */
@Composable
fun LiveGuideSwitch(guide: Boolean, onChannels: () -> Unit, onGuide: () -> Unit, modifier: Modifier = Modifier, focus: FocusRequester? = null) {
    val D = LocalDs.current
    val tab = if (focus != null) Modifier.focusRequester(focus) else Modifier
    Row(
        modifier.clip(RoundedCornerShape(Radius.ROW.design)).background(Ux.Card).padding(5.design).focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(5.design), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (guide) Tab(D.tuttoTabChannels, tab, onChannels) else CurrentTab(D.tuttoTabChannels)
        if (guide) CurrentTab(D.tuttoTabGuide) else Tab(D.tuttoTabGuide, tab, onGuide)
    }
}

@Composable
private fun Tab(label: String, modifier: Modifier, onClick: () -> Unit) {
    FocusSurface(onClick = onClick, shape = RoundedCornerShape(Radius.TILE.design), bg = Ux.Card, focusedScale = 1f, ringWidth = 4.design, modifier = modifier.height(50.designT)) { f ->
        TabLabel(label, if (f) Ux.TextOnLight else Ux.Text2)
    }
}

@Composable
private fun CurrentTab(label: String) {
    Box(Modifier.height(50.designT).clip(RoundedCornerShape(Radius.TILE.design)).background(Ux.NowTint).semantics { selected = true }) { TabLabel(label, Ux.AccentInk) }
}

@Composable
private fun TabLabel(label: String, color: androidx.compose.ui.graphics.Color) {
    Box(Modifier.height(50.designT).padding(horizontal = 24.design), contentAlignment = Alignment.Center) {
        Text(label, color = color, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
    }
}
