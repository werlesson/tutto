package com.ultratv.tv.nativeapp.update

import android.content.pm.PackageInstaller
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** O motivo da recusa e o espaço exigido, antes de baixar. */
class InstallRefusalTest {
    private val mb = 1024L * 1024L

    @Test fun oMotivoSaiDaMensagemDoSistema() {
        val f = PackageInstaller.STATUS_FAILURE
        assertEquals(InstallRefusal.SPACE, InstallRefusal.of(PackageInstaller.STATUS_FAILURE_STORAGE, "INSTALL_FAILED_INSUFFICIENT_STORAGE"))
        assertEquals(InstallRefusal.SPACE, InstallRefusal.of(PackageInstaller.STATUS_FAILURE_STORAGE, null))
        assertEquals(InstallRefusal.CONFLICT, InstallRefusal.of(f, "INSTALL_FAILED_UPDATE_INCOMPATIBLE: Package app.tutto.tv signatures do not match"))
        assertEquals(InstallRefusal.CONFLICT, InstallRefusal.of(PackageInstaller.STATUS_FAILURE_CONFLICT, "INSTALL_FAILED_CONFLICTING_PROVIDER: x"))
        assertEquals(InstallRefusal.BLOCKED, InstallRefusal.of(PackageInstaller.STATUS_FAILURE_BLOCKED, null))
        assertEquals(InstallRefusal.INCOMPATIBLE, InstallRefusal.of(f, "INSTALL_FAILED_NO_MATCHING_ABIS"))
        assertEquals(InstallRefusal.BAD_FILE, InstallRefusal.of(PackageInstaller.STATUS_FAILURE_INVALID, "INSTALL_PARSE_FAILED_NOT_APK"))
        assertEquals(InstallRefusal.CANCELLED, InstallRefusal.of(PackageInstaller.STATUS_FAILURE_ABORTED, "INSTALL_FAILED_ABORTED: User rejected permissions"))
        assertEquals(InstallRefusal.OTHER, InstallRefusal.of(f, "INSTALL_FAILED_INTERNAL_ERROR"))
    }

    @Test fun oCodigoMostradoECurto() {
        assertEquals("INSTALL_FAILED_UPDATE_INCOMPATIBLE", InstallRefusal.code(1, "INSTALL_FAILED_UPDATE_INCOMPATIBLE: Package app.tutto.tv signatures do not match newer version"))
        assertEquals("Session relinquished", InstallRefusal.code(1, "Session relinquished\nat x"))
        assertEquals("status 4", InstallRefusal.code(4, null))
    }

    /** Medidas do simulador (Android 9, reserva de 297 MB, arquivo de 35 MB) : 350 MB livres recusa, 600 MB aceita. */
    @Test fun espacoComoNoAparelhoSimulado() {
        val reserva = 297 * mb; val apk = 35 * mb
        assertEquals(87, InstallSpace.missingMb(350 * mb - reserva, apk, false))
        assertEquals(0, InstallSpace.missingMb(600 * mb - reserva, apk, false))
        assertEquals("tamanho desconhecido não impede", 0, InstallSpace.missingMb(0, 0, false))
        assertEquals("reserva do Android 7 nunca passa de 500 MB", 500 * mb, InstallSpace.oldReserve(64_000 * mb))
    }
}
