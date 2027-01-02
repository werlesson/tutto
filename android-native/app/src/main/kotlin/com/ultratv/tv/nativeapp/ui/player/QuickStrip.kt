package com.ultratv.tv.nativeapp.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.sport.SportEntry
import com.ultratv.tv.nativeapp.data.sport.SportLogic
import com.ultratv.tv.nativeapp.data.sport.SportMatching
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.tuttoLiveUntil
import com.ultratv.tv.nativeapp.i18n.tuttoQuickGames
import com.ultratv.tv.nativeapp.i18n.tuttoQuickNoGames
import com.ultratv.tv.nativeapp.i18n.tuttoQuickNoRecent
import com.ultratv.tv.nativeapp.i18n.tuttoQuickRecent
import com.ultratv.tv.nativeapp.ui.common.EpgClock
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.DarkPalette
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.LocalUxPalette
import com.ultratv.tv.nativeapp.ui.design.LogoBox
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.Radius
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.designT
import com.ultratv.tv.nativeapp.ui.design.spx
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Abas da troca rápida. */
enum class QuickTab { RECENT, FAVORITES, GAMES }

/** Regras da troca rápida, sem Android nem Compose: testadas na JVM. */
object QuickLogic {
    const val MAX = 30

    private val VERSUS = Regex("""\s(?:x|×|vs\.?|versus)\s""", RegexOption.IGNORE_CASE)

    /** O título anuncia uma partida? [strict] = já reconhecido como esporte. */
    fun isGame(title: String, strict: Boolean = false): Boolean = SportMatching.parse(title).isMatch && (strict || VERSUS.containsMatchIn(title))

    /**
     * Jogos no ar: só o que o guia anuncia como « A x B ». Com traço (« A - B ») o título também precisa ser reconhecido como
     * esporte: « Jornal do Esporte - Reprise » em canal de esporte não é jogo.
     */
    fun games(entries: List<SportEntry>, nowMs: Long): List<ChannelEntity> =
        SportLogic.liveNow(entries, nowMs).filter { isGame(it.prog.title, it.strict) }.map { it.channel }

    /** Sem o canal da tela e sem cópia: o mesmo canal costuma vir em vários endereços com o mesmo nome. Mantém a ordem. */
    fun visible(channels: List<ChannelEntity>, providerId: Long, remoteId: String, title: String): List<ChannelEntity> {
        fun name(s: String) = s.trim().lowercase()
        val seen = hashSetOf(name(title))
        return channels.asSequence().filterNot { it.providerId == providerId && it.remoteId == remoteId }
            .filter { name(it.title).isEmpty() || seen.add(name(it.title)) }.distinctBy { it.id }.take(MAX).toList()
    }
}

/** Um cartão pronto para desenhar. [fraction] null = sem programa no guia. */
internal data class QuickCardUi(val id: Long, val logo: String?, val name: String, val title: String?, val until: String?, val fraction: Float?)

private val P = DarkPalette
private const val PAD = 72

/** Sem nenhuma tecla por este tempo, a faixa sai sozinha. */
private const val HIDE_MS = 10_000L

/** Troca rápida no ao vivo: lê os canais da aba e devolve o escolhido. O canal atual continua tocando atrás. */
@Composable
internal fun QuickStripHost(vm: PlayerViewModel, onPick: (QuickTab, ChannelEntity) -> Unit, onDismiss: () -> Unit) {
    var tab by remember { mutableStateOf(QuickTab.RECENT) }
    // A lista anda junto com a aba de onde veio: trocar de aba nunca mostra os canais da anterior.
    var loaded by remember { mutableStateOf<Pair<QuickTab, List<PlayerViewModel.DrawerEntry>>?>(null) }
    LaunchedEffect(tab) {
        val first = vm.quickChannels(tab)
        loaded = tab to first
        val extra = vm.quickProgrammes(first.filter { it.now == null }.take(8).map { it.channel }).associateBy { it.channel.id }
        if (extra.isNotEmpty()) loaded = tab to first.map { extra[it.channel.id] ?: it }
    }
    val D = LocalDs.current
    val entries = loaded?.takeIf { it.first == tab }?.second
    val cards = remember(entries, D.lang) {
        val now = System.currentTimeMillis()
        entries?.map { e ->
            val n = e.now
            QuickCardUi(
                e.channel.id, e.channel.logo, e.channel.title, n?.title, n?.let { D.tuttoLiveUntil(EpgClock.hm(it.endMs)) },
                n?.let { SportLogic.progress(it.startMs, it.endMs, now) },
            )
        }
    }
    BackHandler { onDismiss() }
    ModalFocusScope(onBack = null) {
        QuickStrip(tab, cards, onTab = { tab = it }, onPick = { i -> entries?.getOrNull(i)?.let { onPick(tab, it.channel) } }, onIdle = onDismiss)
    }
}

/** Faixa do ao vivo: Recentes, Favoritos e Jogos agora. [cards] null = carregando. */
@Composable
internal fun QuickStrip(tab: QuickTab, cards: List<QuickCardUi>?, onTab: (QuickTab) -> Unit, onPick: (Int) -> Unit, onIdle: () -> Unit = {}) {
    val D = LocalDs.current
    QuickFrame(
        tabs = listOf(D.tuttoQuickRecent, D.catFavorites, D.tuttoQuickGames), chosen = tab.ordinal, keys = cards?.map { it.id }, cardHeight = CARD_H,
        empty = when (tab) { QuickTab.RECENT -> D.tuttoQuickNoRecent; QuickTab.FAVORITES -> D.noFavorites; QuickTab.GAMES -> D.tuttoQuickNoGames },
        onTab = { onTab(QuickTab.entries[it]) }, onIdle = onIdle,
    ) { i, mod -> cards?.getOrNull(i)?.let { c -> QuickCard(c, mod) { onPick(i) } } }
}

/**
 * Faixa no pé da tela, a mesma no ao vivo e nas séries: abas em cima, cartões embaixo. O foco entra no cartão [start]; Cima vai às
 * abas, e a aba em foco já troca a lista. [keys] null = carregando. [title] aparece na ponta das abas.
 */
@Composable
internal fun QuickFrame(
    tabs: List<String>, chosen: Int, keys: List<Long>?, cardHeight: Int, empty: String, onTab: (Int) -> Unit, onIdle: () -> Unit,
    start: Int = 0, title: String? = null, card: @Composable (Int, Modifier) -> Unit,
) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val tabFocus = remember(tabs.size) { List(tabs.size) { FocusRequester() } }
    val cardFocus = remember { FocusRequester() }
    // Cartão que recebe o foco ao entrar na fileira: o último em que se esteve.
    var at by remember(chosen, start) { mutableIntStateOf(start) }
    var entered by remember { mutableStateOf(false) }
    var presses by remember { mutableIntStateOf(0) }
    val filled = !keys.isNullOrEmpty()
    LaunchedEffect(presses) { delay(HIDE_MS); onIdle() }
    suspend fun focusCards() {
        list.scrollToItem(at)
        // O cartão só existe depois de medido.
        repeat(20) { if (runCatching { cardFocus.requestFocus() }.getOrDefault(false)) return; delay(30) }
    }
    LaunchedEffect(chosen, start, filled) {
        if (!filled) return@LaunchedEffect
        // Um cartão antes do ponto de entrada fica à vista: dá para ver o que veio antes.
        list.scrollToItem((start - 1).coerceAtLeast(0))
        if (!entered) { entered = true; repeat(20) { if (runCatching { cardFocus.requestFocus() }.getOrDefault(false)) return@LaunchedEffect; delay(30) } }
    }

    CompositionLocalProvider(LocalUxPalette provides DarkPalette) {
        Box(Modifier.fillMaxSize().onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown) presses++; false }, contentAlignment = Alignment.BottomStart) {
            Column(
                Modifier.fillMaxWidth().background(Ux.VeilStrong).padding(top = 32.design, bottom = 44.design),
                verticalArrangement = Arrangement.spacedBy(26.design),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(horizontal = PAD.design, vertical = 5.design).onPreviewKeyEvent { ev ->
                            if (ev.key != Key.DirectionDown) false
                            else { if (ev.type == KeyEventType.KeyDown && filled) scope.launch { focusCards() }; true }
                        },
                        horizontalArrangement = Arrangement.spacedBy(14.design),
                    ) {
                        tabs.forEachIndexed { t, label ->
                            // Só depois de uma tecla: o foco que a janela põe sozinha na primeira aba, ao abrir, não troca a lista.
                            TabPill(label, t == chosen, Modifier.focusRequester(tabFocus[t]).onFocusChanged { if (it.isFocused && t != chosen && presses > 0) { entered = true; onTab(t) } }) {
                                if (t != chosen) { entered = true; onTab(t) } else if (filled) scope.launch { focusCards() }
                            }
                        }
                    }
                    if (title != null) Text(
                        title, color = P.text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 620.design).padding(end = PAD.design),
                    )
                }
                if (keys != null && keys.isEmpty()) Box(Modifier.height(cardHeight.designT).padding(horizontal = PAD.design), contentAlignment = Alignment.CenterStart) {
                    Text(empty, color = P.text2, fontFamily = Manrope, fontSize = Txt.BODY.spx)
                } else LazyRow(
                    Modifier.fillMaxWidth().height(cardHeight.designT).onPreviewKeyEvent { ev ->
                        if (ev.key != Key.DirectionUp) false
                        else { if (ev.type == KeyEventType.KeyDown) runCatching { tabFocus[chosen].requestFocus() }; true }
                    },
                    state = list, contentPadding = PaddingValues(horizontal = PAD.design), horizontalArrangement = Arrangement.spacedBy(22.design),
                ) {
                    itemsIndexed(keys.orEmpty(), key = { _, k -> k }) { i, _ ->
                        card(i, Modifier.then(if (i == at) Modifier.focusRequester(cardFocus) else Modifier).onFocusChanged { if (it.isFocused) at = i })
                    }
                }
            }
        }
    }
}

private const val CARD_W = 338
private const val CARD_H = 200

@Composable
private fun TabPill(label: String, chosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    FocusSurface(
        onClick = onClick, shape = RoundedCornerShape(50), bg = Ux.pickBg(chosen, P.button), focusedBg = P.focusFill, focusedScale = 1f, ringWidth = 5.design,
        modifier = modifier.height(56.designT).semantics { selected = chosen },
    ) { f ->
        Box(Modifier.fillMaxHeight().padding(horizontal = 28.design), contentAlignment = Alignment.Center) {
            Text(label, color = Ux.pickInk(f, chosen), fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun QuickCard(c: QuickCardUi, modifier: Modifier, onClick: () -> Unit) {
    FocusSurface(
        onClick = onClick, shape = RoundedCornerShape(Radius.CARD.design), bg = P.button, focusedBg = P.focusFill, focusedScale = 1f, ringWidth = 5.design,
        modifier = modifier.testTag("quick-card").width(CARD_W.design).fillMaxHeight(),
    ) { f ->
        Column(Modifier.fillMaxSize().padding(22.design)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.design)) {
                LogoBox(c.logo, c.name, Modifier.size(64.design), radius = Radius.TILE, pad = 6, bg = if (f) Ux.TileOnFocus else P.tile)
                Column(Modifier.weight(1f)) {
                    Text(c.name, color = if (f) P.focusText else P.text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (c.until != null) Text(c.until, color = if (f) P.focusText2 else P.text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.weight(1f))
            if (!c.title.isNullOrBlank()) Text(
                c.title, color = if (f) P.focusText else P.text, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (c.fraction != null) Box(Modifier.padding(top = 14.design).fillMaxWidth().height(6.design).clip(CircleShape).background(if (f) Ux.TrackOnFocus else P.line)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(c.fraction.coerceIn(0f, 1f)).background(Ux.Accent))
            }
        }
    }
}
