package com.ultratv.tv.nativeapp.ui.player.engine

import android.app.Application
import android.content.Intent
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** O filme que abria pausado : a troca de frequência da TV derruba o HDMI e o player entendia « fone desconectado ». */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoisyPauseTest {
    @Test fun no_comeco_ou_na_troca_de_frequencia_desfaz() {
        assertTrue(NoisyPause.undo(tv = true, sinceOpenMs = 3_000, sincePictureMs = 500, switching = false))
        assertTrue("abertura lenta", NoisyPause.undo(tv = true, sinceOpenMs = 40_000, sincePictureMs = 2_000, switching = false))
        assertTrue("ainda sem imagem", NoisyPause.undo(tv = true, sinceOpenMs = 40_000, sincePictureMs = null, switching = false))
        assertTrue("troca no meio", NoisyPause.undo(tv = true, sinceOpenMs = 900_000, sincePictureMs = 890_000, switching = true))
    }

    @Test fun no_meio_do_filme_ou_no_celular_a_pausa_vale() {
        assertFalse(NoisyPause.undo(tv = true, sinceOpenMs = 900_000, sincePictureMs = 890_000, switching = false))
        assertFalse(NoisyPause.undo(tv = false, sinceOpenMs = 3_000, sincePictureMs = 500, switching = true))
    }

    /** Player de verdade : o aviso do Android logo depois de abrir. */
    private fun afterNoise(tv: Boolean): Boolean {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app.getSystemService(android.app.UiModeManager::class.java)).setCurrentModeType(if (tv) Configuration.UI_MODE_TYPE_TELEVISION else Configuration.UI_MODE_TYPE_NORMAL)
        val e = ExoEngine(app, EngineConfig(DecoderMode.AUTO, BufferPlanner.resolve(BufferPreset.BALANCED, CustomBuffer(), 256, false), isLive = false, autoFrameRate = true, userAgent = "t"))
        try {
            e.load("http://127.0.0.1:9/filme.mp4", 0)
            idle(); assertTrue(e.wantsToPlay)
            app.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
            idle()
            return e.wantsToPlay
        } finally { e.release() }
    }
    private fun idle() = repeat(10) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20)); Thread.sleep(20) }

    @Test fun player_na_tv_continua_e_no_celular_pausa() {
        assertEquals("no celular o aviso pausa mesmo : o teste é real", false, afterNoise(tv = false))
        assertEquals(true, afterNoise(tv = true))
    }
}
