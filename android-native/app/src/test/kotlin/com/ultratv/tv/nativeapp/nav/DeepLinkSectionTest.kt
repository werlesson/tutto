package com.ultratv.tv.nativeapp.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Liens profonds de rubrique (contrat Kairo) : tutto://home|live|guide|movies|series, catégorie du direct facultative. */
class DeepLinkSectionTest {
    @Test fun rubriques_valides() {
        assertEquals(DeepLink.OpenSection(Routes.HOME), DeepLink.parse("tutto://home"))
        assertEquals(DeepLink.OpenSection(Routes.LIVE), DeepLink.parse("tutto://live"))
        assertEquals(DeepLink.OpenSection(Routes.GUIDE), DeepLink.parse("tutto://guide"))
        assertEquals(DeepLink.OpenSection(Routes.MOVIES), DeepLink.parse("tutto://movies"))
        assertEquals(DeepLink.OpenSection(Routes.SERIES), DeepLink.parse("tutto://series"))
        // Barre oblique finale tolérée.
        assertEquals(DeepLink.OpenSection(Routes.MOVIES), DeepLink.parse("tutto://movies/"))
    }

    @Test fun categorie_du_direct_decodee() {
        assertEquals(DeepLink.OpenSection(Routes.LIVE, "12"), DeepLink.parse("tutto://live?category=12"))
        assertEquals(DeepLink.OpenSection(Routes.LIVE, "Sport & Info/FR"), DeepLink.parse(DeepLink.liveCategory("Sport & Info/FR")))
        // Catégorie vide ou paramètre étranger : la liste des chaînes, sans catégorie.
        assertEquals(DeepLink.OpenSection(Routes.LIVE), DeepLink.parse("tutto://live?category="))
        assertEquals(DeepLink.OpenSection(Routes.LIVE), DeepLink.parse("tutto://live?x=1"))
        assertEquals(DeepLink.OpenSection(Routes.LIVE, "100%"), DeepLink.parse("tutto://live?category=100%25"))
    }

    @Test fun constructeurs_aller_retour() {
        assertEquals("tutto://home", DeepLink.section(Routes.HOME))
        listOf(Routes.HOME, Routes.LIVE, Routes.GUIDE, Routes.MOVIES, Routes.SERIES).forEach {
            assertEquals(DeepLink.OpenSection(it), DeepLink.parse(DeepLink.section(it)))
        }
    }

    @Test fun liens_existants_inchanges() {
        assertEquals(DeepLink.PlayLive(1, "2"), DeepLink.parse("tutto://live/1/2"))
        assertEquals(DeepLink.OpenSeries(1, "2"), DeepLink.parse("tutto://series/1/2"))
        assertNull(DeepLink.parse("tutto://live/1"))
    }

    @Test fun lien_inconnu_ou_mal_forme_ouvre_l_accueil() {
        val home = DeepLink.OpenSection(Routes.HOME)
        listOf(
            "tutto://inconnu", "tutto://inconnu/1/2", "tutto://live/1", "tutto://live/abc/2",
            "tutto://search?q=", "tutto://", "tutto:", "tutto://%zz", "tutto://live/1/%", "tutto:// espace",
            "TUTTO://rien", "tutto://settings", "tutto://player?url=http%3A%2F%2Fx",
        ).forEach { assertEquals(it, home, DeepLink.resolve(it)) }
    }

    @Test fun lien_valide_resolu_tel_quel() {
        assertEquals(DeepLink.OpenSection(Routes.GUIDE), DeepLink.resolve("tutto://guide"))
        assertEquals(DeepLink.PlayLive(3, "a b"), DeepLink.resolve(DeepLink.live(3, "a b")))
    }

    @Test fun autre_schema_ou_vide_ignore() {
        assertNull(DeepLink.resolve(null))
        assertNull(DeepLink.resolve(""))
        assertNull(DeepLink.resolve("https://exemple.test/home"))
    }

    @Test fun routes_de_rubrique_reconnues() {
        assertTrue(DeepLink.isSectionRoute(Routes.LIVE))
        assertTrue(!DeepLink.isSectionRoute(Routes.movieDetail(3)))
    }
}
