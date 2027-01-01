package com.ultratv.tv.nativeapp.ui.settings

import com.ultratv.tv.nativeapp.i18n.tuttoZapVerticalHint
import com.ultratv.tv.nativeapp.i18n.saverHint
import com.ultratv.tv.nativeapp.i18n.saverMinutes
import com.ultratv.tv.nativeapp.i18n.saverTitle
import com.ultratv.tv.nativeapp.i18n.tuttoAlertGoalHint
import com.ultratv.tv.nativeapp.i18n.tuttoAlertGoalSetting
import com.ultratv.tv.nativeapp.i18n.tuttoAlertSoonHint
import com.ultratv.tv.nativeapp.i18n.tuttoAlertSoonSetting
import com.ultratv.tv.nativeapp.i18n.tuttoCode
import com.ultratv.tv.nativeapp.i18n.tuttoCodeHint
import com.ultratv.tv.nativeapp.i18n.tuttoCodeSaved
import com.ultratv.tv.nativeapp.i18n.tuttoCheckHint
import com.ultratv.tv.nativeapp.i18n.tuttoCheckTitle
import com.ultratv.tv.nativeapp.i18n.tuttoConnRowHint
import com.ultratv.tv.nativeapp.i18n.tuttoConnTitle
import com.ultratv.tv.nativeapp.i18n.tuttoBackupRow
import com.ultratv.tv.nativeapp.i18n.tuttoBackupRowHint
import com.ultratv.tv.nativeapp.i18n.tuttoBackupWrong
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import com.ultratv.tv.nativeapp.i18n.tuttoStillSetting
import com.ultratv.tv.nativeapp.i18n.tuttoStillSettingHint
import com.ultratv.tv.nativeapp.i18n.locale
import com.ultratv.tv.nativeapp.i18n.channelLogos
import com.ultratv.tv.nativeapp.i18n.channelNumberingLabel
import com.ultratv.tv.nativeapp.i18n.channelNumberingName
import com.ultratv.tv.nativeapp.i18n.channelSortLabel
import com.ultratv.tv.nativeapp.i18n.channelSortName
import com.ultratv.tv.nativeapp.i18n.sportSectionHint
import com.ultratv.tv.nativeapp.i18n.sportSectionLabel
import com.ultratv.tv.nativeapp.i18n.kindStalker
import com.ultratv.tv.nativeapp.i18n.sourceEdit
import com.ultratv.tv.nativeapp.i18n.sourceEditSaved
import com.ultratv.tv.nativeapp.i18n.sourceEditFailed
import com.ultratv.tv.nativeapp.i18n.sourceEditExists
import com.ultratv.tv.nativeapp.i18n.mediaFailed
import com.ultratv.tv.nativeapp.i18n.mlibHubRowHint
import com.ultratv.tv.nativeapp.i18n.mlibHubTitle
import com.ultratv.tv.nativeapp.i18n.mlibCounts
import com.ultratv.tv.nativeapp.i18n.mlibMy
import com.ultratv.tv.nativeapp.i18n.nasFailed
import com.ultratv.tv.nativeapp.i18n.guideCheckMessage
import com.ultratv.tv.nativeapp.i18n.guideCustomLabel
import com.ultratv.tv.nativeapp.i18n.guideCustomOption
import com.ultratv.tv.nativeapp.i18n.guideRemoved
import com.ultratv.tv.nativeapp.i18n.guideSaved
import com.ultratv.tv.nativeapp.i18n.sourceGuide
import com.ultratv.tv.nativeapp.i18n.cardPhone
import com.ultratv.tv.nativeapp.i18n.remoteHint
import com.ultratv.tv.nativeapp.i18n.remoteTitle
import com.ultratv.tv.nativeapp.i18n.phoneReceived
import com.ultratv.tv.nativeapp.i18n.stalkerFailed
import com.ultratv.tv.nativeapp.ui.common.responsiveWidth
import com.ultratv.tv.nativeapp.ui.common.launchOrToast
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import com.ultratv.tv.nativeapp.ui.mobile.openInBrowser
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.data.db.ProviderEntity
import com.ultratv.tv.nativeapp.data.prefs.AppTheme
import com.ultratv.tv.nativeapp.data.prefs.DefaultPlayer
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.dataSources
import com.ultratv.tv.nativeapp.i18n.tmdbAttribution
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.tuttoHintEngine
import com.ultratv.tv.nativeapp.i18n.tuttoHintDec
import com.ultratv.tv.nativeapp.i18n.tuttoHintBuf
import com.ultratv.tv.nativeapp.i18n.tuttoHintMh
import com.ultratv.tv.nativeapp.i18n.tuttoHintExt
import com.ultratv.tv.nativeapp.i18n.tuttoHintTz
import com.ultratv.tv.nativeapp.i18n.tuttoHintRows
import com.ultratv.tv.nativeapp.i18n.tuttoHintAnim
import com.ultratv.tv.nativeapp.i18n.tuttoHintUi
import com.ultratv.tv.nativeapp.i18n.tuttoHintText
import com.ultratv.tv.nativeapp.i18n.tuttoHintTheme
import com.ultratv.tv.nativeapp.i18n.tuttoHintAccent
import com.ultratv.tv.nativeapp.i18n.tuttoHintNum
import com.ultratv.tv.nativeapp.i18n.tuttoHintSort
import com.ultratv.tv.nativeapp.i18n.tuttoHintCats
import com.ultratv.tv.nativeapp.i18n.tuttoHintWhen
import com.ultratv.tv.nativeapp.i18n.tuttoHintNext
import com.ultratv.tv.nativeapp.i18n.tuttoHintResume
import com.ultratv.tv.nativeapp.i18n.tuttoHintBoot
import com.ultratv.tv.nativeapp.i18n.tuttoHintFps
import androidx.compose.runtime.key
import com.ultratv.tv.nativeapp.ui.design.ChoicePrefRow
import com.ultratv.tv.nativeapp.ui.design.LocalSettingsSide
import com.ultratv.tv.nativeapp.ui.design.SettingsSide
import com.ultratv.tv.nativeapp.ui.design.SettingsSidePanel
import com.ultratv.tv.nativeapp.ui.design.SideItem
import com.ultratv.tv.nativeapp.ui.design.SideOption
import com.ultratv.tv.nativeapp.ui.design.rememberSideLink
import com.ultratv.tv.nativeapp.ui.design.sideItem
import com.ultratv.tv.nativeapp.i18n.tuttoAboutAdvanced
import com.ultratv.tv.nativeapp.i18n.tuttoAboutDevice
import com.ultratv.tv.nativeapp.i18n.tuttoAboutFamily
import com.ultratv.tv.nativeapp.i18n.tuttoAboutLists
import com.ultratv.tv.nativeapp.i18n.tuttoAboutLook
import com.ultratv.tv.nativeapp.i18n.tuttoAboutMain
import com.ultratv.tv.nativeapp.i18n.tuttoAboutSport
import com.ultratv.tv.nativeapp.i18n.tuttoAboutWatch
import com.ultratv.tv.nativeapp.i18n.tuttoNoSourceHint
import com.ultratv.tv.nativeapp.i18n.tuttoPickBackup
import com.ultratv.tv.nativeapp.i18n.tuttoPickCode
import com.ultratv.tv.nativeapp.i18n.tuttoPickCodeAgain
import com.ultratv.tv.nativeapp.i18n.tuttoPickHidden
import com.ultratv.tv.nativeapp.i18n.tuttoPickKids
import com.ultratv.tv.nativeapp.i18n.tuttoPickLists
import com.ultratv.tv.nativeapp.i18n.tuttoPickMissingText
import com.ultratv.tv.nativeapp.i18n.tuttoPickRows
import com.ultratv.tv.nativeapp.i18n.tuttoPickSportOn
import com.ultratv.tv.nativeapp.i18n.tuttoPickTeam
import com.ultratv.tv.nativeapp.i18n.tuttoPickTest
import com.ultratv.tv.nativeapp.i18n.tuttoPickTestText
import com.ultratv.tv.nativeapp.i18n.tuttoSideOpen
import com.ultratv.tv.nativeapp.i18n.sportNav
import com.ultratv.tv.nativeapp.i18n.tuttoMyTeam
import com.ultratv.tv.nativeapp.i18n.tuttoMyTeamSub
import com.ultratv.tv.nativeapp.i18n.tuttoSetAdvanced
import com.ultratv.tv.nativeapp.i18n.tuttoSetAdvancedSub
import com.ultratv.tv.nativeapp.i18n.tuttoSetApp
import com.ultratv.tv.nativeapp.i18n.tuttoSetDevice
import com.ultratv.tv.nativeapp.i18n.tuttoSetFamily
import com.ultratv.tv.nativeapp.i18n.tuttoSetLists
import com.ultratv.tv.nativeapp.i18n.tuttoSetLook
import com.ultratv.tv.nativeapp.i18n.tuttoSetMain
import com.ultratv.tv.nativeapp.i18n.tuttoSetOther
import com.ultratv.tv.nativeapp.i18n.tuttoSetUpdates
import com.ultratv.tv.nativeapp.i18n.tuttoSetWatch
import com.ultratv.tv.nativeapp.i18n.tuttoTabChannels
import com.ultratv.tv.nativeapp.i18n.tuttoTaskAddHint
import com.ultratv.tv.nativeapp.i18n.tuttoTaskHidden
import com.ultratv.tv.nativeapp.i18n.tuttoTaskHome
import com.ultratv.tv.nativeapp.i18n.tuttoTaskHomeHint
import com.ultratv.tv.nativeapp.i18n.tuttoTaskKids
import com.ultratv.tv.nativeapp.i18n.tuttoTaskKidsHint
import com.ultratv.tv.nativeapp.i18n.tuttoTaskLetter
import com.ultratv.tv.nativeapp.i18n.tuttoTaskLetterHint
import com.ultratv.tv.nativeapp.i18n.tuttoTaskMissing
import com.ultratv.tv.nativeapp.i18n.tuttoTaskMissingHint
import com.ultratv.tv.nativeapp.i18n.tuttoTaskMove
import com.ultratv.tv.nativeapp.i18n.tuttoTaskMoveHint
import com.ultratv.tv.nativeapp.i18n.tuttoTaskPick
import com.ultratv.tv.nativeapp.i18n.tuttoTaskPinOff
import com.ultratv.tv.nativeapp.i18n.tuttoTaskPinOn
import com.ultratv.tv.nativeapp.i18n.tuttoTaskSlow
import com.ultratv.tv.nativeapp.i18n.tuttoTaskSlowDo
import com.ultratv.tv.nativeapp.i18n.tuttoTaskSlowHint
import com.ultratv.tv.nativeapp.i18n.tuttoTaskSubs
import com.ultratv.tv.nativeapp.i18n.tuttoTaskSubsHint
import com.ultratv.tv.nativeapp.i18n.tuttoTaskSubsOff
import com.ultratv.tv.nativeapp.i18n.tuttoTaskSubsOn
import com.ultratv.tv.nativeapp.i18n.tuttoTaskTeamHint
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateGroup
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateHour
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateNow
import com.ultratv.tv.nativeapp.i18n.tuttoUpdating
import com.ultratv.tv.nativeapp.ui.AppViewModel
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.ChoiceDialog
import com.ultratv.tv.nativeapp.ui.design.AccentChoice
import com.ultratv.tv.nativeapp.ui.design.TextSize
import com.ultratv.tv.nativeapp.ui.design.designT
import com.ultratv.tv.nativeapp.i18n.accentColor
import com.ultratv.tv.nativeapp.i18n.accentName
import com.ultratv.tv.nativeapp.i18n.homeRows
import com.ultratv.tv.nativeapp.i18n.homeRowsSummary
import com.ultratv.tv.nativeapp.i18n.startScreenHint
import com.ultratv.tv.nativeapp.i18n.startScreenName
import com.ultratv.tv.nativeapp.i18n.textSizeLabel
import com.ultratv.tv.nativeapp.i18n.textSizeName
import com.ultratv.tv.nativeapp.i18n.newMaskedCategories
import com.ultratv.tv.nativeapp.i18n.newMaskedCategoriesHint
import androidx.compose.ui.platform.testTag
import com.ultratv.tv.nativeapp.i18n.uiSizeLabel
import com.ultratv.tv.nativeapp.i18n.uiSizeName
import com.ultratv.tv.nativeapp.i18n.screenEdgesHint
import com.ultratv.tv.nativeapp.i18n.tvChannelsCount
import com.ultratv.tv.nativeapp.i18n.tvChannelsHint
import com.ultratv.tv.nativeapp.i18n.tvChannelsLabel
import com.ultratv.tv.nativeapp.i18n.screenEdgesLabel
import com.ultratv.tv.nativeapp.i18n.screenEdgesName
import com.ultratv.tv.nativeapp.i18n.updateChannel
import com.ultratv.tv.nativeapp.i18n.updateChannelHint
import com.ultratv.tv.nativeapp.i18n.updateChannelPre
import com.ultratv.tv.nativeapp.i18n.updateChannelStable
import com.ultratv.tv.nativeapp.i18n.updateChannelStay
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.GroupLabel
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PaneTitle
import com.ultratv.tv.nativeapp.ui.design.PillButton
import com.ultratv.tv.nativeapp.ui.design.PrefRow
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Switch
import com.ultratv.tv.nativeapp.ui.design.SwitchPrefRow
import com.ultratv.tv.nativeapp.ui.design.SettingsCard
import com.ultratv.tv.nativeapp.ui.design.settingsRowRing
import com.ultratv.tv.nativeapp.ui.design.settingsRowShape
import com.ultratv.tv.nativeapp.i18n.setAgo
import com.ultratv.tv.nativeapp.i18n.setDescAbout
import com.ultratv.tv.nativeapp.i18n.shortcutsTitle
import com.ultratv.tv.nativeapp.i18n.setDescMessages
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.ultratv.tv.nativeapp.ui.profile.TechnicalGate
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Radius

private enum class OpenDialog { NONE, ADD_CHOOSER, XTREAM, M3U_URL, STALKER, JELLYFIN, EMBY, PLEX, NAS, MEDIA_FIND, MEDIA_KIND, CLOUD, PHONE, REMOTE, BACKUP, WORKER, SOURCE_ACTIONS, SOURCE_GUIDE, EDIT_SOURCE, WORKER_URL, SHARE, RENAME_DEVICE }
/**
 * As oito seções de Configurações (v1.5.1), na ordem da tela. [gated] : fechada no perfil infantil (código dos pais).
 * O que é técnico mora só em [ADVANCED]; não há mais escolha entre Básico e Avançado.
 */
private enum class Rub(val icon: String, val gated: Boolean = true) {
    MAIN("M12 3l2.7 5.8 6.3.7-4.7 4.3 1.3 6.2L12 17l-5.6 3 1.3-6.2L3 9.5l6.3-.7z"),
    LISTS("M3 5h18v12H3zM8 21h8M12 17v4"),
    LOOK("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.4 1.4M17.6 17.6L19 19M19 5l-1.4 1.4M6.4 17.6L5 19", gated = false),
    WATCH("M7 4v16l13-8z"),
    SPORT("M8 21h8M12 17v4M7 4h10v5a5 5 0 0 1-10 0zM7 6H4v2a3 3 0 0 0 3 3M17 6h3v2a3 3 0 0 1-3 3", gated = false),
    FAMILY("M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21a8 8 0 0 1 16 0", gated = false),
    DEVICE("M7 2h10v20H7zM11 18h2"),
    ADVANCED("M14.5 6.5a4 4 0 0 0-5 5L3 18l3 3 6.5-6.5a4 4 0 0 0 5-5L15 12l-3-3z"),
}

/** Réglages (maquettes Reglages / Synchro / ReglagesAffichage / Diagnostic) : rubriques à gauche, volet à droite. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun SettingsScreen(onNavigate: (String) -> Unit = {}, vm: SettingsViewModel = hiltViewModel(), panes: SettingsPanesViewModel = hiltViewModel(), app: AppViewModel = hiltViewModel()) {
    val D = LocalDs.current
    // Quem chega para acertar a lista (sem lista, erro, celular, nuvem) cai direto em Lista e canais.
    val wantsLists by com.ultratv.tv.nativeapp.StartupNav.openLists.collectAsState()
    val pairRequested by com.ultratv.tv.nativeapp.StartupNav.startPairing.collectAsState()
    val cloudRequested by com.ultratv.tv.nativeapp.StartupNav.cloudPairRequest.collectAsState()
    val phoneRequested by com.ultratv.tv.nativeapp.StartupNav.phoneSendRequest.collectAsState()
    val toLists = wantsLists || pairRequested || cloudRequested || phoneRequested
    var rub by rememberSaveable { mutableStateOf(if (toLists) Rub.LISTS.ordinal else Rub.MAIN.ordinal) }
    var showPane by rememberSaveable { mutableStateOf(toLists) }
    val dbg by com.ultratv.tv.nativeapp.StartupNav.debugRub.collectAsState()
    val rubFocus = remember { List(Rub.entries.size) { androidx.compose.ui.focus.FocusRequester() } }
    val overlays = com.ultratv.tv.nativeapp.ui.common.LocalOverlayHost.current
    // Vai a uma seção e leva o foco para ela (no celular, abre a seção).
    // O foco só é pedido depois que a coluna já conhece a seção nova: antes disso, a entrada na coluna o devolveria à antiga.
    var jump by remember { mutableStateOf<Rub?>(null) }
    val go: (Rub) -> Unit = { r -> rub = r.ordinal; showPane = true; jump = r }
    androidx.compose.runtime.LaunchedEffect(jump) {
        val r = jump ?: return@LaunchedEffect
        repeat(10) {
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { rubFocus[r.ordinal].requestFocus() }.isSuccess) { jump = null; return@LaunchedEffect }
        }
        jump = null
    }
    androidx.compose.runtime.LaunchedEffect(toLists) {
        if (toLists) { com.ultratv.tv.nativeapp.StartupNav.openLists.value = false; if (rub != Rub.LISTS.ordinal || !showPane) go(Rub.LISTS) }
    }
    // Débogage (captures) : ouvre la rubrique demandée ET y place le focus (la rubrique suit le focus), une fois le focus initial posé.
    androidx.compose.runtime.LaunchedEffect(dbg) {
        dbg?.let { kotlinx.coroutines.delay(1500); go(Rub.entries[it.coerceIn(0, Rub.entries.lastIndex)]); com.ultratv.tv.nativeapp.StartupNav.debugRub.value = null }
    }
    // Purge d'une langue masquée / resynchronisation d'une langue réactivée : message clair (voir LanguageManager).
    androidx.compose.runtime.LaunchedEffect(Unit) {
        panes.langNotice.collect { o -> com.ultratv.tv.nativeapp.ui.common.Toaster.show(if (o.resync.isNotEmpty()) D.langNoticeResync else D.langNoticePurged) }
    }
    val labels = Rub.entries.map { rubLabel(D, it) }
    val body: @Composable () -> Unit = {
        when (Rub.entries[rub]) {
            Rub.MAIN -> MainPane(vm, panes, app, onNavigate, go)
            Rub.LISTS -> {
                SourcesPane(vm, panes, onNavigate)
                UpdateRows(panes)
                ChannelRows(panes, app, onNavigate)
            }
            Rub.LOOK -> LookPane(panes, app, onNavigate)
            Rub.WATCH -> WatchPane(panes, app)
            Rub.SPORT -> SportPane(panes, app)
            Rub.FAMILY -> {
                com.ultratv.tv.nativeapp.ui.profile.ProfilesPane(title = D.tuttoSetFamily)
                GroupLabel(D.rubParental)
                com.ultratv.tv.nativeapp.ui.parental.ParentalSection(onManageLockedChannels = { onNavigate("locked-channels") })
            }
            Rub.DEVICE -> DevicePane(vm, panes, app, onNavigate)
            Rub.ADVANCED -> AdvancedPane(vm, panes, app, onNavigate)
        }
    }
    val pane: @Composable () -> Unit = {
        if (Rub.entries[rub].gated) TechnicalGate(onDeny = { go(Rub.LOOK) }) { body() } else body()
    }
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val compact = touch && com.ultratv.tv.nativeapp.ui.common.LocalUiWidthDp.current < 600f
    if (compact) {
        // Téléphone : liste de rubriques, puis la rubrique choisie en plein écran (Retour système = retour à la liste).
        androidx.activity.compose.BackHandler(enabled = showPane) { showPane = false }
        if (!showPane) Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(D.settingsTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 28.sp, maxLines = 1)
                com.ultratv.tv.nativeapp.ui.mobile.SearchAction()
            }
            Rub.entries.forEach { r ->
                val i = r.ordinal
                FocusSurface(onClick = { rub = i; showPane = true }, shape = RoundedCornerShape(20.dp), bg = Ux.SurfaceDeep, modifier = Modifier.fillMaxWidth().height(68.dp)) { _ ->
                    Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        DIcon(r.icon, 22.dp, Ux.Text2)
                        Text(labels[i], color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        DIcon("M9 6l6 6-6 6", 18.dp, Ux.Text3, strokeWidth = 2.5f)
                    }
                }
            }
        } else {
            val mobilePaneScroll = rememberScrollState()
            androidx.compose.runtime.LaunchedEffect(rub) { mobilePaneScroll.scrollTo(0) }
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.ultratv.tv.nativeapp.ui.mobile.IconCircle(com.ultratv.tv.nativeapp.ui.mobile.MobileIcons.Back, com.ultratv.tv.nativeapp.ui.mobile.LocalMobileStrings.current.a11yBack, Ux.Surface, Ux.Text, { showPane = false })
                    Text(labels[rub], color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(Modifier.weight(1f).verticalScroll(mobilePaneScroll).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { pane() }
            }
        }
        return
    }
    SettingsTvLayout(
        title = D.settingsTitle, rubs = Rub.entries.map { SettingsRubUi(it.icon, labels[it.ordinal], rubAbout(D, it)) },
        selected = rub, onSelect = { rub = it }, rubFocus = rubFocus, modalOpen = overlays?.hasModal == true, pane = pane,
    )
}

private fun rubLabel(D: DesignStrings, r: Rub): String = when (r) {
    Rub.MAIN -> D.tuttoSetMain; Rub.LISTS -> D.tuttoSetLists; Rub.LOOK -> D.tuttoSetLook; Rub.WATCH -> D.tuttoSetWatch
    Rub.SPORT -> D.sportNav; Rub.FAMILY -> D.tuttoSetFamily; Rub.DEVICE -> D.tuttoSetDevice; Rub.ADVANCED -> D.tuttoSetAdvanced
}

private fun rubAbout(D: DesignStrings, r: Rub): String = when (r) {
    Rub.MAIN -> D.tuttoAboutMain; Rub.LISTS -> D.tuttoAboutLists; Rub.LOOK -> D.tuttoAboutLook; Rub.WATCH -> D.tuttoAboutWatch
    Rub.SPORT -> D.tuttoAboutSport; Rub.FAMILY -> D.tuttoAboutFamily; Rub.DEVICE -> D.tuttoAboutDevice; Rub.ADVANCED -> D.tuttoAboutAdvanced
}

internal const val SETTINGS_TITLE_TAG = "settings-title"

/** Uma seção da lista da esquerda: ícone (traçado SVG) e nome. O estado de cada coisa fica no painel, não aqui. */
internal class SettingsRubUi(val icon: String, val label: String, val about: String = "")

/**
 * Disposition TV / tablette des Réglages (maquette Reglages) : colonne de gauche (fond « rail », grand titre, rubriques avec
 * résumé d'état ; la rubrique ouverte porte les couleurs de focus) et volet de droite ([pane]).
 * Sans ViewModel : le rendu de test l'alimente avec des données fictives.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun SettingsTvLayout(
    title: String,
    rubs: List<SettingsRubUi>,
    selected: Int,
    onSelect: (Int) -> Unit,
    rubFocus: List<androidx.compose.ui.focus.FocusRequester>,
    modalOpen: Boolean,
    pane: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxSize()) {
        // ← depuis le volet : le focus revient sur la rubrique OUVERTE, pas sur celle qui se trouve en face de la ligne
        // focalisée (« À propos » depuis le bas d'Affichage) — et comme la rubrique suit le focus, le volet changeait.
        // Titre FIXE en tête de colonne ; les huit rubriques tiennent à l'écran, et défilent seulement avec un texte très grand.
        Column(
            Modifier.width(440.design).fillMaxHeight().background(Ux.Rail)
                // Entrée dans l'écran (ouverture des Réglages) : les rubriques, dans toutes les langues. En arabe, l'entrée par défaut
                // de Compose part du coin haut gauche, où se trouve le volet : le focus tombait sur le premier réglage.
                .then(com.ultratv.tv.nativeapp.ui.common.screenEntryTarget())
                .focusProperties { enter = { rubFocus[selected] } }.focusGroup()
                .padding(start = 24.design, end = 24.design, top = 54.design), // même marge que le Direct (72 laissait un vide après le menu)
        ) {
            Text(title, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1, modifier = Modifier.padding(start = 18.design, bottom = 28.design).testTag(SETTINGS_TITLE_TAG))
            Column(
                // Le focus fait défiler (rubrique amenée à l'écran) ; la dernière (« À propos ») reste atteignable.
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 32.design),
                verticalArrangement = Arrangement.spacedBy(6.design),
            ) {
            rubs.forEachIndexed { i, r ->
                val sel = selected == i
                FocusSurface(
                    onClick = { onSelect(i) }, shape = RoundedCornerShape(Radius.ROW.design), bg = Ux.pickBg(sel, Color.Transparent), ringWidth = 4.design, focusedScale = 1.0f,
                    modifier = Modifier.fillMaxWidth().height(80.designT).focusRequester(rubFocus[i]).onFocusChanged { if (it.isFocused && rubFollowsFocus(modalOpen)) onSelect(i) },
                ) { f ->
                    Row(Modifier.fillMaxSize().padding(horizontal = 18.design), verticalAlignment = Alignment.CenterVertically) {
                        DIcon(r.icon, 28.design, Ux.pickInk(f, sel, Ux.Text3))
                        Spacer(Modifier.width(18.design))
                        Text(r.label, color = Ux.pickInk(f, sel, Ux.Text), fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
            }
            }
        }
        // → depuis une rubrique : le focus entre sur la PREMIÈRE ligne du volet (et le volet revient en haut), pas sur la
        // ligne en face de la rubrique (« Numéros de chaînes » depuis « Affichage », titre du volet sorti de l'écran).
        val firstSlot = remember(selected) { com.ultratv.tv.nativeapp.ui.common.FirstFocusSlot() }
        val paneScroll = rememberScrollState()
        androidx.compose.runtime.LaunchedEffect(selected) { paneScroll.scrollTo(0) }
        // Terceira coluna : só com controle. No tablet, as escolhas continuam em janela.
        val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
        val side = remember(touch) { if (touch) null else SettingsSide() }
        val paneScope = rememberCoroutineScope()
        val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
        Column(
            Modifier.weight(1.4f).fillMaxHeight()
                // Seulement à l'arrivée par la flèche horizontale depuis les rubriques : un focus RENDU au volet (fenêtre de choix
                // fermée après une validation) revenait sur la première ligne, volet remonté en haut (retour Reddit).
                .focusProperties { enter = { if (SettingsFocus.enteringFromRubrics(rtl = rtl)) { paneScope.launch { paneScroll.scrollTo(0) }; firstSlot.target() } else androidx.compose.ui.focus.FocusRequester.Default } }.focusGroup()
                .verticalScroll(paneScroll).padding(start = if (side != null) 44.design else 72.design, end = if (side != null) 44.design else 88.design, top = 54.design, bottom = 54.design),
            verticalArrangement = Arrangement.spacedBy(24.design),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(com.ultratv.tv.nativeapp.ui.common.LocalFirstFocusSlot provides firstSlot, LocalSettingsSide provides side) { pane() }
        }
        if (side != null) SettingsSidePanel(side, rubs[selected].label, rubs[selected].about, Modifier.weight(1f))
    }
}

/**
 * La rubrique suit le focus quand l'utilisateur l'y a amené (flèches), ou hors de toute touche récente quand aucune modale
 * n'est ouverte (focus initial de l'écran).
 * Un focus arrivé juste après OK / Retour est un focus « rendu » par Compose (élément focalisé disparu : choix fait dans une
 * modale, modale fermée) : il ne doit pas changer de rubrique, sinon le volet (et la modale qu'il porte) disparaît.
 */
internal fun rubFollowsFocus(modalOpen: Boolean): Boolean =
    com.ultratv.tv.nativeapp.ui.common.InputClock.recentNavKey() || (!modalOpen && !com.ultratv.tv.nativeapp.ui.common.InputClock.recentKey())

/** « scheme://hôte » seulement : jamais le chemin (qui peut contenir des identifiants). */
internal fun hostOnly(baseUrl: String): String = runCatching { java.net.URI(baseUrl).let { "${it.scheme}://${it.host}" } }.getOrDefault("")

/** Types de source pris en charge ; un type hérité inconnu reste affichable et supprimable. */
internal val SUPPORTED_KINDS = setOf("XTREAM", "M3U", "M3U_LOCAL", "STALKER", "JELLYFIN", "EMBY", "PLEX", "NAS")

private const val CUSTOM_GUIDE_KEY = "__custom__"

private fun kindName(S: com.ultratv.tv.nativeapp.i18n.WizardStrings, kind: String) = when (kind) { "XTREAM" -> S.kindXtream; "M3U" -> S.kindM3u; "M3U_LOCAL" -> S.kindM3uFile; "JELLYFIN" -> "Jellyfin"; "EMBY" -> "Emby"; "PLEX" -> "Plex"; "NAS" -> "NAS (SMB)"; else -> null }

// ───────────────────────── Sources ─────────────────────────

/** Lista e canais: as listas. Com [device], só o que é do aparelho: controle no celular e backup (mesmas janelas). */
@Composable
private fun SourcesPane(vm: SettingsViewModel, panes: SettingsPanesViewModel, onNavigate: (String) -> Unit = {}, device: Boolean = false) {
    val D = LocalDs.current
    val S = LocalStrings.current
    val providers by vm.providers.collectAsState()
    val counts by panes.counts.collectAsState()
    val paired by vm.paired.collectAsState()
    val pairingUi by vm.pairing.collectAsState()
    val workerBase by vm.workerBaseUrl.collectAsState()
    // Accueil vide › « Depuis le cloud » : ouvre directement l'appairage.
    val cloudReq by com.ultratv.tv.nativeapp.StartupNav.cloudPairRequest.collectAsState()
    androidx.compose.runtime.LaunchedEffect(cloudReq) { if (cloudReq) { com.ultratv.tv.nativeapp.StartupNav.cloudPairRequest.value = false; vm.startPairing() } }
    val webSendUi by vm.webSendUi.collectAsState()
    val phoneReceived = D.phoneReceived
    val stalkerFailed = D.stalkerFailed
    // Accueil vide › « Depuis le téléphone » : ouvre directement la fenêtre d'envoi.
    val phoneReq by com.ultratv.tv.nativeapp.StartupNav.phoneSendRequest.collectAsState()
    androidx.compose.runtime.LaunchedEffect(phoneReq) { if (phoneReq) { com.ultratv.tv.nativeapp.StartupNav.phoneSendRequest.value = false; vm.startWebSend(phoneReceived, stalkerFailed) } }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf(OpenDialog.NONE) }
    // Adresse du serveur choisi à l'étape 1 de l'assistant « Ma bibliothèque » (préremplit l'étape 2).
    var mediaPrefill by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<ProviderEntity?>(null) }
    // « Modifier › Choisir un autre fichier » d'une playlist locale : le fichier choisi est relu dans CETTE source.
    var replaceFileFor by remember { mutableStateOf<Long?>(null) }
    // Modification qui changerait de fournisseur : enregistrée seulement après confirmation.
    var pendingEdit by remember { mutableStateOf<(() -> Unit)?>(null) }
    val editSavedText = LocalDs.current.sourceEditSaved
    val C = rememberCloudStrings()
    val cloud by vm.cloud.collectAsState()
    val offer by vm.offerShare.collectAsState()
    var connWarn by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(cloud, providers) { connWarn = vm.connectionWarning() }
    var backupPwd by remember { mutableStateOf("") }
    var namingBackup by remember { mutableStateOf(false) }
    var lockedBackup by remember { mutableStateOf<String?>(null) }

    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val pwd = backupPwd; backupPwd = ""
        // Sem senha (o app foi recriado enquanto a pessoa escolhia a pasta), nada é gravado: nunca um arquivo aberto.
        if (uri != null) scope.launch(Dispatchers.IO) {
            runCatching { val text = vm.exportBackup(pwd); ctx.contentResolver.openOutputStream(uri)!!.use { it.write(text.toByteArray(Charsets.UTF_8)) } }
                .onSuccess { com.ultratv.tv.nativeapp.ui.common.Toaster.ok(S.toastBackupSaved) }.onFailure { com.ultratv.tv.nativeapp.ui.common.Toaster.err(S.toastSaveFailed) }
        }
    }
    val loadBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch(Dispatchers.IO) {
            val txt = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.toString(Charsets.UTF_8).orEmpty() }.getOrNull()
            if (txt.isNullOrBlank()) com.ultratv.tv.nativeapp.ui.common.Toaster.err(S.toastEmptyFile)
            else if (com.ultratv.tv.nativeapp.data.repo.BackupCrypto.isEncrypted(txt)) lockedBackup = txt
            else vm.restoreBackup(txt, S.toastRestoredTemplate, S.toastRestoreFailed)   // de antes da 1.4.0, sem senha
        }
    }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val (label, text) = withContext(Dispatchers.IO) {
                val display = runCatching { ctx.contentResolver.query(uri, null, null, null, null)?.use { c -> val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME); if (i >= 0 && c.moveToFirst()) c.getString(i) else uri.lastPathSegment } }.getOrNull() ?: "Local"
                display to (ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.toString(Charsets.UTF_8).orEmpty())
            }
            val target = replaceFileFor
            replaceFileFor = null
            if (target != null) vm.replaceLocalFile(target, label, text, editSavedText) else vm.addM3uLocal("", label, text)
        } else replaceFileFor = null
    }

    val disabledIds by vm.disabledSources.collectAsState()
    if (!device) {
    PaneTitle(D.tuttoSetLists, D.sourcesSubtitle)
    if (providers.isNotEmpty()) SettingsCard { PrefRow(D.tuttoConnTitle, "", hint = D.tuttoConnRowHint) { onNavigate("connection-test") } }
    // Plusieurs sources : la recherche peut les interroger toutes (sources visibles du profil), avec une pastille par résultat.
    if (providers.size > 1) {
        val PS = com.ultratv.tv.nativeapp.ui.profile.ProfileStrings(LocalDs.current.lang)
        val searchAll by vm.searchAllSources.collectAsState()
        com.ultratv.tv.nativeapp.ui.design.SettingsCard {
            SwitchPrefRow(PS.searchAllSources, searchAll, hint = PS.searchAllSourcesHint) { vm.setSearchAllSources(it) }
        }
    }
    if (providers.any { com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.isMediaKind(it.kind) || com.ultratv.tv.nativeapp.data.nas.Nas.isNasKind(it.kind) }) {
        com.ultratv.tv.nativeapp.ui.design.SettingsCard {
            PrefRow(D.mlibHubTitle, "", hint = D.mlibHubRowHint) { onNavigate(com.ultratv.tv.nativeapp.nav.Routes.LIBRARIES) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.design)) {
        providers.forEach { p ->
            FocusSurface(onClick = { selected = p; dialog = OpenDialog.SOURCE_ACTIONS }, shape = RoundedCornerShape(Radius.CARD.design), bg = Ux.SurfaceDeep, ringWidth = 0.design, focusedScale = 1.0f, modifier = Modifier.sideItem(p.name, if (p.id in disabledIds) D.sourceDisabledHint else kindName(S.wiz, p.kind), if (p.active && counts.live > 0) D.channels(counts.live) else null).fillMaxWidth().height(112.design)) { f ->
                Row(Modifier.fillMaxSize().padding(horizontal = 32.design), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(60.design).clip(RoundedCornerShape(Radius.ROW.design)).background(if (p.active) Ux.Accent else Ux.Surface2), contentAlignment = Alignment.Center) {
                        DIcon(when (p.kind) { "XTREAM", "STALKER", "JELLYFIN", "EMBY", "PLEX", "NAS" -> Icons.Monitor; "M3U_LOCAL" -> Icons.File; else -> Icons.List }, 30.design, if (p.active) Ux.OnAccent else Ux.White)
                    }
                    Spacer(Modifier.width(24.design))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.design)) {
                        Text(p.name, color = if (f) Ux.TextOnLight else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val cloudTag = when {
                            p.kind != "XTREAM" && p.kind != "M3U" && p.kind != "STALKER" -> null
                            vm.cloudIdOf(p.id) != null -> C.cloudShared(vm.sharedWith(p.id).coerceAtLeast(1))
                            paired -> C.localPrivate
                            else -> null
                        }
                        // Serveur multimédia / NAS : films et séries indexés (0 · 0 = pas encore synchronisé ou serveur injoignable).
                        val libCounts by androidx.compose.runtime.produceState<Pair<Int, Int>?>(null, p.id, p.lastVodSyncAt, p.lastSeriesSyncAt) {
                            value = if (com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.isMediaKind(p.kind) || com.ultratv.tv.nativeapp.data.nas.Nas.isNasKind(p.kind)) runCatching { vm.mediaCounts(p.id) }.getOrNull() else null
                        }
                        val meta = listOfNotNull(kindName(S.wiz, p.kind) ?: (if (p.kind == "STALKER") D.kindStalker else D.unsupportedSource), cloudTag, if (p.id in disabledIds) D.sourceDisabled else null, if (p.active) D.active else null, if (p.active && counts.live > 0) D.channels(counts.live) else null, libCounts?.let { D.mlibCounts(it.first, it.second) }).joinToString(" · ")
                        Text(meta, color = if (f) Ux.OnFocus2 else Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(D.edit, color = if (f) Ux.OnFocus2 else Ux.Text3, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1)
                }
            }
        }
        // « Ajouter une source » : carte en pointillés de la maquette.
        FocusSurface(onClick = { dialog = OpenDialog.ADD_CHOOSER }, shape = RoundedCornerShape(Radius.ROW.design), bg = Color.Transparent, ringWidth = 5.design, focusedScale = 1.0f, modifier = Modifier.sideItem(D.addSource, D.tuttoNoSourceHint).fillMaxWidth().height(96.design).border(2.design, Ux.Line, RoundedCornerShape(Radius.ROW.design))) { f ->
            Row(Modifier.fillMaxSize().padding(horizontal = 32.design), verticalAlignment = Alignment.CenterVertically) {
                DIcon("M12 5v14M5 12h14", 28.design, if (f) Ux.TextOnLight else Ux.Text2, strokeWidth = 2.5f)
                Spacer(Modifier.width(20.design))
                Text(D.addSource, color = if (f) Ux.TextOnLight else Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.CAPTION.spx, maxLines = 1)
            }
        }
    }
    // Nuvem e envio pelo celular: só com servidor (ver CloudFeatures).
    if (com.ultratv.tv.nativeapp.data.config.CloudFeatures.AVAILABLE) {
    GroupLabel(D.cloudSync)
    SettingsCard {
        if (paired) PrefRow(D.paired, D.unpair, hint = hostOnly(com.ultratv.tv.nativeapp.data.config.WorkerFallbackLogic.siteBase(workerBase))) { vm.unpair() }
        else PrefRow(D.cloudSync, "", hint = D.cloudSyncHint) { vm.startPairing() }
        if (paired) {
            val minutes = if (cloud.lastSyncAt > 0) (System.currentTimeMillis() - cloud.lastSyncAt) / 60_000 else -1L
            val status = when {
                cloud.failed -> C.syncFailed
                minutes >= 0 -> C.syncedWithCloud + " · " + C.ago(minutes) + (if (cloud.deviceCount > 0) " · " + C.devicesCount(cloud.deviceCount) else "")
                else -> C.notSynced
            }
            PrefRow(C.syncNow, "", hint = status) { vm.syncFromCloud() }
            PrefRow(C.thisDevice, cloud.selfName, hint = C.deviceNameHint) { dialog = OpenDialog.RENAME_DEVICE }
            val up by panes.state.collectAsState()
            SwitchPrefRow(C.syncDisplayPrefs, up.syncDisplayPrefs, hint = C.syncDisplayPrefsHint) { panes.setSyncDisplayPrefs(it) }
            if (cloud.devices.isNotEmpty()) PrefRow(C.accountDevices, "", hint = cloud.devices.joinToString(" · ") { com.ultratv.tv.nativeapp.data.config.CloudSyncLogic.deviceDisplayName(it) }) { }
        } else PrefRow(D.cloudSyncImport, "", hint = null) { vm.syncFromCloud() }
        PrefRow(D.workerUrlTitle, hostOnly(com.ultratv.tv.nativeapp.data.config.WorkerFallbackLogic.siteBase(workerBase)).substringAfter("://")) { dialog = OpenDialog.WORKER_URL }
        if (com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) PrefRow(com.ultratv.tv.nativeapp.ui.mobile.LocalMobileStrings.current.openDashboard, "", hint = hostOnly(com.ultratv.tv.nativeapp.data.config.WorkerFallbackLogic.siteBase(workerBase)).substringAfter("://")) { ctx.openInBrowser(com.ultratv.tv.nativeapp.data.config.WorkerFallbackLogic.siteBase(workerBase)) }
    }
    if (paired && connWarn) Text("⚠ " + C.connectionWarning, color = Ux.Err, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, modifier = Modifier.padding(horizontal = 8.design, vertical = 6.design))
    // « Tableau de bord » : adresse en clair + QR à scanner avec le téléphone (le Worker choisi par l'utilisateur, sinon celui par défaut).
    if (!com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) {
        val dashQr = com.ultratv.tv.nativeapp.data.config.WorkerFallbackLogic.dashboardQrTarget(workerBase, paired)
        val dashBody: @Composable () -> Unit = {
            com.ultratv.tv.nativeapp.ui.design.QrCode(dashQr, 132.design)
            Column(verticalArrangement = Arrangement.spacedBy(6.design)) {
                Text(if (paired) D.dashboardTitle else D.dashboardSendTitle, color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = 2)
                Text(hostOnly(com.ultratv.tv.nativeapp.data.config.WorkerFallbackLogic.siteBase(workerBase)).substringAfter("://"), color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (paired) D.dashboardScan else D.dashboardSendHint, color = Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 2)
            }
        }
        if (paired) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.CARD.design)).background(Ux.SurfaceDeep).padding(24.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.design)) { dashBody() }
        } else {
            // Sans compte : la carte est focusable ; OK lance l'envoi depuis le téléphone (même appel que « Depuis le téléphone »).
            com.ultratv.tv.nativeapp.ui.design.FocusSurface(
                onClick = { vm.startWebSend(phoneReceived, stalkerFailed) },
                shape = RoundedCornerShape(Radius.CARD.design), bg = Ux.SurfaceDeep, focusedScale = 1.0f,
                modifier = Modifier.fillMaxWidth(),
            ) { _ ->
                Row(Modifier.fillMaxWidth().padding(24.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.design)) { dashBody() }
            }
        }
    }
    }
    } else {
    // Recherche et télécommande depuis le téléphone (réseau local) : pour TV et box seulement.
    if (!com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) {
        SettingsCard {
            PrefRow(D.remoteTitle, "", hint = D.remoteHint) { dialog = OpenDialog.REMOTE }
        }
    }
    GroupLabel(D.backup)
    SettingsCard {
        // Na TV, pelo celular: o Fire OS costuma não ter o seletor de arquivos do Android.
        if (!com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) PrefRow(D.tuttoBackupRow, "", hint = D.tuttoBackupRowHint) { dialog = OpenDialog.BACKUP }
        else {
            PrefRow(D.exportBackup, "") { namingBackup = true }
            PrefRow(D.importBackup, "") { loadBackup.launchOrToast(arrayOf("application/json", "*/*"), D.filePickerUnavailable) }
        }
    }
    }

    if (namingBackup) BackupPasswordDialog(D, creating = true, onDismiss = { namingBackup = false }) { pwd ->
        namingBackup = false; backupPwd = pwd
        saveBackup.launchOrToast("tutto-backup-${System.currentTimeMillis()}.tutto", D.filePickerUnavailable)
    }
    lockedBackup?.let { txt ->
        BackupPasswordDialog(D, creating = false, onDismiss = { lockedBackup = null }) { pwd ->
            lockedBackup = null
            vm.restoreBackup(txt, S.toastRestoredTemplate, S.toastRestoreFailed, pwd, D.tuttoBackupWrong)
        }
    }
    when (dialog) {
        OpenDialog.ADD_CHOOSER -> ChoiceDialog(D.addSource, (listOf(OpenDialog.XTREAM to S.wiz.cardXtream, OpenDialog.STALKER to D.kindStalker, OpenDialog.MEDIA_FIND to D.mlibMy, OpenDialog.M3U_URL to S.wiz.cardM3uUrl, OpenDialog.NONE to S.wiz.cardM3uFile, OpenDialog.CLOUD to (if (com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) com.ultratv.tv.nativeapp.ui.mobile.LocalMobileStrings.current.fromCloud else D.cardCloud))
            // « Depuis le téléphone » : pour TV et box seulement (sur un téléphone, on est déjà sur l'appareil qui saisirait).
            + (if (!com.ultratv.tv.nativeapp.data.config.CloudFeatures.AVAILABLE || com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) emptyList() else listOf(OpenDialog.PHONE to D.cardPhone))).filter { it.first != OpenDialog.CLOUD || com.ultratv.tv.nativeapp.data.config.CloudFeatures.AVAILABLE }, null,
            onPick = { k -> if (k == OpenDialog.NONE) { dialog = OpenDialog.NONE; pickFile.launchOrToast(arrayOf("*/*"), D.filePickerUnavailable) } else { mediaPrefill = ""; dialog = k } }, onDismiss = { dialog = OpenDialog.NONE })
        OpenDialog.CLOUD -> { dialog = OpenDialog.NONE; vm.startPairing() }
        OpenDialog.BACKUP -> PhoneBackupDialog(hiltViewModel(), onClose = { dialog = OpenDialog.NONE })
        OpenDialog.REMOTE -> PhoneRemoteDialog(hiltViewModel(), onClose = { dialog = OpenDialog.NONE })
        OpenDialog.PHONE -> { dialog = OpenDialog.NONE; vm.startWebSend(phoneReceived, stalkerFailed) }
        OpenDialog.XTREAM -> XtreamDialog({ dialog = OpenDialog.NONE }) { n, u, user, pw -> vm.addAndSync(n, u, user, pw); dialog = OpenDialog.NONE }
        OpenDialog.M3U_URL -> M3uDialog({ dialog = OpenDialog.NONE }) { n, u -> vm.addM3uAndSync(n, u); dialog = OpenDialog.NONE }
        OpenDialog.STALKER -> {
            // La connexion au portail est vérifiée avant l'ajout : le dialogue reste ouvert (« Connexion au portail… ») jusqu'au verdict.
            var checking by remember { mutableStateOf(false) }
            // Télémétrie : ouverture / fermeture avec sa cause (« other » = disparu sans action de l'utilisateur).
            val closeReason = remember { arrayOf<String?>(null) }
            androidx.compose.runtime.DisposableEffect(Unit) {
                StalkerTelemetry.dialogOpened()
                onDispose { StalkerTelemetry.dialogClosed(closeReason[0] ?: "other") }
            }
            StalkerDialog(
                onDismiss = { closeReason[0] = "cancel"; dialog = OpenDialog.NONE },
                busy = checking,
                onBack = { closeReason[0] = "back"; dialog = OpenDialog.NONE },
            ) { n, u, mac, login, pw, identity ->
                checking = true
                vm.addStalkerAndSync(n, u, mac, login, pw, D.stalkerFailed, identity) { ok -> checking = false; if (ok) { closeReason[0] = "submit"; dialog = OpenDialog.NONE } }
            }
        }
        // Serveurs multimédias personnels : connexion vérifiée avant l'ajout, le dialogue reste ouvert (« Connexion au serveur… ») jusqu'au verdict.
        OpenDialog.JELLYFIN, OpenDialog.EMBY -> {
            var checking by remember { mutableStateOf(false) }
            val isEmby = dialog == OpenDialog.EMBY
            MediaServerDialog(
                title = if (isEmby) "Emby" else "Jellyfin",
                onDismiss = { dialog = OpenDialog.NONE },
                busy = checking,
                onBack = { dialog = OpenDialog.MEDIA_FIND },
                initialUrl = mediaPrefill,
            ) { n, u, user, pw, key ->
                checking = true
                vm.addMediaServerAndSync(if (isEmby) "EMBY" else "JELLYFIN", n, u, user, pw, key, D.mediaFailed) { ok -> checking = false; if (ok) dialog = OpenDialog.NONE }
            }
        }
        // Plex : code PIN affiché (plex.tv/link) ; le serveur est ajouté dès que le code est validé (choix s'il y en a plusieurs).
        OpenDialog.PLEX -> {
            val plexUi by vm.plex.collectAsState()
            val closePlex = { vm.cancelPlexLink(); dialog = OpenDialog.NONE }
            androidx.compose.runtime.LaunchedEffect(plexUi) { if (plexUi is PlexUi.Done) closePlex() }
            val choosing = plexUi as? PlexUi.Choosing
            if (choosing != null) PlexServerPickDialog(choosing.servers, onPick = { vm.choosePlexServer(it) }, onDismiss = closePlex)
            else PlexDialog(plexUi, onDismiss = closePlex, onRetry = { vm.startPlexLink() })
        }
        // Partage réseau NAS : connexion vérifiée avant l'ajout, le dialogue reste ouvert jusqu'au verdict.
        OpenDialog.NAS -> {
            var checking by remember { mutableStateOf(false) }
            NasDialog(
                onDismiss = { dialog = OpenDialog.NONE },
                busy = checking,
                onBack = { dialog = OpenDialog.MEDIA_FIND },
            ) { n, addr, user, pw ->
                checking = true
                vm.addNasAndSync(n, addr, user, pw, D.nasFailed) { ok -> checking = false; if (ok) dialog = OpenDialog.NONE }
            }
        }
        // Assistant « Ma bibliothèque », étape 1 : serveurs détectés sur le réseau local + accès manuels.
        OpenDialog.MEDIA_FIND -> {
            val disc by vm.discovery.collectAsState()
            androidx.compose.runtime.DisposableEffect(Unit) { vm.startDiscovery(); onDispose { vm.stopDiscovery() } }
            FindServerDialog(
                found = disc.found, searching = disc.searching,
                onSearch = { vm.startDiscovery() },
                onPick = { f ->
                    when (f.kind) {
                        com.ultratv.tv.nativeapp.data.discovery.MediaDiscovery.Kind.PLEX -> { vm.startPlexLink(); dialog = OpenDialog.PLEX }
                        com.ultratv.tv.nativeapp.data.discovery.MediaDiscovery.Kind.EMBY -> { mediaPrefill = f.address; dialog = OpenDialog.EMBY }
                        com.ultratv.tv.nativeapp.data.discovery.MediaDiscovery.Kind.JELLYFIN -> { mediaPrefill = f.address; dialog = OpenDialog.JELLYFIN }
                    }
                },
                onManual = { dialog = OpenDialog.MEDIA_KIND },
                onNas = { dialog = OpenDialog.NAS },
                onPlex = { vm.startPlexLink(); dialog = OpenDialog.PLEX },
                onDismiss = { dialog = OpenDialog.NONE },
            )
        }
        OpenDialog.MEDIA_KIND -> MediaKindChoice(onPick = { k -> mediaPrefill = ""; dialog = if (k == "EMBY") OpenDialog.EMBY else OpenDialog.JELLYFIN }, onDismiss = { dialog = OpenDialog.MEDIA_FIND })
        OpenDialog.WORKER_URL -> WorkerUrlDialog(workerBase, onSave = { vm.saveWorkerBase(it); dialog = OpenDialog.NONE }, onDismiss = { dialog = OpenDialog.NONE })
        OpenDialog.SOURCE_ACTIONS -> selected?.let { p ->
            val shareable = paired && (p.kind == "XTREAM" || p.kind == "M3U" || p.kind == "STALKER")
            val linked = vm.cloudIdOf(p.id) != null
            val supported = p.kind in SUPPORTED_KINDS
            val off = p.id in disabledIds
            val opts = buildList {
                // Source désactivée : seulement la réactiver, la modifier ou la supprimer (ni défaut, ni synchro, ni guide).
                if (off) { add("enable" to D.sourceEnable); if (supported && p.kind in com.ultratv.tv.nativeapp.data.repo.SourceEdit.EDITABLE_KINDS) add("edit" to D.sourceEdit) }
                else if (supported) { add("default" to D.setDefault); if (p.kind in com.ultratv.tv.nativeapp.data.repo.SourceEdit.EDITABLE_KINDS) add("edit" to D.sourceEdit); add("sync" to D.syncNow); if (!com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.isMediaKind(p.kind) && !com.ultratv.tv.nativeapp.data.nas.Nas.isNasKind(p.kind)) add("guide" to D.sourceGuide) }
                if (!off && supported && shareable && !linked) add("share" to C.shareSource)
                if (!off && supported && shareable && linked) { add("share" to C.editSharing); add("stop" to C.stopSharing) }
                if (!off && providers.size > 1) add("disable" to D.sourceDisable)
                add("delete" to D.deleteSource)
            }
            ChoiceDialog(p.name, opts, if (off) D.sourceDisabledHint else if (supported) null else D.unsupportedSourceHint,
                onPick = { k -> when (k) { "default" -> vm.setDefault(p.id); "sync" -> vm.resync(p.id); "delete" -> vm.delete(p.id); "stop" -> vm.stopSharing(p.id); "disable" -> vm.setSourceDisabled(p.id, true, D.sourceDisableLast); "enable" -> vm.setSourceDisabled(p.id, false, D.sourceDisableLast) }; dialog = when (k) { "share" -> OpenDialog.SHARE; "guide" -> OpenDialog.SOURCE_GUIDE; "edit" -> OpenDialog.EDIT_SOURCE; else -> OpenDialog.NONE } }, onDismiss = { dialog = OpenDialog.NONE })
        }
        // « Modifier » : formulaire d'ajout rouvert et prérempli ; la MÊME source est mise à jour (identifiant local gardé),
        // puis synchronisée. Autre fournisseur : confirmation « Remplacer le catalogue ? » avant d'enregistrer.
        OpenDialog.EDIT_SOURCE -> selected?.let { p ->
            val initial = remember(p.id) { vm.editPrefill(p) }
            var checking by remember { mutableStateOf(false) }
            val texts = SettingsViewModel.EditTexts(D.sourceEditSaved, D.sourceEditFailed, D.sourceEditExists)
            val close = { dialog = OpenDialog.NONE }
            fun go(block: suspend com.ultratv.tv.nativeapp.data.repo.ProviderRepository.() -> com.ultratv.tv.nativeapp.data.repo.ProviderRepository.EditResult) {
                checking = true
                vm.applyEdit(texts, { ok -> checking = false; if (ok) close() }, block)
            }
            fun submit(url: String, user: String, run: () -> Unit) { if (vm.editReplacesCatalog(p, url, user)) pendingEdit = run else run() }
            when (p.kind) {
                "XTREAM" -> XtreamDialog(close, initial, checking) { n, u, user, pw -> submit(u, user) { go { editXtream(p.id, n, u, user, pw) } } }
                "M3U" -> M3uDialog(close, initial, checking) { n, u -> submit(u, "") { go { editM3u(p.id, n, u) } } }
                "M3U_LOCAL" -> M3uLocalEditDialog(initial, close, onPickFile = { replaceFileFor = p.id; close(); pickFile.launchOrToast(arrayOf("*/*"), D.filePickerUnavailable) }) { n -> go { editM3uLocal(p.id, n) } }
                "STALKER" -> StalkerDialog(close, busy = checking, initial = initial) { n, u, mac, login, pw, identity -> submit(u, mac) { go { editStalker(p.id, n, u, mac, login, pw, identity) } } }
                "JELLYFIN", "EMBY" -> MediaServerDialog(if (p.kind == "EMBY") "Emby" else "Jellyfin", close, busy = checking, initial = initial) { n, u, user, pw, key ->
                    submit(u, p.username) { go { editMediaServer(p.id, n, u, user, pw, key) } }
                }
                "NAS" -> NasDialog(close, busy = checking, initial = initial) { n, addr, user, pw -> submit(addr, user) { go { editNas(p.id, n, addr, user, pw) } } }
                else -> Unit
            }
            pendingEdit?.let { run -> ReplaceCatalogDialog(onConfirm = { pendingEdit = null; run() }, onDismiss = { pendingEdit = null }) }
        }
        // « Guide de cette source » : adresse XMLTV propre à la source (remplace ou complète celui du fournisseur), vérifiée avant l'enregistrement.
        OpenDialog.SOURCE_GUIDE -> selected?.let { p ->
            val cur = vm.customGuide(p.id)
            GuideAddressDialog(
                initialUrl = cur?.url.orEmpty(), perSource = true, initialMode = cur?.mode ?: com.ultratv.tv.nativeapp.data.xmltv.GuideMode.COMPLETE,
                onVerify = { vm.verifyGuide(it) },
                onSave = { url, mode -> vm.setCustomGuide(p.id, url, mode); com.ultratv.tv.nativeapp.ui.common.Toaster.ok(if (url.isBlank()) D.guideRemoved else D.guideSaved); dialog = OpenDialog.NONE },
                onDismiss = { dialog = OpenDialog.NONE },
            )
        }
        OpenDialog.SHARE -> selected?.let { p ->
            ShareDevicesDialog(cloud.devices, cloud.selfId, vm.assignOf(p.id), onConfirm = { sel -> vm.share(p.id, sel); dialog = OpenDialog.NONE }, onDismiss = { dialog = OpenDialog.NONE })
        }
        OpenDialog.RENAME_DEVICE -> RenameDeviceDialog(cloud.selfName, onSave = { vm.renameThisDevice(it); dialog = OpenDialog.NONE }, onDismiss = { dialog = OpenDialog.NONE })
        else -> Unit
    }
    // Étape 3 de l'assistant « Ma bibliothèque » : choix des bibliothèques avant la première synchro.
    val pendingLibs by vm.pendingLibraries.collectAsState()
    pendingLibs?.let { pl -> LibraryPickDialog(pl.libraries, onConfirm = { vm.confirmLibraries(it) }, onDismiss = { vm.skipLibraries() }) }
    // Après l'ajout d'une source sur un appareil appairé : proposition (jamais d'envoi automatique).
    offer?.let { id ->
        OfferShareDialog(onShare = { vm.dismissOffer(); scope.launch { selected = vm.providerById(id) }; dialog = OpenDialog.SHARE }, onLater = { vm.dismissOffer() })
    }
    // Sources retirées du cloud pour cet appareil, avec des favoris ou enregistrements : confirmation.
    if (cloud.pending.isNotEmpty()) RemovalDialog(cloud.pending, onRemove = { vm.confirmRemovals(it) }, onKeep = { vm.keepLocal(it) })
    // Accueil vide (tactile) : « Depuis le cloud » ouvre directement l'appairage.
    val wantPairing by com.ultratv.tv.nativeapp.StartupNav.startPairing.collectAsState()
    androidx.compose.runtime.LaunchedEffect(wantPairing) { if (wantPairing) { com.ultratv.tv.nativeapp.StartupNav.startPairing.value = false; vm.startPairing() } }
    CloudPairingDialog(pairingUi, onCancel = { vm.cancelPairing() }, onRetry = { vm.startPairing() })
    PhoneSendDialog(webSendUi, onCancel = { vm.cancelWebSend() }, onRetry = { vm.startWebSend(phoneReceived, stalkerFailed) })
}


@Composable
private fun ContentSyncRows(vm: SettingsViewModel, panes: SettingsPanesViewModel) {
    val D = LocalDs.current
    val p by panes.state.collectAsState()
    val counts by panes.counts.collectAsState()
    var purgeFor by remember { mutableStateOf<String?>(null) }
    var customOpen by remember { mutableStateOf(false) }
    val webSendUi by vm.webSendUi.collectAsState()
    val phoneReceived = D.phoneReceived
    val stalkerFailed = D.stalkerFailed
    val guideSaved = D.guideSaved
    val isCustom = p.extraEpg.isNotBlank() && com.ultratv.tv.nativeapp.data.xmltv.ExtraEpg.labelOf(p.extraEpg) == null
    val extraLabel = com.ultratv.tv.nativeapp.data.xmltv.ExtraEpg.labelOf(p.extraEpg)
        ?: if (isCustom) D.guideCustomLabel(com.ultratv.tv.nativeapp.data.xmltv.GuideAddress.hostOf(p.extraEpg).ifBlank { "…" }) else D.extraGuideOff
    GroupLabel(D.contentToSync)
    SettingsCard {
        val ttl = com.ultratv.tv.nativeapp.data.sync.SyncPolicy.ttl(p.syncIntervalHours)
        val live = "${D.channels(counts.live)} · ${D.everyHours((ttl.liveMs / 3_600_000L).toInt())}"
        ContentRow(Icons.Live, D.liveTv, live, p.syncLive) { if (!it) purgeFor = "live" else panes.setPart("live", true, false) }
        ContentRow(Icons.Guide, D.stepGuide, D.guideWindow(2, 24) + " · " + D.everyNight, p.syncEpg) { panes.setPart("epg", it, false) }
        if (p.syncEpg) ChoicePrefRow(
            D.extraGuide, extraLabel, listOf("" to D.extraGuideOff) + com.ultratv.tv.nativeapp.data.xmltv.ExtraEpg.OPTIONS + (CUSTOM_GUIDE_KEY to D.guideCustomOption),
            if (isCustom) CUSTOM_GUIDE_KEY else p.extraEpg, hint = D.extraGuideHint,
        ) { if (it == CUSTOM_GUIDE_KEY) customOpen = true else panes.setExtraEpg(it) }
        ContentRow(Icons.Movies, D.stepMovies, D.moviesOf(counts.movies) + " · " + D.everyDay, p.syncVod) { if (!it) purgeFor = "vod" else panes.setPart("vod", true, false) }
        ContentRow(Icons.Series, D.stepSeries, D.seriesOf(counts.series) + " · " + D.everyDay, p.syncSeries) { if (!it) purgeFor = "series" else panes.setPart("series", true, false) }
        SwitchPrefRow(D.wifiOnly, p.syncUnmeteredOnly) { panes.setUnmetered(it) }
    }
    // Adresse personnalisée : saisie à la télécommande ou envoyée depuis le téléphone, vérifiée avant l'enregistrement.
    if (customOpen) GuideAddressDialog(
        initialUrl = if (isCustom) p.extraEpg else "", perSource = false,
        onVerify = { panes.verifyGuide(it) },
        onSave = { url, _ -> panes.setExtraEpg(url); com.ultratv.tv.nativeapp.ui.common.Toaster.ok(guideSaved); customOpen = false },
        onDismiss = { customOpen = false },
        onPhone = if (!com.ultratv.tv.nativeapp.data.config.CloudFeatures.AVAILABLE || com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) null else ({ customOpen = false; vm.startWebSend(phoneReceived, stalkerFailed) { c -> D.guideCheckMessage(c) ?: guideSaved } }),
    )
    PhoneSendDialog(webSendUi, onCancel = { vm.cancelWebSend() }, onRetry = { vm.startWebSend(phoneReceived, stalkerFailed) { c -> D.guideCheckMessage(c) ?: guideSaved } })
    purgeFor?.let { part ->
        ChoiceDialog(D.purgeTitle, listOf(false to D.keepData, true to D.purgeData), null, onPick = { purge -> panes.setPart(part, false, purge); purgeFor = null }, onDismiss = { purgeFor = null })
    }
}

@Composable
private fun ContentRow(icon: String, label: String, meta: String, on: Boolean, onChange: (Boolean) -> Unit) {
    FocusSurface(onClick = { onChange(!on) }, shape = settingsRowShape(), bg = Ux.SurfaceDeep, ringWidth = settingsRowRing(), focusedScale = 1.0f, modifier = Modifier.sideItem(label, meta, if (on) LocalDs.current.on else LocalDs.current.offState, switch = true).fillMaxWidth().height(84.designT)) { f ->
        Row(Modifier.fillMaxSize().padding(horizontal = 28.design), verticalAlignment = Alignment.CenterVertically) {
            DIcon(icon, 28.design, if (f) Ux.TextOnLight else Ux.Text)
            Spacer(Modifier.width(20.design))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.design)) {
                Text(label, color = if (f) Ux.TextOnLight else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1)
                Text(meta, color = if (f) Ux.OnFocus2 else Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Switch(on, inverted = f)
        }
    }
}

/** « il y a 5 min » / « il y a 3 h » : langue de l'appli, chiffres latins (jamais la locale par défaut). */
internal fun agoText(D: DesignStrings, ms: Long): String {
    val m = ms / 60_000
    return when { m < 1 -> D.minutesShort.format(D.locale, 1); m < 60 -> D.minutesShort.format(D.locale, m.toInt()); else -> D.hoursShort.format(D.locale, (m / 60).toInt()) }
}

/** « 12 actives · 3 désactivées » : langue de l'appli, chiffres latins. */
internal fun activeDisabledText(D: DesignStrings, enabled: Int, disabled: Int): String = D.activeDisabled.format(D.locale, enabled, disabled)

private fun nextText(mode: String, hour: Int, intervalH: Int, last: Long): String = when (mode) {
    "scheduled" -> com.ultratv.tv.nativeapp.ui.common.EpgClock.hourLabel(hour)
    "manual" -> "—"
    else -> com.ultratv.tv.nativeapp.ui.common.EpgClock.wall(last + (if (intervalH > 0) intervalH else 6) * 3_600_000L)
}

// ───────────────────────── Principais ─────────────────────────

/**
 * Uma tarefa de Principais, dita como a pessoa diria. [text] e [options] vão para o painel da direita ; sem painel (celular), OK faz
 * [onClick]. Com uma ação só, OK já a faz, sem passar pelo painel.
 */
internal class MainTask(
    val icon: String, val label: String, val hint: String, val value: String, val text: String = hint,
    val options: List<SideOption> = emptyList(), val preview: (@Composable (Int) -> Unit)? = null, val onClick: () -> Unit,
)

/** As tarefas mais comuns da casa, sem precisar saber em que seção cada opção mora. */
@Composable
private fun MainPane(vm: SettingsViewModel, panes: SettingsPanesViewModel, app: AppViewModel, onNavigate: (String) -> Unit, go: (Rub) -> Unit) {
    val D = LocalDs.current
    val p by panes.state.collectAsState()
    var choice by remember { mutableStateOf("") }
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val providers by vm.providers.collectAsState()
    val provider by panes.provider.collectAsState()
    val totals by panes.categoryTotals.collectAsState()
    val homeCode by panes.prefs.homeCode.collectAsState("")
    val pinSet by hiltViewModel<com.ultratv.tv.nativeapp.ui.parental.ParentalViewModel>().pinSet.collectAsState()
    val teams: com.ultratv.tv.nativeapp.ui.sport.MyTeamViewModel = hiltViewModel()
    val team by teams.team.collectAsState()
    val scope = rememberCoroutineScope()
    val layout = remember(p.homeOrder, p.homeHidden) { com.ultratv.tv.nativeapp.ui.home.HomeLayout.parse(p.homeOrder, p.homeHidden) }
    val last = lastSync(provider)
    val update = { panes.syncNow(); com.ultratv.tv.nativeapp.ui.common.Toaster.show(D.tuttoUpdating) }
    val hidden = { panes.newMaskedSeen(); onNavigate("categories") }
    fun one(label: String, icon: String, act: () -> Unit) = listOf(SideOption(label, icon = icon, onPick = act))
    val tasks = buildList {
        fun task(icon: String, label: String, hint: String, value: String, action: String, text: String = hint, act: () -> Unit) {
            add(MainTask(icon, label, hint, value, text, one(action, icon, act), onClick = act))
        }
        if (providers.isEmpty()) task(Icons.Monitor, D.addSource, D.tuttoTaskAddHint, "", D.tuttoPickLists) { go(Rub.LISTS) }
        else {
            task(TaskIcons.WIFI, D.tuttoTaskSlow, D.tuttoTaskSlowHint, D.tuttoTaskSlowDo, D.tuttoPickTest, D.tuttoPickTestText) { onNavigate("connection-test") }
            add(MainTask(
                TaskIcons.SYNC, D.tuttoTaskMissing, D.tuttoTaskMissingHint, if (last <= 0L) D.neverSynced else D.setAgo(agoText(D, System.currentTimeMillis() - last)), D.tuttoPickMissingText,
                listOf(SideOption(D.tuttoUpdateNow, icon = TaskIcons.SYNC, onPick = update), SideOption(D.tuttoPickHidden, icon = Icons.List, end = "${totals.disabled}", onPick = hidden)),
            ) { choice = "missing" })
        }
        add(MainTask(
            TaskIcons.LETTER, D.tuttoTaskLetter, D.tuttoTaskLetterHint, D.textSizeName(TextSize.parse(p.textSize)),
            options = TextSize.entries.map { s -> SideOption(D.textSizeName(s), s == TextSize.parse(p.textSize)) { app.setTextSize(s.key) } },
            preview = { i -> TextSize.entries.getOrNull(i)?.let { TextSizePreview(it.scale) } },
        ) { choice = "text" })
        task(Icons.Home, D.tuttoTaskHome, D.tuttoTaskHomeHint, D.homeRowsSummary(layout.order.count { layout.isVisible(it) }, layout.order.size), D.tuttoPickRows) { choice = "home" }
        if (p.sportSection) task(Rub.SPORT.icon, D.tuttoMyTeam, D.tuttoTaskTeamHint, team?.name ?: D.tuttoTaskPick, D.tuttoPickTeam) { choice = "team" }
        else task(Rub.SPORT.icon, D.tuttoMyTeam, D.tuttoTaskTeamHint, D.offState, D.tuttoPickSportOn) { go(Rub.SPORT) }
        if (com.ultratv.tv.nativeapp.data.tmdb.TmdbGateway.site != null)
            task(TaskIcons.SUBS, D.tuttoTaskSubs, D.tuttoTaskSubsHint, if (homeCode.isBlank()) D.tuttoTaskSubsOff else D.tuttoTaskSubsOn, if (homeCode.isBlank()) D.tuttoPickCode else D.tuttoPickCodeAgain) { choice = "code" }
        task(TaskIcons.LOCK, D.tuttoTaskKids, D.tuttoTaskKidsHint, if (pinSet) D.tuttoTaskPinOn else D.tuttoTaskPinOff, D.tuttoPickKids) { go(Rub.FAMILY) }
        task(Rub.DEVICE.icon, D.tuttoTaskMove, D.tuttoTaskMoveHint, "", D.tuttoPickBackup) { if (touch) go(Rub.DEVICE) else choice = "backup" }
    }
    PaneTitle(D.tuttoSetMain)
    MainTaskCard(tasks)
    when (choice) {
        "missing" -> ChoiceDialog(
            D.tuttoTaskMissing, listOf("sync" to D.tuttoUpdateNow, "cats" to D.tuttoTaskHidden(totals.disabled)), null,
            { choice = ""; if (it == "sync") update() else hidden() }, { choice = "" },
        )
        "text" -> ChoiceDialog(D.textSizeLabel, TextSize.entries.map { it to D.textSizeName(it) }, TextSize.parse(p.textSize), { app.setTextSize(it.key); choice = "" }, { choice = "" })
        "home" -> HomeRowsDialog(com.ultratv.tv.nativeapp.ui.home.HomeLayout.parse(p.homeOrder, p.homeHidden), onSave = { app.setHomeLayout(it) }, onDismiss = { choice = "" })
        "team" -> {
            val ui by teams.ui.collectAsState()
            com.ultratv.tv.nativeapp.ui.sport.MyTeamPicker(D, ui, team, onLeague = teams::openLeague, onTeam = { teams.choose(it); choice = "" }, onClose = { choice = "" })
        }
        "code" -> HomeCodeDialog(D, onDismiss = { choice = "" }) { c -> choice = ""; scope.launch { panes.prefs.setHomeCode(c) } }
        "backup" -> PhoneBackupDialog(hiltViewModel(), onClose = { choice = "" })
    }
}

/** Traçados só de Principais. */
private object TaskIcons {
    const val WIFI = "M2 9a16 16 0 0 1 20 0M5 13a11 11 0 0 1 14 0M9 17a5 5 0 0 1 6 0M12 21h.01"
    const val SYNC = "M20 12a8 8 0 1 1-2.3-5.7M20 4v5h-5"
    const val LETTER = "M3 19l5-13 5 13M4.800 14.500h6.400M15 19l3-8 3 8M16 16.500h4"
    const val SUBS = "M3 5h18v14H3zM7 15h4M13 15h4M7 11h10"
    const val LOCK = "M6 10V8a6 6 0 0 1 12 0v2M5 10h14v11H5z"
}

/** Sem ViewModel: o teste de imagem a alimenta com dados inventados. */
@Composable
internal fun MainTaskCard(tasks: List<MainTask>) = SettingsCard {
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val side = LocalSettingsSide.current != null
    val D = LocalDs.current
    tasks.forEach { task -> key(task.label) {
        val link = rememberSideLink { SideItem(task.label, task.text, null, task.options.singleOrNull()?.label ?: D.tuttoSideOpen, task.options, task.preview) }
        FocusSurface(
            onClick = { if (task.options.size < 2 || !link.enter()) task.onClick() }, shape = settingsRowShape(), bg = Ux.pickBg(link.open, Ux.SurfaceDeep), ringWidth = settingsRowRing(), focusedScale = 1.0f,
            modifier = link.modifier.fillMaxWidth().then(if (touch) Modifier.heightIn(min = 96.designT) else Modifier.height(96.designT)),
        ) { f ->
            Row((if (touch) Modifier.fillMaxWidth().padding(vertical = 14.design) else Modifier.fillMaxSize()).padding(horizontal = 32.design), verticalAlignment = Alignment.CenterVertically) {
                DIcon(task.icon, 32.design, Ux.pickInk(f, link.open, Ux.AccentInk))
                Spacer(Modifier.width(24.design))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.design)) {
                    Text(task.label, color = Ux.pickInk(f, link.open, Ux.Text), fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx, maxLines = if (touch) 2 else 1, overflow = TextOverflow.Ellipsis)
                    if (!side) Text(task.hint, color = if (f) Ux.OnFocus2 else Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = if (touch) 3 else 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(16.design))
                Text(task.value, color = Ux.pickInk(f, link.open, Ux.Text2), fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.CAPTION.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(12.design))
                DIcon("M9 6l6 6-6 6", 20.design, if (f) Ux.OnFocus2 else Ux.Text3, strokeWidth = 2.5f)
            }
        }
    } }
}

// ───────────────────────── Lista e canais ─────────────────────────

private fun lastSync(p: ProviderEntity?): Long = p?.let { maxOf(it.lastLiveSyncAt, it.lastVodSyncAt, it.lastSeriesSyncAt, it.lastEpgSyncAt) } ?: 0L

@Composable
private fun UpdateRows(panes: SettingsPanesViewModel) {
    val D = LocalDs.current
    val p by panes.state.collectAsState()
    val provider by panes.provider.collectAsState()
    val last = lastSync(provider)
    val status = if (last <= 0L) D.neverSynced else D.lastUpdate.format(agoText(D, System.currentTimeMillis() - last), nextText(p.syncMode, p.syncHour, p.syncIntervalHours, last))
    val modes = listOf("auto" to D.modeAuto, "launch" to D.modeLaunch, "scheduled" to D.modeScheduled, "manual" to D.modeManual)
    GroupLabel(D.tuttoUpdateGroup)
    SettingsCard {
        PrefRow(D.tuttoUpdateNow, "", hint = status) { panes.syncNow(); com.ultratv.tv.nativeapp.ui.common.Toaster.show(D.tuttoUpdating) }
        ChoicePrefRow(D.whenToUpdate, modes.firstOrNull { it.first == p.syncMode }?.second ?: D.modeAuto, modes, p.syncMode, hint = D.tuttoHintWhen) { panes.setMode(it) }
        if (p.syncMode == "scheduled") ChoicePrefRow(D.tuttoUpdateHour, com.ultratv.tv.nativeapp.ui.common.EpgClock.hourLabel(p.syncHour), List(24) { it to com.ultratv.tv.nativeapp.ui.common.EpgClock.hourLabel(it) }, p.syncHour) { panes.setHour(it) }
    }
}

@Composable
private fun ChannelRows(panes: SettingsPanesViewModel, app: AppViewModel, onNavigate: (String) -> Unit) {
    val D = LocalDs.current
    val p by panes.state.collectAsState()
    var choice by remember { mutableStateOf("") }
    val totals by panes.categoryTotals.collectAsState()
    val newMasked by panes.newMaskedCount.collectAsState()
    val counts by panes.langCounts.collectAsState()
    val selected = p.languages.split(',').filter { it.isNotBlank() }
    GroupLabel(D.tuttoTabChannels)
    SettingsCard {
        // Categorias que chegaram desligadas na última atualização: a linha some depois de aberta.
        if (newMasked > 0) PrefRow(D.newMaskedCategories(newMasked), "", hint = D.newMaskedCategoriesHint) { panes.newMaskedSeen(); onNavigate("categories") }
        PrefRow(D.manageCategories, activeDisabledText(D, totals.enabled, totals.disabled), hint = D.tuttoHintCats) { panes.newMaskedSeen(); onNavigate("categories") }
        PrefRow(D.contentLanguages, if (selected.isEmpty()) D.allLanguages else selected.joinToString(" · ") { it.uppercase() }, hint = D.langHiddenNotLoaded) { choice = "langs" }
        SwitchPrefRow(D.channelNumbers, p.showChannelNumbers) { app.setShowChannelNumbers(it) }
        ChoicePrefRow(D.channelNumberingLabel, D.channelNumberingName(com.ultratv.tv.nativeapp.data.repo.ChannelNumberMode.parse(p.channelNumbering)), com.ultratv.tv.nativeapp.data.repo.ChannelNumberMode.entries.map { it to D.channelNumberingName(it) }, com.ultratv.tv.nativeapp.data.repo.ChannelNumberMode.parse(p.channelNumbering), hint = D.tuttoHintNum) { app.setChannelNumbering(it.key) }
        ChoicePrefRow(D.channelSortLabel, D.channelSortName(com.ultratv.tv.nativeapp.data.repo.ChannelSort.parse(p.channelSort)), com.ultratv.tv.nativeapp.data.repo.ChannelSort.entries.map { it to D.channelSortName(it) }, com.ultratv.tv.nativeapp.data.repo.ChannelSort.parse(p.channelSort), hint = D.tuttoHintSort) { app.setChannelSort(it.key) }
        SwitchPrefRow(D.channelLogos, p.showChannelLogos) { app.setShowChannelLogos(it) }
    }
    when (choice) {
        "langs" -> LanguagePickerDialog(counts.filter { it.lang.isNotEmpty() && it.lang != "MULTI" }.sortedByDescending { it.n }.map { it.lang to it.n }, selected.toSet(), { panes.setLanguages(it.sorted().joinToString(",")) }, { choice = "" })
    }
}

// ───────────────────────── Aparência ─────────────────────────

@Composable
private fun LookPane(panes: SettingsPanesViewModel, app: AppViewModel, onNavigate: (String) -> Unit) {
    val D = LocalDs.current
    val p by panes.state.collectAsState()
    var choice by remember { mutableStateOf("") }
    PaneTitle(D.tuttoSetLook)
    SettingsCard {
        ChoicePrefRow(D.theme, themeLabel(D, p.theme), AppTheme.entries.map { it to themeLabel(D, it) }, p.theme, preview = { ThemePreview(it) }, hint = D.tuttoHintTheme) { app.setTheme(it) }
        ChoicePrefRow(D.accentColor, D.accentName(AccentChoice.parse(p.accent)), AccentChoice.entries.map { it to D.accentName(it) }, AccentChoice.parse(p.accent), color = { if (it == AccentChoice.DEFAULT) Ux.palette.accent else Color(it.argb) }, dialog = { pick, close -> AccentDialog(AccentChoice.parse(p.accent), pick, close) }, preview = { AccentPreview(it) }, hint = D.tuttoHintAccent) { app.setAccent(it.key) }
        ChoicePrefRow(D.textSizeLabel, D.textSizeName(TextSize.parse(p.textSize)), TextSize.entries.map { it to D.textSizeName(it) }, TextSize.parse(p.textSize), preview = { TextSizePreview(it.scale) }, hint = D.tuttoHintText) { app.setTextSize(it.key) }
        ChoicePrefRow(D.uiSizeLabel, D.uiSizeName(com.ultratv.tv.nativeapp.ui.design.UiSize.parse(p.uiSize)), com.ultratv.tv.nativeapp.ui.design.UiSize.entries.map { it to D.uiSizeName(it) }, com.ultratv.tv.nativeapp.ui.design.UiSize.parse(p.uiSize), preview = { UiSizePreview(it.scale(true) / Ux.uiSize.scale(true)) }, hint = D.tuttoHintUi) { app.setUiSize(it.key) }
        val layout = remember(p.homeOrder, p.homeHidden) { com.ultratv.tv.nativeapp.ui.home.HomeLayout.parse(p.homeOrder, p.homeHidden) }
        PrefRow(D.homeRows, D.homeRowsSummary(layout.order.count { layout.isVisible(it) }, layout.order.size), hint = D.tuttoHintRows) { choice = "home" }
        ChoicePrefRow(D.animations, D.animationName(com.ultratv.tv.nativeapp.ui.design.AnimationLevel.parse(p.animations)), com.ultratv.tv.nativeapp.ui.design.AnimationLevel.entries.map { it to D.animationName(it) }, com.ultratv.tv.nativeapp.ui.design.AnimationLevel.parse(p.animations), hint = D.tuttoHintAnim) { app.setAnimations(it.key) }
        if (!com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current)
            PrefRow(D.saverTitle, if (p.saverOn) D.saverMinutes(p.saverMinutes) else D.offState, hint = D.saverHint) { onNavigate(SettingsPage.SAVER.route) }
        if (com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) {
            val tabs = com.ultratv.tv.nativeapp.ui.mobile.bottomTabRoutes(p.bottomTabs, p.sportSection)
            PrefRow(D.shortcutsTitle, tabs.map { com.ultratv.tv.nativeapp.ui.mobile.bottomTabLabel(it) }.joinToString(" · ")) { choice = "shortcuts" }
        }
        if (com.ultratv.tv.nativeapp.ui.simple.simpleModeAvailable(com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current)) com.ultratv.tv.nativeapp.ui.simple.SimpleModeRow(p.simpleMode, onChange = { app.setSimpleMode(it) })
        if (!com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current)
            ChoicePrefRow(D.screenEdgesLabel, D.screenEdgesName(com.ultratv.tv.nativeapp.ui.design.ScreenEdges.parse(p.screenEdges)), com.ultratv.tv.nativeapp.ui.design.ScreenEdges.entries.map { it to D.screenEdgesName(it) }, com.ultratv.tv.nativeapp.ui.design.ScreenEdges.parse(p.screenEdges), hint = D.screenEdgesHint, preview = { EdgesPreview(it) }) { app.setScreenEdges(it.key) }
    }
    when (choice) {
        "home" -> HomeRowsDialog(com.ultratv.tv.nativeapp.ui.home.HomeLayout.parse(p.homeOrder, p.homeHidden), onSave = { app.setHomeLayout(it) }, onDismiss = { choice = "" })
        "shortcuts" -> ShortcutsDialog(
            com.ultratv.tv.nativeapp.ui.mobile.bottomTabRoutes(p.bottomTabs, p.sportSection), p.sportSection,
            onSave = { app.setBottomTabs(it) }, onDismiss = { choice = "" },
        )
    }
}

// ───────────────────────── Assistir ─────────────────────────

@Composable
private fun WatchPane(panes: SettingsPanesViewModel, app: AppViewModel) {
    val D = LocalDs.current
    val p by panes.state.collectAsState()
    var choice by remember { mutableStateOf("") }
    val homeCode by panes.prefs.homeCode.collectAsState("")
    val scope = rememberCoroutineScope()
    PaneTitle(D.tuttoSetWatch)
    SettingsCard {
        SwitchPrefRow(D.autoNext, p.autoPlayNextEpisode, hint = D.tuttoHintNext) { app.setAutoPlayNext(it) }
        if (p.autoPlayNextEpisode && !com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) SwitchPrefRow(D.tuttoStillSetting, p.askStillWatching, hint = D.tuttoStillSettingHint) { app.setAskStillWatching(it) }
        SwitchPrefRow(D.resumePlayback, p.resumePlayback, hint = D.tuttoHintResume) { app.setResumePlayback(it) }
        if (com.ultratv.tv.nativeapp.data.tmdb.TmdbGateway.site != null) PrefRow(D.tuttoCode, if (homeCode.isBlank()) D.none else D.tuttoCodeSaved, hint = D.tuttoCodeHint) { choice = "code" }
        if (!com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) SwitchPrefRow(D.zapVertical, p.zapVertical, hint = D.tuttoZapVerticalHint) { app.setZapVertical(it) }
        if (!com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) com.ultratv.tv.nativeapp.ui.live.LivePreviewSettingsRows()
    }
    com.ultratv.tv.nativeapp.ui.downloads.DownloadSettingsSection()   // Téléchargements hors ligne (Wi-Fi seulement, emplacement)
    com.ultratv.tv.nativeapp.ui.recordings.RecordingSettingsSection()   // Emplacement des enregistrements (interne, USB, NAS)
    // Service de suivi (Trakt / Simkl / aucun), puis ses réglages (compte lié seulement) : marquer vu à la fin, listes à l'accueil.
    com.ultratv.tv.nativeapp.ui.trakt.TrackingServiceSection()
    com.ultratv.tv.nativeapp.ui.trakt.TraktSettingsSection()
    if (choice == "code") HomeCodeDialog(D, onDismiss = { choice = "" }) { c -> choice = ""; scope.launch { panes.prefs.setHomeCode(c) } }
}

// ───────────────────────── Esportes ─────────────────────────

@Composable
private fun SportPane(panes: SettingsPanesViewModel, app: AppViewModel) {
    val D = LocalDs.current
    val p by panes.state.collectAsState()
    val teams: com.ultratv.tv.nativeapp.ui.sport.MyTeamViewModel = hiltViewModel()
    val team by teams.team.collectAsState()
    var picking by remember { mutableStateOf(false) }
    PaneTitle(D.sportNav)
    SettingsCard {
        SwitchPrefRow(D.sportSectionLabel, p.sportSection, hint = D.sportSectionHint) { app.setSportSection(it) }
        if (p.sportSection) {
            PrefRow(D.tuttoMyTeam, team?.name ?: D.none, hint = D.tuttoMyTeamSub) { picking = true }
            SwitchPrefRow(D.tuttoAlertGoalSetting, p.alertTeamGoal, hint = D.tuttoAlertGoalHint) { app.setAlertTeamGoal(it) }
            SwitchPrefRow(D.tuttoAlertSoonSetting, p.alertTeamSoon, hint = D.tuttoAlertSoonHint) { app.setAlertTeamSoon(it) }
        }
    }
    if (picking) {
        val ui by teams.ui.collectAsState()
        com.ultratv.tv.nativeapp.ui.sport.MyTeamPicker(D, ui, team, onLeague = teams::openLeague, onTeam = { teams.choose(it); picking = false }, onClose = { picking = false })
    }
}

// ───────────────────────── Aparelho e backup ─────────────────────────

@Composable
private fun DevicePane(vm: SettingsViewModel, panes: SettingsPanesViewModel, app: AppViewModel, onNavigate: (String) -> Unit) {
    val D = LocalDs.current
    val p by panes.state.collectAsState()
    var choice by remember { mutableStateOf("") }
    PaneTitle(D.tuttoSetDevice)
    SettingsCard {
        val start = com.ultratv.tv.nativeapp.nav.StartScreen.parse(p.startScreen, p.autoPlayLastOnLaunch)
        ChoicePrefRow(D.openOn, D.startScreenName(start), com.ultratv.tv.nativeapp.nav.StartScreen.entries.map { it to D.startScreenName(it) }, com.ultratv.tv.nativeapp.nav.StartScreen.parse(p.startScreen, p.autoPlayLastOnLaunch), hint = D.startScreenHint) { app.setStartScreen(it.key) }
        SwitchPrefRow(D.launchAtBoot, p.launchAtBoot, hint = D.tuttoHintBoot) { app.setLaunchAtBoot(it) }
        ChoicePrefRow(D.appLanguage, D.langName(AppLang.fromCode(p.language)), AppLang.entries.map { it.code to D.langName(it) }, p.language) { app.setLanguage(it) }
        if (!com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) {
            val tvch = remember(p.tvHomeChannels) { com.ultratv.tv.nativeapp.data.tv.TvChannelsChoice.parse(p.tvHomeChannels) }
            PrefRow(D.tvChannelsLabel, D.tvChannelsCount(tvch.count(p.sportSection)), hint = D.tvChannelsHint) { choice = "tvch" }
        }
    }
    SourcesPane(vm, panes, onNavigate, device = true)
    GroupLabel(D.tuttoSetApp)
    SettingsCard {
        val M = com.ultratv.tv.nativeapp.ui.memory.MemoryStrings(D.lang)
        PrefRow(M.title, "", hint = M.subtitle) { onNavigate(SettingsPage.MEMORY.route) }
        PrefRow(D.rubMessages, "", hint = D.setDescMessages) { onNavigate(SettingsPage.MESSAGES.route) }
        PrefRow(D.tuttoSetUpdates, "Tutto+ " + com.ultratv.tv.nativeapp.BuildConfig.VERSION_NAME) { onNavigate(SettingsPage.ABOUT.route) }
    }
    when (choice) {
        "tvch" -> {
            var cats by remember { mutableStateOf<Pair<Long, List<Pair<String, String>>>?>(null) }
            androidx.compose.runtime.LaunchedEffect(Unit) { cats = panes.tvChannelCategories() ?: (-1L to emptyList()) }
            cats?.let { (pid, list) ->
                TvChannelsDialog(
                    com.ultratv.tv.nativeapp.data.tv.TvChannelsChoice.parse(p.tvHomeChannels), p.sportSection, pid.takeIf { it >= 0 }, list,
                    onSave = { app.setTvHomeChannels(it) }, onDismiss = { choice = "" },
                )
            }
        }
    }
}

/** Páginas próprias, abertas de Aparelho e backup; Voltar devolve à mesma linha. */
enum class SettingsPage(val route: String) { MEMORY("settings-memory"), MESSAGES("settings-messages"), ABOUT("settings-about"), SAVER("settings-saver") }

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun SettingsPageScreen(page: SettingsPage) {
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val slot = remember { com.ultratv.tv.nativeapp.ui.common.FirstFocusSlot() }
    Column(
        Modifier.fillMaxSize().then(com.ultratv.tv.nativeapp.ui.common.screenEntryTarget())
            .focusProperties { enter = { slot.target() } }.focusGroup().verticalScroll(rememberScrollState())
            .padding(start = if (touch) 24.design else 72.design, end = if (touch) 24.design else 96.design, top = 54.design, bottom = 54.design),
        verticalArrangement = Arrangement.spacedBy(24.design),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(com.ultratv.tv.nativeapp.ui.common.LocalFirstFocusSlot provides slot) {
            when (page) {
                SettingsPage.MEMORY -> com.ultratv.tv.nativeapp.ui.memory.MemoryPane()
                SettingsPage.MESSAGES -> com.ultratv.tv.nativeapp.ui.common.AnnouncementHistoryPane()
                SettingsPage.ABOUT -> AboutPane()
                SettingsPage.SAVER -> com.ultratv.tv.nativeapp.ui.saver.SaverPane()
            }
        }
    }
}

// ───────────────────────── Avançado ─────────────────────────

/** Tudo o que é técnico, sempre à vista aqui e em nenhum outro lugar. */
@Composable
private fun AdvancedPane(vm: SettingsViewModel, panes: SettingsPanesViewModel, app: AppViewModel, onNavigate: (String) -> Unit) {
    val D = LocalDs.current
    val p by panes.state.collectAsState()
    val ad by panes.adaptive.state.collectAsState()
    val ctx = LocalContext.current
    val pickLogos = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) { runCatching { ctx.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) }; vm.setLocalLogosFolderUri(tree.toString()) }
    }
    val logosUri by vm.localLogosFolderUri.collectAsState()
    val engineLabel = when (p.playerEngine) { "exo" -> D.engineExo; "vlc" -> D.engineVlc; else -> "${D.auto} · ${D.engineExo}" }
    val decLabel = when (p.decoderMode) { "hw" -> D.hardware; "sw" -> D.software; else -> "${D.auto} · ${D.hardware}" }
    val bufLabel = when (p.bufferPreset) { "low_latency" -> D.bufLow; "balanced" -> D.bufBalanced; "stable" -> D.bufStable; "custom" -> D.bufCustom; else -> "${D.auto} · ${ad.auto.bufferPreset.name.lowercase().replace('_', ' ')}" }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        Box(Modifier.weight(1f)) { PaneTitle(D.tuttoSetAdvanced, D.tuttoSetAdvancedSub) }
        if (p.playerEngine != "auto" || p.decoderMode != "auto" || p.bufferPreset != "auto" || p.maxHeight != "auto") PillButton(D.backToAuto, { panes.backToAuto() }, bg = Ux.Surface2)
    }
    GroupLabel(D.rubPlayback)
    SettingsCard {
        ChoicePrefRow(D.playerRow, engineLabel, listOf("auto" to D.auto, "exo" to D.engineExo, "vlc" to D.engineVlc), p.playerEngine, hint = D.tuttoHintEngine) { panes.setPlayerEngine(it) }
        ChoicePrefRow(D.decodingRow, decLabel, listOf("auto" to D.auto, "hw" to D.hardware, "sw" to D.software), p.decoderMode, hint = D.tuttoHintDec) { panes.setDecoder(it) }
        ChoicePrefRow(D.bufferRow, bufLabel, listOf("auto" to D.auto, "low_latency" to D.bufLow, "balanced" to D.bufBalanced, "stable" to D.bufStable), p.bufferPreset, hint = D.tuttoHintBuf) { panes.setBufferPreset(it) }
        ChoicePrefRow(D.maxQuality, maxHeightLabel(D, p.maxHeight, ad.auto.maxVideoHeight), listOf("auto" to maxHeightLabel(D, "auto", ad.auto.maxVideoHeight)) + com.ultratv.tv.nativeapp.ui.player.engine.TrackPolicy.MAX_HEIGHTS.map { "$it" to maxHeightLabel(D, "$it", ad.auto.maxVideoHeight) }, p.maxHeight, hint = D.tuttoHintMh) { app.setMaxHeight(it) }
        ChoicePrefRow(D.playbackQuality, if (p.videoQuality == "max") D.qualityMax else D.auto, listOf("auto" to D.auto, "max" to D.qualityMax), p.videoQuality, hint = D.playbackQualityHint) { app.setVideoQuality(it) }
        ChoicePrefRow(D.preferredQuality, qualityLabel(D, p.preferredQuality), listOf("auto" to D.auto, "4k" to "4K", "fhd" to "FHD", "hd" to "HD", "sd" to "SD"), p.preferredQuality, hint = D.preferredQualityHint) { panes.setPreferredQuality(it) }
        ChoicePrefRow(D.externalPlayer, if (p.defaultPlayer == DefaultPlayer.EXTERNAL) D.on else D.none, listOf(DefaultPlayer.INTERNAL to D.none, DefaultPlayer.EXTERNAL to D.on), p.defaultPlayer, hint = D.tuttoHintExt) { app.setDefaultPlayer(it) }
        SwitchPrefRow(D.autoFps, p.autoFrameRate, hint = D.tuttoHintFps) { app.setAutoFrameRate(it) }
        SwitchPrefRow(D.tunneledPlayback, p.tunneledPlayback, hint = D.tunneledPlaybackHint) { app.setTunneledPlayback(it) }
        SwitchPrefRow(D.compatVideo, com.ultratv.tv.nativeapp.ui.player.engine.useTextureView(p.videoSurface, com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current), hint = D.compatVideoHint) {
            app.setVideoSurface(if (it) "texture" else "surface")
        }
    }
    DnsSection()   // Rede › DNS
    VpnSection()   // Rede › VPN WireGuard só do app
    ContentSyncRows(vm, panes)
    GroupLabel(D.tuttoSetOther)
    SettingsCard {
        SwitchPrefRow(D.includeMulti, p.includeMulti) { panes.setIncludeMulti(it) }
        SwitchPrefRow(D.includeUnknown, p.includeUnknownLang) { panes.setIncludeUnknown(it) }
        ChoicePrefRow(D.timeZone, timeZoneLabel(D, p.timeZone), TIME_ZONES.map { it to timeZoneLabel(D, it) }, p.timeZone, hint = D.tuttoHintTz) { app.setTimeZone(it) }
        ChoicePrefRow(D.timeFormat, timeFormatLabel(D, com.ultratv.tv.nativeapp.ui.common.TimeFormatPref.parse(p.timeFormat)), com.ultratv.tv.nativeapp.ui.common.TimeFormatPref.entries.map { it to timeFormatLabel(D, it) }, com.ultratv.tv.nativeapp.ui.common.TimeFormatPref.parse(p.timeFormat)) { app.setTimeFormat(it.key) }
        PrefRow(D.logosFolder, if (logosUri.isBlank()) D.none else "…" + logosUri.takeLast(24), hint = null) {
            pickLogos.launchOrToast(null, D.chooseFolderUnavailable)
        }
        val pre by com.ultratv.tv.nativeapp.update.UpdateChannel.preRelease.collectAsState()
        val stays = com.ultratv.tv.nativeapp.update.UpdateVersions.staysOnPreRelease(com.ultratv.tv.nativeapp.update.UpdateChannel.installed(), pre)
        ChoicePrefRow(D.updateChannel, if (pre) D.updateChannelPre else D.updateChannelStable, listOf(false to D.updateChannelStable, true to D.updateChannelPre), com.ultratv.tv.nativeapp.update.UpdateChannel.preRelease.value, hint = if (stays) D.updateChannelStay else D.updateChannelHint) { com.ultratv.tv.nativeapp.update.UpdateChannel.set(ctx, it) }
        PrefRow(D.tuttoCheckTitle, "", hint = D.tuttoCheckHint) { onNavigate("list-check") }
        PrefRow(D.diagnostic, "", hint = D.diagnosticHint) { onNavigate("diagnostic") }
    }
}

/** Fusos do Brasil, com o nome pelo qual são conhecidos; São Paulo é a hora de Brasília. */
private val BRAZIL_ZONES = linkedMapOf(
    "America/Sao_Paulo" to "Brasília", "America/Fortaleza" to "Fortaleza", "America/Manaus" to "Manaus", "America/Cuiaba" to "Cuiabá",
    "America/Rio_Branco" to "Rio Branco", "America/Noronha" to "Fernando de Noronha",
)

/** Fuseaux proposés : « appareil » par défaut ; GMT pour une box mal réglée (ex. GMT+1 au lieu de GMT). */
private val TIME_ZONES = listOf("") + BRAZIL_ZONES.keys + listOf("GMT", "Africa/Casablanca", "Europe/London", "Europe/Paris", "Africa/Algiers", "Africa/Tunis", "Africa/Dakar", "Asia/Riyadh", "America/New_York")

/** Libellé avec le décalage ACTUEL (heure d'été comprise) : « Europe/Paris (GMT+2) ». */
internal fun timeZoneLabel(D: DesignStrings, id: String): String {
    val tz = com.ultratv.tv.nativeapp.ui.common.EpgClock.effectiveZone(if (id.isBlank()) java.util.TimeZone.getDefault() else java.util.TimeZone.getTimeZone(id))
    val off = tz.getOffset(System.currentTimeMillis()) / 60_000
    val gmt = if (off == 0) "GMT" else "GMT" + (if (off > 0) "+" else "−") + (kotlin.math.abs(off) / 60) + (if (off % 60 != 0) ":%02d".format(java.util.Locale.ROOT, kotlin.math.abs(off) % 60) else "")
    val name = when (id) { "" -> D.tzSystem; "GMT" -> return "GMT"; else -> BRAZIL_ZONES[id] ?: id.substringAfter('/').replace('_', ' ') }
    return "$name ($gmt)"
}

private fun timeFormatLabel(D: DesignStrings, f: com.ultratv.tv.nativeapp.ui.common.TimeFormatPref) = when (f) {
    com.ultratv.tv.nativeapp.ui.common.TimeFormatPref.AUTO -> D.themeAuto
    com.ultratv.tv.nativeapp.ui.common.TimeFormatPref.H12 -> D.timeFormat12
    com.ultratv.tv.nativeapp.ui.common.TimeFormatPref.H24 -> D.timeFormat24
}
private fun qualityLabel(D: DesignStrings, q: String) = when (q) { "4k" -> "4K"; "fhd" -> "FHD"; "hd" -> "HD"; "sd" -> "SD"; else -> D.auto }
/** « Auto · 2160p (4K) », « 1080p »… : plafond automatique calculé pour cet appareil, ou plafond choisi. */
internal fun maxHeightLabel(D: DesignStrings, pref: String, autoHeight: Int): String {
    fun h(v: Int) = if (v >= 2160) "${v}p (4K)" else "${v}p"
    val manual = com.ultratv.tv.nativeapp.ui.player.engine.TrackPolicy.manualMaxHeight(pref)
    return if (manual != null) h(manual) else "${D.auto} · ${h(autoHeight)}"
}

internal fun themeLabel(D: DesignStrings, t: AppTheme) = when (t) {
    AppTheme.LIGHT -> D.themeLight; AppTheme.AUTO -> D.themeAuto; AppTheme.DARK -> D.themeDark; AppTheme.OLED -> D.themeOled
    AppTheme.MIDNIGHT -> D.themeMidnight; AppTheme.FOREST -> D.themeForest; AppTheme.PLUM -> D.themePlum
    AppTheme.SAND -> D.themeSand; AppTheme.CONTRAST -> D.themeContrast; AppTheme.TEAL -> D.themeTeal
}

/** Cases à cocher par langue détectée (avec le nombre de catégories) — « Toutes les langues » vide la sélection. */
@Composable
fun LanguagePickerDialog(languages: List<Pair<String, Int>>, selected: Set<String>, onChange: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    val D = LocalDs.current
    val fallback = listOf("fr", "en", "ar", "es", "de", "pt", "it", "tr", "nl", "el").map { it to 0 }
    val items = languages.ifEmpty { fallback }
    ModalFocusScope(onBack = onDismiss, modifier = Modifier.background(Ux.Scrim)) {
        Column(Modifier.responsiveWidth(760).clip(RoundedCornerShape(Radius.CARD.design)).background(Ux.SurfaceDeep).padding(40.design), verticalArrangement = Arrangement.spacedBy(10.design)) {
            Text(D.contentLanguages, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.SUBTITLE.spx, maxLines = 1, modifier = Modifier.padding(bottom = 8.design))
            Text(D.langHiddenNotLoaded, color = Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 3, modifier = Modifier.padding(bottom = 8.design))
            androidx.compose.foundation.lazy.LazyColumn(Modifier.height(600.design), verticalArrangement = Arrangement.spacedBy(10.design)) {
                item { LangRow(D.allLanguages, "", selected.isEmpty()) { onChange(emptySet()) } }
                items(items.size, key = { items[it].first }) { i ->
                    val (code, n) = items[i]
                    LangRow(java.util.Locale(code).getDisplayLanguage(D.locale).replaceFirstChar { it.uppercase() }, if (n > 0) "$n" else "", code in selected) { onChange(if (code in selected) selected - code else selected + code) }
                }
            }
            PillButton(D.close, onDismiss, bg = Ux.Surface)
        }
    }
}

@Composable
private fun LangRow(label: String, count: String, on: Boolean, onClick: () -> Unit) {
    FocusSurface(onClick = onClick, shape = RoundedCornerShape(Radius.ROW.design), bg = Ux.Surface, ringWidth = 5.design, focusedScale = 1.0f, modifier = Modifier.fillMaxWidth().height(68.designT)) { f ->
        Row(Modifier.fillMaxSize().padding(horizontal = 28.design), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = if (f) Ux.TextOnLight else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = Txt.CAPTION.spx, maxLines = 1, modifier = Modifier.weight(1f))
            if (count.isNotEmpty()) Text(count, color = if (f) Ux.OnFocus2 else Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, maxLines = 1)
            Spacer(Modifier.width(16.design))
            Switch(on, inverted = f)
        }
    }
}

// ───────────────────────── À propos ─────────────────────────


@Composable
private fun AboutPane() {
    val D = LocalDs.current
    val S = LocalStrings.current
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    PaneTitle(D.rubAbout, D.setDescAbout)
    SettingsCard {
        PrefRow(D.version, com.ultratv.tv.nativeapp.BuildConfig.VERSION_NAME) { }
        PrefRow(D.checkUpdates, msg.orEmpty()) {
            scope.launch {
                val info = com.ultratv.tv.nativeapp.update.UpdateChecker.checkForUpdate()
                msg = if (info != null) S.settingsUpdateAvailableTemplate.format(info.versionName) else S.settingsUpToDateTemplate.format(com.ultratv.tv.nativeapp.BuildConfig.VERSION_NAME)
            }
        }
        // Crédito ao projeto de origem (licença MIT) no lugar do pedido de doação ao autor.
        PrefRow("Código de origem", "", hint = "Baseado no Ultra TV, projeto de código aberto (licença MIT)") {}
    }
    // Attribution exigée par les conditions d'utilisation de l'API TMDB.
    androidx.tv.material3.Text(D.tmdbAttribution, color = Ux.Text3, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 3)
    // Sources des données : l'adresse est affichée en clair (sur TV un lien ne s'ouvre pas forcément) ; les lignes sont
    // focalisables, ce qui fait défiler la page à la télécommande.
    Spacer(Modifier.height(8.design))
    androidx.tv.material3.Text(D.dataSources, color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = Txt.BODY.spx)
    SettingsCard {
        PrefRow("TMDB", "themoviedb.org") { }
        PrefRow("JustWatch", "justwatch.com") { }   // catálogo dos streamings nas listas, exigido pelo TMDB
        PrefRow("TVmaze (CC BY-SA 4.0)", "tvmaze.com", hint = "https://creativecommons.org/licenses/by-sa/4.0/") { }
        PrefRow("TheSportsDB", "thesportsdb.com") { }
        PrefRow("OMDb", "omdbapi.com") { }
        PrefRow("TheIntroDB", "theintrodb.org") { }
        PrefRow("OpenSubtitles", "opensubtitles.com") { }
    }
    com.ultratv.tv.nativeapp.update.UpdateDialog()
}

/** Règle d'entrée dans le volet des Réglages (pure, testée). */
internal object SettingsFocus {
    /**
     * Entrée depuis la liste des rubriques : la flèche VERS le volet pressée à l'instant — ▶ en lecture de gauche à droite,
     * ◀ en arabe (RTL). Avant, les deux flèches comptaient : en arabe, ▶ (sortie du volet vers les rubriques, ou passage
     * depuis le menu latéral) était prise pour une entrée.
     */
    fun enteringFromRubrics(
        lastKeyCode: Int = com.ultratv.tv.nativeapp.ui.common.InputClock.lastKeyCode,
        recent: Boolean = com.ultratv.tv.nativeapp.ui.common.InputClock.recentKey(),
        rtl: Boolean,
    ): Boolean = recent && lastKeyCode == (if (rtl) android.view.KeyEvent.KEYCODE_DPAD_LEFT else android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
}
