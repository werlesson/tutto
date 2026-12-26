package com.ultratv.tv.nativeapp.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.ultratv.tv.nativeapp.data.prefs.HiddenCategoriesStore
import com.ultratv.tv.nativeapp.data.repo.CatalogRepository
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.data.tmdb.ListCheck
import com.ultratv.tv.nativeapp.data.tmdb.ListCheckResult
import com.ultratv.tv.nativeapp.data.tmdb.ListCount
import com.ultratv.tv.nativeapp.data.tmdb.TmdbKind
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
import com.ultratv.tv.nativeapp.ui.home.HomeGuard
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ListCheckUi(val running: Boolean = false, val available: Boolean = true, val result: ListCheckResult = ListCheckResult())

@HiltViewModel
class ListCheckViewModel @Inject constructor(
    private val check: ListCheck, private val providers: ProviderRepository, private val catalog: CatalogRepository, private val hidden: HiddenCategoriesStore,
) : ViewModel() {
    private val _ui = MutableStateFlow(ListCheckUi())
    val ui: StateFlow<ListCheckUi> = _ui
    private var job: Job? = null
    init { start() }

    fun start() {
        if (job?.isActive == true) return
        _ui.value = ListCheckUi(running = true)
        job = viewModelScope.launch {
            val p = providers.firstActive()
            if (p == null || !check.available) { _ui.value = ListCheckUi(available = false); return@launch }
            // O que o perfil não vê (oculto, bloqueado, adulto) não entra na conta nem aparece nos exemplos.
            val g = HomeGuard.of(hidden.hidden.first(), catalog.categories(p.id, "MOVIE").first() + catalog.categories(p.id, "SERIES").first(), emptySet())
            val end = try {
                check.run(p, { g.allows("MOVIE", p.id, it.categoryId, it.title) }, { g.allows("SERIES", p.id, it.categoryId, it.title) }) { _ui.value = ListCheckUi(running = true, result = it) }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { _ui.value.result.copy(stopped = true) }
            _ui.value = ListCheckUi(result = end)
        }
    }
}

@Composable
fun ListCheckScreen(vm: ListCheckViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    ListCheckContent(LocalDs.current, ui, vm::start)
}

/** Três números no alto ; embaixo, as listas ou, no botão, as fichas que mudaram. Cabe numa foto da TV. */
@Composable
internal fun ListCheckContent(D: DesignStrings, ui: ListCheckUi, onAgain: () -> Unit) {
    val first = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    // 0 = as listas ; daí em diante, as páginas de fichas que mudaram.
    var page by remember { mutableIntStateOf(0) }
    val r = ui.result
    val pages = r.changes.chunked(CHANGES)
    val shown = page.coerceAtMost(pages.size)
    val touch = LocalTouch.current
    Column(
        Modifier.fillMaxSize().then(if (touch) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(start = 72.design, end = 96.design, top = 40.design, bottom = 24.design),
        verticalArrangement = Arrangement.spacedBy(24.design),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.design)) {
            Text(D.tuttoCheckTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1)
            Text(
                when { !ui.available -> D.tuttoCheckOff; r.stopped -> D.tuttoCheckStopped; ui.running -> D.tuttoCheckRunning; else -> D.tuttoCheckPrivate },
                color = if (!ui.available || r.stopped) Ux.Warn else Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.design)) {
            Number(D.tuttoCheckSheets, D.tuttoCheckOf(r.same + r.fixed, r.checked), D.tuttoCheckSheetsSub(r.fixed, r.dropped, r.none), Modifier.weight(1f))
            Number(D.tuttoCheckMovieIds, r.movieIds?.let { D.tuttoCheckOf(it.first, it.second) } ?: "—", D.tuttoCheckIdsSub, Modifier.weight(1f))
            Number(D.tuttoCheckSeriesIds, r.seriesIds?.let { D.tuttoCheckOf(it.first, it.second) } ?: "—", D.tuttoCheckIdsSub, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.design)) {
            PillButton(
                if (shown < pages.size) (if (shown == 0) D.tuttoCheckSeeChanges else D.tuttoCheckMore) else D.tuttoCheckSeeLists,
                { page = if (shown < pages.size) shown + 1 else 0 }, modifier = Modifier.focusRequester(first).onFocusChanged { focused = it.hasFocus }, bg = Ux.Surface2,
            )
            if (!ui.running) PillButton(D.tuttoCheckAgain, { page = 0; onAgain() }, bg = Ux.Surface2)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.CARD.design)).background(Ux.Surface).padding(horizontal = 32.design, vertical = 24.design), verticalArrangement = Arrangement.spacedBy(10.design)) {
            if (shown == 0) Lists(D, r.counts)
            else pages[shown - 1].forEach { c ->
                Column {
                    Line(c.name, Ux.Text, FontWeight.Bold)
                    Line(D.tuttoCheckChange(c.before, c.now ?: D.tuttoCheckNoSheet), Ux.Text2)
                }
            }
        }
    }
    RequestInitialFocus(first, hasFocus = { focused })
}

/** Filmes à esquerda, séries à direita ; o número é « achados de procurados ». */
@Composable
private fun Lists(D: DesignStrings, counts: List<ListCount>) {
    Line(D.tuttoCheckListsTitle, Ux.Text2)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(48.design)) {
        for (kind in TmdbKind.entries) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.design)) {
            counts.filter { it.kind == kind }.forEach { c ->
                Row(Modifier.fillMaxWidth()) {
                    Line(D.listName(c.list, kind == TmdbKind.MOVIE), Ux.Text, modifier = Modifier.weight(1f))
                    Line(if (c.total == 0) "—" else D.tuttoCheckOf(c.found, c.total), Ux.Text, FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun Line(text: String, color: androidx.compose.ui.graphics.Color, weight: FontWeight = FontWeight.Medium, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = color, fontFamily = Manrope, fontWeight = weight, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Number(title: String, value: String, sub: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(Radius.CARD.design)).background(Ux.Surface).padding(horizontal = 32.design, vertical = 24.design), verticalArrangement = Arrangement.spacedBy(6.design)) {
        Text(title, color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.HEADLINE.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private const val CHANGES = 5
