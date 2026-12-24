package com.ultratv.tv.nativeapp.ui.player.engine

/**
 * Ao começar um filme, a TV pode trocar de frequência (24 Hz) : o HDMI cai por um instante e o Android avisa que a saída de som sumiu, o
 * mesmo aviso de um fone desconectado. O ExoPlayer pausa, e o filme ficava parado até alguém apertar Play. Na TV, uma pausa dessas logo
 * depois do começo ou da troca de frequência é desfeita ; no meio do filme, ou no celular, a pausa continua valendo.
 */
internal object NoisyPause {
    const val START_MS = 15_000L

    /** [sinceOpenMs] : desde que o vídeo foi aberto ; [sincePictureMs] : desde a primeira imagem, nulo se ainda não veio. */
    fun undo(tv: Boolean, sinceOpenMs: Long, sincePictureMs: Long?, switching: Boolean): Boolean =
        tv && (switching || sincePictureMs == null || sinceOpenMs in 0 until START_MS || sincePictureMs in 0 until START_MS)
}
