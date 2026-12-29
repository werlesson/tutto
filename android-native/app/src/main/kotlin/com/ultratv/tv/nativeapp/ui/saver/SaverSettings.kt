package com.ultratv.tv.nativeapp.ui.saver

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.weather.Place
import com.ultratv.tv.nativeapp.data.weather.WeatherRepository
import com.ultratv.tv.nativeapp.i18n.*
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.Toaster
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.ChoiceDialog
import com.ultratv.tv.nativeapp.ui.design.ChoicePrefRow
import com.ultratv.tv.nativeapp.ui.design.ChoiceRow
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PaneTitle
import com.ultratv.tv.nativeapp.ui.design.PrefRow
import com.ultratv.tv.nativeapp.ui.design.Radius
import com.ultratv.tv.nativeapp.ui.design.SettingsCard
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.SwitchPrefRow
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.settings.AddProviderDialog
import com.ultratv.tv.nativeapp.ui.settings.FormField
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Passos da escolha da cidade. */
sealed interface CityStep {
    data object Closed : CityStep
    data object Menu : CityStep
    /** A pessoa precisa permitir antes de qualquer consulta. */
    data object Allow : CityStep
    data object Busy : CityStep
    data class Found(val place: Place) : CityStep
    data object Type : CityStep
    data class Pick(val places: List<Place>) : CityStep
}

enum class CityNote { FIND_FAILED, NONE_FOUND, SEARCH_FAILED }

@HiltViewModel
class SaverSettingsViewModel @Inject constructor(private val prefs: UserPreferencesStore, private val weather: WeatherRepository) : ViewModel() {
    data class Ui(val on: Boolean, val minutes: Int)
    val ui: StateFlow<Ui> = prefs.flow.map { Ui(it.saverOn, it.saverMinutes) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Ui(true, SaverRules.DEFAULT_MINUTES))
    val place: StateFlow<Place?> = prefs.saverPlace.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val step = MutableStateFlow<CityStep>(CityStep.Closed)
    private var job: Job? = null

    fun setOn(v: Boolean) { viewModelScope.launch { prefs.setSaverOn(v) } }
    fun setMinutes(v: Int) { viewModelScope.launch { prefs.setSaverMinutes(v) } }
    fun go(s: CityStep) { job?.cancel(); step.value = s }
    fun choose(p: Place?) { go(CityStep.Closed); viewModelScope.launch { prefs.setSaverPlace(p) } }

    fun find(note: (CityNote) -> Unit) = ask {
        val p = weather.byConnection()
        if (p == null) note(CityNote.FIND_FAILED)
        if (p == null) CityStep.Type else CityStep.Found(p)
    }

    fun search(name: String, lang: String, note: (CityNote) -> Unit) = ask {
        val l = weather.search(name, lang)
        if (l == null) note(CityNote.SEARCH_FAILED) else if (l.isEmpty()) note(CityNote.NONE_FOUND)
        if (l.isNullOrEmpty()) CityStep.Type else CityStep.Pick(l)
    }

    private fun ask(block: suspend () -> CityStep) {
        go(CityStep.Busy)
        job = viewModelScope.launch { val next = block(); step.update { if (it == CityStep.Busy) next else it } }
    }
}

@Composable
fun SaverPane(vm: SaverSettingsViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsState()
    val place by vm.place.collectAsState()
    val step by vm.step.collectAsState()
    val cityRow = remember { FocusRequester() }
    SaverPaneContent(ui, place, step == CityStep.Busy, vm::setOn, vm::setMinutes, onCity = { vm.go(CityStep.Menu) }, onTry = { SaverSignals.askNow.update { it + 1 } }, cityRow = Modifier.focusRequester(cityRow))
    CityDialogs(step, place, vm)
    // Uma janela abre a outra, e a última não sabe quem abriu a primeira: o foco volta à linha da cidade.
    var opened by remember { mutableStateOf(false) }
    LaunchedEffect(step) {
        if (step != CityStep.Closed && step != CityStep.Busy) opened = true
        else if (opened) { opened = false; delay(80); runCatching { cityRow.requestFocus() } }
    }
}

/** A explicação inteira à vista antes de a pessoa responder. */
@Composable
internal fun AllowCityDialog(onAllow: () -> Unit, onDismiss: () -> Unit) {
    val D = LocalDs.current
    ModalFocusScope(onBack = onDismiss, modifier = Modifier.background(Ux.Scrim)) {
        Column(Modifier.width(900.design).clip(RoundedCornerShape(Radius.CARD.design)).background(Ux.SurfaceDeep).padding(48.design), verticalArrangement = Arrangement.spacedBy(20.design)) {
            Text(D.saverAllowTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 2)
            Text(D.saverAllowSub, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 5, modifier = Modifier.padding(bottom = 12.design))
            ChoiceRow(D.saverAllow, false, onAllow, heightPx = 68, fontPx = Txt.BODY, bg = Ux.Surface, selectedBg = Ux.Surface2, ringWidth = 5.design)
            ChoiceRow(LocalStrings.current.cancel, false, onDismiss, heightPx = 68, fontPx = Txt.BODY, bg = Ux.Surface, selectedBg = Ux.Surface2, ringWidth = 5.design)
        }
    }
}

@Composable
internal fun SaverPaneContent(ui: SaverSettingsViewModel.Ui, place: Place?, busy: Boolean, onOn: (Boolean) -> Unit, onMinutes: (Int) -> Unit, onCity: () -> Unit, onTry: () -> Unit, cityRow: Modifier = Modifier) {
    val D = LocalDs.current
    PaneTitle(D.saverTitle, D.saverSub)
    SettingsCard {
        SwitchPrefRow(D.saverOn, ui.on, hint = D.saverOnHint) { onOn(it) }
        if (ui.on) ChoicePrefRow(D.saverAfter, D.saverMinutes(ui.minutes), SaverRules.MINUTES.map { it to D.saverMinutes(it) }, ui.minutes, hint = D.saverAfterHint) { onMinutes(it) }
        PrefRow(D.saverCity, if (busy) D.saverFinding else place?.label ?: D.saverCityNone, cityRow, hint = D.saverCityHint) { onCity() }
        PrefRow(D.saverTry, "", hint = D.saverTryHint) { onTry() }
    }
}

private enum class CityMenu { FIND, TYPE, OFF }

@Composable
private fun CityDialogs(step: CityStep, place: Place?, vm: SaverSettingsViewModel) {
    val D = LocalDs.current
    val close = { vm.go(CityStep.Closed) }
    val note: (CityNote) -> Unit = {
        Toaster.show(when (it) { CityNote.FIND_FAILED -> D.saverFindFailed; CityNote.NONE_FOUND -> D.saverNoneFound; CityNote.SEARCH_FAILED -> D.saverSearchFailed })
    }
    when (step) {
        CityStep.Closed, CityStep.Busy -> Unit
        CityStep.Menu -> ChoiceDialog(
            D.saverCity, listOfNotNull(CityMenu.FIND to D.saverCityFind, CityMenu.TYPE to D.saverCityType, (CityMenu.OFF to D.saverCityOff).takeIf { place != null }), null as CityMenu?,
            onPick = { when (it) { CityMenu.FIND -> vm.go(CityStep.Allow); CityMenu.TYPE -> vm.go(CityStep.Type); CityMenu.OFF -> vm.choose(null) } }, onDismiss = close,
        )
        CityStep.Allow -> AllowCityDialog(onAllow = { vm.find(note) }, onDismiss = close)
        is CityStep.Found -> ChoiceDialog(D.saverFound, listOf(true to step.place.label, false to D.saverOther), null as Boolean?, onPick = { if (it) vm.choose(step.place) else vm.go(CityStep.Type) }, onDismiss = close)
        CityStep.Type -> {
            var name by remember { mutableStateOf("") }
            AddProviderDialog(
                title = D.saverCityType, icon = Icons.Search, onDismiss = close,
                onSubmit = { vm.search(name, D.locale.language, note) }, canSubmit = name.trim().length >= 2, submitLabel = D.saverSearch,
            ) { FormField(D.saverCity, name, { name = it.take(60) }, autoFocus = true, last = true, required = true, testTag = "field-city") }
        }
        is CityStep.Pick -> ChoiceDialog(D.saverPick, step.places.map { it to it.label }, null as Place?, onPick = { vm.choose(it) }, onDismiss = close)
    }
}
