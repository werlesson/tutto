package com.ultratv.tv.nativeapp.data.sport

/**
 * Discipline reconnue d'un programme (onglets de filtre de l'écran Sport). Détection par mots entiers dans le titre et la
 * description du guide de la source : jamais un service externe. Un programme sans discipline reconnue n'appartient à
 * aucun onglet (il reste visible sous « Tout »).
 */
enum class SportKind(private val words: Set<String>, private val phrases: List<String> = emptyList()) {
    FOOTBALL(
        setOf("football", "foot", "soccer", "futbol", "futebol", "brasileirao", "libertadores", "sudamericana", "fussball", "calcio", "bundesliga", "uefa", "ekstraklasa"),
        listOf("ligue 1", "ligue 2", "liga", "serie a", "premier league", "ligue des champions", "champions league", "coupe du monde", "europa league", "pilka nozna", "كرة القدم"),
    ),
    BASKET(setOf("basket", "basketball", "nba", "baloncesto", "koszykowka", "euroleague"), listOf("كرة السلة")),
    AMERICAN_FOOTBALL(
        setOf("nfl", "ncaaf"),
        listOf("american football", "football americain", "football us", "futbol americano", "ncaa football", "college football", "super bowl", "كرة القدم الأمريكية"),
    ),
    BASEBALL(setOf("mlb", "baseball", "beisbol"), listOf("البيسبول")),
    HOCKEY(setOf("hockey", "nhl"), listOf("الهوكي")),
    TENNIS(setOf("tennis", "tenis", "atp", "wta", "roland", "wimbledon"), listOf("roland garros", "us open", "australian open")),
    COMBAT(setOf("boxe", "boxing", "boxeo", "ufc", "mma", "judo", "kickboxing"), listOf("arts martiaux", "kick boxing")),
    MOTOR(setOf("f1", "motogp", "nascar", "rallye", "rally", "formule", "formula", "automobilisme", "motocross"), listOf("moto gp", "grand prix")),
    RUGBY(setOf("rugby"), listOf("top 14", "six nations"));

    companion object {
        /**
         * Ordre d'examen : le football américain, le baseball et le hockey passent AVANT le football (« NFL Football » ne doit
         * pas finir dans l'onglet du football européen) ; « football » seul reste du football. Les onglets, eux, suivent l'ordre de déclaration.
         */
        private val SCAN_ORDER: List<SportKind> by lazy {
            val first = listOf(AMERICAN_FOOTBALL, BASEBALL, HOCKEY)
            first + entries.filter { it !in first }
        }

        /** Discipline du texte (titre, compétition…) ou null. Premier onglet qui correspond, selon [SCAN_ORDER]. */
        fun of(vararg texts: String?): SportKind? {
            val folded = SportDetector.fold(texts.filterNotNull().joinToString(" "))
            if (folded.isEmpty()) return null
            val tokens = folded.split(' ').toSet()
            val padded = " $folded "
            return SCAN_ORDER.firstOrNull { k -> k.words.any { it in tokens } || k.phrases.any { padded.contains(" " + SportDetector.fold(it) + " ") } }
        }

        /** Discipline d'un programme : le TITRE d'abord (un résumé qui cite « football » ne fait pas du ski un match). */
        fun ofProgramme(title: String?, description: String?): SportKind? =
            // Autre sport nommé dans le titre d'abord : « Ski alpin : Coupe du monde » n'est pas du football.
            if (isOtherSport(title)) null else of(title) ?: of(description)

        /** Sports sans onglet (ski, golf, cyclisme…) : un tel titre ne prend jamais la discipline citée dans le résumé. */
        private val OTHER_SPORTS = setOf(
            "ski", "golf", "cyclisme", "cycling", "ciclismo", "athletisme", "athletics", "atletismo", "natation", "swimming",
            "handball", "volley", "volleyball", "equitation", "hippisme", "biathlon", "patinage", "snooker", "flechettes", "darts",
            "voile", "sailing", "triathlon", "escrime", "lutte", "halterophilie", "badminton", "curling", "gymnastique",
        )
        private fun isOtherSport(title: String?): Boolean {
            val f = SportDetector.fold(title ?: return false)
            return f.split(' ').any { it in OTHER_SPORTS }
        }

        /** Disciplines présentes dans [entries], dans l'ordre de déclaration (onglets proposés). */
        fun present(list: List<SportEntry>): List<SportKind> {
            val found = HashSet<SportKind>()
            for (e in list) ofProgramme(e.prog.title, e.prog.description)?.let { found += it }
            return SportKind.entries.filter { it in found }
        }
    }
}

/** Titre de programme décomposé pour une carte : compétition éventuelle (« Ligue 1 : PSG - OM »), puis deux côtés ou le titre entier. */
data class MatchLine(val competition: String?, val home: String?, val away: String?, val title: String)

private val MATCH_SEPARATOR = Regex("\\s+(?:vs\\.?|v|contre|[-–—/])\\s+", RegexOption.IGNORE_CASE)

/** Premier séparateur d'équipes d'un texte (« A - B ») avec l'ordre : faux pour [home, away], vrai pour « A at B » / « A @ B » (A joue chez B). */
private fun sidesOf(text: String): Triple<String, String, Boolean>? {
    MATCH_SEPARATOR.find(text)?.let { m -> return Triple(text.substring(0, m.range.first).trim(), text.substring(m.range.last + 1).trim(), false) }
    return SportMatching.atSplit(text)?.let { Triple(it[1], it[0], true) } // « at » : le second est l'hôte, le premier se déplace
}

/** « Time x Time », o jeito brasileiro. « X Games » e « Malcolm X - … » não são jogo. */
private val X_SEPARATOR = Regex("\\s+[x×]\\s+(?![-–—|:]|games\\b)", RegexOption.IGNORE_CASE)
private val AROUND = Regex("\\s+[-–—|/]\\s+|\\s*:\\s+")

/** « Brasileirão: A x B - Rodada 5 » : o que cerca os times fica de fora. Sigla de estado (« Atlético - MG ») continua com o time. */
private fun brazilianLine(title: String): MatchLine? {
    val x = X_SEPARATOR.find(title) ?: return null
    fun isState(s: String) = s.length == 2 && s.all { it.isUpperCase() }
    val left = AROUND.split(title.substring(0, x.range.first)).map { it.trim() }.filter { it.isNotEmpty() }
    val right = AROUND.split(title.substring(x.range.last + 1)).map { it.trim() }.filter { it.isNotEmpty() }
    if (left.isEmpty() || right.isEmpty()) return null
    val n = if (left.size >= 2 && isState(left.last())) 2 else 1
    val home = left.takeLast(n).joinToString(" - ")
    val away = right.take(if (right.size >= 2 && isState(right[1])) 2 else 1).joinToString(" - ")
    return MatchLine(left.dropLast(n).joinToString(" - ").ifEmpty { null }, home, away, title)
}

/** Décompose le titre d'un programme de sport ; sans séparateur reconnu, [MatchLine.home] et [MatchLine.away] sont nuls. */
fun matchLineOf(rawTitle: String): MatchLine {
    val title = rawTitle.trim()
    brazilianLine(title)?.let { return it }
    var competition: String? = null
    var rest = title
    // « Football : Qualifications de la CAN | RD Congo / Sierra Leone » : la compétition est avant la barre.
    val bar = title.lastIndexOf('|')
    if (bar in 3 until title.length - 3) {
        val tail = title.substring(bar + 1).trim()
        val sides = sidesOf(tail)
        if (sides != null) {
            val home = sides.first; val away = sides.second
            val comp = title.substring(0, bar).trim().let { c -> c.substringAfter(':', c).trim() }.ifEmpty { null }
            if (home.isNotEmpty() && away.isNotEmpty()) return MatchLine(comp, home, away, title)
        }
    }
    val colon = title.indexOf(':')
    if (colon in 3..30) {
        val tail = title.substring(colon + 1).trim()
        if (sidesOf(tail) != null) { competition = title.substring(0, colon).trim(); rest = tail }
    }
    // « Compétition - A - B » ou « A - B - U21 » : plus de deux morceaux = on garde les deux équipes, sans préfixe ni suffixe.
    // « Bruins at Leafs » / « Bruins @ Leafs » : l'équipe citée en premier se déplace (home = la seconde).
    if (!MATCH_SEPARATOR.containsMatchIn(rest)) {
        SportMatching.atSplit(rest)?.let { return MatchLine(competition, it[1], it[0], title) }
    }
    var parts = MATCH_SEPARATOR.split(rest).map { it.trim() }
    if (parts.size >= 3) {
        if (SportMatching.competitionOf(parts[0]) != null) { competition = competition ?: parts[0]; parts = parts.drop(1) }
        if (parts.size == 3 && SportMatching.isSuffix(parts[2])) parts = parts.take(2)
    }
    if (parts.size >= 2) {
        val home = parts[0]
        val away = parts.drop(1).joinToString(" - ")
        if (home.isNotEmpty() && away.isNotEmpty()) return MatchLine(competition, home, away, title)
    }
    return MatchLine(null, null, null, title)
}
