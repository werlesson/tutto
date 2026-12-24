package com.ultratv.tv.nativeapp.data.tmdb

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.config.DeviceTokenStore
import com.ultratv.tv.nativeapp.data.db.UltraDb
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.profile.InMemoryProfileStateStore
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** O app fala com o TMDB pela função, sem chave nenhuma; e os testes nunca chegam à internet. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TmdbGatewayTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()

    private fun gateway(function: String?): TmdbGateway {
        val db = Room.inMemoryDatabaseBuilder(ctx, UltraDb::class.java).allowMainThreadQueries().build()
        val profiles = ProfileRepository(db.profileDao(), InMemoryProfileStateStore(), CoroutineScope(Dispatchers.Default))
        return TmdbGateway(DeviceTokenStore(ctx), UserPreferencesStore(ctx, profiles), function)
    }

    @Test fun pede_a_funcao_sem_chave_nem_identificacao() = runBlocking {
        val g = gateway("https://funcao.invalid")
        val r = g.request("movie/603?language=pt-BR")!!
        assertTrue(g.enabled)
        assertEquals("https://funcao.invalid/api/tmdb/movie/603?language=pt-BR", r.url.toString())
        assertEquals("nenhum cabeçalho próprio", 0, r.headers.size)
    }

    @Test fun sem_endereco_fica_desligado() = runBlocking {
        val g = gateway(null)
        assertFalse(g.enabled); assertNull(g.request("movie/603"))
    }

    @Test fun so_https_e_nunca_nos_testes() {
        assertEquals("https://f.invalid", TmdbGateway.address("https://f.invalid/", "Amazon/AFTKA"))
        assertNull(TmdbGateway.address("http://f.invalid", "Amazon/AFTKA"))
        assertNull(TmdbGateway.address("", "Amazon/AFTKA"))
        assertNull(TmdbGateway.address("https://f.invalid", "robolectric"))
    }
}
