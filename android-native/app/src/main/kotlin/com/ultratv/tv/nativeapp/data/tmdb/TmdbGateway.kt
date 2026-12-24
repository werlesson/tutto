package com.ultratv.tv.nativeapp.data.tmdb

import com.ultratv.tv.nativeapp.BuildConfig
import com.ultratv.tv.nativeapp.data.config.DeviceTokenStore
import com.ultratv.tv.nativeapp.data.config.WorkerUrl
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import kotlinx.coroutines.flow.first
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Por onde o app chega ao TMDB: a função do Tutto+ (pasta servidor/ do repositório), que guarda a chave. O app não tem chave nenhuma.
 * Um aparelho associado a um servidor próprio, no modelo do Ultra TV, continua usando o dele.
 *
 * Vão para fora só o título, o ano e o identificador do TMDB. Nunca a lista, o servidor, o usuário ou a senha.
 */
@Singleton
class TmdbGateway internal constructor(private val tokens: DeviceTokenStore, private val prefs: UserPreferencesStore, private val function: String?) {
    @Inject constructor(tokens: DeviceTokenStore, prefs: UserPreferencesStore) : this(tokens, prefs, address(BuildConfig.TMDB_FUNCAO, android.os.Build.FINGERPRINT))

    val enabled: Boolean get() = function != null || tokens.isPaired

    /** Pedido pronto para [pathAndQuery] (« movie/603?language=pt-BR »); null = nenhum caminho configurado. */
    suspend fun request(pathAndQuery: String): Request? {
        val token = tokens.token()
        if (token != null) {
            val base = WorkerUrl.normalize(WorkerUrl.resolve(prefs.flow.first().workerBaseUrl), BuildConfig.DEBUG)
            if (base != null) return Request.Builder().url("$base/api/tmdb/$pathAndQuery").header("Authorization", "Bearer $token").get().build()
        }
        return function?.let { Request.Builder().url("$it/api/tmdb/$pathAndQuery").get().build() }
    }

    companion object {
        /** Site do Tutto+ na Vercel: a função do TMDB e a página « Entrar pelo celular ». */
        val site: String? get() = address(BuildConfig.TMDB_FUNCAO, android.os.Build.FINGERPRINT)

        /** Só https. Desligado nos testes automáticos, que não podem consultar a internet. */
        internal fun address(raw: String, fingerprint: String?): String? =
            if (fingerprint == null || fingerprint == "robolectric") null else WorkerUrl.normalize(raw, allowCleartext = false)
    }
}
