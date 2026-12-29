package com.ultratv.tv.nativeapp.ui.saver

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import coil3.BitmapImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.repo.CatalogRepository
import com.ultratv.tv.nativeapp.data.repo.TitleCleaner
import com.ultratv.tv.nativeapp.data.sport.GameOfDay
import com.ultratv.tv.nativeapp.data.weather.Sky
import com.ultratv.tv.nativeapp.data.weather.Weather
import com.ultratv.tv.nativeapp.data.weather.WeatherParser
import com.ultratv.tv.nativeapp.data.weather.WeatherRepository
import com.ultratv.tv.nativeapp.i18n.*
import com.ultratv.tv.nativeapp.ui.catalog.PosterItem
import com.ultratv.tv.nativeapp.ui.common.EpgClock
import com.ultratv.tv.nativeapp.ui.common.InputClock
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.LiveBadge
import com.ultratv.tv.nativeapp.ui.design.LocalAnimations
import com.ultratv.tv.nativeapp.ui.design.LocalFocusGlide
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.home.GameOfDayViewModel
import com.ultratv.tv.nativeapp.ui.home.HomeViewModel
import com.ultratv.tv.nativeapp.ui.home.NextUp
import com.ultratv.tv.nativeapp.ui.home.gameFooter
import com.ultratv.tv.nativeapp.ui.sport.TeamCrest
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import javax.inject.Inject

/** Um título no fundo, já com a imagem carregada. */
@Immutable
class SaverSlide(val movie: Boolean, val id: Long, val title: String, val year: Int?, val genre: String?, val rating: Double?, val image: ImageBitmap?)

/** A linha de baixo: uma informação por vez. */
@Immutable
sealed interface SaverStrip {
    data class Channel(val name: String, val programme: String, val hours: String?, val progress: Float?) : SaverStrip
    data class Game(val game: GameOfDay) : SaverStrip
    data class Resume(val title: String, val next: Boolean, val progress: Float?) : SaverStrip
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScreenSaverViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context, prefs: UserPreferencesStore, private val catalog: CatalogRepository, private val weatherRepo: WeatherRepository,
) : ViewModel() {
    data class Setup(val minutes: Int, val sport: Boolean)
    /** Minutos até abrir; 0 = desligado. Null enquanto as preferências não foram lidas. */
    val setup: StateFlow<Setup?> = prefs.flow.map { Setup(if (it.saverOn) it.saverMinutes else 0, it.sportSection) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val weather: StateFlow<Weather?> = prefs.saverPlace.flatMapLatest { p ->
        flow { if (p == null) emit(null) else while (true) { emit(weatherRepo.weather(p)); delay(WEATHER_EVERY_MS) } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Null: sem arte deitada boa, ou a imagem não veio. */
    suspend fun load(movie: Boolean, item: PosterItem): SaverSlide? = try {
        catalog.wideTitle(movie, item.id)?.let { t ->
            val r = ctx.imageLoader.execute(ImageRequest.Builder(ctx).data(t.art).size(1_920, 1_080).scale(coil3.size.Scale.FILL).build())
            val img = (r as? SuccessResult)?.image?.takeIf { SaverRules.fits(it.width, it.height) }
            val bmp: Bitmap? = (img as? BitmapImage)?.bitmap ?: img?.toBitmap()
            bmp?.let { SaverSlide(movie, item.id, t.title, t.year, t.genre, t.rating, it.asImageBitmap()) }
        }
    } catch (e: kotlin.coroutines.cancellation.CancellationException) { throw e } catch (e: Exception) { null }

    private companion object { const val WEATHER_EVERY_MS = 15 * 60_000L }
}

/**
 * Descanso de tela da TV: abre com o app na frente, nada tocando e ninguém no controle. Enquanto conta, segura a tela acesa para a
 * galeria do aparelho não entrar antes; depois de [SaverRules.HOLD_MS] aberto, solta, e a TV descansa como sempre.
 */
@Composable
fun ScreenSaverHost(onPlayer: Boolean, listening: () -> Boolean, onShown: () -> Unit, onOpen: (movie: Boolean, id: Long) -> Unit, vm: ScreenSaverViewModel = hiltViewModel()) {
    val setup by vm.setup.collectAsState()
    var shown by remember { mutableStateOf(false) }
    var hold by remember { mutableStateOf(false) }
    var slide by remember { mutableStateOf<SaverSlide?>(null) }
    val hear by rememberUpdatedState(listening)
    val began by rememberUpdatedState(onShown)
    val open by rememberUpdatedState(onOpen)
    val view = LocalView.current
    DisposableEffect(view, hold) { view.keepScreenOn = hold; onDispose { view.keepScreenOn = false } }

    val owner = LocalLifecycleOwner.current
    val minutes = setup?.minutes ?: 0
    LaunchedEffect(owner, minutes, onPlayer) {
        if (minutes <= 0 || onPlayer) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                var from = SystemClock.uptimeMillis()
                while (true) {
                    while (!shown) {
                        val now = SystemClock.uptimeMillis()
                        val busy = SaverSignals.playing > 0 || hear()
                        if (busy) from = now
                        hold = !busy
                        val left = SaverRules.left(now, maxOf(from, InputClock.lastKeyMs), minutes)
                        if (left <= 0) shown = true else delay(left.coerceAtMost(POLL_MS))
                    }
                    hold = true
                    withTimeoutOrNull(SaverRules.HOLD_MS) { snapshotFlow { shown }.first { !it } }
                    if (shown) { hold = false; snapshotFlow { shown }.first { !it } }
                    from = SystemClock.uptimeMillis()
                }
            } finally { hold = false }
        }
    }
    // App fora da frente ou vídeo aberto: nada de descanso por cima.
    LaunchedEffect(owner) { owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { try { kotlinx.coroutines.awaitCancellation() } finally { shown = false } } }
    LaunchedEffect(onPlayer) { if (onPlayer) shown = false }
    val firstAsk = remember { SaverSignals.askNow.value }
    val ask by SaverSignals.askNow.collectAsState()
    LaunchedEffect(ask) { if (ask != firstAsk && !onPlayer) shown = true }

    if (!shown) return
    val glide = LocalFocusGlide.current
    DisposableEffect(glide) { glide?.hidden = true; onDispose { glide?.hidden = false } }
    DisposableEffect(Unit) {
        began()
        SaverKeys.shared.arm { ok -> val s = slide; shown = false; if (ok && s != null) open(s.movie, s.id) }
        onDispose { SaverKeys.shared.disarm(); slide = null }
    }
    SaverLive(vm, setup?.sport == true, slide) { slide = it }
}

/** Junta os dados do Início; só existe com o descanso aberto. */
@Composable
private fun SaverLive(vm: ScreenSaverViewModel, sport: Boolean, slide: SaverSlide?, onSlide: (SaverSlide) -> Unit) {
    val home: HomeViewModel = hiltViewModel()
    val today by home.moviesToday.collectAsStateWithLifecycle()
    val weekM by home.tmdbMovies.collectAsStateWithLifecycle()
    val weekS by home.tmdbSeries.collectAsStateWithLifecycle()
    val topM by home.topMovies.collectAsStateWithLifecycle()
    val topS by home.topSeries.collectAsStateWithLifecycle()
    val newM by home.latestMovies.collectAsStateWithLifecycle()
    val newS by home.latestSeries.collectAsStateWithLifecycle()
    val channels by home.topChannels.collectAsStateWithLifecycle()
    val resume by home.continueWatching.collectAsStateWithLifecycle()
    val game = if (sport) hiltViewModel<GameOfDayViewModel>().game.collectAsStateWithLifecycle().value else null
    val weather by vm.weather.collectAsStateWithLifecycle()

    val seed = remember { kotlin.random.Random.nextLong() }
    val deck = remember(today, weekM, weekS, topM, topS, newM, newS) {
        val m = (today + weekM + topM).ifEmpty { newM }.distinctBy { it.id }.shuffled(kotlin.random.Random(seed)).map { true to it }
        val s = (weekS + topS).ifEmpty { newS }.distinctBy { it.id }.shuffled(kotlin.random.Random(seed)).map { false to it }
        SaverRules.deck(m, s) { it.first to it.second.id }
    }
    val cards by rememberUpdatedState(deck)
    LaunchedEffect(Unit) {
        val seen = HashSet<Pair<Boolean, Long>>()
        var good = 0
        var since = 0L
        while (true) {
            val next = cards.firstOrNull { (it.first to it.second.id) !in seen }
            if (next == null) {
                // Volta ao começo só se algo apareceu; senão espera títulos novos, sem insistir nos que não têm arte.
                if (good > 0) { seen.clear(); good = 0 }
                delay(EMPTY_MS); continue
            }
            seen += next.first to next.second.id
            val s = vm.load(next.first, next.second)
            if (s == null) { delay(MISS_MS); continue }
            val wait = since + SaverRules.SLIDE_MS - SystemClock.uptimeMillis()
            if (since > 0 && wait > 0) delay(wait)
            onSlide(s); good++; since = SystemClock.uptimeMillis()
        }
    }
    val strips = remember(channels, game, resume) {
        val ch = channels.filter { it.nowTitle != null }.take(2).map { SaverStrip.Channel(it.channel.title.ifBlank { it.channel.name }, it.nowTitle.orEmpty(), it.timeRange, it.progress) }
        val ep = resume.firstOrNull { it.kind == "EPISODE" }?.let { SaverStrip.Resume(TitleCleaner.historyTitle(it.title), NextUp.isNext(it), if (it.durationMs > 0) it.positionMs.toFloat() / it.durationMs else null) }
        listOfNotNull(ch.getOrNull(0), game?.let { SaverStrip.Game(it) }, ep, ch.getOrNull(1))
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(60_000L - System.currentTimeMillis() % 60_000L + 20L); now = System.currentTimeMillis() } }
    var turn by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(SaverRules.STRIP_MS); turn++ } }
    SaverContent(slide, weather, strips, turn, now)
}

/** A tela em si, sem dados próprios. [turn] escolhe a informação da linha de baixo. */
@Composable
internal fun SaverContent(slide: SaverSlide?, weather: Weather?, strips: List<SaverStrip>, turn: Int, nowMs: Long) {
    val D = LocalDs.current
    val fade = if (LocalAnimations.current.motion) FADE_MS else 0
    val (dx, dy) = SaverRules.shift(nowMs / 60_000L)
    Box(Modifier.fillMaxSize().background(Ux.VeilStrong)) {
        Crossfade(slide, animationSpec = tween(fade), label = "saver") { s ->
            Box(Modifier.fillMaxSize().background(Ux.VeilStrong)) {
                s?.image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Ux.VeilSoft, 0.35f to Ux.VeilSoft.copy(alpha = 0.12f), 0.52f to Ux.VeilSoft.copy(alpha = 0.3f), 0.66f to Ux.VeilSoft, 0.86f to Ux.Veil, 1f to Ux.VeilStrong)))
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(0f to Ux.Veil, 0.45f to Ux.VeilSoft.copy(alpha = 0f), start = Offset(Float.POSITIVE_INFINITY, 0f), end = Offset(0f, Float.POSITIVE_INFINITY))))
                if (s != null) SlideText(D, s, Modifier.align(Alignment.BottomStart).padding(start = 90.design, bottom = 210.design).offset(dx.design, -dy.design))
            }
        }
        Column(Modifier.align(Alignment.TopEnd).padding(end = 114.design, top = 54.design).offset(dx.design, dy.design), horizontalAlignment = Alignment.End) {
            Text(EpgClock.wall(nowMs), color = Ux.OnImage, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.CLOCK.spx, lineHeight = Txt.line(Txt.CLOCK).spx, maxLines = 1, softWrap = false)
            Text(day(D, nowMs), color = Ux.OnImage, fontFamily = Manrope, fontSize = Txt.SUBTITLE.spx, maxLines = 1, softWrap = false)
            if (weather != null) WeatherBlock(D, weather, nowMs)
        }
        if (slide != null) Row(Modifier.align(Alignment.BottomEnd).padding(end = 114.design, bottom = 216.design).offset(dx.design, -dy.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.design)) {
            Text(
                "OK", color = Ux.OnImage, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1,
                modifier = Modifier.border(2.design, Ux.OnImage2, RoundedCornerShape(50)).padding(horizontal = 16.design, vertical = 4.design),
            )
            Text(D.saverOpen, color = Ux.OnImage, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1)
        }
        if (strips.isNotEmpty()) Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 90.design, end = 114.design, bottom = 62.design).offset(dx.design, -dy.design)) {
            Box(Modifier.fillMaxWidth().height(2.design).background(Ux.Glass))
            Spacer(Modifier.height(26.design))
            Row(Modifier.fillMaxWidth().height(56.design), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Crossfade(strips[Math.floorMod(turn, strips.size)], animationSpec = tween(fade / 2), label = "saver-strip") { StripRow(D, it, nowMs) } }
                if (strips.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(10.design), modifier = Modifier.padding(start = 40.design)) {
                    val at = Math.floorMod(turn, strips.size)
                    for (i in strips.indices) Box(Modifier.width(if (i == at) 34.design else 8.design).height(8.design).clip(RoundedCornerShape(50)).background(if (i == at) Ux.Accent else Ux.GlassEdge))
                }
            }
        }
    }
}

@Composable
private fun SlideText(D: DesignStrings, s: SaverSlide, modifier: Modifier) {
    Column(modifier.widthIn(max = 1_080.design), verticalArrangement = Arrangement.spacedBy(12.design)) {
        Text(if (s.movie) D.saverMovie else D.saverSeries, color = Ux.OnImage, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1)
        Text(s.title, color = Ux.OnImage, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.DISPLAY.spx, lineHeight = Txt.line(Txt.DISPLAY).spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val meta = listOfNotNull(s.year?.toString(), s.genre?.takeIf { it.isNotBlank() }, s.rating?.takeIf { it > 0 && it <= 10 }?.let { D.saverRating(String.format(D.locale, "%.1f", it)) }).joinToString(" · ")
        if (meta.isNotEmpty()) Text(meta, color = Ux.OnImage2, fontFamily = Manrope, fontSize = Txt.SUBTITLE.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WeatherBlock(D: DesignStrings, w: Weather, nowMs: Long) {
    Row(Modifier.padding(top = 30.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.design)) {
        SkyIcon(w.sky, w.day, 60)
        Text("${w.temp}°", color = Ux.OnImage, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.DISPLAY.spx, maxLines = 1, softWrap = false)
        Column {
            Text(skyName(D, w.sky, w.day), color = Ux.OnImage, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1)
            val more = listOfNotNull(if (w.max != null && w.min != null) D.saverMaxMin(w.max, w.min) else null, w.rain?.let { D.saverRain(it) }).joinToString(" · ")
            if (more.isNotEmpty()) Text(more, color = Ux.OnImage2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, softWrap = false)
        }
    }
    val hours = WeatherParser.nextHours(w, nowMs)
    if (hours.size >= 3) Row(Modifier.padding(top = 26.design), horizontalArrangement = Arrangement.spacedBy(38.design)) {
        for (h in hours) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.design)) {
            Text(EpgClock.wall(h.atMs), color = Ux.OnImage2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, softWrap = false)
            SkyIcon(h.sky, h.day, 40)
            Text("${h.temp}°", color = Ux.OnImage, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun StripRow(D: DesignStrings, s: SaverStrip, nowMs: Long) {
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.design)) {
        when (s) {
            is SaverStrip.Channel -> {
                LiveBadge(D.live.uppercase())
                StripMain(s.name, Modifier.widthIn(max = 460.design)); StripMore(s.programme, Modifier.weight(1f, fill = false))
                s.progress?.let { Bar(it) }
                s.hours?.let { StripMore(it) }
            }
            is SaverStrip.Game -> {
                val m = s.game.match
                if (s.game.live) LiveBadge(D.live.uppercase())
                if (m.home != null && m.away != null) {
                    TeamCrest(m.home, m.homeBadge, 48.design); StripMain("${m.home} x ${m.away}", Modifier.weight(1f, fill = false)); TeamCrest(m.away, m.awayBadge, 48.design)
                } else StripMain(m.title, Modifier.weight(1f, fill = false))
                StripMore(gameFooter(D, s.game, nowMs))
            }
            is SaverStrip.Resume -> {
                Text(if (s.next) D.saverNextEpisode else D.tuttoContinue, color = Ux.OnImage2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
                StripMain(s.title, Modifier.weight(1f, fill = false))
                s.progress?.let { Bar(it) }
            }
        }
    }
}

@Composable
private fun StripMain(text: String, modifier: Modifier = Modifier) =
    Text(text, color = Ux.OnImage, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.SUBTITLE.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)

@Composable
private fun StripMore(text: String, modifier: Modifier = Modifier) =
    Text(text, color = Ux.OnImage2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)

@Composable
private fun Bar(fraction: Float) = Box(Modifier.width(220.design).height(6.design).clip(RoundedCornerShape(50)).background(Ux.Glass)) {
    Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(6.design).background(Ux.Accent))
}

/** « segunda-feira, 28 de dezembro », na ordem do idioma e no fuso escolhido no app. */
private fun day(D: DesignStrings, ms: Long): String =
    SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(D.locale, "EEEEdMMMM"), D.locale).apply { timeZone = EpgClock.timeZone() }.format(Date(ms))

internal fun skyName(D: DesignStrings, s: Sky, day: Boolean): String = when (s) {
    Sky.CLEAR -> if (day) D.saverSkySunny else D.saverSkyClear
    Sky.FEW_CLOUDS -> D.saverSkyFew
    Sky.CLOUDY -> D.saverSkyCloudy
    Sky.FOG -> D.saverSkyFog
    Sky.DRIZZLE -> D.saverSkyDrizzle
    Sky.RAIN -> D.saverSkyRain
    Sky.SNOW -> D.saverSkySnow
    Sky.STORM -> D.saverSkyStorm
}

/** Desenho do tempo: sol ou lua, nuvem, e o que cai dela. */
@Composable
private fun SkyIcon(sky: Sky, day: Boolean, px: Int) {
    val cloud = Ux.OnImage; val soft = Ux.OnImage2
    // No tema claro essas duas cores escurecem, e somem sobre a foto.
    val sun = if (Ux.palette.light) Ux.OnImage else Ux.Warn; val water = if (Ux.palette.light) Ux.OnImage2 else Ux.Info
    Canvas(Modifier.size(px.design)) {
        val u = size.minDimension / 64f
        fun at(x: Float, y: Float) = Offset(x * u, y * u)
        fun moon(x: Float, y: Float, r: Float) {
            val full = Path().apply { addOval(androidx.compose.ui.geometry.Rect(at(x, y), r * u)) }
            val cut = Path().apply { addOval(androidx.compose.ui.geometry.Rect(at(x + r * 0.5f, y - r * 0.35f), r * 0.86f * u)) }
            drawPath(Path().apply { op(full, cut, PathOperation.Difference) }, sun)
        }
        fun puff() {
            drawCircle(cloud, 10f * u, at(20f, 38f)); drawCircle(cloud, 14f * u, at(33f, 31f)); drawCircle(cloud, 10f * u, at(46f, 38f))
            drawRoundRect(cloud, at(12f, 34f), androidx.compose.ui.geometry.Size(42f * u, 14f * u), androidx.compose.ui.geometry.CornerRadius(7f * u))
        }
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, c: androidx.compose.ui.graphics.Color) = drawLine(c, at(x1, y1), at(x2, y2), 3.4f * u, StrokeCap.Round)
        when (sky) {
            Sky.CLEAR -> if (day) {
                drawCircle(sun, 13f * u, at(32f, 32f))
                for (i in 0 until 8) { val a = i * Math.PI / 4; val c = Math.cos(a).toFloat(); val s = Math.sin(a).toFloat(); line(32 + c * 20, 32 + s * 20, 32 + c * 26, 32 + s * 26, sun) }
            } else moon(30f, 33f, 20f)
            Sky.FEW_CLOUDS -> { if (day) drawCircle(sun, 13f * u, at(44f, 22f)) else moon(45f, 21f, 14f); puff() }
            Sky.CLOUDY -> puff()
            Sky.FOG -> { puff(); line(14f, 54f, 50f, 54f, soft); line(20f, 60f, 44f, 60f, soft) }
            Sky.DRIZZLE -> { puff(); line(26f, 53f, 25f, 57f, water); line(40f, 53f, 39f, 57f, water) }
            Sky.RAIN -> { puff(); for (x in listOf(22f, 33f, 44f)) line(x, 52f, x - 3f, 60f, water) }
            Sky.SNOW -> { puff(); for (x in listOf(22f, 33f, 44f)) drawCircle(cloud, 2.6f * u, at(x, 56f)) }
            Sky.STORM -> { puff(); drawPath(Path().apply { moveTo(35f * u, 44f * u); lineTo(26f * u, 55f * u); lineTo(32f * u, 55f * u); lineTo(29f * u, 63f * u); lineTo(40f * u, 51f * u); lineTo(34f * u, 51f * u); close() }, sun) }
        }
    }
}

private const val POLL_MS = 10_000L
private const val FADE_MS = 900
private const val MISS_MS = 400L
private const val EMPTY_MS = 3_000L
