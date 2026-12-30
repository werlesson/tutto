package com.ultratv.tv.nativeapp.data.remote

import kotlin.math.exp

/** Rolagem pedida pelos dois dedos, em frações da LARGURA da tela ; positivo = conteúdo vai para a direita / para baixo. */
data class RemoteScroll(val dx: Float, val dy: Float)

/** Contas do cursor na TV, sem Android: testadas à parte. */
object PointerMath {
    private const val EDGE = 0.012f
    /** Tempo encostado antes de a tela andar: passar pela borda sem querer não rola. */
    const val EDGE_WAIT_MS = 220L
    private const val SMOOTH_MS = 16f
    private const val QUICK_MS = 7f

    /** Borda em que o cursor está encostado com o dedo segurando: (-1, 0 ou 1) em cada sentido ; null = nenhuma. */
    fun edge(p: RemotePointer): Pair<Int, Int>? {
        if (!p.shown || !p.held) return null
        val x = if (p.x <= EDGE) -1 else if (p.x >= 1 - EDGE) 1 else 0
        val y = if (p.y <= EDGE) -1 else if (p.y >= 1 - EDGE) 1 else 0
        return if (x == 0 && y == 0) null else x to y
    }

    /** Larguras de tela por segundo: começa devagar e acelera no primeiro segundo e meio. */
    fun edgeSpeed(sinceMs: Long): Float = 0.22f + 0.38f * (sinceMs / 1500f).coerceIn(0f, 1f)

    /**
     * Fração do caminho a andar neste quadro. As mensagens chegam em rajadas pelo Wi-Fi; o desenho anda sem degraus. Quanto maior a
     * distância que falta ([gap], em telas), mais depressa: o gesto rápido não arrasta, e o fino continua macio.
     */
    fun glide(frameMs: Float, gap: Float = 0f): Float = 1f - exp(-frameMs.coerceIn(1f, 50f) / (SMOOTH_MS - gap * 290f).coerceAtLeast(QUICK_MS))
}
