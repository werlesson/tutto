package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.db.EpgEntity
import com.ultratv.tv.nativeapp.data.db.UltraDb
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

private const val H = 3_600_000L

/** « Altas Horas » de sábado 22:40 a domingo 22:40 aparecia no ar ao meio-dia de domingo. */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class EpgSanityDaoTest {
    @Test fun programaDe24h_naoEstaNoAr_eOSeguinteContinua() = runBlocking {
        val db = androidx.room.Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), UltraDb::class.java).allowMainThreadQueries().build()
        val now = 100 * H
        db.channelDao().upsertAll(listOf(ChannelEntity(providerId = 1, remoteId = "a", name = "GLOBO BELEM HD", logo = null, categoryId = null, streamUrl = "ua")))
        val id = db.channelDao().byRemoteId(1, "a")!!.id
        db.epgDao().upsertAll(listOf(
            EpgEntity(channelId = id, title = "Altas Horas", description = null, startMs = now - 14 * H, endMs = now + 10 * H),
            EpgEntity(channelId = id, title = "Altas Horas", description = null, startMs = now + 10 * H, endMs = now + 12 * H),
            EpgEntity(channelId = id, title = "Desfile", description = null, startMs = now + 12 * H, endMs = now + 20 * H),
        ))
        assertEquals(listOf(now + 10 * H, now + 12 * H), db.epgDao().rangeForChannels(listOf(id), now, now + 24 * H).map { it.startMs })
        assertEquals(listOf(id), db.epgDao().overlongNow(listOf(id), now))
        assertEquals(emptyList<Long>(), db.epgDao().overlongNow(listOf(id), now + 11 * H))
        db.close()
    }
}
