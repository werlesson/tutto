package com.ultratv.tv.nativeapp.ui.sport

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import com.ultratv.tv.nativeapp.data.sport.LeagueCatalog
import com.ultratv.tv.nativeapp.data.sport.MyTeam
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Escolha do time pelo controle, com times inventados: competição em foco, desce para a grade, OK escolhe. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi")
class MyTeamRenderTest {
    @get:Rule val rule = createComposeRule()
    private val picked = mutableListOf<MyTeam?>()

    private fun show(current: MyTeam?) {
        I18n.init(ApplicationProvider.getApplicationContext())
        val lang = AppLang.PortugueseBr
        val teams = listOf("Atlético da Serra", "Azul", "Barra Funda", "Canto do Rio", "Estrela do Norte", "Ferroviário do Vale", "Litoral", "Maré Alta", "Náutico da Lagoa", "Operário", "Verde", "União da Praia").map { TeamPick(it, null) }
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                Box(Modifier.fillMaxSize().background(Ux.Bg)) {
                    MyTeamPicker(LocalDs.current, TeamPickerUi(LeagueCatalog.all.take(8), "brasileirao", teams), current, onLeague = {}, onTeam = { picked += it }, onClose = {})
                }
            }
        }
        rule.waitForIdle()
        press(Key.ShiftLeft)
        rule.mainClock.advanceTimeBy(1_000)     // o foco inicial tenta de novo até a lista estar desenhada
        rule.waitForIdle()
    }

    private fun press(k: Key) { rule.onRoot().performKeyInput { pressKey(k) }; rule.waitForIdle() }

    @Test fun escolhePeloControle() {
        show(null)
        rule.onNodeWithText("Brasileirão Série A").assertIsFocused()
        press(Key.DirectionDown)
        rule.onNodeWithText("Atlético da Serra").assertIsFocused()
        press(Key.DirectionRight); press(Key.Enter)
        assertEquals(listOf<MyTeam?>(MyTeam("Azul", "brasileirao")), picked)
    }

    @Test fun trocarOuDeixarDeSeguir() {
        show(MyTeam("Azul", "brasileirao"))
        press(Key.DirectionDown)
        File("build/outputs/ui-v2").mkdirs()
        File("build/outputs/ui-v2/meu-time-tv-pt.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        press(Key.DirectionUp); press(Key.DirectionUp)
        rule.onNodeWithText("Não seguir nenhum").assertIsFocused()
        press(Key.Enter)
        assertEquals(1, picked.size); assertNull(picked.single())
    }
}
