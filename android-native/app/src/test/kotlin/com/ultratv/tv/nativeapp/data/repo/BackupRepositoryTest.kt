package com.ultratv.tv.nativeapp.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.db.DefaultProfileCallback
import com.ultratv.tv.nativeapp.data.db.FavoriteEntity
import com.ultratv.tv.nativeapp.data.db.ProviderDao
import com.ultratv.tv.nativeapp.data.db.ProviderEntity
import com.ultratv.tv.nativeapp.data.db.UltraDb
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.profile.InMemoryProfileStateStore
import com.ultratv.tv.nativeapp.data.profile.ProfileHiddenCategoryEntity
import com.ultratv.tv.nativeapp.data.profile.ProfilePrefEntity
import com.ultratv.tv.nativeapp.data.profile.ProfilePrefs
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.data.security.SecretBox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Trocar de aparelho sem perder nada: o que sai de um banco entra em outro, com números internos diferentes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupRepositoryTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val open = mutableListOf<UltraDb>()
    private lateinit var oldBox: SecretBox

    @Before fun key() {
        oldBox = SecretBox.shared
        val k = javax.crypto.KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        SecretBox.shared = SecretBox { k }
    }
    @After fun close() { open.forEach { it.close() }; SecretBox.shared = oldBox }

    private inner class Device {
        val db = Room.inMemoryDatabaseBuilder(ctx, UltraDb::class.java).allowMainThreadQueries().addCallback(DefaultProfileCallback()).build().also { open += it }
        val profiles = ProfileRepository(db.profileDao(), InMemoryProfileStateStore(), CoroutineScope(Dispatchers.Default))
        val prefs = UserPreferencesStore(ctx, profiles)
        val providers = ProviderDao(db.providerDao())
        val backup = BackupRepository(providers, db.favoriteDao(), db.watchHistoryDao(), profiles, db.profileDao(), prefs)
        init { runBlocking { withTimeout(5_000) { profiles.currentId.first() } } }

        suspend fun list(user: String = "ana", active: Boolean = true) =
            providers.upsert(ProviderEntity(name = "Casa", kind = "XTREAM", baseUrl = "http://servidor.invalid", username = user, password = "segredo-da-lista", active = active))
        suspend fun favs(profile: Long) = db.favoriteDao().observeAll().first().filter { it.profileId == profile }.map { "${it.kind}:${it.providerId}:${it.remoteId}" }.toSet()
        suspend fun names() = db.profileDao().observeAll().first().map { it.name }
    }

    private fun seen(pid: Long, rid: String, pos: Long, at: Long, profile: Long) =
        WatchHistoryEntity(providerId = pid, kind = "MOVIE", remoteId = rid, title = "Filme $rid", poster = null, streamUrl = "u/$rid", positionMs = pos, durationMs = 9_000, watchedAt = at, profileId = profile)

    /** Aparelho antigo: duas listas, dois perfis com coisas diferentes, Meu time, categoria escondida e uma preferência. */
    private suspend fun old(): Device = Device().apply {
        list("sobra"); val pid = list()
        val main = db.profileDao().observeAll().first().single().id
        db.profileDao().byId(main)?.let { db.profileDao().update(it.copy(name = "Ana", initial = "A")) }
        val kid = profiles.create("Léo", 7, isKids = true, pin = "1234")!!
        for (k in listOf("LIVE", "MOVIE", "SERIES")) db.favoriteDao().add(FavoriteEntity(pid, k, "f-$k", main))
        db.favoriteDao().add(FavoriteEntity(pid, "LIVE", "desenho", kid))
        db.watchHistoryDao().upsert(seen(pid, "10", 500, 100, main)); db.watchHistoryDao().upsert(seen(pid, "10", 800, 100, kid))
        db.profileDao().putPref(ProfilePrefEntity(main, ProfilePrefs.MY_TEAM, "brasileirao|Fortaleza"))
        db.profileDao().putPref(ProfilePrefEntity(main, ProfilePrefs.GUIDE_GROUP, "99"))
        db.profileDao().hide(ProfileHiddenCategoryEntity(kid, "LIVE:$pid:noticias"))
        prefs.setTextSizeForTest("large")
    }

    private suspend fun UserPreferencesStore.setTextSizeForTest(v: String) = importFromBackup(mapOf("text_size" to "s:$v"))

    @Test fun tudo_volta_em_um_aparelho_novo() = runBlocking {
        val file = old().backup.export("senha123")
        assertFalse("o arquivo não mostra a senha da lista", file.contains("segredo-da-lista"))
        val b = Device(); b.prefs.setTextSizeForTest("small")
        val r = b.backup.import(file, "senha123")
        assertEquals(2, r.newProviderIds.size); assertEquals(4, r.favorites); assertEquals(2, r.historyEntries)
        assertEquals("o perfil vazio do aparelho novo não sobra", listOf("Ana", "Léo"), b.names())
        val pid = b.providers.findByIdentity("XTREAM", "http://servidor.invalid", "ana")!!.also { assertEquals("segredo-da-lista", it.password) }.id
        val (ana, leo) = b.db.profileDao().observeAll().first().let { it[0] to it[1] }
        assertEquals("canais, filmes e séries", setOf("LIVE:$pid:f-LIVE", "MOVIE:$pid:f-MOVIE", "SERIES:$pid:f-SERIES"), b.favs(ana.id))
        assertEquals(setOf("LIVE:$pid:desenho"), b.favs(leo.id))
        assertTrue(leo.isKids); assertTrue("o código do perfil continua valendo", b.profiles.verifyPin(leo.id, "1234"))
        assertEquals(500L, b.db.watchHistoryDao().positionFor(ana.id, pid, "MOVIE", "10")); assertEquals(800L, b.db.watchHistoryDao().positionFor(leo.id, pid, "MOVIE", "10"))
        val p = b.db.profileDao().observePrefs(ana.id).first().associate { it.key to it.value }
        assertEquals("brasileirao|Fortaleza", p[ProfilePrefs.MY_TEAM]); assertNull(p[ProfilePrefs.GUIDE_GROUP])
        assertEquals(listOf("LIVE:$pid:noticias"), b.db.profileDao().observeHidden(leo.id).first())
        assertEquals("s:large", b.prefs.exportForBackup()["text_size"])
    }

    @Test fun senha_errada_e_arquivo_estranho_nao_mudam_nada() = runBlocking {
        val file = old().backup.export("senha123")
        val b = Device(); val pid = b.list("bia"); b.db.favoriteDao().add(FavoriteEntity(pid, "LIVE", "meu", b.profiles.currentIdNow))
        for ((text, pass) in listOf(file to "outra99", file to "", "não é json" to "senha123", "{}" to "senha123", """{"version":9,"providers":[]}""" to "senha123"))
            assertTrue(runCatching { b.backup.import(text, pass) }.isFailure)
        assertTrue(runCatching { b.backup.import(file, "outra99") }.exceptionOrNull() is javax.crypto.AEADBadTagException)
        assertEquals(1, b.db.profileDao().count()); assertEquals(setOf("LIVE:$pid:meu"), b.favs(b.profiles.currentIdNow))
        assertNull(b.providers.findByIdentity("XTREAM", "http://servidor.invalid", "ana"))
    }

    @Test fun aparelho_em_uso_so_ganha_coisas() = runBlocking {
        val file = old().backup.export("senha123")
        val b = Device(); val mine = b.list("bia"); val me = b.profiles.currentIdNow; val myName = b.names().single()
        b.db.favoriteDao().add(FavoriteEntity(mine, "LIVE", "meu", me))
        b.backup.import(file, "senha123")
        assertEquals(listOf(myName, "Ana", "Léo"), b.names())
        assertEquals("favoritos de quem já estava", setOf("LIVE:$mine:meu"), b.favs(me))
        assertEquals("a lista em uso continua a ativa", mine, b.providers.firstActiveId())
        // De novo: nada duplica.
        val again = b.backup.import(file, "senha123")
        assertTrue(again.newProviderIds.isEmpty()); assertEquals(0, again.historyEntries); assertEquals(3, b.db.profileDao().count())
    }

    @Test fun o_que_foi_visto_depois_do_backup_vale_mais() = runBlocking {
        val a = old(); val file = a.backup.export("senha123")
        val pid = a.providers.findByIdentity("XTREAM", "http://servidor.invalid", "ana")!!.id
        val ana = a.db.profileDao().observeAll().first().first().id
        a.db.watchHistoryDao().upsert(seen(pid, "10", 7_000, 999, ana))
        a.backup.import(file, "senha123")
        assertEquals(7_000L, a.db.watchHistoryDao().positionFor(ana, pid, "MOVIE", "10"))
    }

    @Test fun arquivo_da_versao_antiga_ainda_abre() = runBlocking {
        val b = Device()
        val r = b.backup.import("""{"version":1,"providers":[{"name":"Casa","kind":"XTREAM","baseUrl":"http://servidor.invalid","username":"ana","password":"x","active":true}],
            "favorites":[{"providerKey":"XTREAM|http://servidor.invalid|ana","kind":"MOVIE","remoteId":"1"}],
            "history":[{"providerKey":"XTREAM|http://servidor.invalid|ana","kind":"MOVIE","remoteId":"1","title":"F","poster":null,"streamUrl":"u","positionMs":5,"durationMs":9,"watchedAt":1,"parentRemoteId":null}]}""")
        assertEquals(1, r.favorites); assertEquals(1, r.historyEntries)
        assertEquals(setOf("MOVIE:${r.newProviderIds.single()}:1"), b.favs(b.profiles.currentIdNow))
    }

    @Test fun segredos_do_aparelho_ficam_de_fora() = runBlocking {
        val a = Device()
        a.prefs.importFromBackup(mapOf("worker_base_url" to "s:https://x.invalid", "config_password" to "s:abc", "zap_vertical" to "b:true", "buffer_seconds" to "i:40", "estranha" to "z:1"))
        val out = a.prefs.exportForBackup()
        assertEquals("b:true", out["zap_vertical"]); assertEquals("i:40", out["buffer_seconds"])
        assertTrue(listOf("worker_base_url", "config_password", "estranha").none { it in out })
    }

    @Test fun codigoDaCasa_vaiNoBackup() = runBlocking {
        val store = Device().prefs
        store.setHomeCode(" Casa-1234 ")
        val out = store.exportForBackup()
        store.setHomeCode("")
        store.importFromBackup(out)
        org.junit.Assert.assertEquals("Casa-1234", store.homeCode.first())
        store.setHomeCode("")
    }
}
