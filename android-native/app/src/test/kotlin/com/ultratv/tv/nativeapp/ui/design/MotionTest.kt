package com.ultratv.tv.nativeapp.ui.design

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.ultratv.tv.nativeapp.adaptive.UiEffects
import com.ultratv.tv.nativeapp.ui.catalog.PosterCellTv
import com.ultratv.tv.nativeapp.ui.catalog.PosterItem
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Contorno que desliza e capa que vira tela. Janela de 960 x 540 dp a 2,0 (1920 x 1080 px). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class MotionTest {
    @get:Rule val rule = createComposeRule()
    private val outDir = File("build/outputs/ui-v2").also { it.mkdirs() }

    @Test fun aparelhoModestoTemOsMovimentosEQuemDesligaNao() {
        assertTrue(Animations.resolve(AnimationLevel.AUTO, UiEffects.NONE).motion)
        assertFalse(Animations.resolve(AnimationLevel.OFF, UiEffects.FULL).motion)
        assertEquals(1f, Animations.resolve(AnimationLevel.OFF, UiEffects.FULL).focusScale(1.15f), 0f)
    }

    @Test fun umaTravadaNaoPulaAAnimacao() {
        assertEquals(16f, MotionMath.step(16_000_000L), 0.01f)
        assertEquals(MotionMath.MAX_STEP_MS, MotionMath.step(400_000_000L), 0.01f)
        assertEquals(0f, MotionMath.step(-5L), 0f)
    }

    @Test fun contornoComZoomEFolga() {
        val r = MotionMath.ring(Rect(100f, 100f, 300f, 400f), 1.1f, 10f)
        assertEquals(79f, r.left, 0.01f); assertEquals(321f, r.right, 0.01f)
        assertEquals(74f, r.top, 0.01f); assertEquals(426f, r.bottom, 0.01f)
    }

    private fun shot(name: String) {
        val b = rule.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, name).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun screen(content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalTouch provides false) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                MotionHost { Box(Modifier.fillMaxSize().background(Ux.Bg)) { content() } }
            }
        }
        rule.mainClock.advanceTimeBy(100)
    }

    private fun focus(r: FocusRequester) { rule.runOnUiThread { r.requestFocus() } }
    private fun glide(): Rect? = glideRef?.takeIf { it.spec != null }?.visual()
    private var glideRef: FocusGlide? = null

    @Test fun oContornoSaiDeUmItemEChegaAoOutro() {
        val a = FocusRequester(); val b = FocusRequester()
        screen {
            glideRef = LocalFocusGlide.current
            Row(Modifier.padding(50.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                for (r in listOf(a, b)) FocusSurface({}, Modifier.width(100.dp).height(80.dp).focusRequester(r), focusedScale = 1f) { }
            }
        }
        focus(a); rule.mainClock.advanceTimeBy(600)
        assertEquals("parado no primeiro", 100f, glide()!!.left, 1f)
        assertEquals(300f, glide()!!.right, 1f)
        focus(b); rule.mainClock.advanceTimeBy(80)
        val mid = glide()!!.left
        assertTrue("no meio do caminho : $mid", mid > 105f && mid < 339f)
        rule.mainClock.advanceTimeBy(500)
        assertEquals("chegou ao segundo", 340f, glide()!!.left, 1f)
        assertEquals(1, rule.onAllNodes(hasTestTag("focus-glide")).fetchSemanticsNodes().size)
    }

    /** Quem perde o foco encolhe aos poucos, e quem recebe parte do próprio tamanho. */
    @Test fun oItemQuePerdeOFocoEncolheAosPoucos() {
        val a = FocusRequester(); val b = FocusRequester()
        screen {
            Row(Modifier.padding(50.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                for ((i, r) in listOf(a, b).withIndex()) FocusSurface({}, Modifier.width(100.dp).height(80.dp).focusRequester(r), focusedScale = 1.2f) { Box(Modifier.fillMaxSize().testTag("z$i")) }
            }
        }
        fun w(i: Int) = rule.onNode(hasTestTag("z$i"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.width
        focus(a); rule.mainClock.advanceTimeBy(600)
        assertEquals(240f, w(0), 1f)
        focus(b); rule.mainClock.advanceTimeBy(64)
        assertTrue("encolhendo : ${w(0)}", w(0) > 202f && w(0) < 239f)
        assertTrue("crescendo : ${w(1)}", w(1) > 201f && w(1) < 239f)
        rule.mainClock.advanceTimeBy(600)
        assertEquals(200f, w(0), 1f); assertEquals(240f, w(1), 1f)
    }

    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    @Test fun medidaDaRolagem() {
        val f = List(12) { FocusRequester() }
        for (own in listOf(true)) {
            lateinit var st: androidx.compose.foundation.lazy.LazyListState
            val spec = object : androidx.compose.foundation.gestures.BringIntoViewSpec {
                @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
                override val scrollAnimationSpec: androidx.compose.animation.core.AnimationSpec<Float> = androidx.compose.animation.core.tween(1000, easing = androidx.compose.animation.core.LinearEasing)
                override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) = offset - 0.3f * containerSize
            }
            screen {
                st = androidx.compose.foundation.lazy.rememberLazyListState()
                CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides spec) {
                    androidx.compose.foundation.lazy.LazyRow(state = st) { items(12) { i -> FocusSurface({}, Modifier.width(200.dp).height(80.dp).focusRequester(f[i])) { } } }
                }
            }
            focus(f[1]); rule.mainClock.advanceTimeBy(1500)
            focus(f[3]); val l = StringBuilder()
            repeat(24) { rule.mainClock.advanceTimeBy(48); l.append(st.firstVisibleItemIndex * 400 + st.firstVisibleItemScrollOffset).append(' ') }
            println("ROLAGEM $l")
            File(outDir, "rolagem.txt").writeText(l.toString())
            throw AssertionError("ROLAGEM $l")
        }
    }

    @Test fun semItemEmFocoOContornoSome() {
        val a = FocusRequester(); val on = androidx.compose.runtime.mutableStateOf(true)
        screen {
            glideRef = LocalFocusGlide.current
            if (on.value) FocusSurface({}, Modifier.width(100.dp).height(80.dp).focusRequester(a)) { }
        }
        focus(a); rule.mainClock.advanceTimeBy(500)
        assertTrue(glide() != null)
        rule.runOnIdle { on.value = false }; rule.waitForIdle(); rule.mainClock.advanceTimeBy(200)
        assertTrue("sem dono", glide() == null)
    }

    private fun art(color: Int): String {
        val b = Bitmap.createBitmap(200, 300, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); c.drawColor(color)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG); p.color = 0xFFF2C14E.toInt(); c.drawCircle(100f, 110f, 50f, p)
        return File.createTempFile("capa", ".png").also { f -> f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }.absolutePath
    }

    @Test fun capture_capa_que_vira_tela() {
        val focus = List(5) { FocusRequester() }
        val items = listOf(0xFF2A5D8F, 0xFF7A3B5E, 0xFF1F7A5C, 0xFF8A4B2A, 0xFF3D3F8A).mapIndexed { i, c -> PosterItem(i.toLong(), "Título ${i + 1}", art(c.toInt()), 2024, 7.5) }
        var opened = 0
        var zoom: PosterZoom? = null
        screen {
            zoom = LocalPosterZoom.current; glideRef = LocalFocusGlide.current
            Column(Modifier.padding(start = 90.dp, top = 260.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items.forEachIndexed { i, it -> PosterCellTv(it, Modifier.width(100.dp).focusRequester(focus[i]).testTag("p$i"), null, 100.dp) { opened++ } }
                }
            }
        }
        focus(focus[1]); rule.mainClock.advanceTimeBy(700)
        Thread.sleep(300); rule.mainClock.advanceTimeBy(50)
        focus(focus[2]); rule.mainClock.advanceTimeBy(96); shot("foco-deslizando-tv-pt.png")
        rule.mainClock.advanceTimeBy(170); shot("foco-reflexo-tv-pt.png")
        rule.mainClock.advanceTimeBy(700)
        val card = glideRef!!.posterRect()!!
        // OK na capa : a janela parte da capa e termina na tela inteira, e a camada some sozinha.
        rule.runOnUiThread { zoom!!.open(null, "x"); }
        assertTrue("sem posição não há animação", zoom!!.shot == null)
        rule.onNode(hasTestTag("p2")).fetchSemanticsNode()
        rule.runOnUiThread { rule.onRoot(); clickFocused() }
        rule.mainClock.advanceTimeBy(150); shot("capa-crescendo-tv-pt.png")
        assertEquals(1, opened)
        val z = zoom!!; val full = Rect(0f, 0f, 1920f, 1080f)
        val w = z.window(z.shot!!, full, null)
        assertTrue("cresceu : $w", w.width > card.width && w.width < 1920f)
        rule.mainClock.advanceTimeBy(700)
        assertTrue("a camada saiu", z.shot == null)
        // Ida e volta : só encolhe quando se cai na tela de origem.
        rule.runOnUiThread { z.onScreen("lista", false) }
        rule.runOnUiThread { clickFocused(); z.onScreen("ficha", true) }
        rule.mainClock.advanceTimeBy(900)
        rule.runOnUiThread { z.onScreen("player", false) }; assertTrue(z.shot == null)
        rule.runOnUiThread { z.onScreen("ficha", true) }; assertTrue(z.shot == null)
        rule.runOnUiThread { z.onScreen("lista", false) }; assertTrue("voltou : encolhe", z.shot != null && z.closing)
        rule.mainClock.advanceTimeBy(190); shot("capa-voltando-tv-pt.png")
        rule.mainClock.advanceTimeBy(600); assertTrue(z.shot == null)
    }

    private fun clickFocused() {
        val v = (glideRef!!.view as android.view.View)
        for (a in listOf(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP)) v.dispatchKeyEvent(android.view.KeyEvent(a, android.view.KeyEvent.KEYCODE_DPAD_CENTER))
    }
}
