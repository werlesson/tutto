package com.ultratv.tv.nativeapp.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.focus.focusRequester
import com.ultratv.tv.nativeapp.ui.mobile.minTouchTarget
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.R
import com.ultratv.tv.nativeapp.ui.common.design

/**
 * Système de design des maquettes (1920×1080). Une cote de la maquette en
 * pixels se convertit avec [design] (dp) et [spx] (sp) : l'échelle d'écran est déjà
 * normalisée sur la hauteur (voir ProvideUiScale), donc 720p, 1080p et 4K sont identiques.
 */
object Ux {
    /**
     * Thème courant. État Compose : toute lecture d'un jeton ci-dessous dans une composition
     * s'abonne, donc un changement de thème recompose l'interface sans rien repasser en paramètre.
     * Le lecteur reste toujours sombre ([playerActive]).
     */
    var themeLight by mutableStateOf(false)
    /** Thème « Noir (OLED) » (fond #000000) ; sans effet en thème clair. Le lecteur reste sombre dans tous les cas. */
    var themeOled by mutableStateOf(false)
    /** Thème choisi (palette complète : Bleu nuit, Forêt…). Lu par [palette]. */
    var themeKind by mutableStateOf(com.ultratv.tv.nativeapp.data.prefs.AppTheme.DARK)
    /** Dérivé de la navigation (voir `isPlayerShown`), jamais d'un compteur d'entrées/sorties. */
    var playerActive by mutableStateOf(false)
    private val light: Boolean get() = com.ultratv.tv.nativeapp.ui.theme.isLightEffective(themeLight, playerActive)

    /** Palette effective (claire seulement hors lecteur). Lue dans une composition : s'abonne à [themeLight] / [playerActive]. */
    val palette: UxPalette get() = paletteFor(light, themeKind)

    // Surfaces (palette v2 : voir Palette.kt)
    val Bg: Color get() = palette.bg
    val Rail: Color get() = palette.rail
    /** Carte / ligne au repos. */
    val Surface: Color get() = palette.card
    /** Bouton / pastille au repos. */
    val Surface2: Color get() = palette.button
    val SurfaceDeep: Color get() = palette.card2
    /** Fond des visuels de remplacement (affiches, tuiles de logo sans image). */
    val Tone: Color get() = palette.tile
    val Card: Color get() = palette.card
    val Card2: Color get() = palette.card2
    val Button: Color get() = palette.button
    val Tile: Color get() = palette.tile
    /** Teinte de l'élément « en cours » (catégorie choisie, programme en cours). */
    val NowTint: Color get() = palette.nowTint

    // Texte
    val Text: Color get() = palette.text
    val Text2: Color get() = palette.text2
    val Text3: Color get() = palette.text3
    /** Texte très atténué (compteurs, entrées désactivées). */
    val Muted: Color get() = palette.muted
    val Muted2: Color get() = palette.muted2
    val Err: Color get() = palette.err

    val Line: Color get() = palette.line
    val LineKey: Color get() = palette.lineKey
    val Scrim: Color get() = palette.scrim

    // Focus : sombre = fond clair / texte foncé ; clair = fond encre / texte clair ; l'anneau reste accent.
    val Cta: Color get() = palette.focusFill
    val TextOnLight: Color get() = palette.focusText
    /** Texte secondaire sur une ligne focalisée. */
    val OnFocus2: Color get() = palette.focusText2

    /**
     * Couleur d'accent choisie (Réglages › Affichage) : anneau de focus, progression, pastilles, interrupteurs.
     * État Compose comme [themeLight] : un changement recompose tout ce qui lit l'accent.
     */
    var accentChoice by mutableStateOf(AccentChoice.DEFAULT)
    /** Facteur de taille du texte (Réglages › Affichage) ; appliqué à la densité de police par ProvideUiScale. */
    var textScale by androidx.compose.runtime.mutableFloatStateOf(1f)
    /** Taille de l'interface (Réglages › Affichage, voir [UiSize]) ; appliquée à la densité entière par ProvideUiScale. */
    var uiSize by mutableStateOf(UiSize.NORMAL)
    /** Bords de l'écran (overscan TV, voir [ScreenEdges]) ; appliqués à la racine par ProvideUiScale. */
    var screenEdges by mutableStateOf(ScreenEdges.DEFAULT)

    /** « AO VIVO » e gravação em curso: vermelho fixo, nunca a cor de destaque. */
    val Live: Color get() = Color(0xFFCF3339)
    val Accent: Color get() = if (accentChoice == AccentChoice.DEFAULT) palette.accent else Color(accentChoice.argb)
    /** Texte / icône posé SUR l'accent (blanc ou encre selon la couleur, toujours ≥ 4,5:1). */
    val OnAccent: Color get() = if (accentChoice == AccentChoice.DEFAULT) palette.onAccent else Color(accentChoice.onAccent)
    /** Accent utilisé comme couleur de TEXTE sur les surfaces du thème (éclairci ou assombri pour rester AA). */
    val AccentInk: Color get() = if (accentChoice == AccentChoice.DEFAULT) palette.accentText else Color(if (light) accentChoice.inkOnLight else accentChoice.inkOnDark)
    /** Accent en texte (sur la teinte [NowTint] ou une carte). */
    val AccentText: Color get() = AccentInk
    val White = Color(0xFFFFFFFF)

    // ── Estados. Mesma cor para o mesmo significado em qualquer tela. ──
    /** Atenção, parcial, segunda faixa da tabela. */
    val Warn: Color get() = if (light) Color(0xFF8A5A00) else Color(0xFFF5C451)
    /** Falha, erro de campo, rebaixamento. Para « AO VIVO » use [Live]. */
    val Danger: Color get() = if (light) Color(0xFFB3261E) else Color(0xFFFF7A80)
    /** Aviso neutro, conexão remota. */
    val Info: Color get() = if (light) Color(0xFF1E4FA8) else Color(0xFF9CC1FF)
    /** Letra escura sobre [Warn], [Danger], [Info] ou [Accent] no tema escuro; clara no tema claro. */
    val OnState: Color get() = if (light) White else DarkPalette.focusText

    // ── Sobre foto ou vídeo: não mudam com o tema. ──
    val OnImage: Color get() = DarkPalette.text
    val OnImage2: Color get() = DarkPalette.text2
    /** Véus que escurecem a imagem atrás de um texto, do mais leve ao quase opaco. */
    val VeilSoft: Color get() = DarkPalette.bg.copy(alpha = 0.5f)
    val Veil: Color get() = DarkPalette.bg.copy(alpha = 0.8f)
    val VeilStrong: Color get() = DarkPalette.bg.copy(alpha = 0.95f)
    /** Fundo e contorno translúcidos de um botão sobre o vídeo; trilho de barra de progresso. */
    val Glass: Color get() = DarkPalette.text.copy(alpha = 0.2f)
    val GlassEdge: Color get() = DarkPalette.text.copy(alpha = 0.35f)

    // ── Três estados de um item, iguais em todas as telas: ESCOLHIDO = verde escuro, EM FOCO = claro com anel, resto = parado. ──
    /** Fundo de aba, filtro ou linha: [NowTint] se for o escolhido, senão [rest]. O foco cobre os dois com [Cta]. */
    fun pickBg(selected: Boolean, rest: Color = Surface): Color = if (selected) NowTint else rest
    fun pickInk(focused: Boolean, selected: Boolean, rest: Color = Text2): Color = if (focused) TextOnLight else if (selected) AccentInk else rest
    /** Letra e ícone do botão da ação principal (fundo [Accent] parado, [Cta] em foco). */
    fun primaryInk(focused: Boolean): Color = if (focused) TextOnLight else OnAccent

    // ── Dentro de um item em foco (fundo [Cta]). ──
    /** Fundo do logo e trilho de progresso dentro do item em foco. */
    val TileOnFocus: Color get() = androidx.compose.ui.graphics.lerp(Cta, TextOnLight, 0.10f)
    val TrackOnFocus: Color get() = androidx.compose.ui.graphics.lerp(Cta, TextOnLight, 0.20f)
}

/**
 * Cote de maquette d'un cadre qui CONTIENT du texte (ligne, pilule) : grandit avec la taille de texte choisie,
 * pour que « Grand » / « Très grand » ne coupent pas les libellés. Identique à `design` en taille normale.
 */
val Int.designT: Dp get() = (this / 2f * Ux.textScale).dp

/** Sora (titres) et Manrope (texte) : polices variables sous licence OFL, embarquées dans res/font. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Sora = FontFamily(
    Font(R.font.sora, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.sora, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Manrope = FontFamily(
    Font(R.font.manrope, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.manrope, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.manrope, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.manrope, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

/** Taille de texte de la maquette (px) en sp de l'interface normalisée. */
val Int.spx: TextUnit get() = (this / 2f).sp

/**
 * Surface focalisable : fond [bg] au repos ; au focus fond blanc, texte noir, échelle 1,06 et
 * anneau accent de 6 px (maquette). Pas d'ombre floue ni d'animation : rendu statique, peu
 * coûteux sur une box d'entrée de gamme.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(Radius.CARD.design),
    bg: Color = Ux.Surface,
    focusedScale: Float = 1.06f,
    ringWidth: Dp = 6.design,
    focusedBg: Color = Ux.Cta,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.(focused: Boolean) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    if (com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) {
        // Tactile : pas de focus agrandi. Ripple + léger affaissement à l'appui, cible d'au moins 48 dp ;
        // un anneau fin n'apparaît que pour un clavier matériel (tablette).
        val pressed by interaction.collectIsPressedAsState()
        Box(
            Modifier
                .minTouchTarget()
                .then(modifier)
                .graphicsLayer { val s = if (pressed) 0.97f else 1f; scaleX = s; scaleY = s }
                .then(if (focused) Modifier.border(2.dp, Ux.Accent, shape) else Modifier)
                .clip(shape)
                .background(bg)
                .combinedClickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(color = Ux.Text), onClick = onClick, onLongClick = onLongClick),
        ) { content(false) }
        return
    }
    // L'élément activé (OK ou appui long) se signale comme ouvreur : une fenêtre qu'il ouvre lui rend le focus en se
    // fermant (menu d'une chaîne du Direct : le focus retombait sur la catégorie « Favoris », en haut à gauche).
    val self = remember { androidx.compose.ui.focus.FocusRequester() }
    val anim = LocalAnimations.current
    // Mémoire du focus du contenu (retour depuis le menu latéral) : cet élément s'y inscrit au focus, s'en retire en
    // quittant l'écran.
    val memory = com.ultratv.tv.nativeapp.ui.common.LocalContentFocusMemory.current
    if (memory != null) {
        androidx.compose.runtime.LaunchedEffect(focused) { if (focused) memory.last = self }
        androidx.compose.runtime.DisposableEffect(memory) { onDispose { if (memory.last === self) memory.last = null } }
    }
    // Premier élément d'une zone qui le demande (volet des Réglages) : cible d'entrée du focus.
    com.ultratv.tv.nativeapp.ui.common.LocalFirstFocusSlot.current?.let { slot ->
        androidx.compose.runtime.DisposableEffect(slot) { slot.offer(self); onDispose { slot.release(self) } }
    }
    // Volta de outra tela : o item que a abriu recebe o foco de novo.
    val screen = com.ultratv.tv.nativeapp.ui.common.LocalScreenEntry.current
    val mark = androidx.compose.runtime.currentCompositeKeyHashCode.hashCode()
    if (screen != null) {
        if (screen.returning == mark) androidx.compose.runtime.LaunchedEffect(screen) { screen.takeBack(mark, self) { focused } }
        if (focused) androidx.compose.runtime.LaunchedEffect(screen, mark) { screen.focusedOn(mark) }
    }
    // Contorno : um só na janela, que desliza de um item para o outro ([FocusGlide]) ; sem ele, o próprio item o desenha.
    val glide = if (focused && ringWidth.value > 0f) glideHere() else null
    if (glide != null) GlideTo(glide, self, RingSpec(shape, ringWidth, scale = anim.focusScale(focusedScale)))
    // Cursor do celular por cima: contorno fino. O foco do controle remoto não sai do lugar, e a tela não rola sozinha.
    val under by interaction.collectIsHoveredAsState()
    val hovered = under && com.ultratv.tv.nativeapp.ui.common.CursorTrail.shared.showing
    if (hovered) {
        val trail = com.ultratv.tv.nativeapp.ui.common.CursorTrail.shared
        androidx.compose.runtime.LaunchedEffect(self) { trail.onHover(self, android.os.SystemClock.uptimeMillis()) }
    }
    androidx.compose.runtime.DisposableEffect(self) { onDispose { com.ultratv.tv.nativeapp.ui.common.CursorTrail.shared.forget(self) } }
    val zoom = rememberFocusZoom(focused, anim.focusScale(focusedScale), glide)
    Box(
        modifier
            .focusRequester(self)
            .then(if (glide != null) Modifier.glideTarget(glide, self) else Modifier)
            .graphicsLayer {
                val s = zoom()
                scaleX = s; scaleY = s
            }
            // Anneau seulement si sa largeur est positive (0 = focus par le seul fond, interface v2 : 0 dp tracerait un filet).
            .then(if (focused && glide == null && ringWidth.value > 0f) Modifier.border(ringWidth, Ux.Accent, shape) else Modifier)
            .then(if (hovered && !focused) Modifier.border(4.design, Ux.Accent, shape) else Modifier)
            .clip(shape)
            .background(if (focused) focusedBg else bg)
            .combinedClickable(
                interactionSource = interaction, indication = null,
                onClick = { com.ultratv.tv.nativeapp.ui.common.ModalOpener.mark(self); screen?.opened(mark); onClick() },
                onLongClick = onLongClick?.let { lc -> { com.ultratv.tv.nativeapp.ui.common.ModalOpener.mark(self); lc() } },
            ),
    ) { content(focused) }
}

/** Coração antes do nome de uma categoria favorita; sem ela, só o [label]. */
@Composable
fun FavLabel(fav: Boolean, size: Dp, color: Color, modifier: Modifier = Modifier, label: @Composable () -> Unit) {
    if (!fav) { androidx.compose.foundation.layout.Box(modifier) { label() }; return }
    androidx.compose.foundation.layout.Row(modifier, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        DIcon(Icons.Heart, size, color, fill = true)
        androidx.compose.foundation.layout.Spacer(Modifier.size(size / 3))
        label()
    }
}

/** Icône dessinée depuis un chemin SVG 24×24 (trait arrondi, comme dans la maquette). */
@Composable
fun DIcon(d: String, size: Dp, color: Color, strokeWidth: Float = 2f, fill: Boolean = false, modifier: Modifier = Modifier) {
    val path = remember(d) { PathParser().parsePathString(d).toPath() }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            if (fill) drawPath(path, color, style = Fill)
            else drawPath(path, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

object Icons {
    const val Monitor = "M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM8 21h8M12 17v4"
    const val List = "M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"
    const val Globe = "M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"
    const val Link = "M10 13a5 5 0 0 0 7.5.5l3-3a5 5 0 0 0-7-7l-1.7 1.7M14 11a5 5 0 0 0-7.5-.5l-3 3a5 5 0 0 0 7 7l1.7-1.7"
    const val File = "M14 3H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9zM14 3v6h6M9 14h6M9 17h4"
    const val Arrow = "M5 12h14M13 6l6 6-6 6"
    const val Check = "M5 12l5 5 9-10"
    const val Play = "M7 4v16l13-8z"
    const val Info = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 11v6M12 7h.01"
    const val Chevron = "M15 6l-6 6 6 6"
    // Rail (Sidebar.dc.html)
    const val Home = "M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"
    const val Live = "M2 8h20v12H2zM7 3l5 5 5-5"
    const val Guide = "M3 5h18v14H3zM3 10h18M9 10v9"
    const val Movies = "M4 4h16v16H4zM8 4v16M16 4v16M4 9h4M4 15h4M16 9h4M16 15h4"
    const val Series = "M3 8h18v12H3zM8 4h8"
    const val Search = "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-4-4"
    const val Heart = "M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.5-7 10-7 10z"
    const val Record = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z"
    const val Settings = "M4 6h16M4 12h16M4 18h16M8 4v4M16 10v4M10 16v4"
    const val Account = "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 20a8 8 0 0 1 16 0"
}

/** Traçados da marca Tutto+ v1.0.0 (nome na grade 660 × 220, ícone na grade 512). */
object Marca {
    const val TU = "M50 62V160a26 26 0 0 0 26 26H92M22 104H92M130 90V144a42 42 0 0 0 84 0V90"
    const val TT_MAIS = "M286 62V160a26 26 0 0 0 26 26H328M372 20V160a26 26 0 0 0 26 26H414M258 104H414M574 104H638M606 72V136"
    const val O_PLAY = "M438 144a56 56 0 1 0 112 0a56 56 0 1 0-112 0ZM476 112V176L530 144Z"
    const val BARRAS = "M78 248H142V388H78ZM174 124H238V388H174Z"
    const val PLAY = "M270 124V388L434 256Z"
    val FUNDO = Color(0xFF0A0E0D); val CLARO = Color(0xFFF4F7F6); val VERDE = Color(0xFF12CE8C)
}

/** Ícone do Tutto+: duas barras de sinal e o play. Um contorno na cor do tema separa o quadro dos fundos escuros. */
@Composable
fun LogoMark(sizePx: Int = 64) {
    val ring = Ux.Text3
    val barras = remember { PathParser().parsePathString(Marca.BARRAS).toPath() }
    val play = remember { PathParser().parsePathString(Marca.PLAY).toPath() }
    androidx.compose.foundation.Canvas(Modifier.size(sizePx.design)) {
        val k = size.width / 512f
        drawRoundRect(Marca.FUNDO, cornerRadius = androidx.compose.ui.geometry.CornerRadius(112f * k))
        val w = maxOf(12f * k, 1.5f)
        drawRoundRect(
            ring, topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2), size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(112f * k - w / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(w),
        )
        val c = drawContext.canvas
        c.save(); c.scale(k, k)
        drawPath(barras, Marca.VERDE)
        drawPath(play, Marca.CLARO)
        c.restore()
    }
}

/** Nome « tutto+ » desenhado (sem fonte), nas cores do tema: legível no escuro e no claro. */
@Composable
fun Wordmark(heightPx: Int = 52, modifier: Modifier = Modifier) {
    val ink = Ux.Text; val verde = Ux.Accent
    val tu = remember { PathParser().parsePathString(Marca.TU).toPath() }
    val tt = remember { PathParser().parsePathString(Marca.TT_MAIS).toPath() }
    val o = remember { PathParser().parsePathString(Marca.O_PLAY).toPath().apply { fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd } }
    androidx.compose.foundation.Canvas(modifier.size((heightPx * 616 / 180).design, heightPx.design)) {
        val k = size.height / 180f
        val traco = androidx.compose.ui.graphics.drawscope.Stroke(28f)
        val c = drawContext.canvas
        c.save(); c.scale(k, k); c.translate(-22f, -20f)
        drawPath(tu, ink, style = traco)
        drawPath(tt, verde, style = traco)
        drawPath(o, ink)
        c.restore()
    }
}

/** Pastille d'aide télécommande : « OK Valider », « ‹ Retour »… */
@Composable
fun KeyHint(key: String?, label: String, chevron: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .heightIn(min = 36.design).widthIn(min = 36.design)
                .border(2.design, Ux.LineKey, RoundedCornerShape(50))
                .padding(horizontal = 10.design),
            contentAlignment = Alignment.Center,
        ) {
            if (chevron) DIcon(Icons.Chevron, 18.design, Ux.Text2, strokeWidth = 2.5f)
            else Text(key.orEmpty(), color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx)
        }
        Spacer(Modifier.width(12.design))
        Text(label, color = Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx)
    }
}

/** Etiqueta « AO VIVO »: vermelha em todo o app, letra de 24 px. */
@Composable
fun LiveBadge(text: String, bg: Color = Ux.Live) {
    Box(Modifier.clip(RoundedCornerShape(Radius.BADGE.design)).background(bg).padding(horizontal = 14.design, vertical = 6.design)) {
        Text(text, color = if (bg == Ux.Accent) Ux.OnAccent else Ux.White, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1, softWrap = false)
    }
}

/**
 * Bouton pilule des maquettes : repos = fond [bg], focus = blanc / texte noir / ×1,06 / anneau accent.
 * Hauteur, marge et corps du texte sont ceux de la maquette (Regarder : 76 / 40 / 28 ; secondaire : 76 / 36 / 26).
 */
@Composable
fun PillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightPx: Int = 76,
    hPadPx: Int = 36,
    fontPx: Int = Txt.BODY,
    weight: FontWeight = FontWeight.SemiBold,
    bg: Color = Ux.Surface2,
    iconPath: String? = null,
    iconFill: Boolean = false,
    ringWidth: Dp = 6.design,
) {
    // Téléphone / tablette : la pilule grandit avec son libellé (2 lignes au plus) au lieu de le couper.
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    FocusSurface(
        onClick = onClick,
        shape = RoundedCornerShape((heightPx / 2).design),
        bg = bg,
        ringWidth = ringWidth,
        modifier = if (touch) modifier.heightIn(min = heightPx.designT) else modifier.height(heightPx.designT),
    ) { f ->
        Row(if (touch) Modifier.padding(horizontal = hPadPx.design, vertical = 8.design).heightIn(min = heightPx.designT) else Modifier.padding(horizontal = hPadPx.design).height(heightPx.designT), verticalAlignment = Alignment.CenterVertically) {
            val ink = if (f) Ux.TextOnLight else if (bg == Ux.Accent) Ux.OnAccent else Ux.Text
            if (iconPath != null) {
                DIcon(iconPath, (fontPx - 4).design, ink, fill = iconFill, strokeWidth = 2.2f)
                Spacer(Modifier.width(14.design))
            }
            Text(label, color = ink, fontFamily = Manrope, fontWeight = weight, fontSize = fontPx.spx, maxLines = if (touch) 2 else 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun SectionTitle(text: String, sizePx: Int = Txt.SUBTITLE) =
    Text(text, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = sizePx.spx, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)

/** Barre de progression fine (hauteur [heightPx], fond [track], remplissage accent). */
@Composable
fun ProgressLine(fraction: Float, modifier: Modifier = Modifier, heightPx: Int = 6, track: Color = Color.Transparent) {
    Box(modifier.height(heightPx.design).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).background(Ux.Accent))
    }
}

/** Dégradé horizontal « côté début → côté fin » : en RTL le côté du texte est à droite, donc le dégradé est inversé. */
@Composable
fun startToEndBrush(vararg stops: Pair<Float, Color>): androidx.compose.ui.graphics.Brush {
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val s = if (rtl) stops.map { (1f - it.first) to it.second }.reversed().toTypedArray() else stops
    return androidx.compose.ui.graphics.Brush.horizontalGradient(*s)
}
