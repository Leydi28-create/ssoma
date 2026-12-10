package com.ssoma.app.core.i18n

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class I18nTest {

    @After
    fun volverAEspanol() {
        I18n.idioma = I18n.ES
    }

    @Test
    fun enEspanolNoCambiaNada() {
        I18n.idioma = I18n.ES
        assertEquals("Guardar", t("Guardar"))
        assertEquals("Hola, Julio", t("Hola, Julio"))
    }

    @Test
    fun traduceFrasesExactas() {
        I18n.idioma = I18n.EN
        assertEquals("Save", t("Guardar"))
        assertEquals("Log out", t("Cerrar sesión"))
        assertEquals("Safety helmet", t("Casco de seguridad"))
        assertEquals("Occupational Safety, Health\nand Environment", t("Seguridad, Salud Ocupacional\ny Medio Ambiente"))
    }

    @Test
    fun traducePatronesConDatos() {
        I18n.idioma = I18n.EN
        assertEquals("Hi, Julio", t("Hola, Julio"))
        assertEquals("3 item(s) missing: the inspection will be pending review",
            t("Falta 3 elemento(s): la inspección quedará en revisión"))
        assertEquals("Zone \"Pozo 2\" created", t("Zona \"Pozo 2\" creada"))
        assertEquals("Incident photos (2/5)", t("Fotos del incidente (2/5)"))
        // El valor variable también se traduce si es una frase conocida
        assertEquals("Scan lookout QR", t("Escanear QR del vigía"))
    }

    @Test
    fun patronConTextoVariableVacio() {
        I18n.idioma = I18n.EN
        assertEquals("Do you want to log out of SSOMA?", t("¿Quieres cerrar tu sesión en SSOMA?"))
    }

    @Test
    fun datosDesconocidosSeMuestranIgual() {
        I18n.idioma = I18n.EN
        assertEquals("Julio Eduardo Ramos", t("Julio Eduardo Ramos"))
        assertEquals("APROBADO", t("APROBADO"))
    }
}
