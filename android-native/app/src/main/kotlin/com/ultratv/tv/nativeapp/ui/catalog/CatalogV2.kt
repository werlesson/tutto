package com.ultratv.tv.nativeapp.ui.catalog

import com.ultratv.tv.nativeapp.ui.common.uniqueItems
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.ensureActive
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.data.tmdb.TmdbKind
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.LocalAnimations
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PosterImage
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.glideTarget
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Radius

/**
 * Catalogue Films / Séries, disposition TV de la nouvelle interface (maquettes « Films ») : onglets de catégories,
 * hero « À la une », rangées d'affiches (l'affiche focalisée grossit, porte un contour et son titre dessous).
 * Rendu seul : les données et les actions viennent de l'appelant (aucun ViewModel ici, testable avec des données fictives).
 * Palette : jetons [Ux] (clair et sombre). Aucun flou ; une seule échelle par affiche focalisée.
 */

/** Hero : construit à partir du premier titre de la première rangée (seuls champs réels de la source). */
@Immutable
data class CatalogHero(
    val id: Long, val title: String, val meta: String,
    /** Capa vertical. */
    val image: String?,
    val synopsis: String? = null,
    /** Arte deitada ; null enquanto é procurada. */
    val art: com.ultratv.tv.nativeapp.data.repo.CatalogRepository.FeaturedArt? = null,
)

fun heroOf(p: PosterItem): CatalogHero = CatalogHero(
    id = p.id, title = p.title,
    meta = listOfNotNull(p.year?.toString(), p.rating?.let { "★ %.1f".format(java.util.Locale.ROOT, it) }).joinToString(" · "),
    image = p.poster,
)

/** Onglet : [key] null = « Tous ». */
@Immutable
data class CatalogTabUi(val key: String?, val label: String, val fav: Boolean = false)

@Composable
internal fun CatalogRowsTv(
    tabs: List<CatalogTabUi>,
    selectedKey: String?,
    onTab: (String?) -> Unit,
    /** Recherche limitée à la rubrique : pastille « Recherche » en tête des onglets. */
    onSearch: (() -> Unit)? = null,
    filters: @Composable () -> Unit,
    hero: CatalogHero?,
    featuredLabel: String,
    watchLabel: String,
    onWatch: (Long) -> Unit,
    heroExtra: @Composable () -> Unit,
    chips: List<CategoryChip>,
    labelOf: @Composable (CategoryChip) -> String,
    rowItems: @Composable (String) -> List<PosterItem>?,
    seeAllLabel: String,
    onOpen: (Long) -> Unit,
    onSeeAll: (String) -> Unit,
    firstPoster: FocusRequester,
    onFirstPosterFocus: (Boolean) -> Unit,
    kind: TmdbKind? = null,
    modifier: Modifier = Modifier,
    /** Fileira em que a ordem conta (« Top 10 ») : a posição vai no pé da capa. */
    rankedRow: String? = null,
    /** Arte e resumo do título em foco nas fileiras ; null = o topo não acompanha o foco. */
    artOf: (suspend (Long) -> com.ultratv.tv.nativeapp.data.repo.CatalogRepository.FeaturedArt?)? = null,
) {
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    // Título em foco numa fileira ; null com o foco nas categorias, nos filtros ou no destaque.
    var browsed by remember { mutableStateOf<PosterItem?>(null) }
    val leaveRows = Modifier.onFocusChanged { if (it.hasFocus) browsed = null }
    val rowSpec = androidx.compose.foundation.gestures.LocalBringIntoViewSpec.current
    val pivotPx = with(androidx.compose.ui.platform.LocalDensity.current) { BROWSE_PIVOT.design.toPx() }
    val listSpec = com.ultratv.tv.nativeapp.ui.common.quietWhileComingBack(remember(rowSpec, pivotPx) { BrowseSpec(rowSpec, pivotPx) { artOf != null && browsed != null } })
    var heroFocused by remember { mutableStateOf(false) }
    // Na TV, a lista rola para deixar o item em foco a um terço da tela, e isso escondia as categorias. Com o foco no destaque,
    // o topo inteiro (categorias, filtros e destaque) cabe: volta ao começo.
    val entry = com.ultratv.tv.nativeapp.ui.common.LocalScreenEntry.current
    androidx.compose.runtime.LaunchedEffect(heroFocused) { if (heroFocused && entry?.comingBack != true) { androidx.compose.runtime.withFrameNanos { }; state.animateScrollToItem(0) } }
    // Arte que não carregou (endereço morto na lista) : volta para a capa inteira.
    var broken by remember { mutableStateOf<String?>(null) }
    val landscape = hero?.art?.landscape?.takeIf { it != broken }
    Box(modifier.fillMaxSize()) {
    if (landscape != null) CatalogHeroArtTv(landscape, state) { broken = landscape }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides com.ultratv.tv.nativeapp.ui.design.smoothScroll(state, listSpec)) {
    LazyColumn(
        Modifier.fillMaxSize(), state = state,
        verticalArrangement = Arrangement.spacedBy(28.design),
        contentPadding = PaddingValues(top = 54.design, bottom = 54.design),
    ) {
        item(key = "tabs", contentType = "tabs") {
            KeepRowScroll(rowSpec) { com.ultratv.tv.nativeapp.ui.design.GlideRow(leaveRows, horizontalArrangement = Arrangement.spacedBy(10.design), contentPadding = PaddingValues(start = 72.design, end = 96.design)) {
                if (onSearch != null) item(key = "__search", contentType = "search") { SearchChip(onSearch) }
                uniqueItems(tabs, key = { it.key ?: "__all" }, contentType = { "tab" }) { t -> Chip(t.label, selectedKey == t.key, fav = t.fav) { onTab(t.key) } }
            } }
        }
        item(key = "filters", contentType = "filters") { KeepRowScroll(rowSpec) { Box(leaveRows.padding(start = 72.design, end = 96.design)) { filters() } } }
        if (hero != null) item(key = "hero", contentType = "hero") {
            // Foco inicial em « Assistir »: com ele na primeira fileira, a lista rolava e escondia as abas e o destaque.
            CatalogHeroTv(hero, hero.art != null && landscape == null, featuredLabel, watchLabel, Modifier.focusRequester(firstPoster).onFocusChanged { f -> heroFocused = f.isFocused; if (f.isFocused) browsed = null; onFirstPosterFocus(f.isFocused) }, { onWatch(hero.id) }, heroExtra)
        }
        // Identifiant de catégorie ou d'affiche répété par le fournisseur : clés départagées (règle commune).
        val rowKeys = com.ultratv.tv.nativeapp.ui.common.uniqueKeys(chips) { "c:" + it.remoteId }
        items(chips.size, key = { rowKeys[it] }, contentType = { "row" }) { idx ->
            val c = chips[idx]
            val list = rowItems(c.remoteId)
            val listKeys = androidx.compose.runtime.remember(list) { list?.let { l -> com.ultratv.tv.nativeapp.ui.common.uniqueKeys(l) { it.id } }.orEmpty() }
            Column(verticalArrangement = Arrangement.spacedBy(18.design)) {
                Text(
                    labelOf(c), color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.SUBTITLE.spx, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 72.design, end = 96.design),
                )
                if (list == null) { SkeletonRow(false); return@Column }
                // Marge verticale : l'affiche focalisée (x1,15 + contour) déborde de ~34 px en haut et en bas ; la LazyRow rogne à ses bords.
                KeepRowScroll(rowSpec) { com.ultratv.tv.nativeapp.ui.design.GlideRow(horizontalArrangement = Arrangement.spacedBy(24.design), contentPadding = PaddingValues(start = 72.design, end = 96.design, top = 40.design, bottom = 0.design)) {
                    items(list.size, key = { listKeys[it] }, contentType = { "poster" }) { i ->
                        val it = list[i]
                        val m = Modifier.width(200.design).onFocusChanged { f -> if (f.hasFocus) browsed = it }
                        val cell: @Composable () -> Unit = { PosterCellTv(
                            it, if (hero == null && idx == 0 && i == 0) m.focusRequester(firstPoster).onFocusChanged { f -> onFirstPosterFocus(f.isFocused) } else m,
                            kind, 200.design, caption = artOf == null,
                        ) { onOpen(it.id) } }
                        if (c.remoteId != rankedRow) cell() else {
                            var on by remember { mutableStateOf(false) }
                            Box(Modifier.zIndex(if (on) 1f else 0f).onFocusChanged { f -> on = f.hasFocus }) {
                                cell()
                                Box(Modifier.size(200.design, 300.design).zIndex(2f)) { RankBadge(i + 1, Modifier.align(Alignment.BottomStart)) }
                            }
                        }
                    }
                    if (list.size >= ROW_SIZE_TV) item(key = "more-${c.remoteId}") {
                        FocusSurface(
                            onClick = { onSeeAll(c.remoteId) }, shape = RoundedCornerShape(Radius.ROW.design), bg = Ux.Surface, focusedScale = 1f, ringWidth = 4.design,
                            modifier = Modifier.width(200.design).height(300.design),
                        ) { f ->
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(seeAllLabel, color = if (f) Ux.TextOnLight else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx)
                            }
                        }
                    }
                } }
            }
        }
    }
    }
    if (artOf != null) BrowsePanelTv(browsed, artOf)
    }
}

/** Alto da capa em foco na tela : logo abaixo do painel do título. */
private const val BROWSE_PIVOT = 596
private const val PANEL_H = 500

/** Rolagem da coluna : com o foco numa fileira, ela para abaixo do painel ; fora delas, como antes. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private class BrowseSpec(
    private val base: androidx.compose.foundation.gestures.BringIntoViewSpec, private val pivot: Float, private val browsing: () -> Boolean,
) : androidx.compose.foundation.gestures.BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
        if (browsing()) offset - pivot else base.calculateScrollDistance(offset, size, containerSize)
}

/** As fileiras horizontais mantêm a rolagem de sempre. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun KeepRowScroll(spec: androidx.compose.foundation.gestures.BringIntoViewSpec, content: @Composable () -> Unit) =
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides spec, content = content)

/**
 * Painel no alto da tela com o título em foco nas fileiras : nome, ano, nota, resumo e a arte inteira à direita, que troca junto
 * com o foco. A arte só é pedida quando o foco para numa capa ; com a seta apertada nada é carregado.
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.BrowsePanelTv(item: PosterItem?, artOf: suspend (Long) -> com.ultratv.tv.nativeapp.data.repo.CatalogRepository.FeaturedArt?) {
    val anim = LocalAnimations.current
    val on by androidx.compose.animation.core.animateFloatAsState(if (item != null) 1f else 0f, if (anim.motion) androidx.compose.animation.core.tween(200) else androidx.compose.animation.core.snap(), label = "painel")
    var shown by remember { mutableStateOf<PosterItem?>(null) }
    val known = remember { LinkedHashMap<Long, com.ultratv.tv.nativeapp.data.repo.CatalogRepository.FeaturedArt?>() }
    var art by remember { mutableStateOf<com.ultratv.tv.nativeapp.data.repo.CatalogRepository.FeaturedArt?>(null) }
    var url by remember { mutableStateOf<String?>(null) }
    // Luz da arte : apaga ao trocar de título e acende quando a nova está pronta.
    val lit = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var ready by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(item?.id) {
        val it = item ?: return@LaunchedEffect
        if (shown != null && shown?.id != it.id) kotlinx.coroutines.delay(BROWSE_TEXT_MS)
        if (shown?.id == it.id && art != null) return@LaunchedEffect
        shown = it; art = null
        val from = lit.floatValue
        if (from > 0f && anim.motion) com.ultratv.tv.nativeapp.ui.design.runMotion(150) { p -> lit.floatValue = from * (1f - p) }
        lit.floatValue = 0f; ready = null; url = null
        val a = if (known.containsKey(it.id)) known[it.id] else {
            kotlinx.coroutines.delay(BROWSE_ART_MS)
            val r = runCatching { artOf(it.id) }.getOrNull()
            kotlinx.coroutines.currentCoroutineContext().ensureActive()   // foco já em outra capa : resposta interrompida não vale como « sem arte »
            known[it.id] = r; if (known.size > 40) known.remove(known.keys.first())
            r
        }
        art = a; url = a?.landscape
    }
    androidx.compose.runtime.LaunchedEffect(ready) {
        if (ready == null || ready != url) return@LaunchedEffect
        if (anim.motion) com.ultratv.tv.nativeapp.ui.design.runMotion(320) { p -> lit.floatValue = p } else lit.floatValue = 1f
    }
    val t = shown ?: return
    if (on <= 0f) return
    val bg = Ux.Bg
    Box(
        Modifier.align(Alignment.TopStart).fillMaxWidth().height(PANEL_H.design).graphicsLayer { alpha = on }.testTag("catalog-browse")
            .drawBehind { drawRect(Brush.verticalGradient(0f to bg, 0.95f to bg, 1f to bg.copy(alpha = 0f))) },
    ) {
        val u = url
        if (u != null) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val request = remember(u) { coil3.request.ImageRequest.Builder(ctx).data(u).size(PANEL_ART_W, PANEL_ART_W * 9 / 16).scale(coil3.size.Scale.FILL).build() }
            coil3.compose.AsyncImage(
                model = request, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                onSuccess = { st -> val i = st.result.image; if (i.width >= i.height * 1.3f) ready = u },
                modifier = Modifier.align(Alignment.TopEnd).width(PANEL_ART_W.design).aspectRatio(16f / 9f)
                    .graphicsLayer { alpha = lit.floatValue }
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.horizontalGradient(0f to bg, 0.22f to bg.copy(alpha = 0.72f), 0.5f to bg.copy(alpha = 0.12f), 0.7f to bg.copy(alpha = 0f)))
                        drawRect(Brush.verticalGradient(0.55f to bg.copy(alpha = 0f), 0.86f to bg.copy(alpha = 0.8f), 1f to bg))
                    },
            )
        }
        com.ultratv.tv.nativeapp.ui.design.NoTextWrap {
            Column(Modifier.align(Alignment.TopStart).padding(start = 72.design, top = 96.design).width(860.design), verticalArrangement = Arrangement.spacedBy(14.design)) {
                val meta = remember(t.year, t.rating) { heroOf(t).meta }
                if (meta.isNotBlank()) Text(meta, color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1)
                Text(t.title, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.ExtraBold, fontSize = Txt.DISPLAY.spx, lineHeight = Txt.line(Txt.DISPLAY).spx, letterSpacing = (-1).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                art?.synopsis?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Largura da arte do painel (px da maquete) : 16:9, inteira. */
private const val PANEL_ART_W = 860
private const val BROWSE_TEXT_MS = 90L
private const val BROWSE_ART_MS = 420L

/** Largeur da arte do destaque (px da maquete) ; a altura segue 16:9, então a imagem aparece inteira. */
private const val HERO_ART_W = 1152

/**
 * Arte do destaque, inteira, no canto superior direito e por trás das categorias. Some em degradê para a esquerda (texto) e para
 * baixo (primeira fileira), e sobe junto quando a lista rola.
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.CatalogHeroArtTv(url: String, state: androidx.compose.foundation.lazy.LazyListState, onFail: () -> Unit) {
    val bg = Ux.Bg
    val rest = remember(state) { intArrayOf(Int.MIN_VALUE) }
    Box(
        Modifier.align(Alignment.TopEnd).width(HERO_ART_W.design).aspectRatio(16f / 9f)
            .graphicsLayer {
                val hero = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "hero" }
                if (hero != null && state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset == 0) rest[0] = hero.offset
                // Lista reaberta já rolada (volta de uma ficha) : sem o ponto de partida, a arte não tem onde ficar.
                if (hero == null || rest[0] == Int.MIN_VALUE) alpha = 0f else translationY = (hero.offset - rest[0]).toFloat()
            }
            .drawWithContent {
                drawContent()
                drawRect(Brush.horizontalGradient(0f to bg, 0.2f to bg.copy(alpha = 0.78f), 0.42f to bg.copy(alpha = 0.22f), 0.58f to bg.copy(alpha = 0f)))
                drawRect(Brush.verticalGradient(0f to bg.copy(alpha = 0.55f), 0.3f to bg.copy(alpha = 0f), 0.6f to bg.copy(alpha = 0f), 0.84f to bg.copy(alpha = 0.6f), 1f to bg))
            },
    ) {
        com.ultratv.tv.nativeapp.ui.design.SlotImage(
            url, "", Modifier.fillMaxSize(), androidx.compose.ui.graphics.RectangleShape, com.ultratv.tv.nativeapp.ui.design.SlotFit.Crop, Color.Transparent,
            onFail = onFail, decodeSize = DpSize(HERO_ART_W.design, (HERO_ART_W * 9 / 16).design),
        )
    }
}

/** Même valeur que la taille d'une rangée du ViewModel (20) : au-delà, « Voir tout ». */
private const val ROW_SIZE_TV = 20

/** Hero : (arte atrás, em [CatalogHeroArtTv]) pastille « À la une », titre, boutons. */
@Composable
private fun CatalogHeroTv(hero: CatalogHero, showPoster: Boolean, featured: String, watch: String, watchModifier: Modifier, onWatch: () -> Unit, extra: @Composable () -> Unit) =
    com.ultratv.tv.nativeapp.ui.design.NoTextWrap { CatalogHeroTvBody(hero, showPoster, featured, watch, watchModifier, onWatch, extra) }

@Composable
private fun CatalogHeroTvBody(hero: CatalogHero, showPoster: Boolean, featured: String, watch: String, watchModifier: Modifier, onWatch: () -> Unit, extra: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().height(400.design)) {
        // Sem arte deitada : a capa inteira, nunca um pedaço dela.
        if (showPoster && !hero.image.isNullOrBlank()) PosterImage(
            hero.image, hero.title, Modifier.align(Alignment.CenterEnd).padding(end = 96.design).height(400.design).aspectRatio(2f / 3f), radius = Radius.CARD, decodeSize = DpSize(267.design, 400.design),
        )
        Column(
            Modifier.align(Alignment.CenterStart).padding(start = 72.design).width(780.design),
            verticalArrangement = Arrangement.spacedBy(16.design),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.design), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    featured.uppercase(), color = Ux.OnAccent, fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = Txt.CAPTION.spx, letterSpacing = 0.5.sp, maxLines = 1,
                    modifier = Modifier.clip(CircleShape).background(Ux.Accent).padding(horizontal = 12.design, vertical = 5.design),
                )
                if (hero.meta.isNotBlank()) Text(hero.meta, color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1)
            }
            Text(hero.title, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.ExtraBold, fontSize = Txt.DISPLAY.spx, lineHeight = Txt.line(Txt.DISPLAY).spx, letterSpacing = (-1).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            hero.synopsis?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.padding(top = 8.design), horizontalArrangement = Arrangement.spacedBy(12.design), verticalAlignment = Alignment.CenterVertically) {
                FocusSurface(onClick = onWatch, shape = CircleShape, bg = Ux.Accent, focusedScale = 1f, ringWidth = 4.design, modifier = watchModifier.height(60.design)) { f ->
                    Row(
                        Modifier.height(60.design).padding(horizontal = 30.design), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.design),
                    ) {
                        val ink = Ux.primaryInk(f)
                        DIcon(Icons.Play, 22.design, ink, fill = true)
                        Text(watch, color = ink, fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = Txt.CAPTION.spx, maxLines = 1, softWrap = false)
                    }
                }
                extra()
            }
        }
    }
}

/** Posição no « Top 10 », no pé da capa. */
@Composable
internal fun RankBadge(n: Int, modifier: Modifier) = Text(
    "$n", color = Ux.OnAccent, fontFamily = Sora, fontWeight = FontWeight.ExtraBold, fontSize = Txt.SUBTITLE.spx, maxLines = 1,
    modifier = modifier.padding(start = 12.design, bottom = 12.design).clip(RoundedCornerShape(Radius.TILE.design)).background(Ux.Accent).padding(horizontal = 14.design, vertical = 2.design),
)

/** Aumento da capa em foco no Início: cabe no espaço entre o título da fileira e as capas. */
private const val COMPACT_GROW = 1.06f
private val FootScrim = androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Transparent, 0.45f to Ux.Veil, 1f to Ux.VeilStrong)

/** Nome, ano e nota sobre o pé da capa em foco. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.PosterFoot(item: PosterItem, foot: Dp) {
    val meta = remember(item.year, item.rating) { listOfNotNull(item.year?.toString(), item.rating?.let { "★ %.1f".format(java.util.Locale.ROOT, it) }).joinToString(" · ") }
    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(FootScrim).padding(start = 12.design, end = 12.design, top = 44.design, bottom = 12.design + foot)) {
        Text(item.title, color = Color.White, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (meta.isNotEmpty()) Text(meta, color = Ux.OnImage2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 1)
    }
}

/**
 * Affiche TV : 200 × 300 au repos ; focalisée, ×1,15 avec un contour de 4 px décalé de 4 px et son titre dessous
 * (titre · année · note). Un seul calque graphique ; l'état de focus n'est lu que dans la couche et le dessin.
 * Progression (si connue) : fine barre accent au bas de l'affiche.
 */
@Composable
internal fun PosterCellTv(
    item: PosterItem,
    modifier: Modifier,
    kind: TmdbKind?,
    imageWidth: Dp?,
    /** Nome e nota embaixo da capa em foco ; false onde o painel do alto já os mostra. */
    caption: Boolean = true,
    /** Início: a capa cresce menos e o nome em foco aparece sobre o pé dela, a [foot] da borda; nada fica reservado embaixo. */
    compact: Boolean = false, foot: Dp = 0.dp,
    onClick: () -> Unit,
) {
    val growTo = if (compact) COMPACT_GROW else 1.15f
    val anim = LocalAnimations.current
    var f by remember { mutableStateOf(false) }
    val outline = Ux.Accent
    // Contorno que desliza de uma capa para a outra, com o reflexo de luz ; sem ele, o contorno é desenhado aqui mesmo.
    val glide = if (f) com.ultratv.tv.nativeapp.ui.design.glideHere() else null
    val key = remember { Any() }
    if (glide != null) com.ultratv.tv.nativeapp.ui.design.GlideTo(
        glide, key, com.ultratv.tv.nativeapp.ui.design.RingSpec(RoundedCornerShape(Radius.ROW.design), 4.design, outset = 6.design, scale = anim.focusScale(growTo), sheen = true),
    )
    val grown = com.ultratv.tv.nativeapp.ui.design.rememberFocusZoom(f, anim.focusScale(growTo), glide)
    // Capa que vira a tela da ficha.
    val zoom = com.ultratv.tv.nativeapp.ui.design.LocalPosterZoom.current
    val at = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    val decode = imageWidth?.let { DpSize(it, it * 1.5f) }
    // Focalisée : dessinée au-dessus de ses voisines (grille, rangée), sinon l'affiche suivante recouvre son contour agrandi.
    Column(modifier.zIndex(if (f) 1f else 0f).onFocusChanged { f = it.hasFocus }, verticalArrangement = Arrangement.spacedBy(10.design)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                .then(if (glide != null) Modifier.glideTarget(glide, key) { at[0] = it } else Modifier)
                .graphicsLayer {
                    val s = grown()
                    scaleX = s; scaleY = s
                }
                .drawBehind {
                    if (f && glide == null) {
                        val off = 6.design.toPx()
                        drawRoundRect(
                            outline, topLeft = Offset(-off, -off), size = Size(size.width + 2 * off, size.height + 2 * off),
                            cornerRadius = CornerRadius(20.design.toPx() + off), style = Stroke(width = 4.design.toPx()),
                        )
                    }
                },
        ) {
            FocusSurface(
                onClick = { zoom?.open(at[0], item.poster, decode); onClick() }, shape = RoundedCornerShape(Radius.ROW.design), bg = Ux.Tone, focusedBg = Ux.Tone, focusedScale = 1f, ringWidth = 0.dp,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(Modifier.fillMaxSize()) {
                    PosterImage(
                        item.poster, item.title, Modifier.fillMaxSize(), radius = Radius.ROW, kind = kind,
                        decodeSize = decode,
                        showName = !(compact && f),
                    )
                    PosterTagsLayer(item)
                    if (compact && f) PosterFoot(item, foot)
                    if (item.watched && !(compact && f)) WatchedBadge(Modifier.align(Alignment.BottomEnd).padding(8.design))
                    if (item.progress > 0f) Box(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 14.design, vertical = 12.design).height(5.design)
                            .clip(RoundedCornerShape(3.design)).background(Ux.VeilSoft),
                    ) { Box(Modifier.fillMaxHeight().fillMaxWidth(item.progress.coerceIn(0f, 1f)).background(Ux.Accent)) }
                }
            }
        }
        if (!compact)
        // Zone du titre réservée (rangées alignées) ; le titre n'apparaît qu'au focus, sous l'affiche agrandie.
        Box(Modifier.fillMaxWidth().height(if (caption) 90.design else 24.design)) {
            if (f && caption) {
                val meta = remember(item.year, item.rating) { listOfNotNull(item.year?.toString(), item.rating?.let { "★ %.1f".format(java.util.Locale.ROOT, it) }).joinToString(" · ") }
                Column(Modifier.padding(top = 24.design)) {
                    Text(item.title, color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    if (meta.isNotEmpty()) Text(meta, color = Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 1)
                }
            }
        }
    }
}
