package com.ultratv.tv.nativeapp.data.sport

/** Time escolhido pelo perfil. [league] : competição em que foi escolhido, sempre consultada mesmo fora das primeiras. */
data class MyTeam(val name: String, val league: String) {
    /** O nome muda um pouco entre a tabela e o calendário (« Flamengo » / « CR Flamengo ») : compara o nome canônico. */
    fun plays(m: LeagueMatch): Boolean {
        val me = SportMatching.canonTeam(name).takeIf { it.isNotEmpty() } ?: return false
        return listOfNotNull(m.home, m.away).any { same(SportMatching.canonTeam(it), me) }
    }

    /** Mais tolerante que a busca de canais (« Roma » / « AS Roma »): aqui só se comparam times das competições seguidas. */
    private fun same(x: String, y: String): Boolean {
        val tx = x.split(' ').filter { it.isNotEmpty() }; val ty = y.split(' ').filter { it.isNotEmpty() }
        val (short, long) = if (tx.size <= ty.size) tx to ty else ty to tx
        return short.isNotEmpty() && short.all { it in long } && short.sumOf { it.length } >= 3
    }

    fun encode(): String = "$league|$name"

    companion object {
        fun decode(raw: String?): MyTeam? {
            val i = raw?.indexOf('|') ?: return null
            if (i <= 0 || i == raw.length - 1) return null
            return MyTeam(raw.substring(i + 1), raw.substring(0, i))
        }
    }
}
