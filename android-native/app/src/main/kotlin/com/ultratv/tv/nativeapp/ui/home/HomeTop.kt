package com.ultratv.tv.nativeapp.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.sport.GameOfDay
import com.ultratv.tv.nativeapp.data.sport.SportHubLogic
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.tuttoContinue
import com.ultratv.tv.nativeapp.i18n.tuttoDetails
import com.ultratv.tv.nativeapp.i18n.tuttoGameOn
import com.ultratv.tv.nativeapp.i18n.tuttoGameSee
import com.ultratv.tv.nativeapp.i18n.tuttoLastChannel
import com.ultratv.tv.nativeapp.i18n.tuttoTodayAt
import com.ultratv.tv.nativeapp.i18n.tuttoTomorrowAt
import com.ultratv.tv.nativeapp.i18n.tuttoDayAt
import com.ultratv.tv.nativeapp.i18n.locale
import com.ultratv.tv.nativeapp.ui.common.EpgClock
import com.ultratv.tv.nativeapp.ui.common.RequestInitialFocus
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.BackdropImage
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.LiveBadge
import com.ultratv.tv.nativeapp.ui.design.LogoBox
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.NoTextWrap
import com.ultratv.tv.nativeapp.ui.design.PillButton
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.ThumbImage
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.Wordmark
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.design.startToEndBrush
import com.ultratv.tv.nativeapp.ui.player.osd.OsdText
import com.ultratv.tv.nativeapp.ui.sport.TeamCrest
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Radius

/** Alto do Início na TV (Tutto+): marca e hora, último canal, jogo do dia ou destaque do catálogo. */

internal val HomeTopShape get() = RoundedCornerShape(Radius.CARD.design)

@Composable
internal fun HomeHeader(clock: State<Long>) {
    Row(Modifier.fillMaxWidth().height(56.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Wordmark(50)
        Text(EpgClock.wall(clock.value), color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.TITLE.spx, maxLines = 1, softWrap = false)
    }
}

/** Lugar guardado enquanto o histórico é lido: nada aparece para depois ser trocado. */
@Composable
internal fun HomeTopPlaceholder(modifier: Modifier) = Box(modifier.clip(HomeTopShape).background(Ux.Card))

/** « Você estava vendo este canal »: abrir o app e voltar ao canal com um só OK. */
@Composable
internal fun LastChannelHero(card: ChannelCardUi, takeFocus: Boolean, onFocused: () -> Unit, onFocusTop: () -> Unit, modifier: Modifier, onPlay: (ChannelEntity) -> Unit) = NoTextWrap {
    val D = LocalDs.current
    val c = card.channel
    val requester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    if (takeFocus) RequestInitialFocus(requester, hasFocus = { focused })
    Box(modifier.clip(HomeTopShape).background(startToEndBrush(0f to Ux.Card, 0.55f to Ux.Card, 1f to Ux.NowTint))) {
        ChannelMark(c, Modifier.align(Alignment.CenterEnd).padding(end = 64.design).size(width = 300.design, height = 220.design))
        Column(
            Modifier.align(Alignment.CenterStart).fillMaxHeight().width(780.design).padding(start = 44.design),
            verticalArrangement = Arrangement.spacedBy(18.design, Alignment.CenterVertically),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.design)) {
                LiveBadge(D.live)
                if (card.nowTitle != null) Text(c.title, color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                card.nowTitle ?: c.title, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.HEADLINE.spx, lineHeight = Txt.line(Txt.HEADLINE).spx,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(D.tuttoLastChannel, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            PillButton(
                D.tuttoContinue, onClick = { onPlay(c) }, heightPx = 76, hPadPx = 34, fontPx = Txt.BODY, weight = FontWeight.Bold, iconPath = Icons.Play, iconFill = true,
                modifier = Modifier.padding(top = 6.design).focusRequester(requester).onFocusChanged { focused = it.isFocused; if (it.isFocused) { onFocused(); onFocusTop() } },
            )
        }
    }
}

/** Logo grande do canal; sem logo, as iniciais. */
@Composable
private fun ChannelMark(c: ChannelEntity, modifier: Modifier) {
    if (!c.logo.isNullOrBlank()) LogoBox(c.logo, c.title, modifier, radius = Radius.CARD, pad = 28, bg = Ux.Tile, decodeSize = DpSize(300.design, 220.design))
    else Box(modifier.clip(HomeTopShape).background(Ux.Tile), contentAlignment = Alignment.Center) {
        Text(OsdText.initials(c.title), color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.DISPLAY.spx, maxLines = 1)
    }
}

/** Jogo do dia: com canal, OK abre a transmissão; sem canal, abre Esportes. */
@Composable
internal fun GameCard(g: GameOfDay, hideScore: Boolean, clock: State<Long>, modifier: Modifier, onClick: () -> Unit) = NoTextWrap {
    val D = LocalDs.current
    val m = g.match
    FocusSurface(onClick = onClick, shape = HomeTopShape, bg = Ux.Card, focusedBg = Ux.Cta, focusedScale = 1.02f, ringWidth = 5.design, modifier = modifier) { f ->
        val ink = if (f) Ux.TextOnLight else Ux.Text
        val soft = if (f) Ux.OnFocus2 else Ux.Text2
        Column(Modifier.fillMaxSize().padding(horizontal = 30.design, vertical = 32.design), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.design)) {
                if (g.mine) com.ultratv.tv.nativeapp.ui.design.DIcon(com.ultratv.tv.nativeapp.ui.design.Icons.Heart, 26.design, if (f) Ux.TextOnLight else Ux.AccentInk, fill = true)
                Text(g.league, color = soft, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (g.live) {
                    Box(Modifier.size(14.design).clip(CircleShape).background(Ux.Live))
                    Text(SportHubLogic.minuteOf(m) ?: D.live, color = ink, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(24.design)) {
                val scores = g.live && !hideScore && m.hasScore
                TeamLine(m.home.orEmpty(), m.homeBadge, m.homeScore.takeIf { scores }, ink)
                TeamLine(m.away.orEmpty(), m.awayBadge, m.awayScore.takeIf { scores }, ink)
            }
            Text(gameFooter(D, g, clock.value), color = soft, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TeamLine(name: String, badge: String?, score: Int?, ink: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.design)) {
        TeamCrest(name, badge, 56.design)
        Text(name, color = ink, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (score != null) Text(score.toString(), color = ink, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1, softWrap = false)
    }
}

/** « Passa em SporTV », « Hoje, 21:30 · SporTV » ou « Ver em Esportes ». */
internal fun gameFooter(D: DesignStrings, g: GameOfDay, now: Long): String {
    val channel = g.channel?.title
    if (g.live) return if (channel != null) D.tuttoGameOn(channel) else D.tuttoGameSee
    val start = g.match.startMs ?: return channel ?: D.tuttoGameSee
    val hour = EpgClock.wall(start)
    val at = when {
        sameDay(start, now) -> D.tuttoTodayAt(hour)
        sameDay(start, now + 86_400_000L) -> D.tuttoTomorrowAt(hour)
        else -> D.tuttoDayAt(weekday(D, start), hour)
    }
    return if (channel != null) "$at · $channel" else at
}

/** « sáb. 26 » : o jogo do time seguido aparece alguns dias antes. */
private fun weekday(D: DesignStrings, ms: Long): String =
    java.text.SimpleDateFormat("EEE d", com.ultratv.tv.nativeapp.i18n.DisplayLocale.latin(D.locale)).apply { timeZone = EpgClock.timeZone() }.format(java.util.Date(ms)).replaceFirstChar { it.titlecase(D.locale) }

private fun sameDay(a: Long, b: Long): Boolean {
    fun day(ms: Long) = java.util.Calendar.getInstance(EpgClock.timeZone()).apply { timeInMillis = ms }.let { it.get(java.util.Calendar.YEAR) to it.get(java.util.Calendar.DAY_OF_YEAR) }
    return day(a) == day(b)
}

private val FeaturedScrim = Brush.verticalGradient(0.25f to Color.Transparent, 1f to Ux.Veil)

/** Sem jogo hoje: um filme ou série em destaque ocupa o lugar ao lado do último canal. */
@Composable
internal fun FeaturedCard(h: HeroItem, modifier: Modifier, onClick: () -> Unit) = NoTextWrap {
    val D = LocalDs.current
    FocusSurface(onClick = onClick, shape = HomeTopShape, bg = Ux.Card, focusedBg = Ux.Card, focusedScale = 1.02f, ringWidth = 5.design, modifier = modifier) {
        val size = DpSize(420.design, 420.design)
        if (h.backdrop != null) BackdropImage(h.backdrop, Modifier.fillMaxSize(), decodeSize = size) else if (h.poster != null) ThumbImage(h.poster, h.title, Modifier.fillMaxSize(), radius = Radius.CARD, decodeSize = size)
        Box(Modifier.fillMaxSize().background(FeaturedScrim))
        // Texto claro fixo: fica sobre a imagem escurecida, em qualquer tema.
        Column(Modifier.align(Alignment.BottomStart).padding(30.design), verticalArrangement = Arrangement.spacedBy(8.design)) {
            Text(h.title, color = Color.White, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.SUBTITLE.spx, lineHeight = Txt.line(Txt.SUBTITLE).spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(D.tuttoDetails, color = Ux.OnImage2, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1)
        }
    }
}
