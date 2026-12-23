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
data class CatalogTabUi(val key: String?, val label: String)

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
) {
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    var heroFocused by remember { mutableStateOf(false) }
    // Na TV, a lista rola para deixar o item em foco a um terço da tela, e isso escondia as categorias. Com o foco no destaque,
    // o topo inteiro (categorias, filtros e destaque) cabe: volta ao começo.
    androidx.compose.runtime.LaunchedEffect(heroFocused) { if (heroFocused) { androidx.compose.runtime.withFrameNanos { }; state.animateScrollToItem(0) } }
    // Arte que não carregou (endereço morto na lista) : volta para a capa inteira.
    var broken by remember { mutableStateOf<String?>(null) }
    val landscape = hero?.art?.landscape?.takeIf { it != broken }
    Box(modifier.fillMaxSize()) {
    if (landscape != null) CatalogHeroArtTv(landscape, state) { broken = landscape }
    LazyColumn(
        Modifier.fillMaxSize(), state = state,
        verticalArrangement = Arrangement.spacedBy(28.design),
        contentPadding = PaddingValues(top = 54.design, bottom = 54.design),
    ) {
        item(key = "tabs", contentType = "tabs") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.design), contentPadding = PaddingValues(start = 72.design, end = 96.design)) {
                if (onSearch != null) item(key = "__search", contentType = "search") { SearchChip(onSearch) }
                uniqueItems(tabs, key = { it.key ?: "__all" }, contentType = { "tab" }) { t -> Chip(t.label, selectedKey == t.key) { onTab(t.key) } }
            }
        }
        item(key = "filters", contentType = "filters") { Box(Modifier.padding(start = 72.design, end = 96.design)) { filters() } }
        if (hero != null) item(key = "hero", contentType = "hero") {
            // Foco inicial em « Assistir »: com ele na primeira fileira, a lista rolava e escondia as abas e o destaque.
            CatalogHeroTv(hero, hero.art != null && landscape == null, featuredLabel, watchLabel, Modifier.focusRequester(firstPoster).onFocusChanged { f -> heroFocused = f.isFocused; onFirstPosterFocus(f.isFocused) }, { onWatch(hero.id) }, heroExtra)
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(24.design), contentPadding = PaddingValues(start = 72.design, end = 96.design, top = 40.design, bottom = 0.design)) {
                    items(list.size, key = { listKeys[it] }, contentType = { "poster" }) { i ->
                        val it = list[i]
                        val m = Modifier.width(200.design)
                        PosterCellTv(
                            it, if (hero == null && idx == 0 && i == 0) m.focusRequester(firstPoster).onFocusChanged { f -> onFirstPosterFocus(f.isFocused) } else m,
                            kind, 200.design,
                        ) { onOpen(it.id) }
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
                }
            }
        }
    }
    }
}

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
                if (hero == null) alpha = 0f else if (rest[0] != Int.MIN_VALUE) translationY = (hero.offset - rest[0]).toFloat()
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
    onClick: () -> Unit,
) {
    val anim = LocalAnimations.current
    var f by remember { mutableStateOf(false) }
    val outline = Ux.Accent
    // Focalisée : dessinée au-dessus de ses voisines (grille, rangée), sinon l'affiche suivante recouvre son contour agrandi.
    Column(modifier.zIndex(if (f) 1f else 0f).onFocusChanged { f = it.hasFocus }, verticalArrangement = Arrangement.spacedBy(10.design)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                .graphicsLayer { val s = if (f) anim.focusScale(1.15f) else 1f; scaleX = s; scaleY = s }
                .drawBehind {
                    if (f) {
                        val off = 6.design.toPx()
                        drawRoundRect(
                            outline, topLeft = Offset(-off, -off), size = Size(size.width + 2 * off, size.height + 2 * off),
                            cornerRadius = CornerRadius(20.design.toPx() + off), style = Stroke(width = 4.design.toPx()),
                        )
                    }
                },
        ) {
            FocusSurface(
                onClick = onClick, shape = RoundedCornerShape(Radius.ROW.design), bg = Ux.Tone, focusedBg = Ux.Tone, focusedScale = 1f, ringWidth = 0.dp,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(Modifier.fillMaxSize()) {
                    PosterImage(
                        item.poster, item.title, Modifier.fillMaxSize(), radius = Radius.ROW, kind = kind,
                        decodeSize = imageWidth?.let { DpSize(it, it * 1.5f) },
                        showName = true,
                    )
                    PosterTagsLayer(item)
                    if (item.watched) WatchedBadge(Modifier.align(Alignment.BottomEnd).padding(8.design))
                    if (item.progress > 0f) Box(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 14.design, vertical = 12.design).height(5.design)
                            .clip(RoundedCornerShape(3.design)).background(Ux.VeilSoft),
                    ) { Box(Modifier.fillMaxHeight().fillMaxWidth(item.progress.coerceIn(0f, 1f)).background(Ux.Accent)) }
                }
            }
        }
        // Zone du titre réservée (rangées alignées) ; le titre n'apparaît qu'au focus, sous l'affiche agrandie.
        Box(Modifier.fillMaxWidth().height(90.design)) {
            if (f) {
                val meta = remember(item.year, item.rating) { listOfNotNull(item.year?.toString(), item.rating?.let { "★ %.1f".format(java.util.Locale.ROOT, it) }).joinToString(" · ") }
                Column(Modifier.padding(top = 24.design)) {
                    Text(item.title, color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    if (meta.isNotEmpty()) Text(meta, color = Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 1)
                }
            }
        }
    }
}
