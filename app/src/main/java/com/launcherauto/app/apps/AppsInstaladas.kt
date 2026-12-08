package com.launcherauto.app.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.launcherauto.app.ajustes.ATAJO_MUSICA

/** enAuto = la app se puede abrir en la pantalla de la camioneta (declara la categoría de Android Auto). */
data class AppInfo(val paquete: String, val nombre: String, val icono: ImageBitmap, val enAuto: Boolean = false)

/** Categoría que Android Auto pide para dejar abrir una app en el auto (la que agregan AABrowser y AA Anything). */
const val CATEGORIA_AUTO = "android.intent.category.CAR_LAUNCHER"

object AppsInstaladas {

    fun listar(context: Context): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val actividades = pm.queryIntentActivities(intent, 0)
        val deAuto = paquetesDeAuto(context)
        return actividades
            .map { ri ->
                AppInfo(
                    paquete = ri.activityInfo.packageName,
                    nombre = ri.loadLabel(pm).toString(),
                    icono = ri.loadIcon(pm).toBitmap(128, 128).asImageBitmap(),
                    enAuto = ri.activityInfo.packageName in deAuto,
                )
            }
            .filter { it.paquete != context.packageName }
            .distinctBy { it.paquete }
            .sortedBy { it.nombre.lowercase() }
    }

    @Suppress("DEPRECATION")
    private fun actividadesDeAuto(context: Context) =
        context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(CATEGORIA_AUTO), 0)

    private fun paquetesDeAuto(context: Context): Set<String> =
        actividadesDeAuto(context).map { it.activityInfo.packageName }.toSet()

    /** La pantalla de la app preparada para el auto (null si la app no tiene una). */
    fun intentAuto(context: Context, paquete: String): Intent? {
        val ai = actividadesDeAuto(context).firstOrNull { it.activityInfo.packageName == paquete }?.activityInfo ?: return null
        return Intent(Intent.ACTION_MAIN).addCategory(CATEGORIA_AUTO).setClassName(ai.packageName, ai.name)
    }

    fun abrir(context: Context, paquete: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(paquete) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** Atajos de la primera vez: música, un mapa y el teléfono (si están instalados). */
    fun atajosIniciales(context: Context): List<String> {
        val pm = context.packageManager
        fun instalada(p: String) = pm.getLaunchIntentForPackage(p) != null

        val mapa = listOf("com.google.android.apps.maps", "com.waze").firstOrNull { instalada(it) }
        @Suppress("DEPRECATION")
        val telefono = pm.resolveActivity(Intent(Intent.ACTION_DIAL), PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
            ?.takeIf { it != "android" && instalada(it) }

        return listOfNotNull(ATAJO_MUSICA, mapa, telefono)
    }
}
