package com.ultratv.tv.nativeapp.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Abrir um item e voltar : o foco cai no mesmo item, com as listas onde estavam, e não no botão do topo. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class ScreenReturnTest {
    @get:Rule val rule = createComposeRule()
    private var screen by mutableStateOf("lista")

    @Composable
    private fun Lista() {
        val top = remember { FocusRequester() }
        var topFocused by remember { mutableStateOf(false) }
        RequestInitialFocus(top, hasFocus = { topFocused })
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item(key = "topo") { FocusSurface({}, Modifier.width(120.dp).height(200.dp).testTag("topo").focusRequester(top).onFocusChanged { topFocused = it.isFocused }) { } }
            items(6, key = { "f$it" }) { r ->
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(20, key = { "i$it" }) { i -> FocusSurface({ screen = "ficha" }, Modifier.width(100.dp).height(150.dp).testTag("$r-$i")) { } }
                }
            }
        }
    }

    private fun tag() = rule.onNode(isFocused()).fetchSemanticsNode().config.getOrNull(SemanticsProperties.TestTag)
    private fun press(vararg k: Key) { for (x in k) { rule.onRoot().performKeyInput { pressKey(x) }; rule.waitForIdle(); rule.mainClock.advanceTimeBy(500); rule.waitForIdle() } }

    @Test fun oFocoVoltaParaOItemQueAbriuATela() {
        rule.setContent {
            CompositionLocalProvider(LocalTouch provides false) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                val saved = rememberSaveableStateHolder()
                Box(Modifier.fillMaxSize()) {
                    saved.SaveableStateProvider(screen) { ScreenFocusHost { if (screen == "lista") Lista() else Column { FocusSurface({ screen = "lista" }, Modifier.width(200.dp).height(60.dp).testTag("ficha")) { } } } }
                }
            }
        }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(1_000); rule.waitForIdle()
        assertEquals("topo", tag())
        press(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown)
        repeat(9) { press(Key.DirectionRight) }
        val where = tag()
        assertEquals("2-9", where)
        press(Key.DirectionCenter)
        assertEquals("ficha", tag())
        press(Key.DirectionCenter)
        rule.mainClock.advanceTimeBy(1_500); rule.waitForIdle()
        assertEquals("volta ao mesmo item", where, tag())
        // Depois de andar, nada puxa o foco de volta.
        press(Key.DirectionLeft); assertEquals("2-8", tag())
        press(Key.DirectionUp); assertEquals("1", tag()!!.substringBefore('-'))
    }
}
