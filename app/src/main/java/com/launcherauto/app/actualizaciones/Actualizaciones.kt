package com.launcherauto.app.actualizaciones

import com.launcherauto.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Repositorio de GitHub donde se publican las versiones, en formato "usuario/repositorio".
 * Mientras esté vacío, la app no busca actualizaciones.
 */
const val REPO_GITHUB = "RamiroTTF/launcher-auto"

data class Novedad(val version: String, val url: String)

object Actualizaciones {

    /** Mira el último Release de GitHub. Devuelve la novedad si es más nueva que esta versión. */
    suspend fun buscar(): Novedad? = withContext(Dispatchers.IO) {
        if (REPO_GITHUB.isBlank()) return@withContext null
        runCatching {
            val conexion = URL("https://api.github.com/repos/$REPO_GITHUB/releases/latest")
                .openConnection() as HttpURLConnection
            conexion.setRequestProperty("Accept", "application/vnd.github+json")
            conexion.connectTimeout = 8000
            conexion.readTimeout = 8000
            val json = conexion.inputStream.bufferedReader().use { it.readText() }
            conexion.disconnect()
            val j = JSONObject(json)
            val version = j.getString("tag_name").removePrefix("v")
            if (esMasNueva(version, BuildConfig.VERSION_NAME)) Novedad(version, j.getString("html_url")) else null
        }.getOrNull()
    }

    fun esMasNueva(candidata: String, actual: String): Boolean {
        fun partes(v: String) = v.split(".").map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val a = partes(candidata)
        val b = partes(actual)
        for (i in 0 until maxOf(a.size, b.size)) {
            val d = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }
}
