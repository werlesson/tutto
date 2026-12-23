package com.ultratv.tv.nativeapp.ui.player.zap

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Cortina da troca de canal : fecha no pedido, espera o canal com o nome dele e abre na imagem. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class ZapCurtainTest {
    @get:Rule val rule = createComposeRule()
    private val outDir = File("build/outputs/ui-v2").also { it.mkdirs() }
    private var key by mutableStateOf("a")
    private var loading by mutableStateOf(false)
    private var name by mutableStateOf("Arena Mundo")

    private fun show() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF3B7A8F), Color(0xFFE9B872), Color(0xFFC8733A))))) { ZapCurtain(key, loading, name, "Canal 103") }
        }
        rule.mainClock.advanceTimeBy(100)
    }

    private fun now(change: () -> Unit) { rule.runOnIdle(change); rule.waitForIdle() }

    private fun shot(file: String): Bitmap {
        val b = rule.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, file).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return b
    }

    private fun curtain() = rule.onAllNodes(hasTestTag("zap-curtain")).fetchSemanticsNodes().isNotEmpty()

    @Test fun capture_troca_de_canal() {
        show()
        assertTrue("canal já no ar : sem cortina", !curtain())
        now { key = "b"; name = "Canal da Praia" }
        rule.mainClock.advanceTimeBy(130); assertTrue(curtain()); shot("canal-fechando-tv-pt.png")
        now { loading = true }
        rule.mainClock.advanceTimeBy(900); val closed = shot("canal-esperando-tv-pt.png")
        assertTrue(rule.onAllNodes(hasText("Canal da Praia")).fetchSemanticsNodes().isNotEmpty())
        assertTrue("imagem antiga escondida", Color(closed.getPixel(960, 60)).red < 0.1f && Color(closed.getPixel(960, 1000)).green < 0.12f)
        now { loading = false }
        rule.mainClock.advanceTimeBy(190); shot("canal-abrindo-tv-pt.png")
        rule.mainClock.advanceTimeBy(900); assertTrue("imagem nova inteira", !curtain())
    }

    @Test fun seNadaCarregarACortinaAbre() {
        show()
        now { key = "b" }
        rule.mainClock.advanceTimeBy(500); assertTrue(curtain())
        rule.mainClock.advanceTimeBy(CurtainMath.WAIT_MS + 1_200); assertTrue(!curtain())
    }

    @Test fun abrirUmCanalComecaFechado() {
        loading = true
        show()
        assertTrue(curtain())
        now { loading = false }
        rule.mainClock.advanceTimeBy(1_200); assertTrue(!curtain())
    }

    @Test fun medidas() {
        assertEquals(0f, CurtainMath.slit(1080f, -0.2f), 0f)
        assertEquals(540f, CurtainMath.slit(1080f, 0.5f), 0.01f)
        for (i in 0..4) for (k in 0..20) assertTrue(CurtainMath.bar(i, k / 20f) in 0.27f..1.01f)
    }
}
