package com.ultratv.tv.nativeapp.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Selos dos cartazes : só o que a lista diz, nas formas usadas pelas listas brasileiras. */
class PosterTagsTest {
    @Test fun audio_formasDasListas() {
        for (n in listOf("Matrix [L]", "Matrix (1999) [L]", "Matrix (Legendado)", "Matrix - Legendado", "Matrix LEG", "FILMES | LEGENDADOS")) assertEquals(n, PosterTag.SUBBED, PosterTags.sound(n))
        for (n in listOf("Matrix [DUB]", "Matrix (Dublado)", "Matrix DUB", "Filmes Dublados")) assertEquals(n, PosterTag.DUBBED, PosterTags.sound(n))
        for (n in listOf("Matrix (Dual Áudio)", "Matrix [DUAL]", "Filmes Dublados e Legendados", "Matrix dual-audio")) assertEquals(n, PosterTag.DUAL, PosterTags.sound(n))
    }

    @Test fun audio_naoInventa() {
        for (n in listOf("Matrix", "Dual (2022)", "DUAL (2022)", "BROKEN LEG", "Legado", "A Lenda", "Legend", "Dublin", "", null)) assertNull(n, PosterTags.sound(n))
    }

    @Test fun novo_soComDataDeVerdade() {
        val now = 1_798_000_000L; val day = 86_400L
        assertTrue(PosterTags.isNew(now - 3 * day, now))
        assertFalse(PosterTags.isNew(now - 20 * day, now))
        assertFalse("código do filme, não data", PosterTags.isNew(48_213L, now))
        assertFalse("data no futuro", PosterTags.isNew(now + 40 * day, now))
        assertTrue(PosterTags.newMeansSomething(recent = 30, total = 1_000))
        assertFalse("a operadora recadastrou a lista", PosterTags.newMeansSomething(recent = 900, total = 1_000))
        assertFalse(PosterTags.newMeansSomething(0, 0))
    }

    @Test fun selosDeUmTitulo() {
        assertEquals(listOf(PosterTag.NEW, PosterTag.SUBBED, PosterTag.UHD), PosterTags.of("Matrix 4K [L]", null, isNew = true))
        assertEquals("a categoria também conta", listOf(PosterTag.SUBBED), PosterTags.of("Matrix", "Filmes | Legendados", isNew = false))
        assertEquals("o nome vale mais que a categoria", listOf(PosterTag.DUBBED), PosterTags.of("Matrix (Dublado)", "Filmes | Legendados", isNew = false))
        assertEquals("existe outra cópia sem legenda", emptyList<PosterTag>(), PosterTags.of("Matrix [L]", null, isNew = false, otherCopyNotSubbed = true))
        assertEquals(emptyList<PosterTag>(), PosterTags.of("Matrix HD", "Ação", isNew = false))
    }

    @Test fun nomeSemAMarca() {
        assertEquals("Matrix", PosterTags.withoutSoundMark("Matrix [L]"))
        assertEquals("Matrix", PosterTags.withoutSoundMark("Matrix (Legendado)"))
        assertEquals("Matrix", PosterTags.withoutSoundMark("Matrix - Dublado"))
        assertEquals("O Homem Dublado", PosterTags.withoutSoundMark("O Homem Dublado"))
        assertEquals("Matrix", TitleCleaner.cleanUncached("Matrix [L]", live = false).title)
        assertEquals("[L]", PosterTags.withoutSoundMark("[L]"))
    }
}
