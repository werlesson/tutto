package com.ultratv.tv.nativeapp.update

import com.ultratv.tv.nativeapp.i18n.tuttoUpdateConfirm
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateSpace
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateNoSpace
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateConflict
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateBlocked
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateIncompatible
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateBadFile
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateCancelled
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateRefused
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateCode
import com.ultratv.tv.nativeapp.i18n.tuttoUpdateOtherWay
import com.ultratv.tv.nativeapp.ui.design.Ux

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.updatePreReleaseBody
import com.ultratv.tv.nativeapp.i18n.updatePreReleaseTag
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.StateCard
import com.ultratv.tv.nativeapp.ui.design.StateIcons
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Invite de mise à jour (carte d'état de la maquette Etats) : « Installer » télécharge l'APK de la
 * release (vérifié avant installation) puis lance l'installation système ; « Plus tard » ferme.
 * Le message d'erreur affiché est celui, localisé, de l'application : jamais le texte brut d'une exception.
 */
/**
 * Une seule invite à la fois : l'invite peut être demandée à la fois par À propos et par le bouton « Mettre à jour »
 * d'une alerte ; sans ce verrou, deux fenêtres identiques s'empilaient.
 */
private object UpdateDialogSlot {
    var owner: Any? by mutableStateOf(null)
}

/** Voile plein écran de l'invite : couleur du voile du thème, rendue opaque (rien ne transparaît derrière). */
internal fun updateVeil(p: com.ultratv.tv.nativeapp.ui.design.UxPalette): androidx.compose.ui.graphics.Color = p.scrim.copy(alpha = 1f)

/** Surface de la carte de l'invite : surface profonde du thème, opaque. */
internal fun updateSurface(p: com.ultratv.tv.nativeapp.ui.design.UxPalette): androidx.compose.ui.graphics.Color = p.card2.copy(alpha = 1f)

internal const val UPDATE_VEIL_TAG = "update-veil"

/** [onClose] : appelé quand l'utilisateur ferme l'invite (« Plus tard », Retour). */
@Composable
fun UpdateDialog(onClose: () -> Unit = {}) {
    val info by UpdateChecker.state.collectAsState()
    val token = remember { Any() }
    androidx.compose.runtime.DisposableEffect(token) { onDispose { if (UpdateDialogSlot.owner === token) UpdateDialogSlot.owner = null } }
    val update = info
    var dismissed by remember(update?.tag) { mutableStateOf(false) }
    val wants = update != null && !dismissed
    if (wants && UpdateDialogSlot.owner == null) androidx.compose.runtime.SideEffect { if (UpdateDialogSlot.owner == null) UpdateDialogSlot.owner = token }
    if (!wants && UpdateDialogSlot.owner === token) androidx.compose.runtime.SideEffect { UpdateDialogSlot.owner = null }
    if (update == null || dismissed || UpdateDialogSlot.owner !== token) return

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember(update.tag) { mutableStateOf(false) }
    var progress by remember(update.tag) { mutableFloatStateOf(0f) }
    var failed by remember(update.tag) { mutableStateOf(false) }
    var mismatch by remember(update.tag) { mutableStateOf(false) }
    var launched by remember(update.tag) { mutableStateOf(false) }
    var job by remember(update.tag) { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    // « Plus tard » et Retour ferment TOUJOURS, même pendant le téléchargement (annulé) :
    // avant, la carte restait bloquée sur « Téléchargement… » si l'installation n'aboutissait pas.
    var lack by remember(update.tag) { mutableStateOf(0) }
    val step by UpdateInstaller.step.collectAsState()
    val refused = step as? UpdateInstaller.Step.Refused
    val close: () -> Unit = { job?.cancel(); downloading = false; dismissed = true; UpdateInstaller.set(UpdateInstaller.Step.Idle); onClose() }
    val s = LocalStrings.current
    val D = LocalDs.current

    // Voile plein écran OPAQUE (avant : voile translucide, les menus restaient visibles derrière l'invite) et surface
    // opaque, dans les 10 thèmes ; les touches et appuis ne traversent pas le voile. Rendu dans l'OverlayHost (plein écran)
    // depuis À propos comme depuis l'alerte « Mettre à jour » ; focus piégé et Retour ferme (ModalFocusScope).
    val palette = Ux.palette
    ModalFocusScope(
        onBack = close,
        modifier = Modifier.background(updateVeil(palette)).pointerInput(Unit) { detectTapGestures { } }.testTag(UPDATE_VEIL_TAG),
    ) {
        StateCard(
            surface = updateSurface(palette),
            title = if (update.preRelease) D.updateTitle(update.versionName) + " · " + D.updatePreReleaseTag else D.updateTitle(update.versionName),
            body = when {
                mismatch -> D.updateSignatureMismatch
                lack > 0 -> D.tuttoUpdateSpace(lack)
                refused != null -> when (refused.why) {
                    InstallRefusal.SPACE -> D.tuttoUpdateNoSpace
                    InstallRefusal.CONFLICT -> D.tuttoUpdateConflict
                    InstallRefusal.BLOCKED -> D.tuttoUpdateBlocked
                    InstallRefusal.INCOMPATIBLE -> D.tuttoUpdateIncompatible
                    InstallRefusal.BAD_FILE -> D.tuttoUpdateBadFile
                    InstallRefusal.CANCELLED -> D.tuttoUpdateCancelled
                    InstallRefusal.OTHER -> D.tuttoUpdateRefused
                } + if (refused.why == InstallRefusal.CANCELLED) "" else "\n" + D.tuttoUpdateCode(refused.code)
                step == UpdateInstaller.Step.Asked -> D.tuttoUpdateConfirm
                failed -> D.updateFailed
                launched -> D.updateLaunched
                update.preRelease -> D.updateDefaultBody + "\n" + D.updatePreReleaseBody
                else -> D.updateDefaultBody
            },
            iconPath = StateIcons.Download,
            // Résumé des nouveautés (notes de la release, tirées du CHANGELOG) ; masqué en cas d'erreur.
            details = if (mismatch || failed || launched || lack > 0 || step != UpdateInstaller.Step.Idle) emptyList() else remember(update.notes) { UpdateNotes.summary(update.notes) },
            detailsTitle = D.updateWhatsNew,
            primaryLabel = if (downloading) s.updateDownloading else if (refused != null && refused.why != InstallRefusal.CANCELLED) D.tuttoUpdateOtherWay else s.updateInstall,
            onPrimary = {
                if (downloading || mismatch) return@StateCard
                // Recusada pela sessão : a segunda tentativa vai pelo instalador do aparelho. Espaço : a segunda tentativa não confere de novo.
                val system = refused != null && refused.why != InstallRefusal.CANCELLED
                val again = lack > 0
                downloading = true; failed = false; launched = false; lack = 0
                job = scope.launch {
                    runCatching {
                        // Revérifier juste avant : si une version plus récente est sortie depuis l'invite
                        // (ex. 1.2.4 affichée, 1.2.5 publiée entre-temps), c'est elle qu'on installe.
                        val target = UpdateChecker.checkForUpdate()?.takeIf { if (it.rank > 0 && update.rank > 0) it.rank >= update.rank else it.versionCode >= update.versionCode } ?: update
                        withContext(Dispatchers.IO) { UpdateChecker.downloadAndInstall(ctx, target, checkSpace = !again && !system, system = system) { p -> progress = p } }
                    }.onSuccess { launched = true }
                     .onFailure { e -> if (e is kotlinx.coroutines.CancellationException) throw e; if (e is SignatureMismatchException) mismatch = true else if (e is NotEnoughSpaceException) lack = e.missingMb else failed = true }
                    downloading = false
                }
            },
            secondaryLabel = s.updateLater,
            onSecondary = close,
            progress = if (downloading) progress else null,
            modifier = Modifier.width(820.design),
        )
    }
}
