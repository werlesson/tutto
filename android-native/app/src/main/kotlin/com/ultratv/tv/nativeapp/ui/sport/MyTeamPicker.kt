package com.ultratv.tv.nativeapp.ui.sport

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.data.sport.League
import com.ultratv.tv.nativeapp.data.sport.LeaguePrefs
import com.ultratv.tv.nativeapp.data.sport.LeagueRepository
import com.ultratv.tv.nativeapp.data.sport.LeagueResult
import com.ultratv.tv.nativeapp.data.sport.MyTeam
import com.ultratv.tv.nativeapp.data.sport.SportDetector
import com.ultratv.tv.nativeapp.data.sport.TeamBadgeLogic
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.tuttoMyTeamEmpty
import com.ultratv.tv.nativeapp.i18n.tuttoMyTeamNone
import com.ultratv.tv.nativeapp.i18n.tuttoMyTeamSub
import com.ultratv.tv.nativeapp.i18n.tuttoMyTeamTitle
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.RequestInitialFocus
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PillButton
import com.ultratv.tv.nativeapp.ui.design.Radius
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.designT
import com.ultratv.tv.nativeapp.ui.design.spx
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Um time da competição aberta. */
@Immutable
data class TeamPick(val name: String, val badge: String?)

/** Escolha do time: competições e os times da que está aberta ([teams] null = carregando). */
@Immutable
data class TeamPickerUi(val leagues: List<League> = emptyList(), val league: String? = null, val teams: List<TeamPick>? = null)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MyTeamViewModel @Inject constructor(private val repo: LeagueRepository, private val profiles: ProfileRepository) : ViewModel() {
    val team: StateFlow<MyTeam?> = profiles.currentMyTeam.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val opened = MutableStateFlow<String?>(null)
    private val leagues = profiles.currentSportLeagues.map { p -> LeaguePrefs.decode(p).visible().filter { TeamBadgeLogic.teamSport(it.kind) } }.distinctUntilChanged()

    /** Os times saem da tabela da competição (guardada 6 h): sem tabela, sem times. */
    val ui: StateFlow<TeamPickerUi> = combine(leagues, opened, profiles.currentMyTeam) { all, open, mine ->
        all to (open ?: mine?.league?.takeIf { k -> all.any { it.key == k } } ?: all.firstOrNull()?.key)
    }.distinctUntilChanged().flatMapLatest { (all, key) ->
        flow {
            emit(TeamPickerUi(all, key))
            val rows = key?.let { (repo.table(it) as? LeagueResult.Ok)?.value }.orEmpty()
            emit(TeamPickerUi(all, key, rows.map { TeamPick(it.team, it.badge) }.distinctBy { it.name }.sortedBy { SportDetector.fold(it.name) }))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TeamPickerUi())

    fun openLeague(key: String) { opened.value = key }
    fun choose(t: MyTeam?) { viewModelScope.launch { profiles.setMyTeam(t) } }
}

/** « Qual é o seu time? » : competições em cima, times em grade. OK escolhe e volta para Esportes. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun MyTeamPicker(D: DesignStrings, ui: TeamPickerUi, current: MyTeam?, onLeague: (String) -> Unit, onTeam: (MyTeam?) -> Unit, onClose: () -> Unit) {
    val first = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    ModalFocusScope(onBack = onClose, modifier = Modifier.background(Ux.Bg)) {
        Column(Modifier.fillMaxSize().padding(start = 96.design, end = 96.design, top = 54.design), verticalArrangement = Arrangement.spacedBy(28.design)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.design)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.design)) {
                    Text(D.tuttoMyTeamTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1, softWrap = false)
                    Text(D.tuttoMyTeamSub, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 2)
                }
                if (current != null) PillButton(D.tuttoMyTeamNone, onClick = { onTeam(null) }, heightPx = 60, hPadPx = 28)
            }
            LazyRow(Modifier.focusRestorer().focusGroup(), horizontalArrangement = Arrangement.spacedBy(12.design), contentPadding = PaddingValues(horizontal = 6.design)) {
                items(ui.leagues, key = { it.key }) { l ->
                    val sel = l.key == ui.league
                    FocusSurface(
                        onClick = { onLeague(l.key) }, shape = RoundedCornerShape(50), bg = Ux.pickBg(sel), focusedBg = Ux.Cta, focusedScale = 1f, ringWidth = 5.design,
                        modifier = Modifier.height(60.designT).then(if (sel) Modifier.focusRequester(first).onFocusChanged { focused = it.isFocused } else Modifier),
                    ) { f ->
                        Row(Modifier.height(60.designT).padding(horizontal = 26.design), verticalAlignment = Alignment.CenterVertically) {
                            Text(l.name, color = Ux.pickInk(f, sel), fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            val teams = ui.teams
            when {
                teams == null -> Text(D.loading, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx)
                teams.isEmpty() -> Text(D.tuttoMyTeamEmpty, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 2)
                else -> LazyVerticalGrid(
                    GridCells.Fixed(COLUMNS), Modifier.fillMaxSize().focusRestorer().focusGroup(), contentPadding = PaddingValues(start = 6.design, end = 6.design, top = 6.design, bottom = 54.design),
                    horizontalArrangement = Arrangement.spacedBy(18.design), verticalArrangement = Arrangement.spacedBy(18.design),
                ) {
                    items(teams, key = { it.name }) { t ->
                        val sel = current != null && t.name == current.name
                        FocusSurface(
                            onClick = { ui.league?.let { onTeam(MyTeam(t.name, it)) } }, shape = RoundedCornerShape(Radius.ROW.design), bg = Ux.pickBg(sel), focusedBg = Ux.Cta, focusedScale = 1f, ringWidth = 5.design,
                            modifier = Modifier.fillMaxWidth().height(100.designT),
                        ) { f ->
                            Row(Modifier.fillMaxSize().padding(horizontal = 24.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.design)) {
                                TeamCrest(t.name, t.badge, 56.design)
                                Text(t.name, color = Ux.pickInk(f, sel, Ux.Text), fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (sel) DIcon(Icons.Heart, 28.design, Ux.pickInk(f, true), fill = true)
                            }
                        }
                    }
                }
            }
        }
        RequestInitialFocus(first, hasFocus = { focused })
    }
}

private const val COLUMNS = 4
