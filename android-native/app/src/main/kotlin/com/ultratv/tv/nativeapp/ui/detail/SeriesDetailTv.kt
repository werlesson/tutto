package com.ultratv.tv.nativeapp.ui.detail

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.ultratv.tv.nativeapp.i18n.versionEpisodesSuffix
import com.ultratv.tv.nativeapp.i18n.versionSeriesNote
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import com.ultratv.tv.nativeapp.ui.design.riseIn
import com.ultratv.tv.nativeapp.ui.design.startToEndBrush
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.data.downloads.DownloadEntity
import com.ultratv.tv.nativeapp.data.db.EpisodeEntity
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.data.repo.TitleCleaner
import com.ultratv.tv.nativeapp.data.tmdb.ExternalRatings
import com.ultratv.tv.nativeapp.data.tmdb.TmdbTrailer
import com.ultratv.tv.nativeapp.ui.trailer.TrailerPlayer
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.longPressDownload
import com.ultratv.tv.nativeapp.i18n.trailerLabel
import com.ultratv.tv.nativeapp.ui.common.RequestInitialFocus
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.ChoiceDialog
import com.ultratv.tv.nativeapp.ui.design.DarkPalette
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.ProgressLine
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.ThumbImage
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.designT
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.downloads.DownloadActionsViewModel
import com.ultratv.tv.nativeapp.ui.downloads.DownloadStrings
import com.ultratv.tv.nativeapp.ui.movies.movieDuration
import com.ultratv.tv.nativeapp.i18n.similarTitles
import com.ultratv.tv.nativeapp.ui.series.cleanEpisodeTitle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Radius

/** Tout ce dont la fiche série (télécommande) a besoin, déjà calculé par l'écran parent. */
class SeriesDetailData(
    val series: SeriesEntity,
    val episodes: List<EpisodeEntity>,
    val seasons: List<Int>,
    val activeSeason: Int?,
    val target: EpisodeEntity?,
    val resuming: Boolean,
    val progress: Map<String, WatchHistoryEntity>,
    val traktSeen: Set<String>,
    val ratings: ExternalRatings?,
    val trailerUrl: String?,
    val downloads: Map<String, DownloadEntity>,
    val loading: Boolean,
    /** Cause de l'échec du chargement des épisodes ; affichée (avec « Réessayer ») seulement quand aucun épisode n'est connu. */
    val episodesError: com.ultratv.tv.nativeapp.data.net.SyncErrorKind? = null,
    /** Logo officiel de la série (Fanart.tv) : remplace le titre texte une fois chargé ; null = titre texte. */
    val logo: String? = null,
    /** « Prochain épisode : S2 É5 · titre · date » / « Dernier épisode diffusé… » / « Série terminée » (TVmaze) ; null = rien. */
    val episodeLine: String? = null,
    /** Versions (copies) de la série : null = une seule copie, aucune rangée ; sinon les saisons et épisodes affichés sont ceux de la version choisie. */
    val versions: VersionsUi? = null,
    /** Copie d'où l'on vient : « Ma liste » lui reste attachée quelle que soit la version affichée ; null = la série affichée. */
    val favoriteRemoteId: String? = null,
    /** Séries parecidas que existem na lista ; vazio = sem a fileira. */
    val similar: List<SeriesEntity> = emptyList(),
)

/**
 * Fiche série pour télécommande (version liée à Hilt) : branche le favori, Trakt et les téléchargements sur la mise en page
 * [SeriesDetailTvContent], qui ne dépend d'aucun ViewModel.
 */
@Composable
fun SeriesDetailTv(
    data: SeriesDetailData,
    onSeason: (Int) -> Unit,
    onPlayTarget: () -> Unit,
    onPlayEpisode: (EpisodeEntity) -> Unit,
    onOpenPerson: (String) -> Unit,
    dlVm: DownloadActionsViewModel,
    dlStrings: DownloadStrings,
    onBack: () -> Unit = {},
    onRetryEpisodes: () -> Unit = {},
    onSelectVersion: (String) -> Unit = {},
    onOpenSeries: (Long) -> Unit = {},
) {
    val series = data.series
    SeriesDetailTvContent(
        data = data, onSeason = onSeason, onPlayTarget = onPlayTarget, onPlayEpisode = onPlayEpisode, onOpenPerson = onOpenPerson, onBack = onBack,
        onRetryEpisodes = onRetryEpisodes, onSelectVersion = onSelectVersion, onOpenSeries = onOpenSeries,
        onLongPressEpisode = { ep -> val d = data.downloads[ep.remoteId]; if (d != null) dlVm.act(d, dlStrings) else dlVm.downloadEpisode(series, ep, dlStrings) },
        downloadLabel = dlStrings.downloadSeason,
        onDownloadSeason = { dlVm.downloadSeason(series, data.episodes.filter { it.season == data.activeSeason }, dlStrings) },
        favorite = { FavoriteIconButton("SERIES", data.favoriteRemoteId ?: series.remoteId) },
        trakt = { com.ultratv.tv.nativeapp.ui.trakt.TraktSeriesButton(series, data.episodes, data.activeSeason) },
    )
}

/** Onde ficam as peças da ficha da série (px da maquete). */
private object SeriesLayout {
    /** A arte e os textos ; abaixo começam as temporadas, com os episódios à mostra na beira da tela. */
    const val HEADER = 768
    /** Com o foco nos episódios, as temporadas sobem até aqui. */
    const val TABS_TOP = 150
    const val EPISODE_W = 420
    const val SIDE = 72
}

/**
 * Ficha da série : abre com a arte inteira, o resumo e o botão de assistir ; as temporadas e os episódios aparecem na beira de
 * baixo. Ao descer, eles sobem e a arte escurece. Depois deles vêm baixar a temporada e o elenco.
 */
@OptIn(ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun SeriesDetailTvContent(
    data: SeriesDetailData,
    onSeason: (Int) -> Unit,
    onPlayTarget: () -> Unit,
    onPlayEpisode: (EpisodeEntity) -> Unit,
    onOpenPerson: (String) -> Unit,
    onBack: () -> Unit,
    onLongPressEpisode: (EpisodeEntity) -> Unit,
    downloadLabel: String,
    onDownloadSeason: () -> Unit,
    onRetryEpisodes: () -> Unit = {},
    favorite: @Composable () -> Unit,
    trakt: @Composable () -> Unit,
    onSelectVersion: (String) -> Unit = {},
    onOpenSeries: (Long) -> Unit = {},
) {
    val series = data.series
    val versions = data.versions
    var versionsPanel by remember { mutableStateOf(false) }
    val D = LocalDs.current
    val M = com.ultratv.tv.nativeapp.ui.mobile.LocalMobileStrings.current
    val scope = rememberCoroutineScope()
    val playRequester = remember { FocusRequester() }
    val firstBtn = remember { FocusRequester() }
    var playFocused by remember { mutableStateOf(false) }
    // Focus initial : « Reprendre » ; sans lui, le premier bouton de la rangée (bande-annonce, sinon favori).
    // Clé = le TITRE (commune à toutes ses copies) et « épisode à reprendre connu une première fois » : choisir une version
    // (épisodes rechargés, cible un instant absente) ne rejoue pas le focus initial et ne l'arrache pas à la puce choisie.
    val titleKey = series.groupKey.ifBlank { series.remoteId }
    var targetSeen by remember(titleKey) { mutableStateOf(false) }
    if (data.target != null) targetSeen = true
    // Episódios ainda chegando : o botão de assistir já está no lugar, com o foco nele, e só ganha o número do episódio depois.
    val playShown = data.target != null || (data.loading && data.episodes.isEmpty())
    var pageFocused by remember { mutableStateOf(false) }
    RequestInitialFocus(if (playShown) playRequester else firstBtn, hasFocus = { playFocused }, key = titleKey to targetSeen)
    // A série não tem episódios : o botão saiu e levou o foco junto.
    LaunchedEffect(playShown) { if (!playShown) { androidx.compose.runtime.withFrameNanos { }; if (!pageFocused) runCatching { firstBtn.requestFocus() } } }

    val shown = remember(data.episodes, data.activeSeason) { data.episodes.filter { it.season == data.activeSeason } }
    val T = TitleCleaner
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr

    // Entrada na fileira : o último episódio visto com o foco, senão o que falta terminar, senão o primeiro.
    var lastIdx by remember(data.activeSeason) { mutableStateOf<Int?>(null) }
    val entryIdx = (lastIdx ?: entryIndexOf(shown, data.target)).coerceIn(0, (shown.size - 1).coerceAtLeast(0))
    val entryNow by rememberUpdatedState(entryIdx)
    val listState = rememberLazyListState()
    val entry = remember { FocusRequester() }
    val seasonEntry = remember { FocusRequester() }
    val barReq = remember { FocusRequester() }
    // Bande-annonce : clé YouTube (TMDB), lue dans l'appli par le lecteur intégré.
    val trailerKey = remember(data.trailerUrl) { data.trailerUrl?.let(TmdbTrailer::keyOf) }
    var trailerOpen by remember { mutableStateOf(false) }

    suspend fun focusEntry() {
        androidx.compose.runtime.withFrameNanos { }
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == entryNow }) listState.scrollToItem(entryNow)
        repeat(10) {
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { entry.requestFocus() }.getOrDefault(false)) return
            delay(40)
        }
    }
    fun focusTop(): Boolean = runCatching { (if (playShown) playRequester else firstBtn).requestFocus() }.getOrDefault(false)

    // Nouvelle saison : la rangée repart de son point d'entrée (la reprise si elle y est, sinon le début).
    LaunchedEffect(data.activeSeason, shown.isEmpty()) { if (shown.isNotEmpty()) listState.scrollToItem(entryNow) }

    // ─── Rolagem em tempos : topo (arte), episódios e, no fim, as séries parecidas. A rolagem automática até o item em foco fica desligada na coluna. ───
    val anim = com.ultratv.tv.nativeapp.ui.design.LocalAnimations.current
    val scroll = rememberScrollState()
    var headerPx by remember { mutableIntStateOf(0) }
    var down by remember { mutableStateOf(false) }
    val tabsTop = with(LocalDensity.current) { SeriesLayout.TABS_TOP.design.roundToPx() }
    var atSimilar by remember { mutableStateOf(false) }
    val endPx = if (atSimilar) scroll.maxValue else 0
    LaunchedEffect(down, headerPx, atSimilar, endPx) {
        val to = if (!down) 0 else if (atSimilar) endPx else (headerPx - tabsTop).coerceAtLeast(0)
        if (scroll.value != to) {
            if (anim.motion) scroll.animateScrollTo(to, androidx.compose.animation.core.tween(440, easing = com.ultratv.tv.nativeapp.ui.design.MotionMath.Out)) else scroll.scrollTo(to)
        }
    }
    // De 0 (arte à mostra) a 1 (episódios em cima) ; lu só ao desenhar.
    val gone = { val span = (headerPx - tabsTop).coerceAtLeast(1); (scroll.value.toFloat() / span).coerceIn(0f, 1f) }
    val rowSpec = androidx.compose.foundation.gestures.LocalBringIntoViewSpec.current
    val bg = Ux.Bg

    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(bg).onFocusChanged { pageFocused = it.hasFocus }) {
        val lowerMin = maxHeight - SeriesLayout.TABS_TOP.design
        DetailBackdrop(series.backdrop, series.poster, T.tidy(series.title), posterAlign = Alignment.TopEnd, posterTop = 70.design)
        // Véus : texto legível à esquerda, passagem suave para os episódios embaixo ; escurece mais ao descer.
        Box(Modifier.fillMaxSize().background(startToEndBrush(0f to bg, 0.3f to bg.copy(alpha = 0.86f), 0.5f to bg.copy(alpha = 0.36f), 0.72f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0.42f to Color.Transparent, 0.72f to bg.copy(alpha = 0.84f), 0.9f to bg)))
        Box(Modifier.fillMaxSize().drawBehind { val k = gone(); if (k > 0f) drawRect(bg, alpha = 0.8f * k) })
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides StillSpec) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                // ─── Topo ───
                Box(
                    Modifier.fillMaxWidth().heightIn(min = SeriesLayout.HEADER.design).onSizeChanged { headerPx = it.height }
                        .graphicsLayer { alpha = 1f - (gone() * 1.5f).coerceAtMost(1f); compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha }
                        .onFocusChanged { if (it.hasFocus) down = false }
                        // Baixo, saindo do topo : direto no episódio a ver, e não na temporada.
                        .focusProperties {
                            exit = { dir ->
                                if (dir == FocusDirection.Down && shown.isNotEmpty()) { scope.launch { focusEntry() }; FocusRequester.Cancel } else FocusRequester.Default
                            }
                        }
                        .focusGroup(),
                ) {
                    V2BackButton(M.a11yBack, onBack, Modifier.padding(start = SeriesLayout.SIDE.design, top = 56.design).testTag("dt-back"))
                    Column(
                        Modifier.align(Alignment.BottomStart).padding(start = SeriesLayout.SIDE.design, top = 136.design, bottom = 40.design).width(860.design).riseIn(),
                        verticalArrangement = Arrangement.spacedBy(18.design),
                    ) {
                        TitleLogo(data.logo, T.tidy(series.title), maxWidth = 700.design, maxHeight = 170.design) {
                            Text(T.tidy(series.title), color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.DISPLAY.spx, lineHeight = Txt.line(Txt.DISPLAY).spx, letterSpacing = (-1).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        val line = remember(series.id, series.year, series.genre, data.seasons.size, data.episodes.size, data.ratings, series.rating, D.lang) {
                            buildInfoLine(
                                series.year?.toString(), T.presentable(series.genre),
                                if (data.seasons.isEmpty()) null else D.seasonsCount(data.seasons.size),
                                data.ratings, series.rating?.takeIf { it > 0.0 && it <= 10.0 },
                            )
                        }
                        val meta = (line.texts + listOfNotNull(line.imdb, line.rt?.let { "🍅 $it" }, series.lang.takeIf { it.isNotBlank() }?.uppercase(), versions?.selected?.badge?.let { D.versionEpisodesSuffix(it) })).joinToString(" · ")
                        if (meta.isNotEmpty()) Text(meta, color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        data.episodeLine?.let { Text(it, color = Ux.AccentInk, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        T.presentable(series.plot)?.let {
                            Text(it, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                        Row(Modifier.padding(top = 6.design).focusGroup(), horizontalArrangement = Arrangement.spacedBy(12.design), verticalAlignment = Alignment.CenterVertically) {
                            if (playShown) V2Pill(
                                data.target.let { t -> if (t == null) D.watch else if (data.resuming) D.resumeEpisode(t.season, t.episode) else D.playEpisodeLabel(t.season, t.episode) },
                                { if (data.target != null) onPlayTarget() }, primary = true, heightPx = 62, fontPx = Txt.CAPTION, hPadPx = 28, iconPath = Icons.Play, iconFill = true,
                                modifier = Modifier.testTag("dt-primary").focusRequester(playRequester).onFocusChanged { playFocused = it.isFocused },
                            )
                            if (trailerKey != null) V2Pill(D.trailerLabel, { trailerOpen = true }, heightPx = 62, fontPx = Txt.CAPTION, hPadPx = 26, modifier = Modifier.testTag("dt-trailer").focusRequester(firstBtn).onFocusChanged { if (!playShown) playFocused = it.isFocused })
                            Box(if (trailerKey == null) Modifier.focusRequester(firstBtn).onFocusChanged { if (!playShown) playFocused = it.hasFocus }.focusGroup() else Modifier) { favorite() }
                            trakt()
                        }
                        // Versions : « Version · N disponibles » sous les boutons, puis la note (rien s'il n'y a qu'une copie).
                        if (versions != null) VersionGroup(
                            versions, onSelect = onSelectVersion, onOpenAll = { versionsPanel = true }, note = D.versionSeriesNote,
                            modifier = Modifier.fillMaxWidth().focusGroup(), chipMaxWidth = 200.design,
                        )
                    }
                }

                // ─── Temporadas e episódios ───
                Column(
                    Modifier.fillMaxWidth().heightIn(min = lowerMin).padding(bottom = 40.design).onFocusChanged { if (it.hasFocus) down = true }.focusGroup(),
                    verticalArrangement = Arrangement.spacedBy(26.design),
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides rowSpec) {
                        if (data.seasons.isNotEmpty()) SeasonTabs(
                            seasons = data.seasons, active = data.activeSeason, seasonEntry = seasonEntry, D = D,
                            onSeason = onSeason, onEnterEpisodes = { scope.launch { focusEntry() } }, modifier = Modifier.fillMaxWidth(),
                            onDown = { scope.launch { focusEntry() } }, onUp = { focusTop() },
                            leftKey = if (ltr) Key.DirectionLeft else Key.DirectionRight, awayKey = if (ltr) Key.DirectionRight else Key.DirectionLeft,
                        )
                        when {
                            shown.isEmpty() && data.loading -> Row(Modifier.padding(start = SeriesLayout.SIDE.design).testTag("dt-episodes-empty"), horizontalArrangement = Arrangement.spacedBy(24.design)) {
                                repeat(4) { com.ultratv.tv.nativeapp.ui.movies.Skeleton(Modifier.width(SeriesLayout.EPISODE_W.design).aspectRatio(16f / 9f)) }
                            }
                            shown.isEmpty() -> EpisodesEmptyState(false, data.episodesError.takeIf { data.episodes.isEmpty() }, onRetryEpisodes, Modifier.padding(horizontal = SeriesLayout.SIDE.design))
                            else -> {
                                var focusedIdx by remember(data.activeSeason) { mutableStateOf<Int?>(null) }
                                // Épisode envoyé deux fois par le fournisseur (même saison, numéro et identifiant) : clés départagées.
                                val epKeys = remember(shown) { com.ultratv.tv.nativeapp.ui.common.uniqueKeys(shown) { e -> "${e.season}:${e.episode}:${e.remoteId}" } }
                                LazyRow(
                                    Modifier.fillMaxWidth().onPreviewKeyEvent { ev ->
                                        val up = ev.key == Key.DirectionUp
                                        if (!up && ev.key != Key.DirectionDown) return@onPreviewKeyEvent false
                                        if (ev.type == KeyEventType.KeyDown) {
                                            if (!up) runCatching { barReq.requestFocus() }
                                            // Cima : a temporada, se houver o que escolher ; senão, o topo.
                                            else if (data.seasons.size < 2 || !runCatching { seasonEntry.requestFocus() }.getOrDefault(false)) focusTop()
                                        }
                                        true
                                    }.focusGroup(),
                                    state = listState, horizontalArrangement = Arrangement.spacedBy(24.design),
                                    contentPadding = PaddingValues(start = SeriesLayout.SIDE.design, end = 96.design),
                                ) {
                                    itemsIndexed(shown, key = { i, _ -> epKeys[i] }, contentType = { _, _ -> "episode" }) { i, ep ->
                                        EpisodeCard(
                                            ep, cleanEpisodeTitle(ep.title, series.name, series.title), series.backdrop ?: series.poster, data.progress[ep.remoteId], D,
                                            seen = com.ultratv.tv.nativeapp.data.trakt.TraktLibrary.episodeKey(ep.season, ep.episode) in data.traktSeen,
                                            modifier = Modifier.testTag("dt-episode-${ep.season}-${ep.episode}")
                                                .then(if (i == entryIdx) Modifier.focusRequester(entry) else Modifier)
                                                .onFocusChanged { if (it.isFocused) { lastIdx = i; focusedIdx = i } },
                                            onLongClick = { onLongPressEpisode(ep) },
                                            onClick = { onPlayEpisode(ep) },
                                        )
                                    }
                                }
                                // Resumo do episódio em foco ; o lugar fica reservado para nada pular ao andar pela fileira.
                                if (shown.any { !it.plot.isNullOrBlank() }) Text(
                                    shown.getOrNull(focusedIdx ?: entryIdx)?.plot?.takeIf { it.isNotBlank() }.orEmpty(),
                                    color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = SeriesLayout.SIDE.design).width(1180.design).testTag("dt-episode-plot"),
                                )
                                Row(Modifier.padding(start = SeriesLayout.SIDE.design), horizontalArrangement = Arrangement.spacedBy(20.design), verticalAlignment = Alignment.CenterVertically) {
                                    V2Pill(
                                        downloadLabel, onDownloadSeason, heightPx = 52, fontPx = Txt.CAPTION, hPadPx = 22, iconPath = com.ultratv.tv.nativeapp.ui.downloads.DownloadIcons.Download,
                                        modifier = Modifier.focusProperties { up = entry }.testTag("dt-download").focusRequester(barReq),
                                    )
                                    Text(D.longPressDownload, color = Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        val cast = remember(series.cast) {
                            T.presentable(series.cast).orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() && T.presentable(it) != null }.distinct().take(8)
                                .map { CastUi(it, null, null) }
                        }
                        V2CastRow(D.castTitle, cast, onOpenPerson, Modifier.padding(start = SeriesLayout.SIDE.design), rowModifier = Modifier.focusGroup(), avatarPx = 80, cellPx = 150, max = 8)
                        if (data.similar.isNotEmpty()) Column(
                            Modifier.fillMaxWidth().onFocusChanged { atSimilar = it.hasFocus }.focusGroup(), verticalArrangement = Arrangement.spacedBy(16.design),
                        ) {
                            Text(D.similarTitles, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, modifier = Modifier.padding(start = SeriesLayout.SIDE.design))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(20.design), contentPadding = PaddingValues(start = SeriesLayout.SIDE.design, end = 96.design)) {
                                val keys = com.ultratv.tv.nativeapp.ui.common.uniqueKeys(data.similar) { it.id }
                                items(data.similar.size, key = { keys[it] }, contentType = { "similar" }) { i ->
                                    val sm = data.similar[i]
                                    com.ultratv.tv.nativeapp.ui.design.VodCard(T.tidy(sm.title), sm.poster, Modifier.width(170.design).testTag("dt-similar-${sm.id}"), kind = com.ultratv.tv.nativeapp.data.tmdb.TmdbKind.TV, year = sm.year) { onOpenSeries(sm.id) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (trailerOpen && trailerKey != null) TrailerPlayer(trailerKey, T.tidy(series.title), onClose = { trailerOpen = false })
    // « Toutes les versions » : par-dessus la fiche assombrie ; OK choisit et ferme, Retour ferme.
    if (versionsPanel && versions != null) VersionPanel(
        versions, titleLine = T.tidy(series.title), seriesNoun = true,
        onPick = { onSelectVersion(it); versionsPanel = false }, onClose = { versionsPanel = false },
    )
}

/** A coluna da ficha não rola sozinha até o item em foco : quem decide é a parte da tela em que o foco está. */
@OptIn(ExperimentalFoundationApi::class)
private val StillSpec = object : androidx.compose.foundation.gestures.BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
}

/**
 * Onglets de saisons : la saison choisie prend les couleurs de focus, le focus la choisit après une courte pause ; Bas (ou OK)
 * entre dans la liste d'épisodes.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun SeasonTabs(
    seasons: List<Int>, active: Int?, seasonEntry: FocusRequester, D: DesignStrings,
    onSeason: (Int) -> Unit, onEnterEpisodes: () -> Unit, modifier: Modifier,
    onDown: () -> Unit, onUp: () -> Unit, leftKey: Key, awayKey: Key,
) {
    // État local : le survol des saisons ne recompose que cette rangée, pas tout l'écran.
    var pending by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(pending) {
        val p = pending ?: return@LaunchedEffect
        if (p == active) return@LaunchedEffect
        delay(140)
        onSeason(p)
    }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reqs = remember(seasons) { seasons.map { FocusRequester() } }
    LaunchedEffect(Unit) { val i = seasons.indexOf(active); if (i > 2) state.scrollToItem(i - 1) }
    // Gauche/Droite : saison voisine. La rangée ne bouge PAS si la saison est déjà à l'écran (le focus suffit, et la liste
    // ne fait que le défilement minimal pour une saison coupée au bord). Avant : animateScrollToItem(to) plaçait chaque
    // saison en première position, toute la rangée glissait à chaque pas. Saison pas encore composée (10 saisons et plus) :
    // on décale d'UNE saison seulement.
    fun step(from: Int, delta: Int) {
        val to = from + delta
        if (to !in seasons.indices) return
        scope.launch {
            if (state.layoutInfo.visibleItemsInfo.none { it.index == to }) {
                if (delta > 0) state.animateScrollToItem(state.firstVisibleItemIndex + 1) else state.animateScrollToItem(to)
            }
            repeat(10) {
                androidx.compose.runtime.withFrameNanos { }
                if (runCatching { reqs[to].requestFocus() }.getOrDefault(false)) return@launch
                delay(30)
            }
        }
    }
    LazyRow(
        modifier
            .onPreviewKeyEvent { ev ->
                when {
                    ev.type != KeyEventType.KeyDown -> false
                    // Valide la saison survolée, puis l'épisode d'entrée de cette saison.
                    ev.key == Key.DirectionDown -> { pending?.takeIf { it != active }?.let(onSeason); onDown(); true }
                    ev.key == Key.DirectionUp -> { onUp(); true }
                    else -> false
                }
            }
            .focusGroup(),
        state = state, horizontalArrangement = Arrangement.spacedBy(10.design), contentPadding = PaddingValues(start = SeriesLayout.SIDE.design, end = 96.design),
    ) {
        itemsIndexed(seasons, key = { _, n -> n }, contentType = { _, _ -> "season" }) { idx, n ->
            val sel = n == active
            FocusSurface(
                onClick = { onSeason(n); onEnterEpisodes() }, shape = RoundedCornerShape(Radius.CARD.design),
                bg = Ux.pickBg(sel, Ux.Card), ringWidth = 4.design, focusedScale = 1f,
                modifier = Modifier.height(52.designT).testTag("dt-season-$n")
                    .then(if (sel) Modifier.focusRequester(seasonEntry) else Modifier)
                    .focusRequester(reqs[idx])
                    .onPreviewKeyEvent { ev ->
                        when {
                            ev.key != leftKey && ev.key != awayKey -> false
                            // Na primeira temporada, a seta segue para o menu, como nas outras fileiras.
                            ev.key == leftKey && idx == 0 -> false
                            ev.type != KeyEventType.KeyDown -> true
                            ev.key == leftKey -> { step(idx, -1); true }
                            else -> { step(idx, +1); true }
                        }
                    }
                    .onFocusChanged { if (it.isFocused) pending = n }
                    .semantics { selected = sel },
            ) { f ->
                Box(Modifier.height(52.designT).padding(horizontal = 24.design), contentAlignment = Alignment.Center) {
                    Text(D.seasonLabel(n), color = Ux.pickInk(f, sel), fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1)
                }
            }
        }
    }
}

/** Cartão do episódio : imagem 16:9 com o contorno do foco, e embaixo « 1. Título » e a duração (ou « Assistido », ou o que falta). */
@Composable
private fun EpisodeCard(
    ep: EpisodeEntity, title: String, fallbackImage: String?, h: WatchHistoryEntity?, D: DesignStrings, seen: Boolean,
    modifier: Modifier, onLongClick: () -> Unit, onClick: () -> Unit,
) {
    val dur = h?.durationMs ?: 0L
    val pos = h?.positionMs ?: 0L
    val fraction = progressFraction(dur, pos)
    val length = remember(ep.duration, D.lang) {
        movieDuration(TitleCleaner.presentable(ep.duration), D.hourShort.replace("%d", "").trim(), D.minShort.replace("%d", "").trim())
    }
    val done = isDone(dur, pos) || (seen && dur <= 0)
    val left = if (!done && dur > 0 && pos > 0) D.remainingMin(((dur - pos) / 60_000L).toInt().coerceAtLeast(1)) else null
    val state = if (done) D.watchedLabel.replaceFirstChar { it.uppercase() } else left
    val meta = listOfNotNull(length, state).joinToString(" · ")
    val name = if (title.isEmpty()) D.episodeWord(ep.episode) else "${ep.episode}. $title"
    Column(Modifier.width(SeriesLayout.EPISODE_W.design)) {
        FocusSurface(
            onClick = onClick, onLongClick = onLongClick, shape = RoundedCornerShape(Radius.ROW.design), bg = Ux.Card2, focusedBg = Ux.Card2,
            ringWidth = 5.design, focusedScale = 1f, modifier = modifier.fillMaxWidth().aspectRatio(16f / 9f).semantics { contentDescription = listOf(name, meta).filter { it.isNotEmpty() }.joinToString(", ") },
        ) {
            Box(Modifier.fillMaxSize()) {
                ThumbImage(ep.image ?: fallbackImage, "", Modifier.fillMaxSize(), radius = Radius.ROW, decodeSize = DpSize(210.dp, 118.dp))
                // Sem imagem própria : a arte da série escurecida, com o número grande, para os episódios não ficarem iguais.
                if (ep.image.isNullOrBlank()) Box(Modifier.fillMaxSize().background(Ux.VeilSoft), contentAlignment = Alignment.Center) {
                    Text(ep.episode.toString(), color = Color.White, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.DISPLAY.spx, maxLines = 1)
                }
                if (fraction > 0f) ProgressLine(
                    fraction, Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 18.design, vertical = 16.design).clip(RoundedCornerShape(3.design)), heightPx = 6,
                    track = Color.White.copy(alpha = 0.32f),
                )
            }
        }
        Text(name, color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 14.design))
        Text(meta, color = Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
