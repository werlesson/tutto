package com.ultratv.tv.nativeapp.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.RemoteLog
import com.ultratv.tv.nativeapp.data.remote.PhoneBackupActions
import com.ultratv.tv.nativeapp.data.remote.PhoneBackupHost
import com.ultratv.tv.nativeapp.data.remote.RemoteNet
import com.ultratv.tv.nativeapp.data.repo.BackupRepository
import com.ultratv.tv.nativeapp.data.sync.SyncCoordinator
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.tuttoBackupDone
import com.ultratv.tv.nativeapp.i18n.tuttoBackupNoNetwork
import com.ultratv.tv.nativeapp.i18n.tuttoBackupRestored
import com.ultratv.tv.nativeapp.i18n.tuttoBackupRestoredDetail
import com.ultratv.tv.nativeapp.i18n.tuttoBackupSameWifi
import com.ultratv.tv.nativeapp.i18n.tuttoBackupSaved
import com.ultratv.tv.nativeapp.i18n.tuttoBackupStep1
import com.ultratv.tv.nativeapp.i18n.tuttoBackupStep2
import com.ultratv.tv.nativeapp.i18n.tuttoBackupStep3
import com.ultratv.tv.nativeapp.i18n.tuttoBackupTitle
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.RequestInitialFocus
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PillButton
import com.ultratv.tv.nativeapp.ui.design.QrCode
import com.ultratv.tv.nativeapp.ui.design.Radius
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** O que a tela do backup mostra à direita. */
sealed interface PhoneBackupUi {
    data object Opening : PhoneBackupUi
    data object NoNetwork : PhoneBackupUi
    /** [saved]: o arquivo já foi baixado uma vez com esta tela aberta. */
    data class Ready(val url: String, val saved: Boolean = false) : PhoneBackupUi
    data class Restored(val favorites: Int, val history: Int) : PhoneBackupUi
}

@HiltViewModel
class PhoneBackupViewModel @Inject constructor(private val backups: BackupRepository, private val sync: SyncCoordinator) : ViewModel(), PhoneBackupActions {
    private val _ui = MutableStateFlow<PhoneBackupUi>(PhoneBackupUi.Opening)
    val ui: StateFlow<PhoneBackupUi> = _ui
    private var host: PhoneBackupHost? = null

    /** Abre o servidor local enquanto a tela está visível. */
    fun open(langCode: String) {
        close()
        _ui.value = PhoneBackupUi.Opening
        val h = PhoneBackupHost(RemoteNet.pageLang(langCode, java.util.Locale.getDefault().language), this).also { host = it }
        viewModelScope.launch(Dispatchers.IO) { val url = h.open(); if (host === h) _ui.value = if (url != null) PhoneBackupUi.Ready(url) else PhoneBackupUi.NoNetwork }
    }

    fun close() { host?.close(); host = null }
    override fun onCleared() = close()

    override suspend fun save(password: String): String =
        backups.export(password).also { (_ui.value as? PhoneBackupUi.Ready)?.let { r -> _ui.value = r.copy(saved = true) } }

    override suspend fun restore(text: String, password: String): PhoneBackupActions.Restore = try {
        val r = backups.import(text, password)
        r.newProviderIds.forEach { sync.request(it, force = true) }
        _ui.value = PhoneBackupUi.Restored(r.favorites, r.historyEntries)
        PhoneBackupActions.Restore.OK
    } catch (e: CancellationException) {
        throw e
    } catch (e: javax.crypto.AEADBadTagException) {
        PhoneBackupActions.Restore.BAD_PASSWORD
    } catch (e: Exception) {
        // Só o tipo do erro: a mensagem poderia citar o conteúdo do arquivo.
        RemoteLog.warn("backup", "restore refused: ${e.javaClass.simpleName}")
        if (text.contains("\"encrypted\"") && password.isEmpty()) PhoneBackupActions.Restore.BAD_PASSWORD else PhoneBackupActions.Restore.BAD_FILE
    }
}

/** « Backup pelo celular »: passos à esquerda, QR code à direita. [onClose] recebe true se algo foi restaurado. */
@Composable
fun PhoneBackupDialog(vm: PhoneBackupViewModel, onClose: (restored: Boolean) -> Unit) {
    val D = LocalDs.current
    val ui by vm.ui.collectAsState()
    DisposableEffect(vm) { vm.open(D.lang.code); onDispose { vm.close() } }
    val close = { onClose(ui is PhoneBackupUi.Restored) }
    ModalFocusScope(onBack = close, modifier = Modifier.background(Ux.Bg)) { PhoneBackupContent(ui, D, close) }
}

@Composable
internal fun PhoneBackupContent(ui: PhoneBackupUi, D: DesignStrings, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 96.design, vertical = 54.design)) {
        Row(Modifier.height(72.design), verticalAlignment = Alignment.CenterVertically) { com.ultratv.tv.nativeapp.ui.design.Wordmark(60) }
        Row(Modifier.weight(1f).fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(120.design)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(36.design)) {
                Text(D.tuttoBackupTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.HEADLINE.spx, lineHeight = Txt.line(Txt.HEADLINE).spx, maxLines = 2)
                Column(verticalArrangement = Arrangement.spacedBy(20.design)) {
                    Step(1, D.tuttoBackupStep1)
                    Step(2, D.tuttoBackupStep2)
                    Step(3, D.tuttoBackupStep3)
                }
                Text(D.tuttoBackupSameWifi, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, maxLines = 3)
                val req = remember { FocusRequester() }
                var f by remember { mutableStateOf(false) }
                RequestInitialFocus(req, hasFocus = { f })
                PillButton(D.tuttoBackupDone, onClick = onClose, heightPx = 76, hPadPx = 40, fontPx = Txt.BODY, weight = FontWeight.Bold, bg = Ux.Accent, modifier = Modifier.focusRequester(req).onFocusChanged { f = it.isFocused })
            }
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(Radius.DIALOG.design)).background(Ux.SurfaceDeep).padding(56.design),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.design),
            ) {
                when (ui) {
                    PhoneBackupUi.Opening -> Text(D.loading, color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, maxLines = 1)
                    PhoneBackupUi.NoNetwork -> Text(D.tuttoBackupNoNetwork, color = Ux.Err, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, textAlign = TextAlign.Center, maxLines = 4)
                    is PhoneBackupUi.Ready -> {
                        QrCode(ui.url, 320.design)
                        // Endereço sem a chave: ela só está no QR code.
                        Text(if (ui.saved) D.tuttoBackupSaved else ui.url.removePrefix("http://").substringBefore('?'), color = if (ui.saved) Ux.AccentInk else Ux.Text2, fontFamily = Manrope,
                            fontWeight = if (ui.saved) FontWeight.Bold else FontWeight.Normal, fontSize = Txt.BODY.spx, maxLines = 1, textAlign = TextAlign.Center)
                    }
                    is PhoneBackupUi.Restored -> {
                        Text(D.tuttoBackupRestored, color = Ux.AccentInk, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = Txt.TITLE.spx, maxLines = 1)
                        Text(D.tuttoBackupRestoredDetail(ui.favorites, ui.history), color = Ux.Text2, fontFamily = Manrope, fontSize = Txt.BODY.spx, lineHeight = Txt.line(Txt.BODY).spx, textAlign = TextAlign.Center, maxLines = 4)
                    }
                }
            }
        }
    }
}
