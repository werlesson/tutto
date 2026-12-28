package com.ultratv.tv.nativeapp.ui.player.engine

import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.adaptive.NetworkMonitor
import com.ultratv.tv.nativeapp.adaptive.ResolvedPlayback
import com.ultratv.tv.nativeapp.data.m3u.DrmScheme
import com.ultratv.tv.nativeapp.data.m3u.StreamProps
import com.ultratv.tv.nativeapp.data.stalker.StreamOpen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Troca de player: o próximo só nasce depois que o anterior devolve o decodificador ([DecoderGate]). */
@OptIn(ExperimentalCoroutinesApi::class)
@androidx.media3.common.util.UnstableApi
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PlaybackSessionHandoverTest {

    private class FakeEngine(override val kind: EngineKind, override val config: EngineConfig) : PlayerEngine {
        val loads = mutableListOf<String>()
        var released = false
        var progress = -1L
        override fun loadProgress() = progress
        val bus = MutableSharedFlow<EngineEvent>(extraBufferCapacity = 16)
        override val view: View = View(ApplicationProvider.getApplicationContext())
        override val events = bus
        override fun load(url: String, startPositionMs: Long) { loads += url }
        override fun loadProtected(url: String, startPositionMs: Long, props: StreamProps) { loads += url }
        override val supportsProtected get() = kind == EngineKind.EXO
        override fun play() {}
        override fun pause() {}
        override fun seekTo(ms: Long) {}
        override val isPlaying = true
        override val positionMs = 0L
        override val durationMs = -1L
        override fun audioTracks() = emptyList<TrackInfo>()
        override fun subtitleTracks() = emptyList<TrackInfo>()
        override fun selectAudio(id: String) {}
        override fun selectSubtitle(id: String?) {}
        override fun setAspect(mode: AspectMode) {}
        override fun setSpeed(speed: Float) {}
        override val hasVideo = true
        override fun limitQuality(maxHeight: Int, maxBitrateBps: Int?) {}
        override fun stats() = EngineStats()
        override fun release() { released = true }
    }

    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val buffer = BufferPlanner.resolve(BufferPreset.AUTO, CustomBuffer(), 192, lowRam = false)
    private fun settings(e: EngineChoice) = ResolvedPlayback(
        engine = e, decoder = DecoderMode.AUTO, buffer = buffer, bufferPreset = BufferPreset.AUTO,
        maxVideoHeight = 0, maxVideoBitrateBps = null, preferH264 = false,
        manualEngine = false, manualDecoder = false, manualBuffer = false,
    )
    private val scope = TestScope(StandardTestDispatcher())
    private val created = mutableListOf<FakeEngine>()

    private val memory = InMemoryChannelPlaybackMemory()
    private val gate = DecoderGate { scope.testScheduler.currentTime }
    private val fg = com.ultratv.tv.nativeapp.ui.common.AppForeground
    private val wasVisible = fg.visible

    @org.junit.Before fun begin() { fg.visible = true }
    @After fun end() { scope.cancel(); fg.visible = wasVisible }

    private val wv = StreamProps(DrmScheme.WIDEVINE, "https://lic.invalid/wv")

    private fun session(choice: EngineChoice = EngineChoice.AUTO, live: Boolean = true) = PlaybackSession(
        ctx, scope, FrameLayout(ctx), { settings(choice) }, memory, NetworkMonitor(ctx),
        isLive = live, autoFrameRate = false, userAgent = "test",
        propsLookup = { k -> if (k == "1:p") wv else null },
        drmPrecheck = { null },   // Robolectric n'a pas de Widevine : le contrôle réel refuserait avant tout moteur
        opener = { StreamOpen(if (it.startsWith("stalker://")) "http://portal.invalid/real.ts" else it) },
        decoderGate = gate,
        engineFactory = { k, c -> FakeEngine(k, c).also { created += it } },
    )

    private fun emit(e: EngineEvent) { created.last().bus.tryEmit(e); scope.runCurrent() }
    private fun elapse(ms: Long) { scope.advanceTimeBy(ms); scope.runCurrent() }

    @Test fun semLiberacaoEmCurso_abreNaHora() {
        session().start("http://a/1.ts", "1:a"); scope.runCurrent()
        assertEquals(1, created.size)
    }

    @Test fun filmeAindaFechando_canalEspera() {
        val filme = gate.begin()
        val s = session(); s.start("http://a/1.ts", "1:a"); elapse(1_000)
        assertEquals(0, created.size); assertEquals(Phase.LOADING, s.state.value.phase)
        filme.done(); scope.runCurrent()
        assertEquals(listOf("http://a/1.ts"), created.single().loads)
    }

    @Test fun trocaDuranteAEspera_abreSoOUltimo() {
        val filme = gate.begin()
        val s = session(); s.start("http://a/1.ts", "1:a"); elapse(200)
        s.start("http://a/2.ts", "1:b"); elapse(200)
        filme.done(); scope.runCurrent()
        assertEquals(listOf("http://a/2.ts"), created.single().loads)
    }

    @Test fun saiuDuranteAEspera_nadaAbre() {
        val filme = gate.begin()
        val s = session(); s.start("http://a/1.ts", "1:a"); elapse(200)
        s.release(); filme.done(); elapse(5_000)
        assertEquals(0, created.size)
    }

    @Test fun appFechadoDuranteAEspera_abreNaVolta() {
        val filme = gate.begin()
        session().start("http://a/1.ts", "1:a"); elapse(200)
        fg.visible = false; filme.done(); elapse(5_000)
        assertEquals(0, created.size)
        fg.visible = true; scope.runCurrent()
        assertEquals(1, created.size)
    }

    private fun reservaFunciona(preso: Boolean): Combo? {
        if (preso) gate.begin()
        val s = session(); s.start("http://a/1.ts", "1:a"); elapse(3_100)
        assertEquals(1, created.size)
        emit(EngineEvent.Error(PlayErrorKind.DECODER)); elapse(100)
        assertEquals(DecoderMode.SOFTWARE, created.last().config.decoder)
        emit(EngineEvent.FirstFrame); elapse(6_000)
        return memory.combo("1:a")
    }

    @Test fun decodificadorPreso_reservaNaoFicaGravada() { assertEquals(null, reservaFunciona(preso = true)) }

    @Test fun decodificadorLivre_reservaFicaGravada() { assertEquals(Combo(EngineKind.EXO, DecoderMode.SOFTWARE), reservaFunciona(preso = false)) }
}
