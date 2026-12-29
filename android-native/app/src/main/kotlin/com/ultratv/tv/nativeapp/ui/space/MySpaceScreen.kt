package com.ultratv.tv.nativeapp.ui.space

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.db.RecordingDao
import com.ultratv.tv.nativeapp.data.downloads.DownloadDao
import com.ultratv.tv.nativeapp.data.repo.CatalogRepository
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.locale
import com.ultratv.tv.nativeapp.i18n.tuttoKindChannel
import com.ultratv.tv.nativeapp.i18n.tuttoKindMovie
import com.ultratv.tv.nativeapp.i18n.tuttoKindSeries
import com.ultratv.tv.nativeapp.i18n.tuttoSpace
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceDownloads
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceEmpty
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceFavorites
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceHistory
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceHistorySub
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceItems
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceNoFavorites
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceNoHistory
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceReady
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceRecordingNow
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceRecordings
import com.ultratv.tv.nativeapp.i18n.tuttoSpaceYourFavorites
import com.ultratv.tv.nativeapp.i18n.tuttoSubActive
import com.ultratv.tv.nativeapp.i18n.tuttoSubScreens
import com.ultratv.tv.nativeapp.i18n.tuttoSubTitle
import com.ultratv.tv.nativeapp.i18n.tuttoSubUntil
import com.ultratv.tv.nativeapp.ui.account.AccountState
import com.ultratv.tv.nativeapp.ui.account.AccountStrings
import com.ultratv.tv.nativeapp.ui.account.AccountViewModel
import com.ultratv.tv.nativeapp.ui.common.EpgClock
import com.ultratv.tv.nativeapp.ui.common.RequestInitialFocus
import com.ultratv.tv.nativeapp.ui.common.RowBleed
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.common.rememberEpgClock
import com.ultratv.tv.nativeapp.ui.common.rowBleedStart
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.LogoBox
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.SectionTitle
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.ThumbImage
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.downloads.DownloadIcons
import com.ultratv.tv.nativeapp.ui.favorites.FavoritesViewModel
import com.ultratv.tv.nativeapp.ui.home.HomeViewModel
import com.ultratv.tv.nativeapp.ui.home.ResumeCard
import com.ultratv.tv.nativeapp.ui.home.ResumeCardUi
import com.ultratv.tv.nativeapp.ui.player.osd.OsdIcons
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Radius

/**
 * « Meu espaço » (Tutto+, só TV): um lugar para favoritos, gravações, downloads, histórico e assinatura, que antes ocupavam uma
 * entrada cada no menu lateral. As telas de cada item continuam as mesmas; Voltar retorna para cá.
 */
@Immutable
data class SpaceCounts(val favorites: Int = 0, val recorded: Int = 0, val recordingNow: Boolean = false, val downloads: Int = 0)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MySpaceViewModel @Inject constructor(
    providers: ProviderRepository, catalog: CatalogRepository, recordings: RecordingDao, downloads: DownloadDao,
) : ViewModel() {
    private val favorites = providers.observeProviders().map { ps -> (ps.firstOrNull { it.active } ?: ps.firstOrNull())?.id }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(0) else catalog.allFavoritesCount(id) }

    val counts: StateFlow<SpaceCounts> = combine(favorites, recordings.observeAll(), recordings.observeRunningCount(), downloads.observeCompleted()) { fav, rec, running, down ->
        SpaceCounts(fav, rec.count { it.status == "done" }, running > 0, down.size)
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpaceCounts())
}

/** Item da fileira « Seus favoritos »; [open] é o que OK faz. */
@Immutable
class SpaceFavorite(val key: String, val title: String, val image: String?, val kind: Kind, val open: () -> Unit) {
    enum class Kind { CHANNEL, MOVIE, SERIES }
}

@Composable
fun MySpaceScreen(
    onNavigate: (String) -> Unit, onPlay: (url: String, title: String) -> Unit, onOpenMovie: (Long) -> Unit, onOpenSeries: (Long) -> Unit,
    vm: MySpaceViewModel = hiltViewModel(), favVm: FavoritesViewModel = hiltViewModel(), accountVm: AccountViewModel = hiltViewModel(), homeVm: HomeViewModel = hiltViewModel(),
) {
    val counts by vm.counts.collectAsStateWithLifecycle()
    val channels by favVm.channels.collectAsStateWithLifecycle()
    val movies by favVm.movies.collectAsStateWithLifecycle()
    val series by favVm.series.collectAsStateWithLifecycle()
    val account by accountVm.state.collectAsStateWithLifecycle()
    androidx.lifecycle.compose.LifecycleResumeEffect(accountVm) { accountVm.refreshOnShow(); onPauseOrDispose { } }
    // Mesma abertura do Início: fila de zapping e contexto do player já prontos.
    val openChannel: (ChannelEntity) -> Unit = remember(homeVm, onPlay) { { c -> homeVm.playChannel(c) { onPlay(c.streamUrl, c.title) } } }
    val favorites = remember(channels, movies, series, openChannel) {
        channels.take(FAV_CHANNELS).map { c -> SpaceFavorite("c${c.id}", c.title, c.logo, SpaceFavorite.Kind.CHANNEL) { openChannel(c) } } +
            movies.take(FAV_VOD).map { m -> SpaceFavorite("m${m.id}", m.title, m.poster, SpaceFavorite.Kind.MOVIE) { onOpenMovie(m.id) } } +
            series.take(FAV_VOD).map { s -> SpaceFavorite("s${s.id}", s.title, s.poster, SpaceFavorite.Kind.SERIES) { onOpenSeries(s.id) } }
    }
    MySpaceContent(counts, favorites, account, rememberEpgClock(), onNavigate)
}

private const val FAV_CHANNELS = 8
private const val FAV_VOD = 6

/** Sem ViewModel: dá para desenhar em teste. */
@Composable
internal fun MySpaceContent(counts: SpaceCounts, favorites: List<SpaceFavorite>, account: AccountState, clock: State<Long>, onNavigate: (String) -> Unit) {
    val D = LocalDs.current
    // Foco no primeiro cartão só na primeira visita; ao voltar de uma tela, ele retorna ao cartão usado.
    var focusDone by rememberSaveable { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    if (!focusDone) RequestInitialFocus(first, hasFocus = { focused })
    Column(
        Modifier.fillMaxSize().background(Ux.Bg).verticalScroll(rememberScrollState()).padding(start = 56.design, top = 44.design, bottom = 48.design),
        verticalArrangement = Arrangement.spacedBy(32.design),
    ) {
        // A fileira de favoritos vai até a borda da tela; o resto guarda a margem.
        SpaceHeader(D.tuttoSpace, clock, Modifier.padding(end = 72.design))
        Row(Modifier.fillMaxWidth().padding(end = 72.design).focusGroup(), horizontalArrangement = Arrangement.spacedBy(28.design)) {
            val favSub = if (counts.favorites > 0) D.tuttoSpaceItems(counts.favorites) else D.tuttoSpaceEmpty
            val recSub = if (counts.recordingNow) D.tuttoSpaceRecordingNow else if (counts.recorded > 0) D.tuttoSpaceReady(counts.recorded) else D.tuttoSpaceEmpty
            val downSub = if (counts.downloads > 0) D.tuttoSpaceItems(counts.downloads) else D.tuttoSpaceEmpty
            SpaceTile(Icons.Heart, D.tuttoSpaceFavorites, favSub, Modifier.weight(1f).focusRequester(first).onFocusChanged { focused = it.isFocused; if (it.isFocused) focusDone = true }) { onNavigate(com.ultratv.tv.nativeapp.nav.Routes.FAVORITES) }
            SpaceTile(Icons.Record, D.tuttoSpaceRecordings, recSub, Modifier.weight(1f), alert = counts.recordingNow) { onNavigate(com.ultratv.tv.nativeapp.nav.Routes.RECORDINGS) }
            SpaceTile(DownloadIcons.Download, D.tuttoSpaceDownloads, downSub, Modifier.weight(1f)) { onNavigate(com.ultratv.tv.nativeapp.nav.Routes.DOWNLOADS) }
            SpaceTile(OsdIcons.HISTORY, D.tuttoSpaceHistory, D.tuttoSpaceHistorySub, Modifier.weight(1f)) { onNavigate(com.ultratv.tv.nativeapp.nav.Routes.HISTORY) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(20.design)) {
            SectionTitle(D.tuttoSpaceYourFavorites, Txt.SUBTITLE)
            if (favorites.isEmpty()) Text(D.tuttoSpaceNoFavorites, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 2)
            else LazyRow(
                Modifier.rowBleedStart(RowBleed).focusRestorer().focusGroup(), horizontalArrangement = Arrangement.spacedBy(24.design),
                contentPadding = PaddingValues(start = RowBleed, end = 72.design),
            ) { items(favorites, key = { it.key }) { FavoriteCard(it, D) } }
        }
        SubscriptionBar(account, D) { onNavigate("account") }
    }
}

@Composable
private fun SpaceHeader(title: String, clock: State<Long>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(56.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1)
        Text(EpgClock.wall(clock.value), color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun SpaceTile(icon: String, title: String, sub: String, modifier: Modifier, alert: Boolean = false, onClick: () -> Unit) {
    FocusSurface(onClick = onClick, shape = RoundedCornerShape(Radius.CARD.design), bg = Ux.Card, focusedBg = Ux.Cta, focusedScale = 1.03f, ringWidth = 5.design, modifier = modifier.height(236.design)) { f ->
        Column(Modifier.fillMaxSize().padding(horizontal = 32.design, vertical = 30.design), verticalArrangement = Arrangement.SpaceBetween) {
            DIcon(icon, 46.design, if (f) Ux.TextOnLight else if (alert) Ux.Live else Ux.Accent, strokeWidth = 2f)
            Column(verticalArrangement = Arrangement.spacedBy(6.design)) {
                Text(title, color = if (f) Ux.TextOnLight else Ux.Text, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.SUBTITLE.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, color = if (f) Ux.OnFocus2 else Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun FavoriteCard(f: SpaceFavorite, D: DesignStrings) {
    FocusSurface(onClick = f.open, shape = RoundedCornerShape(Radius.ROW.design), bg = Ux.Card, focusedBg = Ux.Cta, focusedScale = 1.03f, ringWidth = 5.design, modifier = Modifier.width(352.design)) { focused ->
        Column {
            val size = DpSize(352.design, 198.design)
            val box = Modifier.fillMaxWidth().height(198.design)
            if (f.kind == SpaceFavorite.Kind.CHANNEL) LogoBox(f.image, f.title, box, radius = Radius.ROW, pad = 36, bg = Ux.Tile, decodeSize = size, initialsSize = 40)
            else ThumbImage(f.image, f.title, box, radius = Radius.ROW, decodeSize = size)
            Column(Modifier.padding(horizontal = 20.design, vertical = 14.design), verticalArrangement = Arrangement.spacedBy(2.design)) {
                Text(f.title, color = if (focused) Ux.TextOnLight else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val kind = when (f.kind) { SpaceFavorite.Kind.CHANNEL -> D.tuttoKindChannel; SpaceFavorite.Kind.MOVIE -> D.tuttoKindMovie; SpaceFavorite.Kind.SERIES -> D.tuttoKindSeries }
                Text(kind, color = if (focused) Ux.OnFocus2 else Ux.Text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1)
            }
        }
    }
}

/** Assinatura da lista em uso: vencimento e telas. OK abre todos os detalhes. */
@Composable
private fun SubscriptionBar(st: AccountState, D: DesignStrings, onClick: () -> Unit) {
    val s = remember(D) { AccountStrings(D.lang) }
    val active = st.account?.status.equals("Active", ignoreCase = true)
    FocusSurface(onClick = onClick, shape = RoundedCornerShape(Radius.CARD.design), bg = Ux.Card, focusedBg = Ux.Cta, focusedScale = 1.01f, ringWidth = 5.design, modifier = Modifier.padding(end = 72.design).fillMaxWidth().height(124.design)) { f ->
        val ink = if (f) Ux.TextOnLight else Ux.Text
        Row(Modifier.fillMaxSize().padding(horizontal = 36.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.design)) {
            DIcon(Icons.Account, 44.design, if (f) Ux.TextOnLight else Ux.Accent, strokeWidth = 2f)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.design)) {
                Text(D.tuttoSubTitle, color = ink, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1)
                Text(subscriptionLine(st, D, s), color = if (f) Ux.OnFocus2 else Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (active) Text(
                D.tuttoSubActive, color = Ux.OnAccent, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(Radius.TILE.design)).background(Ux.Accent).padding(horizontal = 20.design, vertical = 8.design),
            )
        }
    }
}

/** « Vence em 12 de março de 2027 · 1 de 2 telas em uso »; o que o provedor não informa fica de fora. */
internal fun subscriptionLine(st: AccountState, D: DesignStrings, s: AccountStrings): String {
    val a = st.account
    return when {
        a == null -> when { st.loading -> s.loading; st.sourceName == null -> s.noSource; !st.xtream -> s.noXtream; else -> s.offline }
        else -> {
            val until = a.expiresAt?.let { D.tuttoSubUntil(DateFormat.getDateInstance(DateFormat.LONG, D.locale).format(Date(it))) } ?: s.never
            val screens = a.maxConnections?.let { D.tuttoSubScreens(a.activeConnections ?: 0, it) }
            listOfNotNull(until, screens).joinToString(" · ")
        }
    }
}

// ───────────────────────── Histórico ─────────────────────────

/** Tudo o que foi visto, do mais recente ao mais antigo. OK continua de onde parou (canal: abre ao vivo). */
@Composable
fun HistoryScreen(onPlay: (url: String, title: String) -> Unit, vm: HomeViewModel = hiltViewModel()) {
    val items by vm.watched.collectAsStateWithLifecycle()
    HistoryContent(items, rememberEpgClock()) { c -> vm.playFromHistory(c.entry); onPlay(c.entry.streamUrl, c.entry.title) }
}

/** [items] nulo = ainda lendo. */
@Composable
internal fun HistoryContent(items: List<ResumeCardUi>?, clock: State<Long>, onOpen: (ResumeCardUi) -> Unit) {
    val D = LocalDs.current
    var focusDone by rememberSaveable { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    if (!focusDone && !items.isNullOrEmpty()) RequestInitialFocus(first, hasFocus = { focused })
    Column(Modifier.fillMaxSize().background(Ux.Bg).padding(start = 56.design, end = 72.design, top = 44.design), verticalArrangement = Arrangement.spacedBy(24.design)) {
        SpaceHeader(D.tuttoSpaceHistory, clock)
        when {
            items == null -> Spacer(Modifier)
            items.isEmpty() -> Text(D.tuttoSpaceNoHistory, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 2)
            else -> LazyVerticalGrid(
                GridCells.Fixed(HISTORY_COLUMNS), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.design, end = 12.design, top = 12.design, bottom = 54.design),
                horizontalArrangement = Arrangement.spacedBy(28.design), verticalArrangement = Arrangement.spacedBy(28.design),
            ) {
                itemsIndexed(items, key = { _, c -> c.key }) { i, c ->
                    val target = if (i == 0) Modifier.focusRequester(first).onFocusChanged { focused = it.isFocused; if (it.isFocused) focusDone = true } else Modifier
                    ResumeCard(c, target.fillMaxWidth().height(208.design)) { onOpen(c) }
                }
            }
        }
    }
}

private const val HISTORY_COLUMNS = 4
