package com.launcherauto.app.fondo

import android.Manifest
import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Fondo de pantalla de la app.
 *  - Imagen propia: se copia adentro de la app, así no hace falta ningún permiso.
 *  - Fondo del celular: Android lo protege. Hasta Android 12 alcanza con "Archivos";
 *    desde Android 13 pide "Acceso a todos los archivos", y en Android 14 o más nuevo
 *    algunos celulares lo bloquean igual (en ese caso se usa la imagen propia).
 */
object Fondo {

    private fun archivo(context: Context) = File(context.filesDir, "fondo.jpg")

    suspend fun guardarPropia(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val entrada = context.contentResolver.openInputStream(uri) ?: return@runCatching false
            entrada.use { e -> archivo(context).outputStream().use { s -> e.copyTo(s) } }
            true
        }.getOrDefault(false)
    }

    suspend fun cargarPropia(context: Context): ImageBitmap? = withContext(Dispatchers.IO) {
        val f = archivo(context)
        if (!f.exists()) return@withContext null
        runCatching {
            // Se achica si es muy grande, para no gastar memoria de más.
            val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, medidas)
            var muestra = 1
            while (medidas.outWidth / (muestra * 2) >= 1920 || medidas.outHeight / (muestra * 2) >= 1920) muestra *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = muestra })?.asImageBitmap()
        }.getOrNull()
    }

    fun puedeLeerCelular(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }

    @SuppressLint("MissingPermission")
    suspend fun cargarCelular(context: Context): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching {
            WallpaperManager.getInstance(context).drawable?.toBitmap()?.asImageBitmap()
        }.getOrNull()
    }
}
