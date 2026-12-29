package com.ultratv.tv.nativeapp.ui.design

/**
 * Escala ÚNICA de textos da TV, em px da maquete 1920 × 1080 (`Txt.BODY.spx`). Nenhuma tela usa número solto: o teste
 * `DesignSystemTest` falha se aparecer um. Medida na TV do dono (Firestick 4K): 24 no menor texto ficava grande demais. Quem prefere
 * letras maiores usa Configurações › Exibição › Tamanho do texto › Grande, que devolve a escala anterior.
 *
 * O que muda o peso de um texto é a cor ([Ux.Text], [Ux.Text2], [Ux.Text3]) e a fonte (Sora nos títulos, Manrope no resto),
 * não um tamanho intermediário.
 */
object Txt {
    /** Apoio: horário, metadados, selos, contadores, dicas. */
    const val CAPTION = 20
    /** Texto corrido, nome de item em lista, botão. */
    const val BODY = 24
    /** Título de seção, de cartão grande e de diálogo pequeno. */
    const val SUBTITLE = 28
    /** Título de painel ou de tela com lista. */
    const val TITLE = 34
    /** Nome do que está em destaque (programa, jogo, filme). */
    const val HEADLINE = 42
    /** Título principal de uma tela de abertura ou de uma ficha. */
    const val DISPLAY = 56
    /** Só o relógio do descanso de tela: precisa ser lido de longe. Fora da [SCALE]. */
    const val CLOCK = 132

    /** Todos os tamanhos permitidos, do menor ao maior. */
    val SCALE = listOf(CAPTION, BODY, SUBTITLE, TITLE, HEADLINE, DISPLAY)

    /** Altura de linha de cada tamanho: folga maior no texto corrido, menor nos títulos. */
    fun line(size: Int): Int = when (size) {
        CAPTION -> 27
        BODY -> 32
        SUBTITLE -> 35
        TITLE -> 42
        HEADLINE -> 50
        CLOCK -> 146
        else -> 64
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
