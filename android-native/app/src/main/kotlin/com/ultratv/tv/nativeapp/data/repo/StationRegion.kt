package com.ultratv.tv.nativeapp.data.repo

import java.text.Normalizer

/**
 * Estado (UF) de uma emissora regional da TV aberta brasileira, pelo nome: « GLOBO BAGE » → RS, « GLOBO CENTRO AMERICA » → MT.
 * Só responde quando o nome começa por uma rede e o resto é um lugar ou uma afiliada conhecida; senão, null (a lista mostra o logo).
 */
object StationRegion {
    /** Lugares e afiliadas; vale o trecho mais longo encontrado no nome. */
    private val PLACES: Map<String, String> = buildMap {
        fun uf(code: String, vararg names: String) { for (n in names) put(n, code) }
        uf("AC", "acre", "rio branco")
        uf("AL", "alagoas", "maceio")
        uf("AP", "amapa", "macapa")
        uf("AM", "amazonas", "manaus", "parintins")
        uf("BA", "bahia", "salvador", "feira de santana", "itabuna", "vitoria da conquista", "barreiras", "subae")
        uf("CE", "ceara", "fortaleza", "verdes mares", "cariri", "juazeiro do norte", "sobral")
        uf("DF", "brasilia", "distrito federal")
        uf("ES", "espirito santo", "vitoria", "cachoeiro", "colatina", "linhares")
        uf("GO", "goias", "goiania", "anhanguera", "anapolis", "rio verde", "jatai", "itumbiara", "catalao", "luziania")
        uf("MA", "maranhao", "sao luis", "mirante", "imperatriz", "balsas")
        uf("MT", "mato grosso", "cuiaba", "centro america", "rondonopolis", "sinop", "tangara da serra")
        uf("MS", "mato grosso do sul", "campo grande", "morena", "dourados", "corumba", "ponta pora")
        uf("MG", "minas", "minas gerais", "belo horizonte", "bh", "juiz de fora", "uberlandia", "uberaba", "triangulo", "integracao",
            "montes claros", "varginha", "governador valadares", "divinopolis", "sul de minas", "dos vales", "ituiutaba", "araxa")
        uf("PA", "belem", "liberal", "santarem", "maraba", "tapajos", "altamira")
        uf("PB", "paraiba", "joao pessoa", "cabo branco", "campina grande")
        uf("PR", "parana", "curitiba", "rpc", "londrina", "maringa", "cascavel", "foz do iguacu", "ponta grossa", "guarapuava", "paranavai")
        uf("PE", "pernambuco", "recife", "nordeste", "caruaru", "asa branca", "petrolina")
        uf("PI", "piaui", "teresina", "parnaiba", "floriano")
        uf("RJ", "rio de janeiro", "niteroi", "nova friburgo", "petropolis", "volta redonda", "resende", "rio sul", "cabo frio", "alto litoral")
        uf("RN", "rio grande do norte", "natal", "cabugi", "mossoro")
        uf("RS", "rio grande do sul", "porto alegre", "bage", "caxias do sul", "passo fundo", "pelotas", "santa maria", "santa rosa",
            "santa cruz do sul", "uruguaiana", "erechim", "cruz alta")
        uf("RO", "rondonia", "porto velho", "ji parana", "ariquemes", "cacoal", "vilhena")
        uf("RR", "roraima", "boa vista")
        uf("SC", "santa catarina", "florianopolis", "nsc", "joinville", "blumenau", "chapeco", "criciuma", "lages", "joacaba")
        uf("SP", "sao paulo", "campinas", "eptv", "ribeirao preto", "sao carlos", "santos", "sorocaba", "bauru", "sao jose do rio preto",
            "rio preto", "itapetininga", "vanguarda", "sao jose dos campos", "taubate", "presidente prudente", "mogi das cruzes", "araraquara", "aracatuba")
        uf("SE", "sergipe", "aracaju")
        uf("TO", "tocantins", "palmas", "araguaina", "gurupi")
    }

    /** Palavras comuns demais para valer no meio de um nome: só quando são o nome inteiro depois da rede. */
    private val WHOLE = mapOf("para" to "PA", "rio" to "RJ", "campos" to "RJ", "tem" to "SP", "diario" to "SP", "tribuna" to "SP", "rio grande" to "RS")
    private val UFS = PLACES.values.toSet()
    private val BY_LENGTH = PLACES.keys.sortedByDescending { it.length }

    private val MARKS = Regex("\\p{M}+")
    private val NON_ALNUM = Regex("[^a-z0-9]+")
    private val NETWORK = Regex("^(?:tv |rede )?(?:globo|sbt|recordtv|record|band)(?: |$)")
    private val memo = NameMemo<String, String>(1024)

    /** Sigla do estado, ou null se não for uma emissora regional reconhecida. */
    fun ufOf(title: String): String? = memo.getOrPut(title) { find(title).orEmpty() }.ifEmpty { null }

    private fun find(title: String): String? {
        val s = Normalizer.normalize(title, Normalizer.Form.NFKD).replace(MARKS, "").lowercase().replace(NON_ALNUM, " ").trim()
        val net = NETWORK.find(s) ?: return null
        val words = s.substring(net.range.last + 1).split(' ').filter { it.isNotEmpty() && it != "tv" }
        if (words.isEmpty()) return null
        val rest = words.joinToString(" ")
        WHOLE[rest]?.let { return it }
        val padded = " $rest "
        BY_LENGTH.firstOrNull { padded.contains(" $it ") }?.let { return PLACES[it] }
        // « GLOBO SP », « SBT RJ CAPITAL »: a sigla escrita no nome.
        return words.firstOrNull { it.length == 2 && it.uppercase() in UFS }?.uppercase()
    }

    /** Estado provável pelo fuso do aparelho; null onde o fuso cobre estados demais (Brasília). É só o ponto de partida: a pessoa troca. */
    fun ufOfZone(zoneId: String): String? = ZONES[zoneId]
    private val ZONES = mapOf(
        "America/Fortaleza" to "CE", "America/Recife" to "PE", "America/Bahia" to "BA", "America/Maceio" to "AL", "America/Belem" to "PA",
        "America/Santarem" to "PA", "America/Araguaina" to "TO", "America/Manaus" to "AM", "America/Cuiaba" to "MT",
        "America/Campo_Grande" to "MS", "America/Porto_Velho" to "RO", "America/Boa_Vista" to "RR", "America/Rio_Branco" to "AC",
    )
}
