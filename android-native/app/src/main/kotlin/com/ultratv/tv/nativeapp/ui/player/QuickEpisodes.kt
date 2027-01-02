package com.ultratv.tv.nativeapp.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.ultratv.tv.nativeapp.data.db.EpisodeEntity
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.data.repo.TitleCleaner
import com.ultratv.tv.nativeapp.data.repo.WatchRules
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.tuttoQuickWatching
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.DarkPalette
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.ProgressLine
import com.ultratv.tv.nativeapp.ui.design.Radius
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.ThumbImage
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.movies.movieDuration

/** A série do episódio na tela: todos os episódios, o que já foi visto de cada um e a arte para os que vêm sem imagem. */
data class QuickSeries(val name: String, val currentId: String, val episodes: List<EpisodeEntity>, val seen: Map<String, WatchHistoryEntity>, val art: String?)

/** Regras da faixa de episódios, sem Android nem Compose: testadas na JVM. */
object QuickEpisodesLogic {
    /** Temporadas na ordem, cada episódio uma vez. Entre duas cópias do mesmo episódio fica a que está na tela, senão a primeira. */
    fun seasons(all: List<EpisodeEntity>, currentId: String): List<Pair<Int, List<EpisodeEntity>>> =
        all.groupBy { it.season }.toSortedMap().map { (n, eps) ->
            n to eps.groupBy { if (it.episode > 0) "n${it.episode}" else "r${it.remoteId}" }.values
                .map { copies -> copies.firstOrNull { it.remoteId == currentId } ?: copies.first() }.distinctBy { it.id }
        }

    /** Onde o foco entra: no episódio seguinte ao da tela; no último da temporada, nele mesmo; em outra temporada, no primeiro. */
    fun start(season: List<EpisodeEntity>, currentId: String): Int {
        val i = season.indexOfFirst { it.remoteId == currentId }
        return if (i < 0) 0 else minOf(i + 1, season.lastIndex)
    }
}

/** Um cartão de episódio pronto para desenhar. */
internal data class QuickEpisodeUi(val id: Long, val number: Int, val name: String, val meta: String, val image: String?, val art: String?, val fraction: Float, val current: Boolean, val done: Boolean)

/** [positionMs] e [durationMs] são do episódio na tela: o que está gravado dele pode ter alguns segundos de atraso. */
internal fun quickEpisodeUi(ep: EpisodeEntity, s: QuickSeries, D: DesignStrings, positionMs: Long, durationMs: Long): QuickEpisodeUi {
    val current = ep.remoteId == s.currentId
    val h = s.seen[ep.remoteId]
    val pos = if (current) positionMs else h?.positionMs ?: 0L
    val dur = if (current) durationMs else h?.durationMs ?: 0L
    val done = !current && WatchRules.finished("EPISODE", pos, dur)
    val title = com.ultratv.tv.nativeapp.ui.series.cleanEpisodeTitle(ep.title, s.name, s.name)
    val meta = when {
        current -> D.tuttoQuickWatching
        done -> D.watchedLabel.replaceFirstChar { it.uppercase() }
        dur > 0 && pos > 0 -> D.remainingMin(((dur - pos) / 60_000L).toInt().coerceAtLeast(1))
        else -> movieDuration(TitleCleaner.presentable(ep.duration), D.hourShort.replace("%d", "").trim(), D.minShort.replace("%d", "").trim()).orEmpty()
    }
    return QuickEpisodeUi(
        ep.id, ep.episode, if (title.isEmpty()) D.episodeWord(ep.episode) else "${ep.episode}. $title", meta, ep.image?.takeIf { it.isNotBlank() }, s.art,
        if (done) 1f else if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f, current, done,
    )
}

/** Faixa de episódios por cima da série, que continua tocando. OK no episódio da tela só fecha a faixa. */
@Composable
internal fun QuickEpisodesHost(vm: PlayerViewModel, position: () -> Long, duration: () -> Long, onPick: (EpisodeEntity) -> Unit, onDismiss: () -> Unit) {
    val D = LocalDs.current
    var series by remember { mutableStateOf<QuickSeries?>(null) }
    var chosen by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) { val s = vm.quickSeries(); if (s == null) onDismiss() else series = s }
    BackHandler { onDismiss() }
    val s = series ?: return
    val seasons = remember(s) { QuickEpisodesLogic.seasons(s.episodes, s.currentId) }
    val at = chosen ?: seasons.indexOfFirst { (_, e) -> e.any { it.remoteId == s.currentId } }.coerceAtLeast(0)
    val eps = seasons.getOrNull(at)?.second.orEmpty()
    val cards = remember(s, at, D.lang) { val p = position(); val d = duration(); eps.map { quickEpisodeUi(it, s, D, p, d) } }
    ModalFocusScope(onBack = null) {
        QuickEpisodes(
            seasons.map { D.seasonLabel(it.first) }, at, cards, QuickEpisodesLogic.start(eps, s.currentId), s.name, onTab = { chosen = it },
            onPick = { i -> eps.getOrNull(i)?.let { if (it.remoteId == s.currentId) onDismiss() else onPick(it) } }, onIdle = onDismiss,
        )
    }
}

@Composable
internal fun QuickEpisodes(seasons: List<String>, chosen: Int, cards: List<QuickEpisodeUi>, start: Int, title: String, onTab: (Int) -> Unit, onPick: (Int) -> Unit, onIdle: () -> Unit = {}) =
    QuickFrame(tabs = seasons, chosen = chosen, keys = cards.map { it.id }, cardHeight = EPISODE_H, empty = "", onTab = onTab, onIdle = onIdle, start = start, title = title) { i, mod ->
        cards.getOrNull(i)?.let { c -> EpisodeCard(c, mod) { onPick(i) } }
    }

private val P = DarkPalette
private const val EPISODE_H = 288
private const val IMAGE_H = 174

@Composable
private fun EpisodeCard(c: QuickEpisodeUi, modifier: Modifier, onClick: () -> Unit) {
    FocusSurface(
        onClick = onClick, shape = RoundedCornerShape(Radius.CARD.design), bg = if (c.current) P.nowTint else P.button, focusedBg = P.focusFill, focusedScale = 1f, ringWidth = 5.design,
        modifier = modifier.testTag("quick-episode").width(338.design).fillMaxHeight(),
    ) { f ->
        Column(Modifier.fillMaxSize().padding(14.design)) {
            Box(Modifier.fillMaxWidth().height(IMAGE_H.design).clip(RoundedCornerShape(Radius.ROW.design))) {
                ThumbImage(c.image ?: c.art, "", Modifier.fillMaxSize(), radius = Radius.ROW)
                // Sem imagem própria: a arte da série escurecida, com o número grande, como na tela da série.
                if (c.image == null) Box(Modifier.fillMaxSize().background(Ux.VeilSoft), contentAlignment = Alignment.Center) {
                    Text(c.number.toString(), color = Ux.OnImage, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.DISPLAY.spx, maxLines = 1)
                }
                if (c.fraction > 0f) ProgressLine(
                    c.fraction, Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 12.design, vertical = 10.design).clip(CircleShape), heightPx = 6, track = Ux.GlassEdge,
                )
            }
            Text(
                c.name, color = if (f) P.focusText else P.text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.design, end = 8.design, top = 12.design),
            )
            Text(
                c.meta, color = if (f) P.focusText2 else if (c.current || c.done) P.accentText else P.text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.design),
            )
        }
    }
}
