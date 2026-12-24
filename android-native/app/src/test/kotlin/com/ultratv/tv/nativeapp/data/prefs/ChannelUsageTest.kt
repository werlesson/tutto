package com.ultratv.tv.nativeapp.data.prefs

import com.ultratv.tv.nativeapp.ui.catalog.CatalogFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelUsageTest {
    private val day = 86_400_000L
    private fun watch(m: Map<String, ChannelUsage.Score>, rid: String, minutes: Double, at: Long, pid: Long = 1, prof: Long = 1) = ChannelUsage.add(m, ChannelUsage.key(prof, pid, rid), minutes, at)

    @Test fun mais_vistos_primeiro_so_desta_fonte_e_deste_perfil() {
        var m = emptyMap<String, ChannelUsage.Score>()
        m = watch(m, "a", 30.0, 0); m = watch(m, "b", 90.0, 0); m = watch(m, "passagem", 3.0, 0)
        m = watch(m, "outra", 500.0, 0, pid = 2); m = watch(m, "filho", 500.0, 0, prof = 2)
        assertEquals(listOf("b", "a"), ChannelUsage.top(m, 1, 1, 0, 10))
        assertEquals(listOf("outra"), ChannelUsage.top(m, 1, 2, 0, 10))
    }

    @Test fun o_que_deixou_de_ver_perde_o_lugar() {
        var m = watch(emptyMap(), "antigo", 100.0, 0)
        m = watch(m, "novo", 60.0, 60 * day)
        assertEquals(listOf("novo", "antigo"), ChannelUsage.top(m, 1, 1, 60 * day, 10))
        assertEquals(25.0, ChannelUsage.now(m.getValue(ChannelUsage.key(1, 1, "antigo")), 60 * day), 0.01)
    }

    @Test fun tamanho_limitado_e_ida_e_volta() {
        var m = emptyMap<String, ChannelUsage.Score>()
        repeat(320) { m = watch(m, "c$it", 1.0 + it, 0) }
        assertEquals(ChannelUsage.MAX, m.size); assertTrue(ChannelUsage.key(1, 1, "c0") !in m)
        assertEquals(ChannelUsage.Score(12.5, 7), ChannelUsage.decode(ChannelUsage.encode(ChannelUsage.Score(12.5, 7))))
        assertNull(ChannelUsage.decode("x"))
    }

    private data class T(val n: String, val r: Double?, val y: Int?, val a: Long)
    @Test fun filtro_vale_tambem_dentro_de_uma_lista() {
        val l = listOf(T("c", 6.0, 2024, 1), T("a", 8.5, 1995, 3), T("b", null, null, 2))
        fun f(x: CatalogFilter) = x.applyTo(l, { it.r }, { it.y }, { it.a }, { it.n }).joinToString("") { it.n }
        assertEquals("cab", f(CatalogFilter()))
        assertEquals("a", f(CatalogFilter(minRating = 7)))
        assertEquals("c", f(CatalogFilter(period = CatalogFilter.Period.Y2020S)))
        assertEquals("a", f(CatalogFilter(period = CatalogFilter.Period.Y1990S)))
        assertEquals("abc", f(CatalogFilter(sort = CatalogFilter.Sort.TITLE)))
        assertEquals("abc", f(CatalogFilter(sort = CatalogFilter.Sort.RECENT)))
    }
}
