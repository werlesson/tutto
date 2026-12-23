package com.ultratv.tv.nativeapp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.data.sport.GameOfDay
import com.ultratv.tv.nativeapp.data.sport.GameOfDayLogic
import com.ultratv.tv.nativeapp.data.sport.LeagueCatalog
import com.ultratv.tv.nativeapp.data.sport.LeagueLogic
import com.ultratv.tv.nativeapp.data.sport.LeagueMatch
import com.ultratv.tv.nativeapp.data.sport.LeaguePrefs
import com.ultratv.tv.nativeapp.data.sport.LeagueRepository
import com.ultratv.tv.nativeapp.data.sport.LeagueResult
import com.ultratv.tv.nativeapp.data.sport.SportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Jogo do dia no Início. Consulta no máximo [GameOfDayLogic.LEAGUES] competições, pelas mesmas respostas guardadas que a tela
 * Esportes usa, e só enquanto o Início está aberto.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GameOfDayViewModel @Inject constructor(
    providers: ProviderRepository,
    private val sport: SportRepository,
    private val leagues: LeagueRepository,
    profiles: ProfileRepository,
) : ViewModel() {
    private val pid = providers.observeProviders().map { ps -> (ps.firstOrNull { it.active } ?: ps.firstOrNull())?.id }.distinctUntilChanged()
    private val followed = profiles.currentSportLeagues.map { LeaguePrefs.decode(it).visible().take(GameOfDayLogic.LEAGUES) }.distinctUntilChanged()

    /** Modo sem spoiler: o cartão aparece sem o placar. */
    val hideScore: StateFlow<Boolean> = profiles.currentSportNoSpoiler.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val game: StateFlow<GameOfDay?> = combine(pid, followed, profiles.currentMyTeam) { id, list, team -> Triple(id, list, team) }.flatMapLatest { (id, list0, team) ->
        // A competição do time seguido é sempre consultada, mesmo escondida ou fora das primeiras.
        val list = list0 + listOfNotNull(team?.let { t -> LeagueCatalog.of(t.league) }?.takeIf { l -> list0.none { it.key == l.key } })
        flow {
            if (id == null) { emit(null); return@flow }
            while (true) {
                val now = System.currentTimeMillis()
                val entries = sport.load(id, now).entries
                val byLeague = list.map { l -> l.name to matchesOf(l.key, now) }
                val game = team?.let { GameOfDayLogic.ofTeam(it, byLeague, entries, now) } ?: GameOfDayLogic.pick(byLeague, entries, now)
                emit(game)
                delay(if (game?.live == true) LeagueRepository.LIVE_MS else IDLE_MS)
            }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private suspend fun matchesOf(league: String, now: Long): List<LeagueMatch> {
        val schedule = ok(leagues.schedule(league, now))
        val live = if (LeagueLogic.mayBeLive(schedule, now)) ok(leagues.live(league, now)) else emptyList()
        return LeagueLogic.merge(schedule, live)
    }

    private fun ok(r: LeagueResult<List<LeagueMatch>>): List<LeagueMatch> = (r as? LeagueResult.Ok)?.value.orEmpty()

    private companion object { const val IDLE_MS = 5 * 60_000L }
}
