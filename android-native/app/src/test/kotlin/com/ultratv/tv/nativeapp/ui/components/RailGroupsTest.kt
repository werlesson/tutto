package com.ultratv.tv.nativeapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** Partes do menu: tudo o que se assiste em cima, os ajustes embaixo. */
class RailGroupsTest {
    private fun routes(sport: Boolean, g: RailGroup) = railItemsFor(sport).filter { it.group == g }.map { it.route }

    @Test fun semEsportes() {
        assertEquals(listOf("home", "live", "movies", "series", "favorites", "my-space"), routes(false, RailGroup.MAIN))
        assertEquals(listOf("settings"), routes(false, RailGroup.FOOT))
    }

    @Test fun esportes_depoisDeAoVivo() =
        assertEquals(listOf("home", "live", "sport", "movies", "series", "favorites", "my-space"), routes(true, RailGroup.MAIN))
}
