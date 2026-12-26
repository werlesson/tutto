package com.ultratv.tv.nativeapp.data.tmdb

import com.ultratv.tv.nativeapp.data.repo.FuzzySearch
import org.json.JSONObject
import kotlin.math.abs

/** Um resultado da busca do TMDB. */
data class SearchHit(val id: Int, val title: String, val original: String?, val year: Int?, val votes: Int = 0, val poster: String? = null)

/**
 * Escolhe, entre os resultados da busca do TMDB, o título que a lista chama de tal nome. Sem confirmação, nenhum : uma ficha vazia é
 * melhor que a ficha de outro filme. Regras puras, testadas à parte.
 */
object TitleMatch {
    fun parse(json: String): List<SearchHit> {
        val arr = runCatching { JSONObject(json).optJSONArray("results") }.getOrNull() ?: return emptyList()
        fun str(o: JSONObject, k: String) = o.optString(k).trim().takeIf { it.isNotEmpty() && it != "null" }
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optInt("id", 0).takeIf { it > 0 } ?: return@mapNotNull null
            val title = str(o, "title") ?: str(o, "name")
            val original = str(o, "original_title") ?: str(o, "original_name")
            SearchHit(
                id, title ?: original ?: return@mapNotNull null, original,
                (str(o, "release_date") ?: str(o, "first_air_date"))?.take(4)?.toIntOrNull(),
                o.optInt("vote_count", 0), str(o, "poster_path")?.takeIf { it.startsWith("/") },
            )
        }
    }

    /**
     * 1. Mesmo nome (título ou título original) e ano a no máximo 1 de distância ; o ano mais próximo ganha.
     * 2. Com o ano confirmado : uma parte inteira do título (« The Avengers: Os Vingadores ») ; a mais votada ganha.
     * 3. Com o ano confirmado : o único resultado, quando o TMDB o achou por um nome que ele não devolve (tradução, apelido). Um título
     *    que só contém as palavras procuradas (« Making of … ») não passa.
     */
    fun best(hits: List<SearchHit>, q: TmdbQuery): SearchHit? {
        val want = key(q.title)
        if (want.isEmpty()) return null
        fun names(h: SearchHit) = listOfNotNull(h.title, h.original)
        fun gap(h: SearchHit): Int? = if (q.year == null || h.year == null) null else abs(h.year - q.year)
        val yearOk = hits.filter { h -> gap(h)?.let { it <= 1 } == true }
        hits.filter { h -> (gap(h) ?: 0) <= 1 && names(h).any { key(it) == want } }.minByOrNull { gap(it) ?: 2 }?.let { return it }
        yearOk.filter { h -> names(h).any { n -> n.split(PARTS).any { key(it) == want } } }.maxByOrNull { it.votes }?.let { return it }
        val only = yearOk.singleOrNull()?.takeIf { hits.size == 1 } ?: return null
        val words = want.split(' ').toSet()
        return only.takeIf { h -> names(h).none { key(it).split(' ').containsAll(words) } }
    }

    /** Minúsculas, sem acento nem pontuação, sem « e » / « and », e com os números escritos do mesmo jeito (« Parte Dois », « Parte II », « Parte 2 »). */
    fun key(s: String): String {
        val t = FuzzySearch.tokens(s)
        if (t.size < 2) return t.joinToString(" ")
        return t.filter { it !in AND }.map { NUMBERS[it] ?: it }.joinToString(" ")
    }

    private val PARTS = Regex(":|\\s[-–—|/]\\s")
    private val AND = setOf("e", "and")
    private val NUMBERS = buildMap {
        listOf(
            "2 ii dois two", "3 iii tres three", "4 iv quatro four", "5 v cinco five", "6 vi seis six", "7 vii sete seven",
            "8 viii oito eight", "9 ix nove nine", "10 x dez ten",
        ).forEach { l -> val w = l.split(' '); w.drop(1).forEach { put(it, w[0]) } }
    }
}
