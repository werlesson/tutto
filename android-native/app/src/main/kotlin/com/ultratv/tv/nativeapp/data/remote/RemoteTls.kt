package com.ultratv.tv.nativeapp.data.remote

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.math.BigInteger
import java.net.InetAddress
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext

/**
 * Certificado feito pela própria TV, só para a rede de casa. O navegador do celular só libera o sensor de movimento em
 * HTTPS, e ninguém emite certificado para um endereço como 192.168.0.15: por isso o celular mostra um aviso no primeiro acesso.
 */
class RemoteCert(val key: PrivateKey, val cert: X509Certificate) {

    /** Ainda serve para este endereço, com pelo menos [marginMs] de validade pela frente. */
    fun fits(ip: String, nowMs: Long, marginMs: Long = 30 * DAY): Boolean =
        nowMs >= cert.notBefore.time && nowMs + marginMs < cert.notAfter.time &&
            cert.subjectAlternativeNames.orEmpty().any { it.size > 1 && it[1] == ip }

    fun sslContext(): SSLContext {
        val pass = CharArray(0)
        val ks = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null, null); setKeyEntry("tutto", key, pass, arrayOf(cert)) }
        val km = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply { init(ks, pass) }
        return SSLContext.getInstance("TLS").apply { init(km.keyManagers, null, null) }
    }

    fun toBytes(): ByteArray = ByteArrayOutputStream().also { o ->
        DataOutputStream(o).run { for (b in listOf(key.encoded, cert.encoded)) { writeInt(b.size); write(b) } }
    }.toByteArray()

    companion object {
        const val DAY = 86_400_000L

        fun fromBytes(raw: ByteArray): RemoteCert {
            val d = DataInputStream(ByteArrayInputStream(raw))
            fun next(): ByteArray { val n = d.readInt(); require(n in 1..8192); return ByteArray(n).also(d::readFully) }
            return RemoteCert(KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(next())), parse(next()))
        }

        /** Chave nova (P-256) e certificado assinado por ela mesma, válido 1 ano para [ip]. */
        fun create(ip: InetAddress, nowMs: Long): RemoteCert {
            val pair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
            val name = seq(tlv(0x31, seq(oid("2.5.4.3"), tlv(0x0C, "Tutto+".toByteArray()))))
            val algo = seq(oid("1.2.840.10045.4.3.2"))   // ecdsa-with-SHA256
            val serial = BigInteger(64, SecureRandom()).setBit(63)
            val ext = seq(
                extension("2.5.29.19", seq()),                                  // não é uma autoridade: não vale para outros sites
                extension("2.5.29.37", seq(oid("1.3.6.1.5.5.7.3.1"))),          // só servidor
                extension("2.5.29.17", seq(tlv(0x87, ip.address))),             // o endereço da TV
            )
            val body = seq(
                tlv(0xA0, tlv(0x02, byteArrayOf(2))), tlv(0x02, serial.toByteArray()), algo, name,
                seq(time(nowMs - DAY), time(nowMs + 365 * DAY)), name, pair.public.encoded, tlv(0xA3, ext),
            )
            val sign = Signature.getInstance("SHA256withECDSA").run { initSign(pair.private); update(body); sign() }
            return RemoteCert(pair.private, parse(seq(body, algo, tlv(0x03, byteArrayOf(0) + sign))))
        }

        private fun parse(der: ByteArray) = CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(der)) as X509Certificate

        // ── DER: o mínimo para um certificado, sem biblioteca a mais ──
        private fun tlv(tag: Int, v: ByteArray): ByteArray {
            val n = v.size
            val len = when {
                n < 0x80 -> byteArrayOf(n.toByte())
                n < 0x100 -> byteArrayOf(0x81.toByte(), n.toByte())
                else -> byteArrayOf(0x82.toByte(), (n shr 8).toByte(), n.toByte())
            }
            return byteArrayOf(tag.toByte()) + len + v
        }
        private fun seq(vararg parts: ByteArray) = tlv(0x30, parts.fold(ByteArray(0)) { a, b -> a + b })
        private fun extension(id: String, value: ByteArray) = seq(oid(id), tlv(0x04, value))
        private fun time(ms: Long) = tlv(0x17, SimpleDateFormat("yyMMddHHmmss'Z'", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(ms)).toByteArray())
        private fun oid(id: String): ByteArray {
            val n = id.split('.').map { it.toInt() }
            val out = ByteArrayOutputStream().apply { write(n[0] * 40 + n[1]) }
            for (v in n.drop(2)) {
                var shift = 28
                while (shift > 0 && v shr shift == 0) shift -= 7
                while (shift >= 0) { out.write(((v shr shift) and 0x7F) or (if (shift > 0) 0x80 else 0)); shift -= 7 }
            }
            return tlv(0x06, out.toByteArray())
        }
    }
}

/** O que o controle pelo celular pede ao aparelho. Guarda o certificado na área privada do app: assim o aviso do celular não volta a cada abertura, só se o endereço da TV mudar. */
@Singleton
class RemoteDevice @Inject constructor(@ApplicationContext private val ctx: Context) {
    fun forAddress(ip: InetAddress, nowMs: Long = System.currentTimeMillis()): RemoteCert {
        val f = File(ctx.noBackupFilesDir, "controle-tls")
        runCatching { RemoteCert.fromBytes(f.readBytes()) }.getOrNull()?.takeIf { it.fits(ip.hostAddress.orEmpty(), nowMs) }?.let { return it }
        return RemoteCert.create(ip, nowMs).also { c -> runCatching { f.writeBytes(c.toBytes()) } }
    }

    /** Sem isto, o Wi-Fi da TV cochila entre um pacote e outro, e o cursor anda aos trancos. Só com um celular conectado. */
    @Suppress("DEPRECATION")
    private val wifi by lazy {
        val mode = if (android.os.Build.VERSION.SDK_INT >= 29) android.net.wifi.WifiManager.WIFI_MODE_FULL_LOW_LATENCY else android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF
        (ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager).createWifiLock(mode, "tutto:controle").apply { setReferenceCounted(false) }
    }

    fun icon(): ByteArray? = runCatching { ctx.resources.openRawResource(com.ultratv.tv.nativeapp.R.raw.controle_icone).use { it.readBytes() } }.getOrNull()

    fun quickWifi(on: Boolean) { runCatching { if (on) wifi.acquire() else if (wifi.isHeld) wifi.release() } }
}
