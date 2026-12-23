package com.ultratv.tv.nativeapp.ui.design

import android.graphics.drawable.Animatable as DrawableAnimatable
import android.widget.ImageView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.ultratv.tv.nativeapp.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Abertura completa ou nenhuma. */
enum class StartupMode { FULL, NONE }

/**
 * Tempos da abertura. O desenho está em `res/drawable/abertura.xml` (gerado por `.github/abertura.py`) : o símbolo acende, as
 * barras viram os dois « t » e o play entra no « o ». Aqui fica só quando ela sai de cena.
 */
object StartupPlan {
    /** Até o nome estar pronto e parado por um instante. */
    const val SHOW_MS = 1_500
    /** Dissolve para o app, já carregado por trás. */
    const val FADE_MS = 260
    private const val GLOW_START_MS = 200f
    private const val GLOW_MS = 700f

    /** Só não aparece se a pessoa desligou as animações, no app ou no aparelho. Aparelho modesto também mostra : ver [StartupAnimation]. */
    fun mode(animationsOff: Boolean): StartupMode = if (animationsOff) StartupMode.NONE else StartupMode.FULL

    /** Échelle d'animation du système coupée (Options développeur : « Échelle de durée de l'animateur » = 0). */
    fun systemAnimationsOff(animatorDurationScale: Float): Boolean = animatorDurationScale <= 0f

    /** Brilho verde atrás da marca, de 0 a 1. */
    fun glow(tMs: Float): Float = ((tMs - GLOW_START_MS) / GLOW_MS).coerceIn(0f, 1f)
}

/** Uma vez por processo : voltar ao app não repete a abertura. Qualquer botão do controle a dispensa ([skip]). */
object StartupSeen {
    @Volatile internal var played = false
    internal val skipped = MutableStateFlow(false)
    fun skip() { skipped.value = true }
}

/**
 * Abertura por cima do app, que se monta e carrega por trás : ela nunca atrasa o carregamento. O desenho animado é do próprio
 * Android e roda na linha de desenho, não na do app : continua liso num Firestick enquanto a primeira tela é montada.
 */
@Composable
fun StartupAnimation(userOff: Boolean = false) {
    val ctx = LocalContext.current
    val mode = remember {
        val scale = runCatching { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
        if (StartupSeen.played) StartupMode.NONE else StartupPlan.mode(userOff || StartupPlan.systemAnimationsOff(scale))
    }
    var done by remember { mutableStateOf(mode == StartupMode.NONE) }
    val t = remember { Animatable(0f) }
    val out = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (mode == StartupMode.NONE) return@LaunchedEffect
        StartupSeen.played = true
        val show = launch { t.animateTo(StartupPlan.SHOW_MS.toFloat(), tween(StartupPlan.SHOW_MS, easing = LinearEasing)) }
        val skip = launch { StartupSeen.skipped.first { it }; show.cancel() }
        show.join(); skip.cancel()
        out.animateTo(1f, tween(StartupPlan.FADE_MS, easing = LinearEasing))
        done = true
    }
    if (done) return
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - out.value; val z = 1f + 0.05f * out.value; scaleX = z; scaleY = z }
            .drawBehind {
                drawRect(Marca.FUNDO)
                val r = size.height * 0.62f
                drawRect(Brush.radialGradient(
                    0f to Marca.VERDE.copy(alpha = 0.15f), 0.25f to Marca.VERDE.copy(alpha = 0.105f), 0.5f to Marca.VERDE.copy(alpha = 0.045f), 0.75f to Marca.VERDE.copy(alpha = 0.012f), 1f to Color.Transparent,
                    center = Offset(size.width / 2f, size.height / 2f), radius = r,
                ), alpha = StartupPlan.glow(t.value))
            },
        contentAlignment = Alignment.Center,
    ) {
        // Tamanho natural do desenho, na densidade do sistema : o símbolo cai em cima do da tela de abertura do Android.
        AndroidView(
            factory = { c ->
                ImageView(c).apply {
                    setImageResource(R.drawable.abertura)
                    // Depois do primeiro desenho : antes disso ainda é a tela do sistema que aparece.
                    post { (drawable as? DrawableAnimatable)?.start() }
                }
            },
            modifier = Modifier.wrapContentSize(unbounded = true),
        )
    }
}
