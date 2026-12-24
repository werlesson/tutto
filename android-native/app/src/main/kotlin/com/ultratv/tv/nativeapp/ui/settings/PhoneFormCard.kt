package com.ultratv.tv.nativeapp.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.ultratv.tv.nativeapp.data.remote.PhoneFormHost
import com.ultratv.tv.nativeapp.data.remote.PhoneSource
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.tuttoPhoneEasier
import com.ultratv.tv.nativeapp.i18n.tuttoPhoneGot
import com.ultratv.tv.nativeapp.i18n.tuttoPhoneScan
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.QrCode
import com.ultratv.tv.nativeapp.ui.design.Radius
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Txt
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import kotlin.concurrent.thread

/** O celular recebe a resposta antes de o formulário da TV fechar (e, com ele, o servidor). */
private const val REPLY_MS = 700L

/**
 * Preencher a lista pelo celular: abre o servidor local enquanto o formulário está na tela e devolve o cartão com o QR code; null
 * sem rede local, no telefone ou ao editar uma lista. [onSource] recebe os dados na thread da interface.
 */
@Composable
internal fun rememberPhoneForm(enabled: Boolean, login: Boolean, onSource: (PhoneSource) -> Unit): (@Composable () -> Unit)? {
    val D = LocalDs.current
    val on = enabled && !com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    var url by remember { mutableStateOf<String?>(null) }
    var got by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(onSource)
    DisposableEffect(on, login, D.lang) {
        if (!on) return@DisposableEffect onDispose { }
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        val host = PhoneFormHost(com.ultratv.tv.nativeapp.data.remote.RemoteNet.pageLang(D.lang.code, java.util.Locale.getDefault().language), login, com.ultratv.tv.nativeapp.data.tmdb.TmdbGateway.site) { s ->
            main.post { got = true }
            main.postDelayed({ latest(s) }, REPLY_MS)
        }
        thread(isDaemon = true, name = "phone-form") { val u = host.open(); main.post { url = u } }
        onDispose { main.removeCallbacksAndMessages(null); host.close() }
    }
    val u = url ?: return null
    return { PhoneFormCard(u, got) }
}

@Composable
private fun PhoneFormCard(url: String, got: Boolean) {
    val D = LocalDs.current
    Column(
        Modifier.width(420.design).clip(RoundedCornerShape(Radius.DIALOG.design)).background(Ux.SurfaceDeep)
            .border(1.design, Ux.Surface2, RoundedCornerShape(Radius.DIALOG.design)).padding(40.design).testTag("phone-form"),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.design),
    ) {
        Text(D.tuttoPhoneEasier, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = Txt.SUBTITLE.spx, lineHeight = Txt.line(Txt.SUBTITLE).spx, textAlign = TextAlign.Center)
        Box(Modifier.clip(RoundedCornerShape(Radius.TILE.design))) { QrCode(url, 280.design) }
        Text(
            if (got) D.tuttoPhoneGot else D.tuttoPhoneScan, color = if (got) Ux.AccentInk else Ux.Text2, fontFamily = Manrope,
            fontWeight = if (got) FontWeight.Bold else FontWeight.Normal, fontSize = Txt.CAPTION.spx, lineHeight = Txt.line(Txt.CAPTION).spx, textAlign = TextAlign.Center,
        )
    }
}
