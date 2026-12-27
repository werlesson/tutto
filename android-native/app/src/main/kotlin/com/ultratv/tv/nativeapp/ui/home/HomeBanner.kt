package com.ultratv.tv.nativeapp.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.sport.GameOfDay
import com.ultratv.tv.nativeapp.data.sport.SportHubLogic
import com.ultratv.tv.nativeapp.data.tmdb.TmdbKind
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.featuredBadge
import com.ultratv.tv.nativeapp.i18n.heroPageOf
import com.ultratv.tv.nativeapp.i18n.homeMoreInfo
import com.ultratv.tv.nativeapp.i18n.sportRemind
import com.ultratv.tv.nativeapp.i18n.tuttoBannerChannel
import com.ultratv.tv.nativeapp.i18n.tuttoBannerGame
import com.ultratv.tv.nativeapp.i18n.tuttoBannerMovie
import com.ultratv.tv.nativeapp.i18n.tuttoBannerNext
import com.ultratv.tv.nativeapp.i18n.tuttoBannerNow
import com.ultratv.tv.nativeapp.i18n.tuttoBannerSeries
import com.ultratv.tv.nativeapp.i18n.tuttoGameSee
import com.ultratv.tv.nativeapp.i18n.tuttoUntil
import com.ultratv.tv.nativeapp.ui.common.RequestInitialFocus
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.BackdropImage
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.LiveBadge
import com.ultratv.tv.nativeapp.ui.design.LocalAnimations
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.NoTextWrap
import com.ultratv.tv.nativeapp.ui.design.PillButton
import com.ultratv.tv.nativeapp.ui.design.PosterImage
import com.ultratv.tv.nativeapp.ui.design.Radius
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.ThumbImage
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.design.startToEndBrush
import com.ultratv.tv.nativeapp.ui.sport.TeamCrest

/** Banner do Início na TV: um grande e, à direita, o próximo. No máximo quatro, e nenhum troca sozinho. */
@Immutable
internal sealed interface HomeBanner {
    /** Um de cada tipo: a posição se mantém mesmo quando o conteúdo muda (placar, outro filme no ar). */
    val key: String

    data class Last(val card: ChannelCardUi) : HomeBanner { override val key get() = "last" }
    data class Game(val g: GameOfDay) : HomeBanner { override val key get() = "game" }
    data class OnNow(val m: NowMovieUi) : HomeBanner { override val key get() = "now" }
    /** [weekly] = da semana; senão, o destaque da própria lista. */
    data class Title(val h: HeroItem, val weekly: Boolean) : HomeBanner { override val key get() = "title" }
}

/** Título da semana; [loaded] falso = ainda procurando (o lugar do próximo banner fica guardado). */
@Immutable
data class WeekUi(val loaded: Boolean = false, val item: HeroItem? = null)

/** Série num dia, filme no outro. */
internal fun weekIsSeries(epochDay: Long): Boolean = Math.floorMod(epochDay, 2L) == 0L

/** Os cinco primeiros da semana se revezam; os seguintes a ele servem se faltar a arte. */
internal fun <T> weekPick(list: List<T>, epochDay: Long): List<T> {
    val top = list.take(5)
    if (top.isEmpty()) return top
    val at = Math.floorMod(Math.floorDiv(epochDay, 2L), top.size.toLong()).toInt()
    return (top.drop(at) + top.take(at)).take(3)
}

/** Continuar, jogo, filme no ar e título. Sem último canal, o destaque vem na frente. */
internal fun homeBanners(last: ChannelCardUi?, game: GameOfDay?, nowMovies: List<NowMovieUi>, week: WeekUi, hero: HeroItem?): List<HomeBanner> {
    val own = hero?.let { HomeBanner.Title(it, weekly = false) }
    val weekly = week.item?.let { HomeBanner.Title(it, weekly = true) }
    // O filme do último canal já está no Continuar.
    val films = nowMovies.filter { it.channel.id != last?.channel?.id }
    val now = (films.firstOrNull { it.backdrop != null } ?: films.firstOrNull())?.let(HomeBanner::OnNow)
    val g = game?.let(HomeBanner::Game)
    return if (last != null) listOfNotNull(HomeBanner.Last(last), g, now, weekly ?: own.takeIf { week.loaded }) else listOfNotNull(own ?: weekly, g, now)
}

/** Com o controle no cartão da direita, um banner que chega depois não toma o lugar do que está ali: o OK vale para o que se vê. */
internal fun holdOrder(held: List<String>, now: List<HomeBanner>): List<HomeBanner> {
    val byKey = now.associateBy { it.key }
    return if (held.isNotEmpty() && held.all { it in byKey }) held.map(byKey::getValue) else now
}

@Composable
internal fun HomeBanners(
    all: List<HomeBanner>, waiting: Boolean, extras: State<Map<String, HeroExtras>>, hideScore: Boolean, clock: State<Long>,
    takeFocus: Boolean, onFocused: () -> Unit, onFocusTop: () -> Unit, topFocused: Boolean, modifier: Modifier,
    onPlay: (ChannelEntity) -> Unit, onGame: (GameOfDay) -> Unit, onWatch: (HeroItem) -> Unit, onInfo: (HeroItem) -> Unit,
    /** Ocupa o lado quando não há próximo banner. */
    aside: (@Composable (Modifier) -> Unit)? = null,
) {
    val entry = com.ultratv.tv.nativeapp.ui.common.LocalScreenEntry.current
    var current by rememberSaveable { mutableStateOf<String?>(null) }
    // Abrir o Início começa no primeiro; voltar do que o banner abriu continua nele.
    remember { if (entry?.comingBack != true) current = null; true }
    var sideFocused by remember { mutableStateOf(false) }
    val held = remember { arrayOf(emptyList<String>()) }
    val list = if (sideFocused) holdOrder(held[0], all) else all
    held[0] = list.map { it.key }
    if (list.isEmpty()) return
    val index = list.indexOfFirst { it.key == current }.coerceAtLeast(0)
    val shown = list[index]
    val next = if (list.size > 1) list[(index + 1) % list.size] else null

    val main = remember { FocusRequester() }
    var moves by remember { mutableIntStateOf(0) }
    val go: (Int) -> Unit = { to -> current = list[to].key; moves++ }
    // O banner trocou: o foco vai para o botão principal dele, assim que ele existir.
    LaunchedEffect(moves) {
        if (moves == 0) return@LaunchedEffect
        repeat(12) { withFrameNanos { }; if (runCatching { main.requestFocus() }.getOrDefault(false)) return@LaunchedEffect }
    }
    BackHandler(enabled = topFocused && index > 0) { go(0) }

    Row(
        modifier.onPreviewKeyEvent { e ->
            val step = if (list.size > 1) heroKeyStep(e.nativeKeyEvent.keyCode) else null
            if (step != null && e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0) go(heroStep(index, list.size, step))
            step != null
        },
        horizontalArrangement = Arrangement.spacedBy(28.design),
    ) {
        val anim = LocalAnimations.current
        val enter = remember(shown.key) { Animatable(if (moves > 0 && anim.motion) 0f else 1f) }
        LaunchedEffect(shown.key) { enter.animateTo(1f, androidx.compose.animation.core.tween(320, easing = com.ultratv.tv.nativeapp.ui.design.MotionMath.Slide)) }
        Box(Modifier.weight(1f).fillMaxHeight().graphicsLayer { val v = enter.value; alpha = 0.2f + 0.8f * v; translationX = (1f - v) * 90.design.toPx() }) {
            key(shown.key) {
                val m = Modifier.fillMaxSize()
                when (shown) {
                    is HomeBanner.Last -> LastChannelHero(shown.card, takeFocus, onFocused, onFocusTop, m, main, onPlay)
                    is HomeBanner.Game -> GameHero(shown.g, hideScore, clock, takeFocus, onFocused, onFocusTop, m, main, onGame)
                    is HomeBanner.OnNow -> OnNowHero(shown.m, takeFocus, onFocused, onFocusTop, m, main, onPlay)
                    is HomeBanner.Title -> TitleHero(shown, extras, takeFocus, onFocused, onFocusTop, m, main, onWatch, onInfo)
                }
            }
            if (list.size > 1) Dots(index, list.size)
        }
        val side = Modifier.width(420.design).fillMaxHeight()
        if (next != null) {
            val direct = (next as? HomeBanner.Game)?.g?.takeIf { it.live && it.channel != null }
            FocusSurface(
                onClick = { if (direct != null) onGame(direct) else go((index + 1) % list.size) }, shape = HomeTopShape, bg = Ux.Card,
                focusedBg = if (next is HomeBanner.Game) Ux.Cta else Ux.Card, focusedScale = 1.02f, ringWidth = 5.design,
                modifier = side.onFocusChanged { sideFocused = it.isFocused; if (it.isFocused) onFocusTop() },
            ) { f -> if (next is HomeBanner.Game) GameCardBody(next.g, hideScore, clock, f, direct != null) else NextBody(next) }
        } else if (waiting) HomeTopPlaceholder(side) else aside?.invoke(side)
    }
}

@Composable
private fun BoxScope.Dots(index: Int, count: Int) {
    val label = LocalDs.current.heroPageOf(index + 1, count)
    Row(
        Modifier.align(Alignment.BottomEnd).padding(end = 24.design, bottom = 20.design).semantics { contentDescription = label }
            .clip(RoundedCornerShape(50)).background(Ux.VeilSoft).padding(horizontal = 16.design, vertical = 12.design),
        horizontalArrangement = Arrangement.spacedBy(10.design),
    ) { repeat(count) { i -> Box(Modifier.height(10.design).width(if (i == index) 34.design else 10.design).clip(RoundedCornerShape(50)).background(if (i == index) Color.White else Color.White.copy(alpha = 0.4f))) } }
}

private val NextScrim = Brush.verticalGradient(0f to Ux.VeilSoft, 0.35f to Color.Transparent, 1f to Ux.VeilStrong)

/** O próximo banner, no cartão da direita: arte, selo e nome. */
@Composable
private fun NextBody(b: HomeBanner) = NoTextWrap {
    val D = LocalDs.current
    val size = DpSize(420.design, 384.design)
    Box(Modifier.fillMaxSize()) {
        when (b) {
            is HomeBanner.Last -> ChannelMark(b.card.channel, Modifier.align(Alignment.TopCenter).padding(top = 76.design).size(width = 190.design, height = 130.design))
            is HomeBanner.OnNow -> NextArt(b.m.backdrop, b.m.poster.poster, b.m.poster.title, size)
            is HomeBanner.Title -> NextArt(b.h.backdrop, b.h.poster, b.h.title, size)
            is HomeBanner.Game -> Unit
        }
        Box(Modifier.fillMaxSize().background(NextScrim))
        Row(Modifier.fillMaxWidth().padding(horizontal = 28.design, vertical = 26.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(D.tuttoBannerNext, color = Color.White, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1)
            DIcon(Icons.Arrow, 26.design, Color.White, strokeWidth = 2.4f)
        }
        val (badge, title, meta) = when (b) {
            is HomeBanner.Last -> Triple(D.live, b.card.nowTitle ?: b.card.channel.title, b.card.channel.title.takeIf { b.card.nowTitle != null })
            is HomeBanner.OnNow -> Triple(D.tuttoBannerNow, b.m.poster.title, D.tuttoUntil(b.m.channel.title, b.m.until))
            is HomeBanner.Title -> Triple(titleBadge(b), b.h.title, b.h.meta.ifEmpty { null })
            is HomeBanner.Game -> Triple("", "", null)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(28.design), verticalArrangement = Arrangement.spacedBy(8.design)) {
            if (b is HomeBanner.Title) AccentBadge(badge) else LiveBadge(badge.uppercase())
            Text(title, color = Color.White, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.SUBTITLE.spx, lineHeight = Txt.line(Txt.SUBTITLE).spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (meta != null) Text(meta, color = Ux.OnImage2, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NextArt(backdrop: String?, poster: String?, title: String, size: DpSize) {
    if (backdrop != null) BackdropImage(backdrop, Modifier.fillMaxSize(), decodeSize = size) else if (poster != null) ThumbImage(poster, title, Modifier.fillMaxSize(), radius = Radius.CARD, decodeSize = size)
}

@Composable
private fun AccentBadge(text: String) = Text(
    text.uppercase(), color = Ux.OnAccent, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1, softWrap = false,
    modifier = Modifier.clip(RoundedCornerShape(50)).background(Ux.Accent).padding(horizontal = 14.design, vertical = 5.design),
)

@Composable
private fun titleBadge(b: HomeBanner.Title): String = LocalDs.current.let { D ->
    if (!b.weekly) D.featuredBadge else if (b.h.kind == HeroItem.Kind.SERIES) D.tuttoBannerSeries else D.tuttoBannerMovie
}

/** Botão principal de um banner: recebe o foco ao abrir o Início e a cada troca. */
@Composable
private fun MainButton(label: String, icon: String?, requester: FocusRequester, takeFocus: Boolean, onFocused: () -> Unit, onFocusTop: () -> Unit, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    if (takeFocus) RequestInitialFocus(requester, hasFocus = { focused })
    PillButton(
        label, onClick = onClick, heightPx = 72, hPadPx = 32, fontPx = Txt.BODY, weight = FontWeight.Bold, iconPath = icon, iconFill = icon != null,
        modifier = Modifier.focusRequester(requester).onFocusChanged { focused = it.isFocused; if (it.isFocused) { onFocused(); onFocusTop() } },
    )
}

/** Banner com arte deitada à direita e o texto à esquerda. Sem arte, a capa inteira. */
@Composable
private fun ArtHero(backdrop: String?, poster: String?, title: String, kind: TmdbKind, modifier: Modifier, content: @Composable () -> Unit) = NoTextWrap {
    Box(modifier.clip(HomeTopShape).background(Ux.Tone)) {
        if (backdrop != null) BackdropImage(backdrop, Modifier.fillMaxSize(), decodeSize = DpSize(1232.design, 693.design), alignment = com.ultratv.tv.nativeapp.ui.design.FACES)
        else PosterImage(poster, title, Modifier.align(Alignment.CenterEnd).padding(end = 120.design).height(330.design).width(220.design), radius = Radius.ROW, kind = kind)
        val shade = Ux.Bg
        Box(Modifier.fillMaxSize().background(startToEndBrush(0f to shade.copy(alpha = 0.92f), 0.34f to shade.copy(alpha = 0.8f), 0.56f to shade.copy(alpha = 0.36f), 0.8f to Color.Transparent)))
        Column(
            Modifier.align(Alignment.CenterStart).fillMaxHeight().width(720.design).padding(horizontal = 44.design, vertical = 30.design),
            verticalArrangement = Arrangement.spacedBy(12.design, Alignment.CenterVertically),
        ) { content() }
    }
}

@Composable
private fun TitleHero(
    b: HomeBanner.Title, extras: State<Map<String, HeroExtras>>, takeFocus: Boolean, onFocused: () -> Unit, onFocusTop: () -> Unit, modifier: Modifier, main: FocusRequester,
    onWatch: (HeroItem) -> Unit, onInfo: (HeroItem) -> Unit,
) {
    val D = LocalDs.current
    val h = b.h
    ArtHero(h.backdrop, h.poster, h.title, if (h.kind == HeroItem.Kind.SERIES) TmdbKind.TV else TmdbKind.MOVIE, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.design)) { AccentBadge(titleBadge(b)); HeroInfoRow(h, extras) }
        HeroTitle(h, extras)
        HeroPlot(h, extras)
        Row(Modifier.padding(top = 6.design), horizontalArrangement = Arrangement.spacedBy(14.design)) {
            MainButton(D.watch, Icons.Play, main, takeFocus, onFocused, onFocusTop) { onWatch(h) }
            PillButton(D.homeMoreInfo, onClick = { onInfo(h) }, heightPx = 72, hPadPx = 28, fontPx = Txt.BODY, weight = FontWeight.Bold, modifier = Modifier.onFocusChanged { if (it.isFocused) onFocusTop() })
        }
    }
}

@Composable
private fun OnNowHero(m: NowMovieUi, takeFocus: Boolean, onFocused: () -> Unit, onFocusTop: () -> Unit, modifier: Modifier, main: FocusRequester, onPlay: (ChannelEntity) -> Unit) {
    val D = LocalDs.current
    val meta = remember(m.poster) { heroMeta(m.poster.year, null, m.poster.rating) }
    ArtHero(m.backdrop, m.poster.poster, m.poster.title, TmdbKind.MOVIE, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.design)) {
            LiveBadge(D.tuttoBannerNow.uppercase())
            Text(D.tuttoUntil(m.channel.title, m.until), color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BannerTitle(m.poster.title)
        if (meta.isNotEmpty()) Text(meta, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1)
        Box(Modifier.padding(top = 6.design)) { MainButton(D.tuttoBannerChannel, Icons.Play, main, takeFocus, onFocused, onFocusTop) { onPlay(m.channel) } }
    }
}

@Composable
private fun BannerTitle(text: String) = Text(
    text, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.HEADLINE.spx, lineHeight = Txt.line(Txt.HEADLINE).spx, maxLines = 2, overflow = TextOverflow.Ellipsis,
)

@Composable
private fun GameHero(
    g: GameOfDay, hideScore: Boolean, clock: State<Long>, takeFocus: Boolean, onFocused: () -> Unit, onFocusTop: () -> Unit, modifier: Modifier, main: FocusRequester,
    onGame: (GameOfDay) -> Unit,
) = NoTextWrap {
    val D = LocalDs.current
    val m = g.match
    val watch = g.live && g.channel != null
    Box(modifier.clip(HomeTopShape).background(startToEndBrush(0f to Ux.Card, 0.55f to Ux.Card, 1f to Ux.NowTint))) {
        Row(Modifier.align(Alignment.CenterEnd).padding(end = 60.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.design)) {
            BannerTeam(m.home.orEmpty(), m.homeBadge)
            Text(
                if (g.live && !hideScore && m.hasScore) "${m.homeScore} – ${m.awayScore}" else "×", color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.DISPLAY.spx, maxLines = 1, softWrap = false,
            )
            BannerTeam(m.away.orEmpty(), m.awayBadge)
        }
        Column(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(600.design).padding(start = 44.design), verticalArrangement = Arrangement.spacedBy(14.design, Alignment.CenterVertically)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.design)) {
                if (g.live) LiveBadge(listOfNotNull(D.live, SportHubLogic.minuteOf(m)).joinToString(" · "))
                if (g.mine) DIcon(Icons.Heart, 26.design, Ux.AccentInk, fill = true)
                Text(g.league, color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BannerTitle("${m.home.orEmpty()} x ${m.away.orEmpty()}")
            Text(gameFooter(D, g, clock.value), color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.padding(top = 6.design)) {
                MainButton(if (watch) D.tuttoBannerGame else if (g.entry != null) D.sportRemind else D.tuttoGameSee, Icons.Play.takeIf { watch }, main, takeFocus, onFocused, onFocusTop) { onGame(g) }
            }
        }
    }
}

@Composable
private fun BannerTeam(name: String, badge: String?) = Column(Modifier.width(150.design), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.design)) {
    TeamCrest(name, badge, 104.design)
    Text(name, color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
