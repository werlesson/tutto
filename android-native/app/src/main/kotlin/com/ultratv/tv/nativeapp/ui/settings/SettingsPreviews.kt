package com.ultratv.tv.nativeapp.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import com.ultratv.tv.nativeapp.data.prefs.AppTheme
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.tuttoPrevSub
import com.ultratv.tv.nativeapp.i18n.tuttoPrevTitle
import com.ultratv.tv.nativeapp.i18n.tuttoPrevWhen
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.AccentChoice
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.Radius
import com.ultratv.tv.nativeapp.ui.design.ScreenEdges
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.UxPalette
import com.ultratv.tv.nativeapp.ui.design.paletteFor
import com.ultratv.tv.nativeapp.ui.design.spx

/** Pedaço de tela de exemplo, para ver o efeito de uma escolha antes do OK. Nada é aplicado ao app. */
@Composable
private fun Sample(p: UxPalette, accent: Color, onAccent: Color, zoom: Float = 1f, fontScale: Float = Ux.textScale) {
    val D = LocalDs.current
    val base = LocalDensity.current
    Box(Modifier.fillMaxWidth().height(260.design).clip(RoundedCornerShape(Radius.CARD.design)).background(p.bg).border(2.design, p.lineKey, RoundedCornerShape(Radius.CARD.design))) {
        CompositionLocalProvider(LocalDensity provides Density(base.density * zoom, fontScale)) {
            Column(Modifier.fillMaxSize().padding(24.design), verticalArrangement = Arrangement.spacedBy(8.design)) {
                Text(D.tuttoPrevWhen, color = p.text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(D.tuttoPrevTitle, color = p.text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(D.tuttoPrevSub, color = p.text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.clip(RoundedCornerShape(50)).background(accent).padding(horizontal = 26.design, vertical = 10.design)) {
                    Text(D.watch, color = onAccent, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1)
                }
            }
        }
    }
}

private fun accentOn(p: UxPalette, a: AccentChoice): Pair<Color, Color> = if (a == AccentChoice.DEFAULT) p.accent to p.onAccent else Color(a.argb) to Color(a.onAccent)

@Composable
internal fun ThemePreview(t: AppTheme) {
    val system = androidx.compose.foundation.isSystemInDarkTheme()
    val p = paletteFor(t == AppTheme.LIGHT || t == AppTheme.SAND || (t == AppTheme.AUTO && !system), t)
    val (a, on) = accentOn(p, Ux.accentChoice)
    Sample(p, a, on)
}

@Composable
internal fun AccentPreview(a: AccentChoice) { val (c, on) = accentOn(Ux.palette, a); Sample(Ux.palette, c, on) }

@Composable
internal fun TextSizePreview(scale: Float) = Sample(Ux.palette, Ux.Accent, Ux.OnAccent, fontScale = scale)

/** [zoom] : em relação ao tamanho de hoje. */
@Composable
internal fun UiSizePreview(zoom: Float) = Sample(Ux.palette, Ux.Accent, Ux.OnAccent, zoom = zoom)

/** A TV por fora e, dentro, até onde o app vai. */
@Composable
internal fun EdgesPreview(e: ScreenEdges) = BoxWithConstraints(Modifier.fillMaxWidth().height(260.design).clip(RoundedCornerShape(Radius.TILE.design)).background(Ux.Line), contentAlignment = Alignment.Center) {
    Box(Modifier.fillMaxSize().padding(horizontal = maxWidth * e.fraction, vertical = maxHeight * e.fraction).background(Ux.Bg).border(4.design, Ux.Accent))
}
