package com.ultratv.tv.nativeapp.data.remote

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.net.Socket

/** Página do backup no celular: chave obrigatória, senha obrigatória ao salvar, e um arquivo grande pela rede. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhoneBackupTest {
    private val key = "a1b2c3d4e5f60718293a4b5c6d7e8f90"
    private val calls = mutableListOf<String>()
    private var answer = PhoneBackupActions.Restore.OK
    private val router = PhoneBackupRouter(key, "pt", object : PhoneBackupActions {
        override suspend fun save(password: String): String { calls += "save:$password"; return "ARQUIVO" }
        override suspend fun restore(text: String, password: String): PhoneBackupActions.Restore { calls += "restore:${text.length}:$password"; return answer }
    })

    private fun call(method: String, path: String, k: String? = key, body: String = "") =
        runBlocking { router.handle(HttpRequest(method, path, emptyMap(), if (k != null) mapOf("x-key" to k) else emptyMap(), body)) }
    private fun json(vararg f: Pair<String, String>) = JSONObject(f.toMap()).toString()
    private fun error(r: HttpResponse) = JSONObject(String(r.body)).optString("error")

    @Test fun sem_a_chave_do_qr_nada_acontece() {
        for (k in listOf(null, "outra")) {
            assertEquals(401, call("GET", PhoneBackupRouter.PATH, k).status)
            assertEquals(401, call("POST", PhoneBackupRouter.SAVE, k, json("pass" to "senha12345")).status)
            assertEquals(401, call("POST", PhoneBackupRouter.RESTORE, k, json("pass" to "senha12345", "data" to "x")).status)
        }
        assertTrue(calls.isEmpty())
    }

    @Test fun salvar_exige_senha() {
        assertEquals("short", error(call("POST", PhoneBackupRouter.SAVE, body = json("pass" to "senha1234"))))
        assertTrue(calls.isEmpty())
        val r = call("POST", PhoneBackupRouter.SAVE, body = json("pass" to "senha12345"))
        assertEquals(200, r.status); assertEquals("ARQUIVO", String(r.body)); assertEquals(listOf("save:senha12345"), calls)
        assertEquals("um link não basta para baixar", 404, call("GET", PhoneBackupRouter.SAVE).status)
    }

    @Test fun restaurar_diz_o_que_deu_errado() {
        val b = json("pass" to "senha12345", "data" to "abc")
        assertEquals(200, call("POST", PhoneBackupRouter.RESTORE, body = b).status)
        answer = PhoneBackupActions.Restore.BAD_PASSWORD; assertEquals("pass", error(call("POST", PhoneBackupRouter.RESTORE, body = b)))
        answer = PhoneBackupActions.Restore.BAD_FILE; assertEquals("file", error(call("POST", PhoneBackupRouter.RESTORE, body = b)))
        assertEquals(400, call("POST", PhoneBackupRouter.RESTORE, body = "não é json").status)
    }

    @Test fun pagina_completa_em_cada_idioma() {
        val html = String(call("GET", PhoneBackupRouter.PATH).body)
        assertTrue(html.contains("Baixar backup") && html.contains("""lang="pt""""))
        for (l in listOf("pt", "en", "es", "xx")) assertFalse(l, PhoneBackupPage.html(l).let { it.contains("{{") || it.contains("__") || it.contains("src=") })
    }

    @Test fun arquivo_grande_passa_so_no_servidor_do_backup() {
        val body = json("pass" to "senha12345", "data" to "x".repeat(1_500_000))
        fun send(max: Int): String = RemoteServer(router, InetAddress.getByName("127.0.0.1"), firstPort = 18800, maxBody = max).use { srv ->
            srv.start()
            Socket(InetAddress.getByName("127.0.0.1"), srv.port).use { s ->
                s.soTimeout = 10_000
                val head = "POST ${PhoneBackupRouter.RESTORE} HTTP/1.1\r\nX-Key: $key\r\nContent-Length: ${body.length}\r\n\r\n"
                runCatching { s.getOutputStream().apply { write(head.toByteArray()); write(body.toByteArray()); flush() } }
                runCatching { String(s.getInputStream().readBytes()) }.getOrDefault("")
            }
        }
        assertTrue(send(PhoneBackupRouter.MAX_BYTES).startsWith("HTTP/1.1 200"))
        assertEquals(listOf("restore:1500000:senha12345"), calls)
        send(HttpParser.MAX_BODY)
        assertEquals("o servidor comum recusa", 1, calls.size)
    }
}
