package com.ultratv.tv.nativeapp.ui.detail

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** O que fazer com um logo oficial sobre o fundo da tela. */
enum class LogoInk { KEEP, TINT, TEXT }

/**
 * Muitos logos são pretos, feitos para cartaz claro : sobre o fundo quase preto do app ficariam invisíveis. Logo sem contraste e de uma
 * cor só ganha a cor do texto ; sem contraste e colorido, ou imagem sem transparência (um retângulo), dá lugar ao nome em texto.
 */
object LogoInkLogic {
    private const val CONTRAST = 2.2
    private const val VISIBLE = 0.35
    private const val SOLID = 0.97
    private const val GREY = 40

    /** [pixels] em ARGB sem alfa pré-multiplicado ; [background] a cor da tela. */
    fun decide(pixels: IntArray, background: Int): LogoInk {
        val bg = luminance(background)
        var opaque = 0; var visible = 0; var grey = 0
        for (p in pixels) {
            if ((p ushr 24) < 128) continue
            opaque++
            val l = luminance(p)
            if ((max(l, bg) + 0.05) / (min(l, bg) + 0.05) >= CONTRAST) visible++
            val r = (p shr 16) and 255; val g = (p shr 8) and 255; val b = p and 255
            if (max(abs(r - g), max(abs(g - b), abs(r - b))) <= GREY) grey++
        }
        return when {
            opaque == 0 || opaque >= pixels.size * SOLID -> LogoInk.TEXT
            visible >= opaque * VISIBLE -> LogoInk.KEEP
            grey >= opaque * 0.9 -> LogoInk.TINT
            else -> LogoInk.TEXT
        }
    }

    private fun luminance(c: Int): Double {
        fun f(v: Int): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * f((c shr 16) and 255) + 0.7152 * f((c shr 8) and 255) + 0.0722 * f(c and 255)
    }
}
