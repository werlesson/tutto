package com.ultratv.tv.nativeapp.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** « Ao vivo agora » sem favoritos: canais de verdade, e não os de 24 horas. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SuggestedChannelsTest {
    private lateinit var db: UltraDb
    @Before fun setUp() { db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), UltraDb::class.java).allowMainThreadQueries().build() }
    @After fun tearDown() { db.close() }

    private fun ch(id: Long, name: String, cat: String) =
        ChannelEntity(id = id, providerId = 1, remoteId = "$id", name = name, logo = "l.png", categoryId = cat, streamUrl = "u", num = id.toInt())

    @Test fun canais_de_24_horas_ficam_de_fora() = runBlocking {
        db.categoryDao().upsertAll(listOf(
            CategoryEntity(providerId = 1, kind = "LIVE", remoteId = "a", name = "CANAIS 24 HORAS"),
            CategoryEntity(providerId = 1, kind = "LIVE", remoteId = "b", name = "Abertos"),
        ))
        db.channelDao().upsertAll(listOf(ch(1, "Desenho Um", "a"), ch(2, "Desenho Dois", "b"), ch(3, "Filme 24h", "b"), ch(4, "Canal Aberto", "b"), ch(5, "Canal sem guia", "b")))
        db.epgDao().upsertAll(listOf(
            EpgEntity(channelId = 2, title = "Canais 24 horas", description = null, startMs = 0, endMs = 10),
            EpgEntity(channelId = 4, title = "Jornal", description = null, startMs = 0, endMs = 10),
        ))
        assertEquals(listOf(4L, 5L), db.channelDao().observeTopWithLogo(1, 40).first().map { it.id })
    }
}
