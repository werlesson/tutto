package com.ultratv.tv.nativeapp.ui.player.engine

import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.adaptive.NetworkMonitor
import com.ultratv.tv.nativeapp.adaptive.ResolvedPlayback
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Filme ou episódio: toda reabertura do mesmo título continua de onde a pessoa estava. */
@OptIn(ExperimentalCoroutinesApi::class)
@androidx.media3.common.util.UnstableApi
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PlaybackSessionPositionTest {

    private class FakeEngine(override val kind: EngineKind, override val config: EngineConfig) : PlayerEngine {
        val starts = mutableListOf<Long>()
        val bus = MutableSharedFlow<EngineEvent>(extraBufferCapacity = 16)
        override val view: View = View(ApplicationProvider.getApplicationContext())
        override val events = bus
        override val reusable: Boolean get() = true
        override fun load(url: String, startPositionMs: Long) { starts += startPositionMs }
        override fun play() {}
        override fun pause() {}
        override fun seekTo(ms: Long) {}
        override val isPlaying = true
        override var positionMs = 0L
        override var durationMs = -1L
        override fun audioTracks() = emptyList<TrackInfo>()
        override fun subtitleTracks() = emptyList<TrackInfo>()
        override fun selectAudio(id: String) {}
        override fun selectSubtitle(id: String?) {}
        override fun setAspect(mode: AspectMode) {}
        override fun setSpeed(speed: Float) {}
        override val hasVideo = true
        override fun limitQuality(maxHeight: Int, maxBitrateBps: Int?) {}
        override fun stats() = EngineStats()
        var released = false
        override fun release() { released = true }
    }

    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val buffer = BufferPlanner.resolve(BufferPreset.AUTO, CustomBuffer(), 192, lowRam = false)
    private val settings = ResolvedPlayback(
        engine = EngineChoice.EXO, decoder = DecoderMode.AUTO, buffer = buffer, bufferPreset = BufferPreset.AUTO,
        maxVideoHeight = 0, maxVideoBitrateBps = null, preferH264 = false,
        manualEngine = false, manualDecoder = false, manualBuffer = false,
    )
    private val scope = TestScope(StandardTestDispatcher())

    @org.junit.Before fun visible() { com.ultratv.tv.nativeapp.ui.common.AppForeground.visible = true }
    @org.junit.After fun hidden() { com.ultratv.tv.nativeapp.ui.common.AppForeground.visible = false; scope.cancel() }
    private val created = mutableListOf<FakeEngine>()

    private val memo = LiveEngineMemo()
    private val memory = InMemoryChannelPlaybackMemory()

    private fun session(isLive: Boolean = true, choice: EngineChoice = EngineChoice.EXO) = PlaybackSession(
        ctx, scope, FrameLayout(ctx), { settings.copy(engine = choice) }, memory, NetworkMonitor(ctx),
        isLive = isLive, autoFrameRate = false, userAgent = "test",
        engineFactory = { k, c -> FakeEngine(k, c).also { created += it } },
        liveEngineMemo = memo,
    )

    private fun emit(e: EngineEvent) { created.last().bus.tryEmit(e); scope.runCurrent() }
    private fun elapse(ms: Long) { scope.advanceTimeBy(ms); scope.runCurrent() }
    private val min = 60_000L

    /** Filme aberto em [from] e já com imagem em [at], de duas horas. */
    private fun watching(from: Long, at: Long, choice: EngineChoice = EngineChoice.EXO): PlaybackSession {
        val s = session(isLive = false, choice = choice)
        s.start("http://a/filme.mkv", "1:a", from); scope.runCurrent()
        emit(EngineEvent.FirstFrame)
        created.last().apply { positionMs = at; durationMs = 120 * min }
        return s
    }

    @Test fun queda_da_rede_continua_de_onde_estava() {
        watching(0, 60 * min)
        emit(EngineEvent.Error(PlayErrorKind.NETWORK, null)); elapse(2_000)
        assertEquals(2, created.size)
        assertEquals(listOf(60 * min), created.last().starts)
    }

    @Test fun tentar_de_novo_na_tela_de_erro_continua_dali() {
        val s = watching(10 * min, 60 * min)
        emit(EngineEvent.Error(PlayErrorKind.NETWORK, null)); elapse(2_000)
        emit(EngineEvent.Error(PlayErrorKind.NETWORK, null)); elapse(2_000)      // sem imagem: acabou a tentativa automática
        assertEquals(Phase.ERROR, s.state.value.phase)
        s.retry(); scope.runCurrent()
        assertEquals(listOf(60 * min), created.last().starts)
    }

    @Test fun trocar_buffer_ou_player_nao_perde_o_ponto() {
        val s = watching(0, 30 * min, EngineChoice.AUTO)
        s.setBufferPreset(BufferPreset.STABLE); scope.runCurrent()
        assertEquals(listOf(30 * min), created.last().starts)
        created.last().positionMs = 40 * min
        s.switchTo(Combo(EngineKind.VLC, DecoderMode.AUTO)); scope.runCurrent()
        assertEquals(EngineKind.VLC, created.last().kind)
        assertEquals(listOf(40 * min), created.last().starts)
    }

    @Test fun sair_do_app_fecha_a_conexao_e_voltar_continua_dali() {
        val s = watching(0, 60 * min)
        s.standBy(); elapse(10 * min)
        assertEquals(true, created.single().released)
        assertEquals(null, s.engine)
        s.wake(); scope.runCurrent()
        assertEquals(2, created.size)
        assertEquals(listOf(60 * min), created.last().starts)
    }

    @Test fun canal_ao_vivo_nao_reconecta_em_segundo_plano() {
        val s = session()
        s.start("http://a/canal.ts", "1:c"); scope.runCurrent()
        emit(EngineEvent.FirstFrame)
        s.standBy(); elapse(10 * min)
        assertEquals(1, created.size)
        assertEquals(true, created.single().released)
        s.wake(); scope.runCurrent()
        assertEquals(2, created.size)
        s.wake(); scope.runCurrent()
        assertEquals("acordar duas vezes abre uma vez so", 2, created.size)
        s.release()
    }

    @Test fun abertura_pedida_em_segundo_plano_espera_a_volta() {
        val s = session(isLive = false)
        s.standBy()
        s.start("http://a/filme.mkv", "1:a", 5 * min); elapse(min)
        assertEquals(0, created.size)
        s.wake(); scope.runCurrent()
        assertEquals(listOf(5 * min), created.single().starts)
    }

    @Test fun outro_titulo_nao_herda_o_ponto_do_anterior() {
        val s = watching(0, 60 * min)
        s.start("http://a/outro.mkv", "1:b", 5 * min); scope.runCurrent()
        assertEquals(listOf(5 * min), created.last().starts)
    }

    @Test fun cortado_no_meio_e_erro_e_nao_fim() {
        val s = watching(0, 60 * min)
        emit(EngineEvent.Ended)
        assertEquals(Phase.ERROR, s.state.value.phase)
        elapse(60_000)
        assertEquals("nada de tentar sozinho sem parar", 1, created.size)
        s.retry(); scope.runCurrent()
        assertEquals(listOf(60 * min), created.last().starts)
    }

    @Test fun fim_de_verdade_continua_sendo_fim() {
        val s = watching(0, 119 * min)
        emit(EngineEvent.Ended)
        assertEquals(Phase.ENDED, s.state.value.phase)
    }
}
