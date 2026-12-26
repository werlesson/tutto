package com.ultratv.tv.nativeapp.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.net.ConnLogic
import com.ultratv.tv.nativeapp.data.net.ConnSample
import com.ultratv.tv.nativeapp.data.net.ConnVerdict
import com.ultratv.tv.nativeapp.data.net.ConnectionTest
import com.ultratv.tv.nativeapp.data.net.ListServer
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.i18n.*
import com.ultratv.tv.nativeapp.ui.common.RequestInitialFocus
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PillButton
import com.ultratv.tv.nativeapp.ui.design.Radius
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** [step] = o que está sendo medido (0 internet, 1 servidor, 2 velocidade da lista, 3 pronto). */
data class ConnTestUi(val step: Int = 0, val sample: ConnSample = ConnSample()) { val done: Boolean get() = step >= 3 }

@HiltViewModel
class ConnectionTestViewModel @Inject constructor(private val test: ConnectionTest, private val providers: ProviderRepository) : ViewModel() {
    private val _ui = MutableStateFlow(ConnTestUi())
    val ui: StateFlow<ConnTestUi> = _ui
    private var job: Job? = null
    init { start() }
    fun start() {
        if (job?.isActive == true) return
        _ui.value = ConnTestUi()
        job = viewModelScope.launch {
            var step = 0
            val s = test.run(providers.firstActive()) { step++; _ui.value = ConnTestUi(step, it) }
            _ui.value = ConnTestUi(3, s)
        }
    }
}

@Composable
fun ConnectionTestScreen(vm: ConnectionTestViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    ConnectionTestContent(LocalDs.current, ui, vm::start)
}

/** Três medidas lado a lado e, embaixo, a conclusão em uma frase: de quem é o problema e o que fazer. */
@Composable
internal fun ConnectionTestContent(D: DesignStrings, ui: ConnTestUi, onAgain: () -> Unit) {
    val first = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val s = ui.sample
    fun speed(v: Float?) = v?.let { (if (it < 10) "%.1f" else "%.0f").format(java.util.Locale.forLanguageTag(D.lang.code), it) + " Mb/s" } ?: D.tuttoConnNone
    Column(Modifier.fillMaxSize().padding(start = 72.design, end = 96.design, top = 54.design), verticalArrangement = Arrangement.spacedBy(32.design)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.design)) {
            Text(D.tuttoConnTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1)
            Text(D.tuttoConnHint, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.design)) {
            Measure(D.tuttoConnInternet, if (ui.step > 0) speed(s.internetMbps) else D.tuttoConnMeasuring, D.tuttoConnInternetSub, Modifier.weight(1f))
            Measure(D.tuttoConnServer, when {
                ui.step <= 1 && !ui.done -> if (ui.step == 1) D.tuttoConnMeasuring else "—"
                s.server == ListServer.OK -> D.tuttoConnServerOk
                s.server == ListServer.DOWN -> D.tuttoConnServerDown
                s.server == ListServer.REFUSED -> D.tuttoConnServerRefused
                else -> D.tuttoConnNone
            }, s.serverMs?.let { D.tuttoConnServerMs(it) } ?: D.tuttoConnServerSub, Modifier.weight(1f))
            Measure(D.tuttoConnList, when { ui.done -> speed(s.listMbps); ui.step == 2 -> D.tuttoConnMeasuring; else -> "—" }, if (s.busy) D.tuttoConnBusy else D.tuttoConnListSub, Modifier.weight(1f))
        }
        if (ui.done) {
            val v = ConnLogic.verdict(s)
            val good = v == ConnVerdict.GOOD || v == ConnVerdict.GOOD_PARTIAL
            val (title, body) = when (v) {
                ConnVerdict.NO_INTERNET -> D.tuttoConnNoNet to D.tuttoConnNoNetSub
                ConnVerdict.SLOW_INTERNET -> D.tuttoConnSlowNet to D.tuttoConnSlowNetSub
                ConnVerdict.LIST_DOWN -> D.tuttoConnDown to D.tuttoConnDownSub
                ConnVerdict.LIST_REFUSED -> D.tuttoConnRefused to D.tuttoConnRefusedSub
                ConnVerdict.LIST_SLOW -> D.tuttoConnSlowList to D.tuttoConnSlowListSub
                ConnVerdict.GOOD -> D.tuttoConnGood to D.tuttoConnGoodSub
                ConnVerdict.GOOD_PARTIAL -> D.tuttoConnPartial to D.tuttoConnPartialSub
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.CARD.design)).background(Ux.Surface).padding(36.design), verticalArrangement = Arrangement.spacedBy(12.design)) {
                Text(title, color = if (good) Ux.Accent else Ux.Warn, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 2)
                Text(body, color = Ux.Text, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 3)
            }
        }
        PillButton(if (ui.done) D.tuttoConnAgain else D.tuttoConnMeasuring, onAgain, modifier = Modifier.focusRequester(first).onFocusChanged { focused = it.hasFocus }, bg = Ux.Surface2)
    }
    RequestInitialFocus(first, hasFocus = { focused })
}

@Composable
private fun Measure(title: String, value: String, sub: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(Radius.CARD.design)).background(Ux.Surface).padding(32.design), verticalArrangement = Arrangement.spacedBy(12.design)) {
        Text(title, color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.HEADLINE.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
