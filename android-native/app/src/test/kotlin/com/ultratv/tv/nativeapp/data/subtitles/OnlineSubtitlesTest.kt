package com.ultratv.tv.nativeapp.data.subtitles

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnlineSubtitlesTest {
    @get:Rule val tmp = TemporaryFolder()
    private val server = MockWebServer()
    private var code = "Casa-1234"
    private val client by lazy { OpenSubtitlesClient(OkHttpClient(), server.url("/").toString().trimEnd('/')) { code } }
    private val hit = SubtitleHit("9", "pt-BR", "R", 1)

    @Before fun up() { server.start() }
    @After fun down() { server.shutdown() }
    private fun answer(code: Int, body: String = "") = server.enqueue(MockResponse().setResponseCode(code).setBody(body))

    @Test fun episodio_eOrdemPorIdioma() = runBlocking {
        answer(200, """{"results":[{"id":"1","language":"en","release":"A","downloads":900},{"id":"2","language":"pt-PT","release":"B","downloads":50},{"id":"3","language":"pt-BR","release":"C","downloads":5}]}""")
        val r = client.search(SubtitleQuery("Lost", season = 1, episode = 2), listOf("pt", "en"))
        assertEquals(listOf("3", "2", "1"), r.map { it.id })
        assertEquals("/api/legendas/buscar?query=Lost&languages=pt%2Cen&season=1&episode=2", server.takeRequest().path)
    }

    @Test fun semChave_desliga_eFalhaNaoViraNadaEncontrado() {
        answer(502); answer(503)
        assertThrows(java.io.IOException::class.java) { runBlocking { client.search(SubtitleQuery("X"), listOf("pt")) } }
        assertTrue(client.isAvailable())
        assertThrows(java.io.IOException::class.java) { runBlocking { client.search(SubtitleQuery("X"), listOf("pt")) } }
        assertFalse(client.isAvailable())
        assertFalse(OpenSubtitlesClient(OkHttpClient(), null) { "" }.isAvailable())
    }

    @Test fun codigoDaCasa() {
        answer(200, """{"results":[]}"""); answer(401); answer(401)
        runBlocking { client.search(SubtitleQuery("X"), listOf("pt")) }
        assertEquals("Casa-1234", server.takeRequest().getHeader("X-Tutto-Codigo"))
        assertThrows(HomeCodeException::class.java) { runBlocking { client.search(SubtitleQuery("X"), listOf("pt")) } }
        assertEquals(SubtitleDownload.Code, runBlocking { client.download(hit, tmp.root) })
        code = " "
        assertThrows(HomeCodeException::class.java) { runBlocking { client.search(SubtitleQuery("X"), listOf("pt")) } }
        assertEquals("sem código, nada sai do aparelho", 3, server.requestCount)
    }

    @Test fun baixar_eCotaDoDia() = runBlocking {
        answer(200, "1\n00:00:01,000 --> 00:00:02,000\nNão é ação"); answer(429)
        val r = client.download(hit, tmp.root) as SubtitleDownload.Ok
        assertTrue(r.file.readText().endsWith("Não é ação"))
        assertEquals(SubtitleDownload.Quota, client.download(hit, tmp.root))
    }

    @Test fun acertoDoTempo() {
        val s = "1\n00:00:01,000 --> 00:59:59,800\nÀs 10:00:00,000 ele sai"
        assertEquals("1\n00:00:01,500 --> 01:00:00,300\nÀs 10:00:00,000 ele sai", SrtShift.shift(s, 500))
        assertEquals("1\n00:00:00,000 --> 00:59:57,800\nÀs 10:00:00,000 ele sai", SrtShift.shift(s, -2_000))
    }
}
