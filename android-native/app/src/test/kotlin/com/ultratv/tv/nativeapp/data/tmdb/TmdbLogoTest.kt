package com.ultratv.tv.nativeapp.data.tmdb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])   // outra versão na mesma rodada impede as telas de carregar
class TmdbLogoTest {
    @Test fun soCaminhoSimplesDePng() {
        assertEquals("/aB_9-x.png", TmdbImages.logoPath("""{"logo":"/aB_9-x.png"}"""))
        for (r in listOf("""{"logo":null}""", "{}", "nada", """{"logo":"https://x/y.png"}""", """{"logo":"/../y.png"}""", """{"logo":"/y.svg"}""")) assertNull(r, TmdbImages.logoPath(r))
        assertEquals("https://image.tmdb.org/t/p/w500/a.png", TmdbImages.logo("/a.png"))
    }
}
