package com.ultratv.tv.nativeapp.data.xmltv

import com.ultratv.tv.nativeapp.data.db.EpgTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Identificadores reais do guia do Brasil (epgshare01, BR1 e BR2) contra nomes comuns nas listas. */
class ExtraEpgBrasilTest {
    private fun match(local: String, feedId: String, country: String? = null) =
        ExtraEpg.Resolver(listOf(EpgTitle(1, local, null, country))).resolve(feedId, emptyList()).isNotEmpty()

    @Test fun desativadoPorPadrao_eSoGuiasDoBrasil() {
        assertEquals("", ExtraEpg.DEFAULT)
        assertTrue(ExtraEpg.OPTIONS.all { it.second.startsWith("Brasil") && it.first.startsWith("https://") })
    }

    @Test fun nomesDaLista_achamOCanalDoGuia() {
        for ((local, feed) in listOf(
            "SporTV FHD" to "São.Paulo/SP..SporTV.br",
            "BR: SporTV HD" to "São.Paulo/SP..SporTV.HD.³.br",
            "BR | SPORTV 2 FHD H265" to "São.Paulo/SP..SporTV.2.HD.³.br",
            "SporTV HD²" to "SporTV.br",
            "Premiere 3 HD" to "São.Paulo/SP..PREMIERE.HD.3.³.br",
            "Premiere 6" to "Belo.Horizonte/MG..Premiere.6.br",
            "Premiere FHD" to "São.Paulo/SP..Premiere.Clubes.HD.br",
            "ESPN 4 HD" to "São.Paulo/SP..Espn.4.br",
            "Globo SP FHD" to "São.Paulo/SP..Globo.HD.br",
            "Globo News" to "São.Paulo/SP..GloboNews.HD.³.br",
            "RecordTV HD" to "Record.TV.br",
            "Record TV SP" to "São.Paulo/SP..Record.HD.br",
            "RedeTV! HD" to "São.Paulo/SP..Rede.TV.HD.br",
            "BandSports" to "São.Paulo/SP..Band.Sports.HD.³.br",
            "TNT Series" to "São.Paulo/SP..TNT.SÉRIES.HD.br",
        )) assertTrue("$local deveria receber $feed", match(local, feed))
    }

    @Test fun canaisParecidos_naoSeMisturam() {
        for ((local, feed) in listOf(
            "SporTV 3 HD" to "São.Paulo/SP..SporTV.HD.³.br",
            "SporTV 2" to "São.Paulo/SP..SporTV.br",
            "Premiere 2" to "São.Paulo/SP..PREMIERE.HD.3.³.br",
            "HBO 2" to "São.Paulo/SP..HBO.HD.³.br",
            "Globo RJ" to "São.Paulo/SP..Globo.br",
            "Band News" to "São.Paulo/SP..Band.br",
        )) assertTrue("$local não deveria receber $feed", !match(local, feed))
        assertTrue("canal de Portugal", !match("SBT", "São.Paulo/SP..SBT.br", "PT"))
    }
}
