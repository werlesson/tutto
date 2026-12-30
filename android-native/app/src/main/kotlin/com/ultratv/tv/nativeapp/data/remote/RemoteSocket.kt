package com.ultratv.tv.nativeapp.data.remote

import java.io.DataInputStream
import java.io.EOFException
import java.io.InputStream
import java.security.MessageDigest

/** O que a página « Apontar » manda, já conferido. As distâncias são frações da largura da tela. */
sealed interface PointerMsg {
    data class Move(val dx: Float, val dy: Float) : PointerMsg
    /** Dois dedos: rolar. */
    data class Scroll(val dx: Float, val dy: Float) : PointerMsg
    /** Dedo segurando (ou soltou) a área grande. */
    data class Hold(val on: Boolean) : PointerMsg
    data object Tap : PointerMsg
    data object Center : PointerMsg
    data class Key(val key: RemoteKey) : PointerMsg
    /** Só mantém a conexão viva. */
    data object Ping : PointerMsg

    companion object {
        private const val MAX_STEP = 0.5f

        /** « m 0.01 -0.02 », « s 0 0.1 », « h » e « u » (segura, solta), « t », « c », « k up », « p ». Qualquer outra coisa é ignorada (null). */
        fun parse(text: String): PointerMsg? {
            val p = text.split(' ')
            return when {
                (p[0] == "m" || p[0] == "s") && p.size == 3 -> {
                    val dx = p[1].toFloatOrNull(); val dy = p[2].toFloatOrNull()
                    if (dx == null || dy == null || !dx.isFinite() || !dy.isFinite()) null
                    else { val x = dx.coerceIn(-MAX_STEP, MAX_STEP); val y = dy.coerceIn(-MAX_STEP, MAX_STEP); if (p[0] == "m") Move(x, y) else Scroll(x, y) }
                }
                p[0] == "k" && p.size == 2 -> (RemoteCommands.parse(p[1]) as? RemoteAction.Key)?.let { Key(it.key) }
                p.size != 1 -> null
                p[0] == "t" -> Tap
                p[0] == "c" -> Center
                p[0] == "h" -> Hold(true)
                p[0] == "u" -> Hold(false)
                p[0] == "p" -> Ping
                else -> null
            }
        }
    }
}

/** Quem recebe as mensagens de um celular conectado pela rota `/ws`. */
interface SocketHandler {
    /** Chave certa e pedido vindo da nossa própria página. */
    fun allows(req: HttpRequest): Boolean
    fun opened() {}
    fun message(text: String)
    fun closed()
}

/** WebSocket (RFC 6455) só no sentido que interessa: textos curtos do celular para a TV. */
object WebSocket {
    const val MAX_TEXT = 125
    private const val GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"

    fun isUpgrade(req: HttpRequest) = req.method == "GET" && req.headers["upgrade"].equals("websocket", ignoreCase = true) && !req.headers["sec-websocket-key"].isNullOrBlank()

    fun accept(key: String): String = base64(MessageDigest.getInstance("SHA-1").digest((key.trim() + GUID).toByteArray(Charsets.ISO_8859_1)))

    fun handshake(req: HttpRequest): ByteArray =
        "HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: ${accept(req.headers.getValue("sec-websocket-key"))}\r\n\r\n".toByteArray(Charsets.ISO_8859_1)

    /** Lê até o celular sair. Mensagem grande, fragmentada ou sem máscara encerra a conexão. */
    fun read(input: InputStream, onText: (String) -> Unit) {
        val d = DataInputStream(input)
        while (true) {
            val b0 = try { d.readUnsignedByte() } catch (_: EOFException) { return }
            val b1 = d.readUnsignedByte()
            val size = b1 and 0x7F
            if (b0 and 0x80 == 0 || b1 and 0x80 == 0 || size > MAX_TEXT) return
            val mask = ByteArray(4).also(d::readFully)
            val data = ByteArray(size).also(d::readFully)
            for (i in data.indices) data[i] = (data[i].toInt() xor mask[i and 3].toInt()).toByte()
            when (b0 and 0x0F) {
                1 -> onText(String(data, Charsets.UTF_8))
                9, 10 -> Unit   // ping e pong: nada a fazer
                else -> return
            }
        }
    }

    /** À mão: java.util.Base64 não existe no Android 7.1, e android.util.Base64 não existe nos testes. */
    private fun base64(b: ByteArray): String {
        val abc = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        return buildString {
            for (i in b.indices step 3) {
                val n = (0..2).fold(0) { a, j -> (a shl 8) or (b.getOrElse(i + j) { 0 }.toInt() and 0xFF) }
                for (j in 0..3) append(if (i + j > b.size) '=' else abc[(n shr (18 - 6 * j)) and 63])
            }
        }
    }
}

/** Do celular para a tela: move o cursor, clica e repassa as setas. */
class PointerSocket(
    private val token: () -> String,
    private val bus: RemoteBus,
    /** true do primeiro celular conectado até o último sair. */
    private val inUse: (Boolean) -> Unit = {},
) : SocketHandler {
    private var phones = 0

    override fun opened() = synchronized(this) { if (++phones == 1) inUse(true) }

    override fun allows(req: HttpRequest): Boolean {
        if (!RemoteRouter.sameToken(req.query["k"], token())) return false
        val host = req.headers["host"] ?: return false
        return req.headers["origin"]?.substringAfter("://") == host
    }

    override fun message(text: String) {
        when (val m = PointerMsg.parse(text)) {
            is PointerMsg.Move -> bus.movePointer(m.dx, m.dy)
            is PointerMsg.Scroll -> bus.scroll(m.dx, m.dy)
            is PointerMsg.Hold -> bus.holdPointer(m.on)
            PointerMsg.Tap -> bus.tap()
            PointerMsg.Center -> bus.centerPointer()
            is PointerMsg.Key -> { bus.hidePointer(); bus.send(RemoteAction.Key(m.key)) }
            PointerMsg.Ping, null -> Unit
        }
    }

    override fun closed() { bus.hidePointer(); synchronized(this) { if (--phones == 0) inUse(false) } }
}
