package com.ultratv.tv.nativeapp.ui.saver

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.sport.GameOfDay
import com.ultratv.tv.nativeapp.data.sport.LeagueMatch
import com.ultratv.tv.nativeapp.data.sport.MatchState
import com.ultratv.tv.nativeapp.data.weather.HourWeather
import com.ultratv.tv.nativeapp.data.weather.Place
import com.ultratv.tv.nativeapp.data.weather.Sky
import com.ultratv.tv.nativeapp.data.weather.Weather
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Calendar

/** Descanso de tela com dados inventados: imagens em `build/outputs/ui-v2/`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi")
class SaverRenderTest {
    @get:Rule val rule = createComposeRule()
    private val agora = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 28, 21, 40, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    private val h = 3_600_000L

    private fun show(content: @Composable () -> Unit) {
        I18n.init(ApplicationProvider.getApplicationContext())
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(AppLang.PortugueseBr), LocalStrings provides stringsFor(AppLang.PortugueseBr), LocalTouch provides false) {
                Box(Modifier.fillMaxSize().background(Ux.Bg)) { content() }
            }
        }
        rule.waitForIdle()
    }

    private fun save(file: String) = File(File("build/outputs/ui-v2").also { it.mkdirs() }, file).outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }

    /** Fundo claro de propósito: é o pior caso para ler as letras brancas. */
    private fun fundo() = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888).also { b ->
        android.graphics.Canvas(b).drawPaint(android.graphics.Paint().apply { shader = android.graphics.LinearGradient(0f, 0f, 1920f, 1080f, intArrayOf(0xFFBFD9E8.toInt(), 0xFFE9B77C.toInt(), 0xFF6B3B4A.toInt()), null, android.graphics.Shader.TileMode.CLAMP) })
    }.asImageBitmap()

    private val tempo = Weather(27, Sky.CLEAR, false, 31, 24, 10, (0 until 18).map { i ->
        HourWeather(agora - agora % h + i * h, 27 - i % 4, listOf(Sky.CLEAR, Sky.FEW_CLOUDS, Sky.RAIN, Sky.STORM, Sky.CLOUDY)[(i / 3) % 5], i > 8)
    })
    private val faixas = listOf(
        SaverStrip.Channel("Canal Um HD", "Noite de Clássicos", "21:00 – 22:30", 0.4f),
        SaverStrip.Game(GameOfDay(LeagueMatch("1", agora + 22 * h, null, "Atlético Farol", "Serrano", null, null, null, null, MatchState.PRE, null, null), "Copa", null, false)),
        SaverStrip.Resume("Costa Norte · T2 E5", true, null),
    )
    private fun titulo(nome: String) = SaverSlide(true, 1, nome, 2024, "Drama", 8.3, fundo())

    @Test fun completo() {
        show { SaverContent(titulo("A Luz do Farol"), tempo, faixas, 0, agora) }
        rule.onNodeWithText("segunda-feira, 28 de dezembro").assertIsDisplayed()
        rule.onNodeWithText("Máxima 31° · Mínima 24° · Chuva 10%").assertIsDisplayed()
        rule.onNodeWithText("Canal Um HD").assertIsDisplayed()
        save("descanso-tv-pt.png")
    }

    /** Título em duas linhas: não encosta na linha de baixo nem na previsão. */
    @Test fun titulo_comprido_e_jogo() {
        show { SaverContent(titulo("A Longa Viagem de Volta para a Casa Encantada da Montanha Azul"), tempo, faixas, 1, agora) }
        val t = rule.onNodeWithText("A Longa Viagem de Volta para a Casa Encantada da Montanha Azul").fetchSemanticsNode().boundsInRoot
        val p = rule.onNodeWithText("Máxima 31° · Mínima 24° · Chuva 10%").fetchSemanticsNode().boundsInRoot
        val j = rule.onNodeWithText("Atlético Farol x Serrano").fetchSemanticsNode().boundsInRoot
        assertTrue(t.bottom < j.top); assertTrue(p.bottom < t.top || p.left > t.right)
        save("descanso-jogo-tv-pt.png")
    }

    @Test fun sem_cidade_sem_titulo_e_sem_nada_na_faixa() {
        show { SaverContent(null, null, emptyList(), 0, agora) }
        rule.onNodeWithText("segunda-feira, 28 de dezembro").assertIsDisplayed()
    }

    /** A explicação aparece inteira antes da resposta. */
    @Test fun permissao_da_cidade() {
        show { AllowCityDialog({}, {}) }
        val r = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        rule.onNodeWithText("A TV não tem GPS", substring = true).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(r)
        assertTrue(!r.single().hasVisualOverflow)
        rule.onNodeWithText("Permitir").assertIsDisplayed()
        save("descanso-permitir-tv-pt.png")
    }

    @Test fun configuracoes() {
        show {
            Column(Modifier.padding(72.design), verticalArrangement = Arrangement.spacedBy(24.design)) {
                SaverPaneContent(SaverSettingsViewModel.Ui(true, 4), Place("Vila Um", "Ceará", 0.0, 0.0), false, {}, {}, {}, {})
            }
        }
        rule.onNodeWithText("Vila Um, Ceará").assertIsDisplayed(); rule.onNodeWithText("Ver agora").assertIsDisplayed()
        save("descanso-config-tv-pt.png")
    }
}
