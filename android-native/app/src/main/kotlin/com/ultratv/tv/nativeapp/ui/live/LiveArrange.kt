package com.ultratv.tv.nativeapp.ui.live

import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.ui.common.prettyCategoryName
import java.text.Normalizer

/** Grupos da coluna de categorias do Ao vivo. */
enum class LiveGroup { TOP, OPEN_TV, THEME, OTHER }

/** Categoria pronta para a coluna: nome curto e, na primeira de cada grupo, o título do grupo. */
data class LiveCategoryItem(val category: DirectCategory, val label: String, val header: LiveGroup? = null)

/** « Canais | SBT » → « SBT »: o prefixo que se repete em todas as categorias. Barra, dois-pontos, traço ou a letra l/I no lugar da barra. */
private val CHANNELS_PREFIX = Regex("^(?:canais|canal|channels?)\\s*(?:[|¦│┃❘ǀ:–—-]|(?<=\\s)[lI](?=\\s))\\s*(?=\\S)", RegexOption.IGNORE_CASE)
private val ACCENTS = Regex("\\p{M}+")
private val OPEN_TV = Regex("\\b(?:globos?|sbt|record ?tv|record|band|abert[oa]s?|rede ?tv|tv cultura|tv brasil)\\b")
private val NOT_OPEN_TV = Regex("\\b(?:news|sports?|play|filmes|series)\\b")
private val SERVICE = Regex("\\b(?:area do cliente|clientes?|avisos?|suporte|atendimento)\\b")

private fun plain(s: String) = Normalizer.normalize(s, Normalizer.Form.NFKD).replace(ACCENTS, "").lowercase()

/** Nome curto da categoria; o original quando tirar o prefixo deixaria duas iguais (« Canais | Filmes » e « Filmes »). */
internal fun liveCategoryLabels(names: List<String>): List<String> {
    val pretty = names.map { prettyCategoryName(it) }
    val short = pretty.map { it.replaceFirst(CHANNELS_PREFIX, "") }
    val seen = short.groupingBy { plain(it) }.eachCount()
    return pretty.indices.map { i -> if (seen[plain(short[i])] == 1) short[i] else pretty[i] }
}

internal fun liveGroupOf(label: String): LiveGroup {
    val p = plain(label)
    return when {
        SERVICE.containsMatchIn(p) -> LiveGroup.OTHER
        OPEN_TV.containsMatchIn(p) && !NOT_OPEN_TV.containsMatchIn(p) -> LiveGroup.OPEN_TV
        else -> LiveGroup.THEME
    }
}

/**
 * Coluna de categorias: Favoritos, Todos e as categorias favoritas em cima, depois TV aberta, por tema e o resto. A ordem da lista
 * continua valendo dentro de cada grupo. Sem TV aberta reconhecida, nada muda de lugar e não há títulos.
 */
internal fun arrangeLiveCategories(cats: List<DirectCategory>): List<LiveCategoryItem> {
    val labels = liveCategoryLabels(cats.map { it.name.orEmpty() })
    val items = cats.mapIndexed { i, c ->
        val top = c.fav || c.id == CATEGORY_FAVORITES || c.id == CATEGORY_ALL
        LiveCategoryItem(c, labels[i]) to if (top) LiveGroup.TOP else liveGroupOf(labels[i])
    }
    if (items.none { it.second == LiveGroup.OPEN_TV } || items.none { it.second == LiveGroup.THEME }) return items.map { it.first }
    return LiveGroup.entries.flatMap { g ->
        items.filter { it.second == g }.mapIndexed { i, (item, _) -> if (i == 0 && g != LiveGroup.TOP) item.copy(header = g) else item }
    }
}

/** O que torna duas linhas o MESMO canal em outra qualidade: a regra de « Outras qualidades », dentro da mesma categoria. */
internal data class SameChannel(val category: String?, val title: String, val lang: String)
internal fun sameChannelOf(c: ChannelEntity) = SameChannel(c.categoryId, c.title, c.lang)

/** Uma linha por canal: fica a primeira de cada um. A mesma linha pode voltar (página recarregada) e continua valendo. */
internal class OnePerChannel {
    private val kept = HashMap<SameChannel, Long>()
    fun keep(c: ChannelEntity): Boolean = c.isSeparator || kept.getOrPut(sameChannelOf(c)) { c.id } == c.id
}

/** Fila do troca-canal igual à lista: um item por canal, e o que vai tocar é [playing] na qualidade escolhida. */
internal fun onePerChannel(window: List<ChannelEntity>, playing: ChannelEntity): List<ChannelEntity> {
    val filter = OnePerChannel()
    val key = sameChannelOf(playing)
    return window.filter { filter.keep(it) }.map { if (sameChannelOf(it) == key) playing else it }
}

/** Emissoras da região no topo; vazio em lista curta ou quando elas já abrem a lista. */
internal fun regionPins(channels: List<ChannelEntity>, uf: String?, ufOf: (String) -> String?): List<ChannelEntity> {
    if (uf.isNullOrEmpty()) return emptyList()
    val filter = OnePerChannel()
    val rows = channels.filter { !it.isSeparator && filter.keep(it) }
    if (rows.size < MIN_ROWS_FOR_PINS || ufOf(rows.first().title) == uf) return emptyList()
    return rows.filter { ufOf(it.title) == uf }.take(MAX_PINS)
}
private const val MIN_ROWS_FOR_PINS = 8
private const val MAX_PINS = 3
