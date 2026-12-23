package com.ultratv.tv.nativeapp.ui.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guarda do sistema de design: tamanho de texto, cor e canto só saem de [Txt], [Ux] e [Radius]. Lê o código das telas e
 * falha na primeira que usar um número ou uma cor solta. O layout de celular (`mobile/`) e os `.sp` de toque ficam de fora.
 */
class DesignSystemTest {
    private val raiz = File("src/main/kotlin/com/ultratv/tv/nativeapp/ui")
    /** Onde os valores são definidos, e os desenhos que não são interface (QR Code, abertura). */
    private val definicoes = setOf("design/Tokens.kt", "design/Palette.kt", "design/Design.kt", "design/Personalization.kt", "design/QrCode.kt", "design/StartupAnimation.kt")

    private fun fora(regra: Regex, excecao: (String) -> Boolean = { false }): List<String> =
        raiz.walkTopDown().filter { it.extension == "kt" }.flatMap { f ->
            val rel = f.relativeTo(raiz).invariantSeparatorsPath
            if (rel.startsWith("mobile/") || rel.startsWith("theme/") || rel in definicoes) emptySequence()
            else f.readLines().asSequence().mapIndexedNotNull { i, l -> if (regra.containsMatchIn(l) && !excecao(l)) "$rel:${i + 1}  ${l.trim().take(110)}" else null }
        }.toList()

    private fun nada(oQue: String, achados: List<String>) = assertTrue("$oQue (${achados.size}):\n" + achados.take(25).joinToString("\n"), achados.isEmpty())

    @Test fun textosSoDaEscala() {
        nada("Use Txt.CAPTION, BODY, SUBTITLE, TITLE, HEADLINE ou DISPLAY", fora(Regex("""(?<!letterSpacing = )\b\d+\.(spx|vs)\b""")))
        nada("Tamanho escolhido por condição também vem de Txt", fora(Regex("""\b\d+\)\.(spx|vs)\b""")) { "letterSpacing" in it || "size *" in it })
        nada("fontPx precisa vir de Txt", fora(Regex("""\bfontPx(: Int)? = \d""")))
    }

    @Test fun coresSoDaPaleta() = nada("Use uma cor de Ux", fora(Regex("""\bColor\(0x""")) { "style.color.rgb" in it })

    @Test fun cantosSoDaEscala() = nada("Use Radius ou RoundedCornerShape(50)", fora(Regex("""RoundedCornerShape\(([5-9]|[1-3]\d)\.design\)""")))

    @Test fun escalaCrescenteENadaAbaixoDe24() {
        assertEquals(Txt.SCALE.sorted(), Txt.SCALE)
        assertEquals(24, Txt.SCALE.first())
        for (t in Txt.SCALE) assertTrue("altura de linha de $t", Txt.line(t) >= t * 1.1)
    }

    private fun contraste(a: Color, b: Color): Float { val x = a.luminance() + 0.05f; val y = b.luminance() + 0.05f; return if (x > y) x / y else y / x }

    /** Todo texto da paleta do Tutto+ se lê nos fundos em que aparece (4,5:1 ou mais). */
    @Test fun contrasteDaPaleta() {
        val p = DarkPalette
        for ((nome, fundo) in listOf("fundo" to p.bg, "cartão" to p.card, "botão" to p.button, "escolhido" to p.nowTint)) for ((t, cor) in listOf("texto" to p.text, "texto2" to p.text2, "texto3" to p.text3, "destaque" to p.accentText))
            assertTrue("$t sobre $nome: ${contraste(cor, fundo)}", contraste(cor, fundo) >= 4.5f)
        assertTrue(contraste(p.focusText, p.focusFill) >= 7f); assertTrue(contraste(p.focusText2, p.focusFill) >= 4.5f)
        for (c in listOf(Ux.Warn, Ux.Danger, Ux.Info, p.accent)) assertTrue("estado $c", contraste(p.focusText, c) >= 4.5f)
        assertTrue("AO VIVO", contraste(Color.White, Ux.Live) >= 4.5f)
    }
}
