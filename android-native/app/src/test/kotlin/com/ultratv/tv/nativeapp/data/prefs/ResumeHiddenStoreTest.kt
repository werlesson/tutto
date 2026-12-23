package com.ultratv.tv.nativeapp.data.prefs

import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeHiddenStoreTest {
    private fun film(at: Long) = WatchHistoryEntity(1, "MOVIE", "500", "Órbita Baixa", null, "u", watchedAt = at)
    private fun episode(id: String, at: Long) = WatchHistoryEntity(1, "EPISODE", id, "Os Faroleiros", null, "u", watchedAt = at, parentRemoteId = "700")

    @Test fun titulo_some_e_volta_quando_assistido_de_novo() {
        val off = mapOf(ResumeHiddenStore.keyOf(film(10)) to 20L)
        assertFalse(ResumeHiddenStore.shows(film(10), off))
        assertTrue(ResumeHiddenStore.shows(film(30), off))
        assertTrue(ResumeHiddenStore.shows(film(10), emptyMap()))
    }

    /** Tirar o episódio 4 não faz o episódio 3 aparecer no lugar. */
    @Test fun serie_sai_inteira() {
        val off = mapOf(ResumeHiddenStore.keyOf(episode("e4", 10)) to 20L)
        assertFalse(ResumeHiddenStore.shows(episode("e3", 5), off))
        assertTrue(ResumeHiddenStore.shows(episode("e5", 25), off))
    }

    @Test fun cada_perfil_tem_a_sua_fileira() {
        val off = mapOf(ResumeHiddenStore.keyOf(film(10)) to 20L)
        assertTrue(ResumeHiddenStore.shows(film(10).copy(profileId = 2), off))
    }

    @Test fun gravacao_ida_e_volta_guarda_os_mais_novos() {
        val m = (1..(ResumeHiddenStore.MAX + 5)).associate { "1|1|MOVIE|a|$it" to it.toLong() }
        val back = ResumeHiddenStore.decode(ResumeHiddenStore.encode(m))
        assertEquals(ResumeHiddenStore.MAX, back.size)
        assertEquals((ResumeHiddenStore.MAX + 5).toLong(), back["1|1|MOVIE|a|${ResumeHiddenStore.MAX + 5}"])
        assertTrue(ResumeHiddenStore.decode(setOf("lixo", "x|y")).isEmpty())
    }
}
