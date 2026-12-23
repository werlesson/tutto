package com.ultratv.tv.nativeapp.ui.design

/**
 * Escala ÚNICA de textos da TV, em px da maquete 1920 × 1080 (`Txt.BODY.spx`). Nenhuma tela usa número solto: o teste
 * `DesignSystemTest` falha se aparecer um. O menor tamanho é 24, o mínimo legível a uns 3 m da TV.
 *
 * O que muda o peso de um texto é a cor ([Ux.Text], [Ux.Text2], [Ux.Text3]) e a fonte (Sora nos títulos, Manrope no resto),
 * não um tamanho intermediário.
 */
object Txt {
    /** Apoio: horário, metadados, selos, contadores, dicas. */
    const val CAPTION = 24
    /** Texto corrido, nome de item em lista, botão. */
    const val BODY = 28
    /** Título de seção, de cartão grande e de diálogo pequeno. */
    const val SUBTITLE = 34
    /** Título de painel ou de tela com lista. */
    const val TITLE = 40
    /** Nome do que está em destaque (programa, jogo, filme). */
    const val HEADLINE = 48
    /** Título principal de uma tela de abertura ou de uma ficha. */
    const val DISPLAY = 64

    /** Todos os tamanhos permitidos, do menor ao maior. */
    val SCALE = listOf(CAPTION, BODY, SUBTITLE, TITLE, HEADLINE, DISPLAY)

    /** Altura de linha de cada tamanho: folga maior no texto corrido, menor nos títulos. */
    fun line(size: Int): Int = when (size) {
        CAPTION -> 32
        BODY -> 38
        SUBTITLE -> 42
        TITLE -> 48
        HEADLINE -> 56
        else -> 72
    }
}

/** Cantos arredondados (px da maquete). Botão, filtro e pílula usam `RoundedCornerShape(50)`, sempre redondos. */
object Radius {
    /** Selo (HD, AO VIVO, ano). */
    const val BADGE = 8
    /** Logo, miniatura, campo pequeno. */
    const val TILE = 12
    /** Linha de lista, campo de texto, item de menu. */
    const val ROW = 18
    /** Cartão e pôster. */
    const val CARD = 28
    /** Janela por cima da tela. */
    const val DIALOG = 32
}
