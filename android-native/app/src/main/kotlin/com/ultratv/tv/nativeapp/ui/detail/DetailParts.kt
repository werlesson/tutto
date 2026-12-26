package com.ultratv.tv.nativeapp.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ultratv.tv.nativeapp.ui.design.Text
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import coil3.request.crossfade
import androidx.compose.ui.unit.sp
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.favoritesShort
import com.ultratv.tv.nativeapp.ui.common.FavoriteToggleViewModel
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PillButton
import com.ultratv.tv.nativeapp.ui.design.PosterImage
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Radius

/** Taille de décodage unique du fond de fiche : 1280×720 px suffisent (la source TMDB fait 1280 px) et ménagent la mémoire d'une box 32 bits. */
private const val BACKDROP_W = 1280
private const val BACKDROP_H = 720

/**
 * Fond plein écran de la fiche : UNE seule grande image, décodée à taille explicite, sans flou ni animation.
 * Un « fond » portrait (certaines sources y mettent l'affiche) est détecté au chargement : on montre alors l'affiche 2:3 nette
 * à droite sur un aplat, jamais agrandie en plein cadre.
 */
@Composable
fun DetailBackdrop(backdrop: String?, poster: String?, title: String, posterAlign: Alignment = Alignment.CenterEnd, posterTop: androidx.compose.ui.unit.Dp = 0.dp) {
    val ctx = LocalContext.current
    var portrait by remember(backdrop) { mutableStateOf(backdrop.isNullOrBlank()) }
    Box(Modifier.fillMaxSize().background(Ux.Tone).testTag("dt-backdrop")) {
        if (!backdrop.isNullOrBlank() && !portrait) {
            val request = remember(backdrop) {
                ImageRequest.Builder(ctx).data(backdrop).size(BACKDROP_W, BACKDROP_H).scale(coil3.size.Scale.FILL).crossfade(false).build()
            }
            AsyncImage(
                model = request, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                onSuccess = { st -> val img = st.result.image; if (img.width.toFloat() / img.height.coerceAtLeast(1) < 1.3f) portrait = true },
                onError = { portrait = true },
            )
        }
        if (portrait) {
            val art = poster ?: backdrop
            PosterImage(art, title, Modifier.align(posterAlign).padding(end = 150.design, top = posterTop).testTag("dt-backdrop-poster").height(660.design).aspectRatio(2f / 3f), radius = Radius.ROW, decodeSize = DpSize(220.dp, 330.dp))
        }
    }
}

/**
 * Logo oficial do título (TMDB) no lugar do nome em texto. Enquanto a imagem não chega (ou se falta, falha ou não tem contraste,
 * ver [LogoInkLogic]), fica o [fallback]. A troca é um esmaecer curto ; com Animações desligadas, é direta.
 */
@Composable
fun TitleLogo(logo: String?, title: String, maxWidth: androidx.compose.ui.unit.Dp, maxHeight: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier, fallback: @Composable () -> Unit) {
    if (logo.isNullOrBlank()) { Box(modifier, contentAlignment = Alignment.BottomStart) { fallback() }; return }
    val ctx = LocalContext.current
    val background = Ux.Bg.toArgb()
    var picture by remember(logo) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var ink by remember(logo) { mutableStateOf(LogoInk.TEXT) }
    // Sem bitmap de hardware : os pontos da imagem precisam ser lidos para medir o contraste.
    LaunchedEffect(logo, background) {
        val result = ctx.imageLoader.execute(ImageRequest.Builder(ctx).data(logo).size(800, 310).allowHardware(false).crossfade(false).build())
        val bmp = (result as? SuccessResult)?.image?.toBitmap() ?: return@LaunchedEffect
        ink = withContext(Dispatchers.Default) { LogoInkLogic.decide(logoSample(bmp), background) }
        picture = bmp
    }
    val ready = picture?.takeIf { ink != LogoInk.TEXT }
    val moving = com.ultratv.tv.nativeapp.ui.design.LocalAnimations.current.motion
    val shown = remember(logo) { Animatable(0f) }
    LaunchedEffect(ready != null) { if (ready != null) { if (moving) shown.animateTo(1f, tween(LOGO_FADE_MS)) else shown.snapTo(1f) } }
    val done by remember(logo) { derivedStateOf { shown.value >= 1f } }
    Box(modifier, contentAlignment = Alignment.BottomStart) {
        if (ready == null || !done) Box(Modifier.graphicsLayer { alpha = 1f - shown.value }) { fallback() }
        if (ready != null) Image(
            bitmap = remember(ready) { ready.asImageBitmap() }, contentDescription = title, contentScale = ContentScale.Fit, alignment = Alignment.BottomStart,
            colorFilter = if (ink == LogoInk.TINT) ColorFilter.tint(Ux.Text) else null,
            modifier = Modifier.widthIn(max = maxWidth).heightIn(max = maxHeight).graphicsLayer { alpha = shown.value },
        )
    }
}

private const val LOGO_FADE_MS = 220

/** Uma grade de até 64 × 64 pontos : basta para decidir e não pesa. */
private fun logoSample(b: android.graphics.Bitmap): IntArray {
    val w = b.width.coerceIn(1, 64); val h = b.height.coerceIn(1, 64)
    return IntArray(w * h) { i -> b.getPixel((i % w) * b.width / w, (i / w) * b.height / h) }
}

/** Pastille cliquable (réalisateur, acteur) vers la page de la personne. */
@Composable
fun PersonPill(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FocusSurface(onClick = onClick, shape = RoundedCornerShape(50), bg = Ux.Surface2, ringWidth = 4.design, focusedScale = 1.03f, modifier = modifier.height(52.design)) { f ->
        Box(Modifier.height(52.design).padding(horizontal = 24.design), contentAlignment = Alignment.Center) {
            Text(name, color = if (f) Ux.TextOnLight else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 300.design))
        }
    }
}


