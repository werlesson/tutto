package com.ultratv.tv.nativeapp.data.remote

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.net.Socket

/** Formulário da lista pelo celular: leitura dos campos, chave obrigatória e uma ida e volta de verdade na própria máquina. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhoneFormTest {
    private val key = "a1b2c3d4e5f60718293a4b5c6d7e8f90"
    private val got = mutableListOf<PhoneSource>()
    private val router = PhoneFormRouter(key, "pt", login = true) { got += it }

    private fun call(method: String, path: String, k: String? = key, body: String = "") =
        runBlocking { router.handle(HttpRequest(method, path, emptyMap(), if (k != null) mapOf("x-key" to k) else emptyMap(), body)) }

    private fun json(vararg f: Pair<String, String>) = JSONObject(f.toMap()).toString()

    @Test fun campos_completos_viram_a_lista() {
        val s = PhoneSourceReader.read(json("url" to " http://servidor.invalid:8080 ", "user" to "ana", "pass" to "x y", "name" to "Sala"), true).source!!
        assertEquals(PhoneSource("Sala", "http://servidor.invalid:8080", "ana", "x y"), s)
    }

    @Test fun endereco_sem_http_e_aceito() {
        assertEquals("http://servidor.invalid:8080", PhoneSourceReader.read(json("url" to "servidor.invalid:8080", "user" to "a", "pass" to "b"), true).source!!.url)
    }

    @Test fun link_inteiro_colado_preenche_usuario_e_senha() {
        val s = PhoneSourceReader.read(json("url" to "http://servidor.invalid:80/get.php?username=ana&password=segredo&type=m3u_plus"), true).source!!
        assertEquals(PhoneSource("", "http://servidor.invalid:80", "ana", "segredo"), s)
    }

    @Test fun o_que_falta_e_dito_pelo_nome_do_campo() {
        assertEquals("url", PhoneSourceReader.read(json("url" to ""), true).error)
        assertEquals("url", PhoneSourceReader.read("não é json", true).error)
        assertEquals("user", PhoneSourceReader.read(json("url" to "http://s.invalid"), true).error)
        assertEquals("pass", PhoneSourceReader.read(json("url" to "http://s.invalid", "user" to "a"), true).error)
        assertNull(PhoneSourceReader.read(json("url" to "https://s.invalid/lista.m3u"), false).error)
    }

    @Test fun sem_a_chave_do_qr_nada_e_servido() {
        assertEquals(401, call("GET", PhoneFormRouter.PATH, null).status)
        assertEquals(401, call("GET", PhoneFormRouter.PATH, "outra").status)
        assertEquals(401, call("POST", PhoneFormRouter.API, null, json("url" to "http://s.invalid", "user" to "a", "pass" to "b")).status)
        assertTrue(got.isEmpty())
    }

    @Test fun pagina_em_portugues_sem_nada_de_fora() {
        val r = call("GET", PhoneFormRouter.PATH)
        val html = String(r.body)
        assertEquals(200, r.status)
        assertTrue(html.contains("Enviar para a TV") && html.contains("""lang="pt""""))
        assertFalse(html.contains("{{") || html.contains("__"))
        assertFalse(html.contains("src=") || html.contains("https://f"))
        assertTrue(r.extraHeaders["Content-Security-Policy"]!!.contains("default-src 'none'"))
        for (l in listOf("en", "es", "xx")) assertFalse(l, PhoneFormPage.html(l, false).let { it.contains("{{") || it.contains("__") })
    }

    @Test fun envio_chega_uma_vez_e_erro_nao_chega() {
        assertEquals(400, call("POST", PhoneFormRouter.API, body = json("url" to "http://s.invalid")).status)
        assertTrue(got.isEmpty())
        assertEquals(200, call("POST", PhoneFormRouter.API, body = json("url" to "http://s.invalid", "user" to "a", "pass" to "b")).status)
        assertEquals(listOf(PhoneSource("", "http://s.invalid", "a", "b")), got)
    }

    @Test fun endereco_do_qr_leva_a_chave_so_depois_do_jogo_da_velha() {
        assertEquals("http://192.168.0.20:8790/lista?k=abc", PhoneFormHost.address(null, "192.168.0.20:8790", "abc"))
        val u = java.net.URI(PhoneFormHost.address("https://site.invalid", "192.168.0.20:8790", "abc"))
        assertEquals("o servidor só vê a página", "/entrar", u.rawPath); assertNull(u.rawQuery)
        assertEquals("t=192.168.0.20:8790&k=abc", u.rawFragment)
    }

    @Test fun ida_e_volta_pela_rede() {
        RemoteServer(router, InetAddress.getByName("127.0.0.1"), firstPort = 18790).use { srv ->
            srv.start()
            val body = json("url" to "http://s.invalid", "user" to "a", "pass" to "b")
            val out = Socket(InetAddress.getByName("127.0.0.1"), srv.port).use { s ->
                s.soTimeout = 5_000
                s.getOutputStream().write("POST ${PhoneFormRouter.API} HTTP/1.1\r\nX-Key: $key\r\nContent-Length: ${body.length}\r\n\r\n$body".toByteArray()); s.getOutputStream().flush()
                String(s.getInputStream().readBytes())
            }
            assertTrue(out, out.startsWith("HTTP/1.1 200"))
            assertEquals(1, got.size)
        }
    }
}
