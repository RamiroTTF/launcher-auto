package com.launcherauto.app.ajustes

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class PosicionBarra { ABAJO, IZQUIERDA }
enum class ModoNoche { AUTO, SIEMPRE, NUNCA }
enum class ModoFondo { LISO, PROPIA, CELULAR }

/** Atajo especial que abre el reproductor de la propia app (los demás atajos son apps del celular). */
const val ATAJO_MUSICA = "musica"

/** Todo lo que se elige en Configuración. Se guarda en el celular y se recuerda al reabrir. */
data class Ajustes(
    val paleta: String = "hielo",
    val tipografia: String = "sans",
    val barra: PosicionBarra = PosicionBarra.ABAJO,
    val noche: ModoNoche = ModoNoche.AUTO,
    /** Brillo propio de la app, de 0.3 (oscuro) a 1 (normal). No toca el brillo real de la pantalla. */
    val brillo: Float = 1f,
    val velocimetro: Boolean = true,
    val fondo: ModoFondo = ModoFondo.LISO,
    /** Atajos de la barra, en orden. null = todavía no se armaron los atajos iniciales. */
    val atajos: List<String>? = null,
)

private val Context.almacen by preferencesDataStore(name = "ajustes")

class RepositorioAjustes(private val context: Context) {

    private object Claves {
        val paleta = stringPreferencesKey("paleta")
        val tipografia = stringPreferencesKey("tipografia")
        val barra = stringPreferencesKey("barra")
        val noche = stringPreferencesKey("noche")
        val brillo = floatPreferencesKey("brillo")
        val velocimetro = booleanPreferencesKey("velocimetro")
        val fondo = stringPreferencesKey("fondo")
        val atajos = stringPreferencesKey("atajos")
    }

    val ajustes: Flow<Ajustes> = context.almacen.data.map { leer(it) }

    /** Cambia los ajustes a partir de los que están guardados ahora mismo. */
    suspend fun actualizar(cambio: (Ajustes) -> Ajustes) {
        context.almacen.edit { p -> escribir(p, cambio(leer(p))) }
    }

    private fun leer(p: Preferences): Ajustes {
        val base = Ajustes()
        return Ajustes(
            paleta = p[Claves.paleta] ?: base.paleta,
            tipografia = p[Claves.tipografia] ?: base.tipografia,
            barra = enumSeguro(p[Claves.barra], base.barra),
            noche = enumSeguro(p[Claves.noche], base.noche),
            brillo = p[Claves.brillo] ?: base.brillo,
            velocimetro = p[Claves.velocimetro] ?: base.velocimetro,
            fondo = enumSeguro(p[Claves.fondo], base.fondo),
            atajos = p[Claves.atajos]?.split(",")?.filter { it.isNotBlank() },
        )
    }

    private fun escribir(p: MutablePreferences, a: Ajustes) {
        p[Claves.paleta] = a.paleta
        p[Claves.tipografia] = a.tipografia
        p[Claves.barra] = a.barra.name
        p[Claves.noche] = a.noche.name
        p[Claves.brillo] = a.brillo
        p[Claves.velocimetro] = a.velocimetro
        p[Claves.fondo] = a.fondo.name
        val atajos = a.atajos
        if (atajos == null) p.remove(Claves.atajos) else p[Claves.atajos] = atajos.joinToString(",")
    }

    private inline fun <reified T : Enum<T>> enumSeguro(valor: String?, porDefecto: T): T =
        valor?.let { v -> enumValues<T>().firstOrNull { it.name == v } } ?: porDefecto
}
