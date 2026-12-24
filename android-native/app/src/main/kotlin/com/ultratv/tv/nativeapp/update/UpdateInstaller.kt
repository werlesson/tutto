package com.ultratv.tv.nativeapp.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.ultratv.tv.nativeapp.RemoteLog
import java.io.File

/**
 * Instalação da atualização por sessão do Android (`PackageInstaller`). É o caminho que diz o motivo quando o aparelho recusa ;
 * o instalador do sistema só mostra « App não instalado ». [step] é o que o aviso da atualização mostra.
 *
 * Alguns aparelhos nem abrem a sessão para um app comum (« cannot automatically move to internal storage ») : nesse caso
 * [start] devolve false, o aparelho fica anotado e a instalação segue pelo instalador do sistema.
 */
object UpdateInstaller {
    private const val TAG = "update"
    private const val PREFS = "update_installer"
    private const val KEY_NO_SESSION = "session_refused"
    private const val KEY_STARTED = "started_at"
    internal const val ACTION_STATUS = "com.ultratv.tv.nativeapp.UPDATE_INSTALL_STATUS"

    sealed interface Step {
        data object Idle : Step
        /** Sessão entregue : o Android pergunta à pessoa e instala. */
        data object Asked : Step
        data class Refused(val why: InstallRefusal, val code: String) : Step
    }

    private val _step = kotlinx.coroutines.flow.MutableStateFlow<Step>(Step.Idle)
    val step: kotlinx.coroutines.flow.StateFlow<Step> = _step
    internal fun set(s: Step) { _step.value = s }

    /** true : sessão entregue, o resultado chega em [UpdateInstallReceiver]. [dm] : perfil de abertura, se publicado. */
    fun start(ctx: Context, apk: File, dm: File?): Boolean {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_NO_SESSION, false)) return false
        val installer = ctx.packageManager.packageInstaller
        var id = -1
        return runCatching {
            // Tentativas antigas interrompidas deixam cópias do APK ocupando espaço.
            installer.mySessions.forEach { runCatching { installer.abandonSession(it.sessionId) } }
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(ctx.packageName)
                setSize(apk.length() + (dm?.length() ?: 0L))
                if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            id = installer.createSession(params)
            installer.openSession(id).use { s ->
                write(s, "base.apk", apk)
                if (dm != null) write(s, "base.dm", dm)
                prefs.edit().putLong(KEY_STARTED, System.currentTimeMillis()).commit()
                _step.value = Step.Asked
                val intent = Intent(ctx, UpdateInstallReceiver::class.java).setAction(ACTION_STATUS)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                s.commit(PendingIntent.getBroadcast(ctx, id, intent, flags).intentSender)
            }
            RemoteLog.info(TAG, "session install committed")
            true
        }.getOrElse {
            RemoteLog.warn(TAG, "session refused: ${it.javaClass.simpleName} ${it.message}")
            // Sessão criada e depois falha (escrita, entrega) : abandonada, senão os arquivos dela ficam no aparelho.
            if (id >= 0) runCatching { installer.abandonSession(id) }
            // Falta de espaço ao abrir ou escrever a sessão : é o motivo, e não um aparelho que não aceita sessões.
            if (InstallRefusal.of(-1, it.message) == InstallRefusal.SPACE || it.message.orEmpty().contains("ENOSPC")) {
                _step.value = Step.Refused(InstallRefusal.SPACE, InstallRefusal.code(-1, it.message)); return true
            }
            _step.value = Step.Idle
            prefs.edit().putBoolean(KEY_NO_SESSION, true).apply()
            false
        }
    }

    private fun write(s: PackageInstaller.Session, name: String, f: File) {
        f.inputStream().use { input ->
            s.openWrite(name, 0, f.length()).use { out -> input.copyTo(out); s.fsync(out) }
        }
    }

    /** O app acabou de ser trocado por uma atualização pedida por ele mesmo há pouco ? */
    internal fun justUpdated(ctx: Context): Boolean {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val at = prefs.getLong(KEY_STARTED, 0L)
        prefs.edit().remove(KEY_STARTED).apply()
        return at > 0 && System.currentTimeMillis() - at in 0..10 * 60_000L
    }
}

/** Resposta da sessão : pedir a confirmação à pessoa, sucesso ou recusa com o motivo. */
class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != UpdateInstaller.ACTION_STATUS) return
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm: Intent? =
                    if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                    else intent.getParcelableExtra(Intent.EXTRA_INTENT)
                val ok = confirm != null && runCatching { ctx.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
                if (!ok) UpdateInstaller.set(UpdateInstaller.Step.Refused(InstallRefusal.BLOCKED, "confirm"))
            }
            PackageInstaller.STATUS_SUCCESS -> { RemoteLog.info("update", "session install succeeded"); UpdateInstaller.set(UpdateInstaller.Step.Idle) }
            else -> {
                RemoteLog.warn("update", "session install failed ($status): $message")
                UpdateInstaller.set(UpdateInstaller.Step.Refused(InstallRefusal.of(status, message), InstallRefusal.code(status, message)))
            }
        }
    }
}

/**
 * O Android fecha o app para trocá-lo e não o abre de novo. Quando a atualização foi pedida aqui dentro, ele volta sozinho
 * (até o Android 9 ; depois disso o sistema não deixa um app se abrir por conta própria).
 */
class AppUpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        runCatching { File(ctx.filesDir, "updates").deleteRecursively() }
        if (!UpdateInstaller.justUpdated(ctx)) return
        ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { runCatching { ctx.startActivity(it) } }
    }
}
