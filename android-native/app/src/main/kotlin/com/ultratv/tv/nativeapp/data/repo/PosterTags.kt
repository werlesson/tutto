package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.CategoryDao
import com.ultratv.tv.nativeapp.data.db.MovieDao
import com.ultratv.tv.nativeapp.data.db.MovieEntity
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import javax.inject.Inject
import javax.inject.Singleton

/** O que um cartaz pode dizer sobre o título, sempre lido da lista (nome, categoria, data de entrada). Nunca inventado. */
enum class PosterTag { NEW, UHD, DUBBED, SUBBED, DUAL }

/** Regras dos selos dos cartazes. Lógica pura, testada à parte. */
object PosterTags {
    /** Um filme é « Novo » nos 14 dias depois de entrar na lista. */
    const val NEW_DAYS = 14
    /** Se mais de um quarto da lista « acabou de entrar », a operadora recadastrou tudo : o selo não diria nada. */
    private const val NEW_SHARE_MAX = 0.25f
    /** Abaixo disto o número é um código do filme, não uma data (segundos desde 1970). */
    private const val FIRST_DATE = 1_000_000_000L
    private const val DAY = 86_400L

    private const val L = """(?<![\p{L}\p{N}])"""
    private const val E = """(?![\p{L}\p{N}])"""
    private val subWord = Regex("""(?i)${L}legendad[oa]s?$E""")
    private val dubWord = Regex("""(?i)${L}dublad[oa]s?$E""")
    private val dualWord = Regex("""(?i)${L}(?:dual[ ._-]?[aáAÁ]udio|dublad[oa]s?\s*(?:e|/|\+)\s*legendad[oa]s?)$E""")
    private val subMark = Regex("""(?i)[\[(]\s*(?:L|LEG)\s*[])]""")
    private val dubMark = Regex("""(?i)[\[(]\s*(?:D|DUB)\s*[])]""")
    private val dualMark = Regex("""(?i)[\[(]\s*(?:DUAL|D/L|DUB/LEG)\s*[])]""")
    // Siglas soltas : só em maiúsculas e num nome que também tem minúsculas (« Perna Quebrada LEG »), senão poderiam ser o título.
    private val subCaps = Regex("""${L}LEG$E""")
    private val dubCaps = Regex("""${L}DUB$E""")

    /** Áudio anunciado por um texto (nome do título ou da categoria), ou null. */
    fun sound(text: String?): PosterTag? {
        if (text.isNullOrBlank()) return null
        val mixed = text.any { it.isLowerCase() }
        return when {
            dualWord.containsMatchIn(text) || dualMark.containsMatchIn(text) -> PosterTag.DUAL
            subWord.containsMatchIn(text) || subMark.containsMatchIn(text) || (mixed && subCaps.containsMatchIn(text)) -> PosterTag.SUBBED
            dubWord.containsMatchIn(text) || dubMark.containsMatchIn(text) || (mixed && dubCaps.containsMatchIn(text)) -> PosterTag.DUBBED
            else -> null
        }
    }

    fun isNew(addedSec: Long, nowSec: Long): Boolean = addedSec > FIRST_DATE && addedSec <= nowSec + DAY && nowSec - addedSec <= NEW_DAYS * DAY
    fun newSince(nowSec: Long): Long = nowSec - NEW_DAYS * DAY
    fun newMeansSomething(recent: Int, total: Int): Boolean = total > 0 && recent <= total * NEW_SHARE_MAX

    /**
     * Selos de um título. [category] : nome da categoria dele, null quando é a que está aberta (repetir o mesmo selo em todos
     * os cartazes não ajuda). [otherCopyNotSubbed] : outra cópia do mesmo título não é legendada, então « Legendado » enganaria.
     */
    fun of(name: String, category: String?, isNew: Boolean, otherCopyNotSubbed: Boolean = false): List<PosterTag> = buildList {
        if (isNew) add(PosterTag.NEW)
        val audio = sound(name) ?: sound(category)
        if (audio != null && !(audio == PosterTag.SUBBED && otherCopyNotSubbed)) add(audio)
        if (VersionQuality.of(name, category).rank >= VersionQuality.UHD4K.rank) add(PosterTag.UHD)
    }

    /** Marca de áudio no fim do nome, que o selo já mostra : « Matrix [L] », « Matrix (Legendado) », « Matrix - Dublado ». */
    private val tail = Regex("""(?i)\s*(?:[-–|]\s*)?(?:[\[(]\s*(?:L|D|LEG|DUB|DUAL|DUAL ?[AÁaá]UDIO|LEGENDAD[OA]S?|DUBLAD[OA]S?)\s*[])]|(?<=[-–|]\s{0,2})(?:LEGENDAD[OA]|DUBLAD[OA]))\s*$""")
    fun withoutSoundMark(title: String): String = title.replace(tail, "").trim().ifEmpty { title }
}

/** Junta aos títulos do catálogo os selos de [PosterTags], com o que está guardado no aparelho (nada é baixado). */
@Singleton
class PosterTagger @Inject constructor(private val movies: MovieDao, private val categories: CategoryDao) {
    private class Known(val atMs: Long, val movieCats: Map<String, String>, val seriesCats: Map<String, String>, val newOk: Boolean)
    private val known = java.util.concurrent.ConcurrentHashMap<Long, Known>()

    private suspend fun of(pid: Long): Known {
        val now = System.currentTimeMillis()
        known[pid]?.takeIf { now - it.atMs < KEEP_MS }?.let { return it }
        val total = movies.countIn(pid)
        val k = Known(
            now, categories.forProviderKind(pid, "MOVIE").associate { it.remoteId to it.name }, categories.forProviderKind(pid, "SERIES").associate { it.remoteId to it.name },
            PosterTags.newMeansSomething(movies.countAddedSince(pid, PosterTags.newSince(now / 1_000)), total),
        )
        known[pid] = k
        return k
    }

    /** [open] : categoria aberta na tela, se houver. [markNew] falso nas linhas que já são só de novidades. */
    suspend fun movie(m: MovieEntity, open: String? = null, markNew: Boolean = true): List<PosterTag> {
        val k = of(m.providerId)
        val cat = m.categoryId?.takeIf { it != open }?.let { k.movieCats[it] }
        val subbed = PosterTags.sound(m.name) == PosterTag.SUBBED && m.groupKey.isNotEmpty()
        val other = subbed && movies.byGroup(m.providerId, m.groupKey).any { it.id != m.id && PosterTags.sound(it.name) != PosterTag.SUBBED }
        return PosterTags.of(m.name, cat, markNew && k.newOk && PosterTags.isNew(m.addedKey, System.currentTimeMillis() / 1_000), other)
    }

    /** Séries : sem « Novo » (a data da lista muda a cada episódio, não quando a série entra). */
    suspend fun series(s: SeriesEntity, open: String? = null): List<PosterTag> =
        PosterTags.of(s.name, s.categoryId?.takeIf { it != open }?.let { of(s.providerId).seriesCats[it] }, isNew = false)

    private companion object { const val KEEP_MS = 60_000L }
}
