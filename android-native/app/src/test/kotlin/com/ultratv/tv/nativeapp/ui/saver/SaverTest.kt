package com.ultratv.tv.nativeapp.ui.saver

import android.view.KeyEvent
import com.ultratv.tv.nativeapp.data.weather.Place
import com.ultratv.tv.nativeapp.data.weather.Sky
import com.ultratv.tv.nativeapp.data.weather.WeatherParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SaverTest {
    private val ok = KeyEvent.KEYCODE_DPAD_CENTER

    @Test fun conta_desde_a_ultima_tecla() {
        assertEquals(4 * 60_000L, SaverRules.left(1_000, 1_000, 4))
        assertEquals(0L, SaverRules.left(1_000 + 4 * 60_000L, 1_000, 4))
    }

    @Test fun primeira_tecla_so_fecha_e_nao_chega_a_tela() {
        val k = SaverKeys(); val got = mutableListOf<Boolean>()
        k.arm { got += it }
        assertFalse("volume passa", k.handle(KeyEvent.KEYCODE_VOLUME_UP, true, 0))
        assertTrue(k.handle(KeyEvent.KEYCODE_BACK, true, 0)); assertTrue("segurar", k.handle(KeyEvent.KEYCODE_BACK, true, 1)); assertTrue(k.handle(KeyEvent.KEYCODE_BACK, false, 0))
        assertEquals(listOf(false), got)
        assertFalse("a seguinte já é da tela", k.handle(KeyEvent.KEYCODE_BACK, true, 0))
    }

    @Test fun ok_abre_o_titulo_e_o_fim_do_ver_agora_passa() {
        val k = SaverKeys(); val got = mutableListOf<Boolean>()
        k.arm { got += it }
        assertFalse("soltar o OK que abriu", k.handle(ok, false, 0)); assertTrue(got.isEmpty())
        assertTrue(k.handle(ok, true, 0)); assertTrue(k.handle(ok, false, 0))
        assertEquals(listOf(true), got)
    }

    @Test fun filmes_e_series_alternados_sem_repetir() =
        assertEquals(listOf("f1", "s1", "f2", "f3"), SaverRules.deck(listOf("f1", "f2", "f3"), listOf("s1", "f1")) { it })

    @Test fun so_arte_deitada_e_grande() { assertTrue(SaverRules.fits(1280, 720)); assertFalse(SaverRules.fits(600, 900)); assertFalse(SaverRules.fits(500, 281)) }

    @Test fun previsao_lida_e_de_tres_em_tres_horas() {
        val horas = (0 until 18).toList()
        val j = """{"current":{"time":1000,"temperature_2m":27.4,"weather_code":2,"is_day":0},
            "hourly":{"time":[${horas.joinToString { "${3_600 * it}" }}],"temperature_2m":[${horas.joinToString { "${20 + it}.6" }}],"weather_code":[${horas.joinToString { "61" }}],"is_day":[${horas.joinToString { "1" }}]},
            "daily":{"time":[0,86400],"temperature_2m_max":[31.2,30],"temperature_2m_min":[23.6,24],"precipitation_probability_max":[null,5]}}"""
        val w = WeatherParser.forecast(j)!!
        assertEquals(27, w.temp); assertEquals(Sky.FEW_CLOUDS, w.sky); assertFalse(w.day)
        assertEquals(31, w.max); assertEquals(24, w.min); assertNull("sem dado, nada inventado", w.rain)
        assertEquals(listOf(1L, 4L, 7L, 10L, 13L), WeatherParser.nextHours(w, 1_000_000L).map { it.atMs / 3_600_000L })
        assertNull(WeatherParser.forecast("{quebrado")); assertNull(WeatherParser.forecast("""{"error":true}"""))
    }

    @Test fun cidades_e_cidade_pela_internet() {
        val l = WeatherParser.cities("""{"results":[{"name":"Vila Um","admin1":"Ceará","country":"Brasil","latitude":-4.5,"longitude":-37.7},{"name":"Vila Um","country":"Portugal","latitude":40,"longitude":-8}]}""")
        assertEquals(listOf("Vila Um, Ceará, Brasil", "Vila Um, Portugal"), l.map { it.label })
        assertTrue(WeatherParser.cities("{}").isEmpty())
        assertEquals("Vila Um, Ceará", WeatherParser.byConnection("""{"city":"Vila Um","region":"Ceará","latitude":"-4.5","longitude":"-37.7"}""")!!.label)
        assertNull("sem cidade, pergunta", WeatherParser.byConnection("""{"region":"Ceará","latitude":"-4.5","longitude":"-37.7"}"""))
    }

    @Test fun cidade_guardada_ida_e_volta() {
        val p = Place("Vila Um", "Ceará", -4.5, -37.7)
        assertEquals(p, Place.decode(p.encode())); assertNull(Place.decode("")); assertNull(Place.decode("{x"))
    }
}
