package com.ultratv.tv.nativeapp.ui.player.after

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Fim do filme e pausa entre episódios, pelo controle, com títulos inventados. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi")
class AfterPlaybackRenderTest {
    @get:Rule val rule = createComposeRule()
    private val done = mutableListOf<String>()

    private fun show(content: @Composable (DesignStrings) -> Unit) {
        I18n.init(ApplicationProvider.getApplicationContext())
        val lang = AppLang.PortugueseBr
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                Box(Modifier.fillMaxSize().background(Ux.Bg)) { content(LocalDs.current) }
            }
        }
        rule.waitForIdle()
        press(Key.ShiftLeft)
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
    }

    private fun press(k: Key) { rule.onRoot().performKeyInput { pressKey(k) }; rule.waitForIdle() }
    private fun photo(name: String) {
        File("build/outputs/ui-v2").mkdirs()
        File("build/outputs/ui-v2/$name").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun fimDoFilme() {
        val picks = listOf(AfterFilmPick(1, "O Relojoeiro", null, 2021), AfterFilmPick(2, "Serra Acima", null, 2019), AfterFilmPick(3, "Vento Sul", null, 2023))
        show { D -> AfterFilm(D, "Órbita Baixa", picks, onPick = { done += it.title }, onBack = { done += "voltar" }) }
        photo("fim-do-filme-tv-pt.png")
        press(Key.DirectionRight); press(Key.Enter)
        assertEquals(listOf("Serra Acima"), done)
        press(Key.DirectionDown)
        rule.onNodeWithText("Voltar à página do filme").assertIsFocused()
        press(Key.Enter)
        assertEquals("voltar", done.last())
    }

    @Test fun aindaAssistindo() {
        show { D -> StillWatchingDialog(D, "4. O Farol", onStay = { done += "continuar" }, onLeave = { done += "sair" }) }
        rule.onNodeWithText("Continuar assistindo").assertIsFocused()
        photo("ainda-assistindo-tv-pt.png")
        press(Key.Enter)
        assertEquals(listOf("continuar"), done)
    }

    @Test fun semResposta_sai() {
        show { D -> StillWatchingDialog(D, "4. O Farol", onStay = { done += "continuar" }, onLeave = { done += "sair" }) }
        rule.mainClock.advanceTimeBy(StillWatching.GIVE_UP_MS)
        rule.waitForIdle()
        assertEquals(listOf("sair"), done)
    }
}
