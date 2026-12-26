package com.ultratv.tv.nativeapp.ui.settings

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.tmdb.ListCheckResult
import com.ultratv.tv.nativeapp.data.tmdb.ListCount
import com.ultratv.tv.nativeapp.data.tmdb.SheetChange
import com.ultratv.tv.nativeapp.data.tmdb.TitleList
import com.ultratv.tv.nativeapp.data.tmdb.TmdbKind
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Conferir títulos, com dados inventados. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi")
class ListCheckRenderTest {
    @get:Rule val rule = createComposeRule()

    private fun show(name: String, content: @Composable () -> Unit) {
        I18n.init(ApplicationProvider.getApplicationContext())
        val lang = AppLang.PortugueseBr
        rule.setContent {
            CompositionLocalProvider(LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang), LocalTouch provides false) {
                Box(Modifier.fillMaxSize().background(Ux.Bg)) { content() }
            }
        }
        photo(name)
    }

    private fun photo(name: String) {
        rule.waitForIdle()
        File("build/outputs/ui-v2").mkdirs()
        File("build/outputs/ui-v2/$name-tv-pt.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val done = ListCheckUi(result = ListCheckResult(
        counts = TmdbKind.entries.flatMap { k -> (if (k == TmdbKind.MOVIE) listOf(TitleList.TODAY) else emptyList<TitleList>()).plus(TitleList.forKind(k)).mapIndexed { i, l -> ListCount(l, k, 71 - 6 * i, 100) } },
        movieIds = 184 to 200, seriesIds = 0 to 200, checked = 50, same = 38, none = 2,
        changes = (1..7).map { SheetChange("Costa Norte $it (2024)", "Costa Norte do Brasil (2021)", if (it < 5) "Costa Norte $it (2024)" else null) },
    ))

    @Test fun listas_depois_as_fichas_que_mudaram() {
        show("conferir-listas") { ListCheckContent(LocalDs.current, done) {} }
        rule.onNodeWithText("42 de 50").assertIsDisplayed()
        rule.onNodeWithText("4 trocadas, 3 retiradas e 2 nunca achadas.").assertIsDisplayed()
        rule.onNodeWithText("184 de 200").assertIsDisplayed()
        rule.onNodeWithText("Ver fichas que mudaram").performClick()
        photo("conferir-fichas")
        rule.onNodeWithText("Costa Norte 5 (2024)").assertIsDisplayed()
        rule.onNodeWithText("Ver mais").performClick()
        rule.onNodeWithText("Costa Norte 7 (2024)").assertIsDisplayed()
        rule.onNodeWithText("Ver as listas").performClick()
        rule.onNodeWithText("Listas do TMDB: quantos títulos existem na sua").assertIsDisplayed()
    }

    @Test fun conferindo_e_sem_tmdb() {
        show("conferir-andamento") { ListCheckContent(LocalDs.current, ListCheckUi(running = true, result = ListCheckResult(checked = 12, same = 12))) {} }
        rule.onNodeWithText("12 de 12").assertIsDisplayed()
        rule.onNodeWithText("Conferir de novo").assertDoesNotExist()
    }
}
