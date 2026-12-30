package com.ultratv.tv.nativeapp.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.net.InetAddress
import java.security.KeyStore
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManagerFactory

/** Apontar pelo celular: certificado da TV, conexão contínua e cursor. */
class PointTest {
    private val token = "a".repeat(32)
    private val home = InetAddress.getByName("127.0.0.1")
    private val now = System.currentTimeMillis()

    private fun frame(text: String, op: Int = 1): ByteArray {
        val mask = byteArrayOf(1, 2, 3, 4); val b = text.toByteArray()
        return byteArrayOf((0x80 or op).toByte(), (0x80 or b.size).toByte()) + mask + ByteArray(b.size) { (b[it].toInt() xor mask[it and 3].toInt()).toByte() }
    }

    @Test fun certificado_valeParaOEndereco_eSobreviveAoArquivo() {
        val c = RemoteCert.fromBytes(RemoteCert.create(InetAddress.getByName("192.168.0.15"), now).toBytes())
        c.cert.verify(c.cert.publicKey)
        assertEquals(-1, c.cert.basicConstraints)   // não é autoridade
        assertTrue(c.fits("192.168.0.15", now))
        assertFalse("outro endereço", c.fits("192.168.0.16", now))
        assertFalse("quase vencido", c.fits("192.168.0.15", now + 340 * RemoteCert.DAY))
    }

    @Test fun mensagens_soAsConhecidas() {
        assertEquals(PointerMsg.Move(0.01f, -0.02f), PointerMsg.parse("m 0.01 -0.02"))
        assertEquals(PointerMsg.Move(0.5f, -0.5f), PointerMsg.parse("m 9 -9"))
        assertEquals(PointerMsg.Scroll(0f, 0.1f), PointerMsg.parse("s 0 0.1"))
        assertEquals(PointerMsg.Hold(true), PointerMsg.parse("h")); assertEquals(PointerMsg.Hold(false), PointerMsg.parse("u"))
        assertEquals(PointerMsg.Tap, PointerMsg.parse("t"))
        assertEquals(PointerMsg.Key(RemoteKey.BACK), PointerMsg.parse("k back"))
        for (bad in listOf("", "m", "m 1", "m NaN 0", "m Infinity 0", "m a b", "k playpause", "k", "t t", "x")) assertNull(bad, PointerMsg.parse(bad))
    }

    @Test fun websocket_exemploDaNorma_eLimites() {
        assertEquals("s3pPLMBiTxaQ9kYGzzhZRbK+xOo=", WebSocket.accept("dGhlIHNhbXBsZSBub25jZQ=="))
        val got = mutableListOf<String>()
        WebSocket.read(ByteArrayInputStream(frame("t") + frame("", 9) + frame("c") + frame("", 8) + frame("depois")), got::add)
        assertEquals(listOf("t", "c"), got)
        got.clear()
        WebSocket.read(ByteArrayInputStream(byteArrayOf(0x81.toByte(), 1, 't'.code.toByte())), got::add)   // sem máscara
        assertTrue(got.isEmpty())
    }

    @Test fun cursor_naoSaiDaTela_ePrimeiroToqueSoMostra() {
        val bus = RemoteBus()
        bus.tap(); assertTrue(bus.pointer.value.shown)
        repeat(5) { bus.movePointer(0.5f, 0.5f) }
        assertEquals(RemotePointer(1f, 1f, true), bus.pointer.value)
        bus.centerPointer(); bus.movePointer(0.09f, 0.09f)
        assertEquals(0.59f, bus.pointer.value.x, 0.001f); assertEquals(0.66f, bus.pointer.value.y, 0.001f)
    }

    @Test fun borda_soComODedoSegurando_eAceleraAosPoucos() {
        val p = RemotePointer(0.4f, 1f, shown = true, held = true)
        assertEquals(0 to 1, PointerMath.edge(p)); assertEquals(1 to -1, PointerMath.edge(p.copy(x = 1f, y = 0f)))
        assertNull(PointerMath.edge(p.copy(held = false))); assertNull(PointerMath.edge(p.copy(shown = false))); assertNull(PointerMath.edge(p.copy(y = 0.9f)))
        assertTrue(PointerMath.edgeSpeed(0) < PointerMath.edgeSpeed(700)); assertEquals(PointerMath.edgeSpeed(1500), PointerMath.edgeSpeed(9000), 0f)
        assertTrue(PointerMath.glide(16f) in 0.5f..0.8f); assertTrue(PointerMath.glide(16f, gap = 0.1f) in 0.85f..1f)
    }

    @Test fun wifiRapido_doPrimeiroCelularAoUltimo() {
        val uses = mutableListOf<Boolean>(); val s = PointerSocket({ token }, RemoteBus(), uses::add)
        s.opened(); s.opened(); s.closed(); assertEquals(listOf(true), uses); s.closed(); assertEquals(listOf(true, false), uses)
    }

    @Test fun pagina_semMarcadorSobrando_emTodasAsLinguas() {
        for (l in listOf("pt", "en", "fr", "es", "ar", "xx")) assertFalse(l, RemotePage.html(l, 8776, point = true, key = token).contains("__"))
    }

    @Test fun socket_exigeChaveEOrigemDaPropriaPagina() {
        val s = PointerSocket({ token }, RemoteBus())
        fun req(k: String?, origin: String?) = HttpRequest("GET", "/ws", if (k == null) emptyMap() else mapOf("k" to k), buildMap { put("host", "192.168.0.15:8776"); if (origin != null) put("origin", origin) }, "")
        assertTrue(s.allows(req(token, "https://192.168.0.15:8776")))
        assertFalse(s.allows(req("b".repeat(32), "https://192.168.0.15:8776")))
        assertFalse(s.allows(req(null, "https://192.168.0.15:8776")))
        assertFalse(s.allows(req(token, "https://outro.site")))
        assertFalse(s.allows(req(token, null)))
    }

    @Test fun servidorHttps_real_moveOCursor() {
        val bus = RemoteBus(); val c = RemoteCert.create(home, now)
        RemoteServer({ RemoteRouter.json(404, org.json.JSONObject()) }, home, 18776, tls = c.sslContext(), socket = PointerSocket({ token }, bus)).use { srv ->
            srv.start()
            val trust = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null, null); setCertificateEntry("tv", c.cert) }
            val tm = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(trust) }
            val ctx = SSLContext.getInstance("TLS").apply { init(null, tm.trustManagers, null) }
            (ctx.socketFactory.createSocket(home, srv.port) as SSLSocket).use { s ->
                s.soTimeout = 5_000
                val at = "127.0.0.1:${srv.port}"
                s.outputStream.write("GET /ws?k=$token HTTP/1.1\r\nHost: $at\r\nOrigin: https://$at\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\r\n\r\n".toByteArray())
                val head = StringBuilder(); while (!head.endsWith("\r\n\r\n")) head.append(s.inputStream.read().toChar())
                assertTrue(head.toString(), head.startsWith("HTTP/1.1 101"))
                s.outputStream.write(frame("m 0.1 0")); s.outputStream.flush()
                val end = System.currentTimeMillis() + 5_000
                while (!bus.pointer.value.shown && System.currentTimeMillis() < end) Thread.sleep(10)
                assertEquals(0.6f, bus.pointer.value.x, 0.001f)
            }
        }
    }
}
