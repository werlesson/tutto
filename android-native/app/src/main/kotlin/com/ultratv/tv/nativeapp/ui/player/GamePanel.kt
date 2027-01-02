package com.ultratv.tv.nativeapp.ui.player

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.db.ChannelDao
import com.ultratv.tv.nativeapp.data.db.EpgEntity
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.data.sport.LeagueChannels
import com.ultratv.tv.nativeapp.data.sport.LeagueMatch
import com.ultratv.tv.nativeapp.data.sport.LeaguePrefs
import com.ultratv.tv.nativeapp.data.sport.LeagueRepository
import com.ultratv.tv.nativeapp.data.sport.LeagueResult
import com.ultratv.tv.nativeapp.data.sport.MatchSheet
import com.ultratv.tv.nativeapp.data.sport.MatchState
import com.ultratv.tv.nativeapp.data.sport.ScoreHiding
import com.ultratv.tv.nativeapp.data.sport.SportEntry
import com.ultratv.tv.nativeapp.data.sport.SportHubLogic
import com.ultratv.tv.nativeapp.data.sport.SportMatching
import com.ultratv.tv.nativeapp.data.sport.StatItem
import com.ultratv.tv.nativeapp.data.sport.TimelineItem
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.sportEventsHidden
import com.ultratv.tv.nativeapp.i18n.sportLgLive
import com.ultratv.tv.nativeapp.i18n.sportMatchKeyMoments
import com.ultratv.tv.nativeapp.i18n.sportMatchStats
import com.ultratv.tv.nativeapp.i18n.sportNoEvents
import com.ultratv.tv.nativeapp.i18n.tuttoGameCard
import com.ultratv.tv.nativeapp.i18n.tuttoGameEnded
import com.ultratv.tv.nativeapp.i18n.tuttoGameGoal
import com.ultratv.tv.nativeapp.i18n.tuttoGameHint
import com.ultratv.tv.nativeapp.i18n.tuttoGameHintHidden
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.DarkPalette
import com.ultratv.tv.nativeapp.ui.design.LocalUxPalette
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Partida que o canal está passando. [league] = competição de onde veio; null = lista de todo o futebol do dia. */
data class GameWatch(val match: LeagueMatch, val league: String?)

/** O que o painel mostra: o jogo mais recente e a ficha (null = ainda não chegou, ou a competição não tem). */
internal data class GamePanelData(val match: LeagueMatch, val sheet: MatchSheet?, val loading: Boolean = false)

/** Regras do painel e do aviso « Ver do início », sem Android: testadas na JVM. */
object GamePanelLogic {
    const val RETRY_MS = 3 * 60_000L
    const val OFFER_MS = 9_000L
    private const val MIN = 60_000L

    /** O jogo, entre os da fonte de placares, que este programa passa: em andamento primeiro, senão o que acabou de terminar. */
    fun pick(matches: List<LeagueMatch>, entry: SportEntry): LeagueMatch? = matches
        .filter { it.state == MatchState.LIVE || it.state == MatchState.POST }.sortedBy { it.state != MatchState.LIVE }
        .firstOrNull { LeagueChannels.channelsFor(it, listOf(entry)).isNotEmpty() }

    /** O jogo já acabou de vez (prorrogação incluída)? Sem horário, só quando a fonte diz que terminou. */
    fun over(w: GameWatch, nowMs: Long): Boolean = w.match.startMs?.let { nowMs - it > 180 * MIN } ?: (w.match.state == MatchState.POST)

    /** Procurar de novo só enquanto o programa anuncia um jogo e ainda está no ar. */
    fun worthRetry(p: EpgEntity, nowMs: Long): Boolean = SportMatching.parse(p.title).isMatch && nowMs < p.endMs

    /** Jogo começado há mais de 5 minutos e com mais de 10 pela frente: vale oferecer o começo. */
    fun offerStart(title: String, startMs: Long, endMs: Long, nowMs: Long): Boolean =
        nowMs - startMs >= 5 * MIN && endMs - nowMs >= 10 * MIN && QuickLogic.isGame(title)

    /** Lances do mais novo para o mais antigo, sem as substituições. */
    fun moments(sheet: MatchSheet?): List<TimelineItem> = sheet?.timeline.orEmpty().filter { it.kind != "sub" }.sortedByDescending { it.minute ?: -1 }
}

@HiltViewModel
class GamePanelViewModel @Inject constructor(
    private val leagues: LeagueRepository, private val channels: ChannelDao, private val profiles: ProfileRepository,
) : ViewModel() {
    /** Até ler o perfil, tudo escondido: nunca um placar por engano. */
    val hiding: StateFlow<ScoreHiding> = profiles.currentScoreHiding.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScoreHiding(all = true))

    private fun <T> ok(r: LeagueResult<List<T>>): List<T> = (r as? LeagueResult.Ok)?.value.orEmpty()

    /** Primeiro todo o futebol do dia (uma consulta); depois as competições seguidas. Pelas mesmas respostas guardadas de Esportes. */
    suspend fun find(providerId: Long, remoteId: String, prog: EpgEntity): GameWatch? = withContext(Dispatchers.Default) {
        if (!SportMatching.parse(prog.title).isMatch) return@withContext null
        val ch = channels.byRemoteId(providerId, remoteId)?.takeIf { it.id == prog.channelId } ?: return@withContext null
        val entry = SportEntry(ch, prog, sportChannel = true, strict = true)
        GamePanelLogic.pick(ok(leagues.day()), entry)?.let { return@withContext GameWatch(it, null) }
        for (l in LeaguePrefs.decode(profiles.currentSportLeagues.first()).visible()) {
            GamePanelLogic.pick(ok(leagues.live(l.key)), entry)?.let { return@withContext GameWatch(it, l.key) }
        }
        null
    }

    /** O jogo enquanto o painel está aberto: placar a cada minuto, e a ficha no ritmo que o repositório permite. */
    internal fun follow(w: GameWatch): Flow<GamePanelData> = flow {
        var m = w.match
        var sheet: MatchSheet? = null
        emit(GamePanelData(m, null, loading = true))
        while (true) {
            ok(if (w.league == null) leagues.day() else leagues.live(w.league)).firstOrNull { it.id == m.id }?.let { m = it }
            (leagues.sheet(m.id, finished = m.state == MatchState.POST) as? LeagueResult.Ok)?.let { sheet = it.value }
            emit(GamePanelData(m, sheet))
            delay(LeagueRepository.LIVE_MS)
        }
    }.flowOn(Dispatchers.Default)
}

@Composable
internal fun GamePanelHost(vm: GamePanelViewModel, watch: GameWatch, hidden: Boolean, scroll: ScrollState, modifier: Modifier) {
    val data by remember(watch.match.id) { vm.follow(watch) }.collectAsState(GamePanelData(watch.match, null, loading = true))
    GamePanel(data, hidden, scroll, modifier)
}

private val P = DarkPalette

/** Painel por cima do vídeo, um pouco transparente. Com [hidden], só as estatísticas: nem placar, nem minuto, nem lances. */
@Composable
internal fun GamePanel(d: GamePanelData, hidden: Boolean, scroll: ScrollState, modifier: Modifier = Modifier) = CompositionLocalProvider(LocalUxPalette provides DarkPalette) {
    val D = LocalDs.current
    val m = d.match
    Column(
        modifier.testTag("game-panel").padding(48.design).width(480.design).fillMaxHeight().clip(RoundedCornerShape(Radius.CARD.design)).background(Ux.Veil).padding(36.design),
        verticalArrangement = Arrangement.spacedBy(28.design),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Side(m.home, m.homeBadge, Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 8.design)) {
                Text(
                    if (hidden || !m.hasScore) "×" else "${m.homeScore} – ${m.awayScore}",
                    color = P.text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.HEADLINE.spx, maxLines = 1, softWrap = false,
                )
                val status = if (m.state == MatchState.POST) D.tuttoGameEnded else SportHubLogic.minuteOf(m)?.takeIf { !hidden } ?: D.sportLgLive
                Text(status, color = P.text, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
            }
            Side(m.away, m.awayBadge, Modifier.weight(1f))
        }
        Column(Modifier.weight(1f).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(20.design)) {
            val stats = d.sheet?.stats.orEmpty().take(6)
            Head(D.sportMatchStats)
            if (stats.isEmpty()) Note(if (d.loading) D.loading else D.sportNoEvents) else for (s in stats) Stat(s)
            Box(Modifier.height(4.design))
            Head(D.sportMatchKeyMoments)
            val moments = remember(d.sheet) { GamePanelLogic.moments(d.sheet) }
            when {
                hidden -> Note(D.sportEventsHidden)
                moments.isEmpty() -> Note(if (d.loading) D.loading else D.sportNoEvents)
                else -> for (t in moments) Moment(t, if (t.home) m.home else m.away)
            }
        }
        Text(if (hidden) D.tuttoGameHintHidden else D.tuttoGameHint, color = P.text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 2)
    }
}

@Composable
private fun Side(name: String?, badge: String?, modifier: Modifier) = Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.design)) {
    TeamCrest(name, badge, 72.design)
    Text(name.orEmpty(), color = P.text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
}

@Composable
private fun Head(t: String) = Text(t, color = P.text, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1)

@Composable
private fun Note(t: String) = Text(t, color = P.text, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx)

@Composable
private fun Stat(s: StatItem) = Column(verticalArrangement = Arrangement.spacedBy(8.design)) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(s.home.toString(), color = P.text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1)
        Text(s.label, color = P.text, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).padding(horizontal = 12.design))
        Text(s.away.toString(), color = P.text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1)
    }
    val share = SportHubLogic.sharePercent(s.home, s.away).coerceIn(1, 99)
    Row(Modifier.fillMaxWidth().height(8.design), horizontalArrangement = Arrangement.spacedBy(6.design)) {
        Box(Modifier.weight(share.toFloat()).fillMaxHeight().clip(CircleShape).background(Ux.Accent))
        Box(Modifier.weight((100 - share).toFloat()).fillMaxHeight().clip(CircleShape).background(Ux.GlassEdge))
    }
}

@Composable
private fun Moment(t: TimelineItem, team: String?) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.design)) {
    val D = LocalDs.current
    val red = t.detail.orEmpty().contains("red", true)
    Text(t.minute?.let { "$it'" }.orEmpty(), color = P.accentText, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false, modifier = Modifier.width(58.design))
    Box(Modifier.size(14.design).clip(if (t.kind == "goal") CircleShape else RoundedCornerShape(3.design)).background(if (t.kind == "goal") Ux.Accent else if (red) Ux.Danger else if (t.kind == "card") Ux.Warn else P.text2))
    Column(Modifier.weight(1f)) {
        val what = when (t.kind) { "goal" -> D.tuttoGameGoal; "card" -> D.tuttoGameCard; else -> null }
        Text(t.player ?: what ?: t.detail.orEmpty(), color = P.text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(listOfNotNull(what?.takeIf { t.player != null }, team).joinToString(" · "), color = P.text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
