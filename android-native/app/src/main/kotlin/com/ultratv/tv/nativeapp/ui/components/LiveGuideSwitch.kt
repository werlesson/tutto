package com.ultratv.tv.nativeapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.tuttoTabChannels
import com.ultratv.tv.nativeapp.i18n.tuttoTabGuide
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.designT
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Radius

/** Seletor « Canais | Guia »: as duas formas de ver o ao vivo dividem uma só entrada do menu. A tela atual não recebe foco. */
@Composable
fun LiveGuideSwitch(guide: Boolean, onChannels: () -> Unit, onGuide: () -> Unit, modifier: Modifier = Modifier) {
    val D = LocalDs.current
    Row(
        modifier.clip(RoundedCornerShape(Radius.ROW.design)).background(Ux.Card).padding(5.design).focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(5.design), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (guide) Tab(D.tuttoTabChannels, onChannels) else CurrentTab(D.tuttoTabChannels)
        if (guide) CurrentTab(D.tuttoTabGuide) else Tab(D.tuttoTabGuide, onGuide)
    }
}

@Composable
private fun Tab(label: String, onClick: () -> Unit) {
    FocusSurface(onClick = onClick, shape = RoundedCornerShape(Radius.TILE.design), bg = Ux.Card, focusedScale = 1f, ringWidth = 4.design, modifier = Modifier.height(50.designT)) { f ->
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
