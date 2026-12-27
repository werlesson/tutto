package com.ultratv.tv.nativeapp.ui.live

import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.repo.StationRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveArrangeTest {
    private fun cat(name: String, fav: Boolean = false) = DirectCategory(name, name, 5, fav = fav)
    private val fixed = listOf(DirectCategory(CATEGORY_FAVORITES, null, 1), DirectCategory(CATEGORY_ALL, null, 928))
    private fun ch(id: Long, name: String, cat: String = "c") =
        ChannelEntity(id = id, providerId = 1, remoteId = "$id", name = name, logo = null, categoryId = cat, streamUrl = "u$id")

    @Test fun prefixoRepetidoSai() = assertEquals(
        listOf("4K", "Sbt", "Band", "Documentários"),
        liveCategoryLabels(listOf("Canais | 4K", "Canais l Sbt", "CANAIS: Band", "Canais - Documentários")),
    )

    @Test fun prefixoFicaSeDuasFicariamIguais() =
        assertEquals(listOf("Canais | Filmes", "Filmes"), liveCategoryLabels(listOf("Canais | Filmes", "Filmes")))

    @Test fun nomeQueSoComecaPorCanais_naoMuda() =
        assertEquals(listOf("Canais Infantis"), liveCategoryLabels(listOf("Canais Infantis")))

    @Test fun grupos_ordemDaListaDentroDeCadaUm() {
        val names = listOf("Area do Cliente", "Canais | 4K", "Canais | Globos Regionais", "Canais | Sbt", "Canais | Recordtv", "Canais | Documentários")
        val out = arrangeLiveCategories(fixed + names.map { cat(it) })
        assertEquals(listOf("", "", "Globos Regionais", "Sbt", "Recordtv", "4K", "Documentários", "Area do Cliente"), out.map { it.label })
        assertEquals(listOf(null, null, LiveGroup.OPEN_TV, null, null, LiveGroup.THEME, null, LiveGroup.OTHER), out.map { it.header })
    }

    @Test fun favoritaFicaEmCima() =
        assertEquals("Sbt", arrangeLiveCategories(fixed + listOf(cat("Canais | Band"), cat("Canais | Sbt", fav = true), cat("Filmes")))[2].label)

    @Test fun listaSemTvAberta_naoMudaDeLugar() {
        val foreign = fixed + listOf(cat("FR| SPORT"), cat("FR| CINEMA"))
        val out = arrangeLiveCategories(foreign)
        assertEquals(foreign, out.map { it.category })
        assertTrue(out.all { it.header == null })
    }

    @Test fun umaLinhaPorCanal_mesmoComPaginaRecarregada() {
        val rows = listOf(ch(1, "GLOBO BELEM FHD"), ch(2, "GLOBO BELEM HD"), ch(3, "GLOBO BAHIA HD"), ch(4, "GLOBO BELEM HD", cat = "outra"))
        val one = OnePerChannel()
        assertEquals(listOf(1L, 3L, 4L), rows.filter { one.keep(it) }.map { it.id })
        assertTrue(one.keep(rows[0]))
        assertFalse(one.keep(rows[1]))
    }

    @Test fun trocaDeCanal_segueALista_naQualidadeQueToca() {
        val rows = listOf(ch(1, "GLOBO AMAPA HD"), ch(2, "GLOBO BELEM FHD"), ch(3, "GLOBO BELEM HD"), ch(5, "GLOBO BAHIA HD"))
        assertEquals(listOf(1L, 3L, 5L), onePerChannel(rows, rows[2]).map { it.id })
    }

    @Test fun regiaoNoTopo() {
        val rows = listOf("AMAPA", "BAGE", "BAHIA", "BELEM", "CENTRO AMERICA", "GOIAS", "NATAL", "VERDES MARES FHD", "VERDES MARES HD")
            .mapIndexed { i, n -> ch(i + 1L, "GLOBO $n") }
        assertEquals(listOf(8L), regionPins(rows, "CE", StationRegion::ufOf).map { it.id })
        assertTrue(regionPins(rows, "", StationRegion::ufOf).isEmpty())
        assertTrue("já abre a lista", regionPins(rows, "AP", StationRegion::ufOf).isEmpty())
        assertTrue("lista curta", regionPins(rows.take(5) + rows.last(), "CE", StationRegion::ufOf).isEmpty())
    }
}
