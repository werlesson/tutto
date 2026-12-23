package com.ultratv.tv.nativeapp.ui.player.after

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.ultratv.tv.nativeapp.data.tmdb.TmdbKind
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.tuttoAfterBack
import com.ultratv.tv.nativeapp.i18n.tuttoAfterLike
import com.ultratv.tv.nativeapp.i18n.tuttoAfterTitle
import com.ultratv.tv.nativeapp.i18n.tuttoStillKeep
import com.ultratv.tv.nativeapp.i18n.tuttoStillLeave
import com.ultratv.tv.nativeapp.i18n.tuttoStillNext
import com.ultratv.tv.nativeapp.i18n.tuttoStillTitle
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PillButton
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.VodCard
import com.ultratv.tv.nativeapp.ui.design.spx
import kotlinx.coroutines.delay

/** Um filme sugerido no fim de outro. */
@Immutable
data class AfterFilmPick(val id: Long, val title: String, val poster: String?, val year: Int?)

/** Fim do filme : até três parecidos e « Voltar ». Nada começa sozinho ; OK abre a página do filme escolhido. */
@Composable
internal fun AfterFilm(D: DesignStrings, watched: String, picks: List<AfterFilmPick>, onPick: (AfterFilmPick) -> Unit, onBack: () -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    ModalFocusScope(onBack = onBack, modifier = Modifier.background(Ux.Bg)) {
        Column(Modifier.padding(horizontal = 96.design), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(36.design)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.design)) {
                Text(D.tuttoAfterTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.HEADLINE.spx, lineHeight = Txt.line(Txt.HEADLINE).spx, maxLines = 1)
                Text(D.tuttoAfterLike(watched), color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(36.design)) {
                picks.forEachIndexed { i, p ->
                    VodCard(p.title, p.poster, Modifier.width(300.design).then(if (i == 0) Modifier.focusRequester(first) else Modifier), kind = TmdbKind.MOVIE, year = p.year) { onPick(p) }
                }
            }
            PillButton(D.tuttoAfterBack, onBack)
        }
    }
}

/** « Ainda está assistindo? » : o próximo episódio espera a resposta ; sem resposta, volta para a página da série. */
@Composable
internal fun StillWatchingDialog(D: DesignStrings, next: String, onStay: () -> Unit, onLeave: () -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    LaunchedEffect(Unit) { delay(StillWatching.GIVE_UP_MS); onLeave() }
    ModalFocusScope(onBack = onLeave, modifier = Modifier.background(Ux.Bg)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 240.design), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.design, Alignment.CenterVertically)) {
            Text(D.tuttoStillTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.HEADLINE.spx, lineHeight = Txt.line(Txt.HEADLINE).spx, maxLines = 1)
            Text(D.tuttoStillNext(next), color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(24.design)) {
                PillButton(D.tuttoStillKeep, onStay, Modifier.focusRequester(first), bg = Ux.Accent, weight = FontWeight.Bold)
                PillButton(D.tuttoStillLeave, onLeave)
            }
        }
    }
}
