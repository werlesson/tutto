package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.FavoriteDao
import com.ultratv.tv.nativeapp.data.db.FavoriteEntity
import com.ultratv.tv.nativeapp.data.db.ProviderDao
import com.ultratv.tv.nativeapp.data.db.ProviderEntity
import com.ultratv.tv.nativeapp.data.db.WatchHistoryDao
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.profile.ProfileDao
import com.ultratv.tv.nativeapp.data.profile.ProfileEntity
import com.ultratv.tv.nativeapp.data.profile.ProfileHiddenCategoryEntity
import com.ultratv.tv.nativeapp.data.profile.ProfilePrefEntity
import com.ultratv.tv.nativeapp.data.profile.ProfilePrefs
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.data.profile.ProfileRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Backup e restauração: listas (com usuário e senha), perfis, favoritos de canais, filmes e séries, histórico, preferências e Meu time.
 * O catálogo e o guia ficam de fora: a sincronização os baixa de novo.
 *
 * Restaurar só acrescenta: nada do que já está no aparelho é apagado. Tudo é lido e conferido antes da primeira escrita, então senha
 * errada ou arquivo estragado não muda nada.
 *
 * Formato 2 (Tutto+ 1.1.0). O formato 1 guardava só filmes e séries favoritos do perfil atual; continua sendo lido.
 */
@Singleton
class BackupRepository @Inject constructor(
    private val providerDao: ProviderDao,
    private val favoriteDao: FavoriteDao,
    private val historyDao: WatchHistoryDao,
    private val profiles: ProfileRepository,
    private val profileDao: ProfileDao,
    private val prefs: UserPreferencesStore,
) {
    @Serializable
    data class Bundle(
        val version: Int = CURRENT_VERSION,
        val exportedAt: Long = System.currentTimeMillis(),
        val providers: List<Provider> = emptyList(),
        /** Formato 1: perfil atual. No formato 2 ficam vazios, e cada perfil traz os seus. */
        val favorites: List<Favorite> = emptyList(),
        val history: List<History> = emptyList(),
        val profiles: List<Profile> = emptyList(),
        val prefs: Map<String, String> = emptyMap(),
    )

    @Serializable
    data class Provider(
        val name: String, val kind: String, val baseUrl: String,
        val username: String, val password: String, val active: Boolean,
    )

    @Serializable
    data class Favorite(val providerKey: String, val kind: String, val remoteId: String)

    @Serializable
    data class History(
        val providerKey: String, val kind: String, val remoteId: String,
        val title: String, val poster: String?, val streamUrl: String,
        val positionMs: Long, val durationMs: Long, val watchedAt: Long,
        val parentRemoteId: String?,
    )

    @Serializable
    data class HiddenCategory(val providerKey: String, val kind: String, val remoteId: String)

    @Serializable
    data class Profile(
        val name: String, val color: Int, val isKids: Boolean = false, val pinHash: String? = null,
        val prefs: Map<String, String> = emptyMap(),
        val hidden: List<HiddenCategory> = emptyList(),
        val favorites: List<Favorite> = emptyList(),
        val history: List<History> = emptyList(),
    )

    companion object {
        const val CURRENT_VERSION = 2
        private const val HISTORY_MAX = 500
        private val FAVORITE_KINDS = setOf("LIVE", "MOVIE", "SERIES")
    }

    private val json = Json { ignoreUnknownKeys = true }

    /** O que será gravado no arquivo. Com [password], criptografado (AES-GCM): o arquivo leva a senha da lista. */
    suspend fun export(password: String? = null): String = withContext(Dispatchers.Default) {
        val plain = exportPlain()
        if (password.isNullOrEmpty()) plain else BackupCrypto.wrap(plain, password)
    }

    /** A mesma lista em outro aparelho tem outro número interno: tudo é ligado por tipo, endereço e usuário. */
    private fun keyOf(p: ProviderEntity) = "${p.kind}|${p.baseUrl}|${p.username}"

    private suspend fun exportPlain(): String {
        val providers = providerDao.observeAll().first()
        val keyById = providers.associate { it.id to keyOf(it) }
        val favorites = favoriteDao.observeAll().first().groupBy { it.profileId }
        val hidden = profileDao.allHidden().groupBy { it.profileId }
        val bundle = Bundle(
            providers = providers.map { Provider(it.name, it.kind, it.baseUrl, it.username, it.password, it.active) },
            profiles = profileDao.observeAll().first().map { p ->
                Profile(
                    name = p.name, color = p.color, isKids = p.isKids, pinHash = p.pinHash,
                    // O último grupo aberto no Guia é um número interno da lista, sem serventia em outro aparelho.
                    prefs = profileDao.observePrefs(p.id).first().filter { it.key != ProfilePrefs.GUIDE_GROUP }.associate { it.key to it.value },
                    hidden = hidden[p.id].orEmpty().mapNotNull { h -> hiddenOf(h.categoryKey, keyById) },
                    favorites = favorites[p.id].orEmpty().mapNotNull { f -> keyById[f.providerId]?.let { Favorite(it, f.kind, f.remoteId) } },
                    history = providers.flatMap { historyDao.observeRecent(p.id, it.id, HISTORY_MAX).first() }.sortedByDescending { it.watchedAt }.take(HISTORY_MAX).mapNotNull { h ->
                        keyById[h.providerId]?.let { History(it, h.kind, h.remoteId, h.title, h.poster, h.streamUrl, h.positionMs, h.durationMs, h.watchedAt, h.parentRemoteId) }
                    },
                )
            },
            prefs = prefs.exportForBackup(),
        )
        return json.encodeToString(Bundle.serializer(), bundle)
    }

    /** « LIVE:7:sport » (o número é interno da lista) para um formato que vale em outro aparelho. */
    private fun hiddenOf(key: String, keyById: Map<Long, String>): HiddenCategory? {
        val parts = key.split(':', limit = 3)
        val provider = parts.getOrNull(1)?.toLongOrNull()?.let { keyById[it] } ?: return null
        return HiddenCategory(provider, parts[0], parts.getOrNull(2) ?: return null)
    }

    /**
     * Restaura um arquivo. Lança uma exceção, sem ter mudado nada, se a senha estiver errada (AEADBadTagException) ou se o arquivo não
     * for um backup que este app entende.
     */
    suspend fun import(text: String, password: String? = null): RestoreResult = withContext(Dispatchers.Default) {
        val bundle = json.decodeFromString(Bundle.serializer(), BackupCrypto.unwrap(text, password))
        require(bundle.version in 1..CURRENT_VERSION) { "Unsupported backup version ${bundle.version}" }
        require(bundle.providers.isNotEmpty() || bundle.profiles.isNotEmpty()) { "Empty backup" }

        val added = mutableListOf<Long>()
        val ids = HashMap<String, Long>()
        val hadActive = providerDao.firstActiveId() != null
        for (p in bundle.providers) {
            val id = providerDao.findByIdentity(p.kind, p.baseUrl, p.username)?.id ?: providerDao.upsert(
                // Uma lista já em uso no aparelho continua sendo a ativa.
                ProviderEntity(name = p.name, kind = p.kind, baseUrl = p.baseUrl, username = p.username, password = p.password, active = p.active && !hadActive),
            ).also { added += it }
            ids["${p.kind}|${p.baseUrl}|${p.username}"] = id
        }

        var favs = 0
        var hist = 0
        suspend fun put(profileId: Long, favorites: List<Favorite>, history: List<History>) {
            for (f in favorites) {
                val pid = ids[f.providerKey] ?: continue
                if (f.kind !in FAVORITE_KINDS) continue
                favoriteDao.add(FavoriteEntity(providerId = pid, kind = f.kind, remoteId = f.remoteId, profileId = profileId)); favs++
            }
            for (h in history) {
                val pid = ids[h.providerKey] ?: continue
                // Visto aqui depois do backup: vale o ponto deste aparelho.
                if ((historyDao.get(profileId, pid, h.kind, h.remoteId)?.watchedAt ?: 0L) >= h.watchedAt) continue
                historyDao.upsert(
                    WatchHistoryEntity(
                        providerId = pid, kind = h.kind, remoteId = h.remoteId, title = h.title, poster = h.poster, streamUrl = h.streamUrl,
                        positionMs = h.positionMs, durationMs = h.durationMs, watchedAt = h.watchedAt, parentRemoteId = h.parentRemoteId, profileId = profileId,
                    ),
                )
                hist++
            }
        }

        put(profiles.currentIdNow, bundle.favorites, bundle.history)
        // Aparelho novo: um perfil só, sem nada dentro. O primeiro perfil do arquivo toma o lugar dele, em vez de sobrar um vazio.
        val before = profileDao.observeAll().first()
        val blank = before.singleOrNull()?.takeIf { p -> favoriteDao.observeAll().first().none { it.profileId == p.id } && added.size == ids.size && !hadActive }
        for ((i, p) in bundle.profiles.withIndex()) {
            val id = profileFor(p, if (i == 0) blank else null) ?: continue
            for ((k, v) in p.prefs) profileDao.putPref(ProfilePrefEntity(id, k, v))
            for (h in p.hidden) ids[h.providerKey]?.let { profileDao.hide(ProfileHiddenCategoryEntity(id, "${h.kind}:$it:${h.remoteId}")) }
            put(id, p.favorites, p.history)
        }
        if (bundle.prefs.isNotEmpty()) prefs.importFromBackup(bundle.prefs)
        RestoreResult(providers = bundle.providers.size, favorites = favs, historyEntries = hist, profiles = bundle.profiles.size, newProviderIds = added)
    }

    /** Perfil de mesmo nome, ou o vazio do aparelho novo, ou um perfil criado agora; null = já há perfis demais. */
    private suspend fun profileFor(p: Profile, blank: ProfileEntity?): Long? {
        val name = ProfileRules.cleanName(p.name).ifBlank { return null }
        val same = profileDao.observeAll().first().firstOrNull { it.name.equals(name, ignoreCase = true) }
        // Um perfil que já existia aqui mantém o seu código e continua sendo (ou não) infantil.
        if (same != null && same.id != blank?.id) return same.id
        if (blank != null) {
            profileDao.update(blank.copy(name = name, color = p.color, initial = ProfileRules.initialOf(name), isKids = p.isKids, pinHash = p.pinHash))
            return blank.id
        }
        val id = profiles.create(name, p.color, p.isKids) ?: return null
        if (p.pinHash != null) profileDao.byId(id)?.let { profileDao.update(it.copy(pinHash = p.pinHash)) }
        return id
    }

    data class RestoreResult(
        val providers: Int, val favorites: Int, val historyEntries: Int, val profiles: Int = 0,
        /** Listas que não existiam neste aparelho: precisam ser sincronizadas. */
        val newProviderIds: List<Long> = emptyList(),
    )
}
