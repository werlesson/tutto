package com.ultratv.tv.nativeapp.update

import android.content.pm.PackageInstaller

/** Por que o Android recusou a instalação, na linguagem de quem usa ; [of] traduz o que o sistema devolve. */
enum class InstallRefusal {
    SPACE, CONFLICT, BLOCKED, INCOMPATIBLE, BAD_FILE, CANCELLED, OTHER;

    companion object {
        fun of(status: Int, message: String?): InstallRefusal {
            val m = message.orEmpty().uppercase()
            return when {
                "INSUFFICIENT_STORAGE" in m || "NOT ENOUGH SPACE" in m || "NO SPACE" in m || "MEDIA_UNAVAILABLE" in m -> SPACE
                "UPDATE_INCOMPATIBLE" in m || "CONFLICTING_PROVIDER" in m || "DUPLICATE_PERMISSION" in m || "VERSION_DOWNGRADE" in m || "SHARED_USER" in m -> CONFLICT
                "VERIFICATION" in m || "USER_RESTRICTED" in m || "BLOCKED" in m -> BLOCKED
                "NO_MATCHING_ABIS" in m || "OLDER_SDK" in m || "MISSING_" in m || "CPU_ABI" in m -> INCOMPATIBLE
                "PARSE_FAILED" in m || "INVALID_APK" in m || "BAD_SIGNATURE" in m -> BAD_FILE
                status == PackageInstaller.STATUS_FAILURE_STORAGE -> SPACE
                status == PackageInstaller.STATUS_FAILURE_CONFLICT -> CONFLICT
                status == PackageInstaller.STATUS_FAILURE_BLOCKED -> BLOCKED
                status == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> INCOMPATIBLE
                status == PackageInstaller.STATUS_FAILURE_INVALID -> BAD_FILE
                status == PackageInstaller.STATUS_FAILURE_ABORTED -> CANCELLED
                else -> OTHER
            }
        }

        private val CODE = Regex("INSTALL_[A-Z_]{4,}")

        /** Código curto para mostrar na tela : « INSTALL_FAILED_INSUFFICIENT_STORAGE », senão o começo da frase do sistema. */
        fun code(status: Int, message: String?): String =
            message?.let { CODE.find(it)?.value ?: it.trim().lineSequence().firstOrNull()?.take(110)?.takeIf { s -> s.isNotBlank() } } ?: "status $status"
    }
}

/** Espaço para trocar o app, em bytes. */
object InstallSpace {
    private const val MB = 1024L * 1024L

    /**
     * Quanto o sistema deixa um app usar de verdade : ele guarda uma reserva que não aparece como ocupada, e cada fabricante
     * escolhe a sua. Do Android 8 em diante o próprio aparelho responde ; antes, vale a regra do Android 7 (10%, até 500 MB).
     */
    fun usable(ctx: android.content.Context): Long {
        val st = android.os.StatFs(ctx.filesDir.path)
        if (android.os.Build.VERSION.SDK_INT >= 26) runCatching {
            val sm = ctx.getSystemService(android.os.storage.StorageManager::class.java)
            return sm.getAllocatableBytes(sm.getUuidForPath(ctx.filesDir))
        }
        return st.availableBytes - oldReserve(st.totalBytes)
    }

    fun oldReserve(total: Long): Long = minOf(total / 10, 500 * MB)

    /**
     * Arquivo baixado, cópia do instalador e bibliotecas extraídas : perto de quatro vezes o arquivo (três se já foi baixado).
     * Devolve quantos MB faltam ; 0 = cabe (ou o tamanho do arquivo não é conhecido).
     */
    fun missingMb(usable: Long, apk: Long, downloaded: Boolean): Int {
        if (apk <= 0) return 0
        val lack = apk * (if (downloaded) 3 else 4) - usable
        return if (lack <= 0) 0 else ((lack + MB - 1) / MB).toInt()
    }
}

/** Não cabe : [missingMb] a liberar antes de baixar. */
class NotEnoughSpaceException(val missingMb: Int) : IllegalStateException("missing $missingMb MB")
