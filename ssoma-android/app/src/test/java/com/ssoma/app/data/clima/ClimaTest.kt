package com.ssoma.app.data.clima

import com.google.gson.Gson
import com.ssoma.app.core.i18n.I18n
import com.ssoma.app.core.i18n.t
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClimaTest {

    @After
    fun volverAEspanol() {
        I18n.idioma = I18n.ES
    }

    private fun clima(
        codigo: Int = 0, viento: Int = 10, rafagas: Int = 15, uv: Int = 3,
        sensacion: Int = 24, precipitacion: Double = 0.0
    ) = Clima(
        obra = "Obra", temperatura = 24, sensacion = sensacion, humedad = 60, viento = viento,
        rafagas = rafagas, precipitacion = precipitacion, probLluvia = 0, uv = uv, codigo = codigo,
        esDeDia = true, horas = emptyList(), actualizado = 0L
    )

    @Test
    fun climaTranquiloNoGeneraAlertas() {
        assertTrue(alertasDe(clima()).isEmpty())
    }

    @Test
    fun vientoFuerteSuspendeTrabajosEnAltura() {
        val alertas = alertasDe(clima(viento = 30, rafagas = 52))
        assertEquals(listOf(TipoAlerta.VIENTO), alertas.map { it.tipo })
        assertEquals("Ráfagas de 52 km/h", alertas[0].titulo)
    }

    @Test
    fun llovizanaAvisaZanjas() {
        val alertas = alertasDe(clima(codigo = 51))
        assertEquals(TipoAlerta.LLUVIA, alertas.single().tipo)
        assertEquals("Llovizna: superficies resbaladizas", alertas[0].titulo)
    }

    @Test
    fun uvExtremoYCalorJuntos() {
        val tipos = alertasDe(clima(uv = 12, sensacion = 33)).map { it.tipo }
        assertEquals(listOf(TipoAlerta.CALOR, TipoAlerta.UV), tipos)
    }

    @Test
    fun tormentaVaPrimero() {
        val tipos = alertasDe(clima(codigo = 95, rafagas = 60)).map { it.tipo }
        assertEquals(TipoAlerta.TORMENTA, tipos.first())
        assertTrue(TipoAlerta.VIENTO in tipos)
    }

    @Test
    fun alertasSeTraducenAlIngles() {
        I18n.idioma = I18n.EN
        val alerta = alertasDe(clima(rafagas = 52)).first()
        assertEquals("Gusts of 52 km/h", t(alerta.titulo))
        assertEquals("Suspend work at height and crane lifting until the wind drops.", t(alerta.texto))
        assertEquals("Light drizzle", t(descripcionDe(51, false)))
    }

    @Test
    fun leeRespuestaRealDeOpenMeteo() {
        // Forma real de la respuesta (8-dic-2026, Ate, Lima)
        val json = """
            {"current":{"time":"2026-12-08T21:45","temperature_2m":23.7,"apparent_temperature":26.5,
             "relative_humidity_2m":84,"precipitation":0.03,"weather_code":51,"wind_speed_10m":9.4,
             "wind_gusts_10m":26.6,"uv_index":0.0,"is_day":0},
             "hourly":{"time":["2026-12-08T21:00","2026-12-08T22:00","2026-12-08T23:00","2026-12-09T00:00","2026-12-09T01:00","2026-12-09T02:00","2026-12-09T03:00"],
             "temperature_2m":[23.9,23.6,23.3,23.0,22.9,22.8,22.6],"weather_code":[3,51,3,3,3,3,3],
             "precipitation_probability":[0,0,2,5,6,5,4],"is_day":[0,0,0,0,0,0,0]}}
        """.trimIndent()
        val c = Gson().fromJson(json, OpenMeteoRespuesta::class.java).aClima("Obra Principal", 1L)
        assertNotNull(c)
        c!!
        assertEquals(24, c.temperatura)
        assertEquals(27, c.sensacion)
        assertEquals(51, c.codigo)
        assertEquals(false, c.esDeDia)
        // Las próximas horas empiezan después de la hora actual (21h)
        assertEquals("22h", c.horas.first().hora)
        assertEquals(5, c.horas.size)
        assertEquals(TipoAlerta.LLUVIA, alertasDe(c).single().tipo)
    }
}
