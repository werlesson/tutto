package com.ultratv.tv.nativeapp.ui.common

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.data.repo.PlaybackContext
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.data.sport.GameOfDayLogic
import com.ultratv.tv.nativeapp.data.sport.LeagueChannels
import com.ultratv.tv.nativeapp.data.sport.LeagueLogic
import com.ultratv.tv.nativeapp.data.sport.LeagueMatch
import com.ultratv.tv.nativeapp.data.sport.LeaguePrefs
import com.ultratv.tv.nativeapp.data.sport.LeagueRepository
import com.ultratv.tv.nativeapp.data.sport.LeagueResult
import com.ultratv.tv.nativeapp.data.sport.MyTeam
import com.ultratv.tv.nativeapp.data.sport.SportKind
import com.ultratv.tv.nativeapp.data.sport.SportRepository
import com.ultratv.tv.nativeapp.data.sport.TeamAlert
import com.ultratv.tv.nativeapp.data.sport.TeamWatch
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.tuttoAlertGoal
import com.ultratv.tv.nativeapp.i18n.tuttoAlertGo
import com.ultratv.tv.nativeapp.i18n.tuttoAlertSoon
import com.ultratv.tv.nativeapp.i18n.tuttoGameOn
import com.ultratv.tv.nativeapp.nav.DeepLinkHandler
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.Radius
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.sport.TeamCrest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Vigia os jogos do Meu time enquanto o app está na tela, pelas mesmas respostas guardadas que Início e Esportes usam. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TeamAlertViewModel @Inject constructor(
    providers: ProviderRepository, profiles: ProfileRepository, prefs: UserPreferencesStore,
    private val sport: SportRepository, private val leagues: LeagueRepository,
    private val playback: PlaybackContext, private val links: DeepLinkHandler,
) : ViewModel() {
    private data class Setup(val pid: Long?, val team: MyTeam?, val followed: String?, val goals: Boolean, val soon: Boolean)
    private val watch = TeamWatch()

    private val setup = combine(
        providers.observeProviders().map { ps -> (ps.firstOrNull { it.active } ?: ps.firstOrNull())?.id },
        profiles.currentMyTeam, profiles.currentSportLeagues, profiles.currentScoreHiding, prefs.flow,
    ) { pid, team, followed, hiding, p ->
        // Quem esconde os placares não recebe gol: o aviso já seria o spoiler.
        Setup(pid, team, followed, p.sportSection && p.alertTeamGoal && !hiding.all && hiding.team == null, p.sportSection && p.alertTeamSoon)
    }.distinctUntilChanged()

    val alerts: Flow<TeamAlert> = setup.flatMapLatest { s ->
        flow {
            val team = s.team
            if (s.pid == null || team == null || (!s.goals && !s.soon)) return@flow
            while (true) {
                val now = System.currentTimeMillis()
                val games = gamesOf(team, s.followed, now)
                for (a in watch.check(team, games, now)) {
                    if (if (a.kind == TeamAlert.Kind.GOAL) s.goals else s.soon) emit(withChannel(a, s.pid, now))
                }
                delay(watch.waitMs(games, now))
            }
        }
    }.flowOn(Dispatchers.Default)

    /** Jogos do time. O placar só vem da leitura ao vivo: o do calendário pode ter uma hora e faria um gol velho parecer novo. */
    private suspend fun gamesOf(team: MyTeam, followed: String?, now: Long): List<LeagueMatch> =
        GameOfDayLogic.leagues(LeaguePrefs.decode(followed).visible(), team, java.time.LocalDate.now().monthValue)
            .filter { it.kind == SportKind.FOOTBALL }
            .flatMap { l ->
                val mine = (leagues.schedule(l.key, now) as? LeagueResult.Ok)?.value.orEmpty().filter { team.plays(it) }.map { it.copy(homeScore = null, awayScore = null) }
                if (!LeagueLogic.mayBeLive(mine, now)) mine
                else LeagueLogic.merge(mine, (leagues.live(l.key, now) as? LeagueResult.Ok)?.takeIf { !it.stale }?.value.orEmpty().filter { team.plays(it) })
            }

    private suspend fun withChannel(a: TeamAlert, pid: Long, now: Long): TeamAlert {
        val list = LeagueChannels.channelsFor(a.match, sport.load(pid, now).entries).map { it.channel }
        // O canal em que a pessoa já está vem primeiro: assim [watching] reconhece quem já vê o jogo.
        return a.copy(channel = list.firstOrNull { it.remoteId == liveNow() } ?: list.firstOrNull())
    }

    private fun liveNow(): String? = playback.current.value?.takeIf { it.kind == "LIVE" }?.remoteId

    /** Já está vendo este jogo: o placar chega antes da imagem, e o aviso estragaria o gol. */
    fun watching(a: TeamAlert): Boolean = a.channel != null && a.channel.remoteId == liveNow()

    fun open(a: TeamAlert) { val c = a.channel ?: return; viewModelScope.launch { links.playLive(c.providerId, c.remoteId) } }
}

/**
 * Aviso do Meu time no canto da tela. Com um vídeo aberto, OK leva ao jogo; fora dele, só informa, porque OK ali é do item em foco.
 * [closePlayer] fecha o vídeo atual antes de abrir o canal, para o ponto do filme ser guardado no filme certo.
 */
@Composable
fun TeamAlertHost(onPlayer: Boolean, closePlayer: () -> Unit, vm: TeamAlertViewModel = hiltViewModel()) {
    var current by remember { mutableStateOf<TeamAlert?>(null) }
    var going by remember { mutableStateOf<TeamAlert?>(null) }
    val playing by rememberUpdatedState(onPlayer)
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { vm.alerts.collect { if (!(playing && vm.watching(it))) current = it } }
    }
    LaunchedEffect(current) { if (current != null) { delay(SHOWN_MS); current = null } }
    LaunchedEffect(going) {
        val a = going ?: return@LaunchedEffect
        closePlayer(); delay(LEAVE_MS); vm.open(a); going = null
    }
    val a = current ?: return
    val canGo = onPlayer && a.channel != null
    DisposableEffect(a, canGo) {
        if (canGo) AlertKeys.shared.arm(SystemClock.uptimeMillis()) { going = a; current = null }
        onDispose { AlertKeys.shared.disarm() }
    }
    TeamAlertCard(LocalDs.current, a, canGo)
}

@Composable
internal fun TeamAlertCard(D: DesignStrings, a: TeamAlert, canGo: Boolean) {
    val m = a.match
    Box(Modifier.fillMaxSize().padding(end = 96.design, top = 54.design), contentAlignment = Alignment.TopEnd) {
        Column(
            Modifier.width(640.design).clip(RoundedCornerShape(Radius.CARD.design)).background(Ux.Surface).border(2.design, Ux.Accent, RoundedCornerShape(Radius.CARD.design)).padding(28.design),
            verticalArrangement = Arrangement.spacedBy(16.design),
        ) {
            Text(if (a.kind == TeamAlert.Kind.GOAL) D.tuttoAlertGoal(a.team) else D.tuttoAlertSoon(a.team, a.minutes), color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.SUBTITLE.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.design)) {
                Side(m.home.orEmpty(), m.homeBadge, Modifier.weight(1f))
                Text(if (m.hasScore) "${m.homeScore} × ${m.awayScore}" else "×", color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1, softWrap = false)
                Side(m.away.orEmpty(), m.awayBadge, Modifier.weight(1f))
            }
            a.channel?.let { c ->
                Text(if (canGo) D.tuttoAlertGo(c.title.ifBlank { c.name }) else D.tuttoGameOn(c.title.ifBlank { c.name }), color = if (canGo) Ux.Accent else Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun Side(name: String, badge: String?, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.design)) {
        TeamCrest(name, badge, 44.design)
        Text(name, color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private const val SHOWN_MS = 12_000L
private const val LEAVE_MS = 400L
