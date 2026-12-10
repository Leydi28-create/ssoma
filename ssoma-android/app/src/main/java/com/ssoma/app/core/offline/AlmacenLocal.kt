package com.ssoma.app.core.offline

import android.content.Context
import com.google.gson.Gson
import java.io.File
import java.lang.reflect.Type

// Guarda en el celular la última copia de listas que vienen del servidor (obras, trabajadores,
// categorías, historial) para poder usarlas cuando no hay conexión.
// Cada lista es un archivo JSON dentro de la carpeta privada de la app.
class AlmacenLocal(context: Context) {

    private val carpeta = File(context.filesDir, "offline").apply { mkdirs() }
    private val gson = Gson()

    fun guardar(nombre: String, valor: Any) {
        runCatching {
            // Se escribe en un temporal y luego se renombra: si la app se cierra a la mitad,
            // no queda un archivo cortado
            val temporal = File(carpeta, "$nombre.tmp")
            temporal.writeText(gson.toJson(valor))
            temporal.renameTo(File(carpeta, "$nombre.json"))
        }
    }

    fun <T> leer(nombre: String, tipo: Type): T? = runCatching {
        val archivo = File(carpeta, "$nombre.json")
        if (archivo.exists()) gson.fromJson<T>(archivo.readText(), tipo) else null
    }.getOrNull()

    // Al cerrar sesión se borra todo para que otro usuario no vea datos ajenos
    fun limpiar() {
        carpeta.listFiles()?.forEach { it.delete() }
    }
}
