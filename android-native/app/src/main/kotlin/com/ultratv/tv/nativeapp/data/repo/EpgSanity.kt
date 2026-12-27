package com.ultratv.tv.nativeapp.data.repo

/**
 * Programas com duração impossível: alguns guias mandam o fim errado (« Altas Horas » de sábado 22:40 a domingo 22:40), e o canal
 * passava o dia inteiro com o programa da véspera « no ar ». Acima do limite, o programa é ignorado na leitura: sem informação é
 * melhor do que informação errada.
 */
object EpgSanity {
    /** Oito horas: acima das transmissões mais longas (carnaval, eleição), abaixo do que só um fim errado explica. */
    const val MAX_PROGRAMME_MS = 8L * 3_600_000L
}
