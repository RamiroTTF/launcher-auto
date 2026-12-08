package com.launcherauto.app.llamadas

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat

data class Contacto(val nombre: String, val numero: String, val favorito: Boolean)

enum class TipoLlamada { ENTRANTE, SALIENTE, PERDIDA }

data class Reciente(val nombre: String?, val numero: String, val tipo: TipoLlamada, val fecha: Long)

/**
 * Contactos, llamadas recientes y hacer o cortar una llamada.
 * La llamada la hace el celular; Android Auto la pasa por los parlantes de la camioneta.
 */
object Llamadas {

    /** Permisos que pide la pantalla de llamadas. */
    val PERMISOS = arrayOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.ANSWER_PHONE_CALLS,
    )

    fun tiene(ctx: Context, permiso: String) =
        ContextCompat.checkSelfPermission(ctx, permiso) == PackageManager.PERMISSION_GRANTED

    fun faltanPermisos(ctx: Context) = PERMISOS.any { !tiene(ctx, it) }

    fun contactos(ctx: Context): List<Contacto> {
        if (!tiene(ctx, Manifest.permission.READ_CONTACTS)) return emptyList()
        val lista = mutableListOf<Contacto>()
        val vistos = HashSet<String>()
        val proyeccion = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.STARRED,
        )
        try {
            ctx.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI, proyeccion, null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY + " COLLATE LOCALIZED ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val nombre = c.getString(0)?.trim().orEmpty()
                    val numero = c.getString(1)?.trim().orEmpty()
                    if (nombre.isEmpty() || numero.isEmpty()) continue
                    // El mismo número suele estar repetido (WhatsApp, SIM, Google): se deja uno.
                    if (!vistos.add(nombre + "|" + soloDigitos(numero).takeLast(8))) continue
                    lista += Contacto(nombre, numero, c.getInt(2) == 1)
                }
            }
        } catch (e: Exception) {
            return emptyList()
        }
        return lista
    }

    fun recientes(ctx: Context, limite: Int = 50): List<Reciente> {
        if (!tiene(ctx, Manifest.permission.READ_CALL_LOG)) return emptyList()
        val lista = mutableListOf<Reciente>()
        val proyeccion = arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE)
        try {
            ctx.contentResolver.query(CallLog.Calls.CONTENT_URI, proyeccion, null, null, CallLog.Calls.DATE + " DESC")?.use { c ->
                while (c.moveToNext() && lista.size < limite) {
                    val numero = c.getString(1)?.trim().orEmpty()
                    if (numero.isEmpty()) continue
                    val tipo = when (c.getInt(2)) {
                        CallLog.Calls.OUTGOING_TYPE -> TipoLlamada.SALIENTE
                        CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> TipoLlamada.PERDIDA
                        else -> TipoLlamada.ENTRANTE
                    }
                    lista += Reciente(c.getString(0)?.takeIf { it.isNotBlank() }, numero, tipo, c.getLong(3))
                }
            }
        } catch (e: Exception) {
            return emptyList()
        }
        return lista
    }

    /**
     * Llama directo, sin abrir la app de teléfono (abrirla en el auto da el cartel de "no se puede acceder").
     * Devuelve false si falta el permiso o el celular no pudo.
     */
    @SuppressLint("MissingPermission")
    fun llamar(ctx: Context, numero: String): Boolean {
        if (!tiene(ctx, Manifest.permission.CALL_PHONE)) return false
        return try {
            ctx.getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", numero, null), null)
            true
        } catch (e: Exception) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun enLlamada(ctx: Context): Boolean {
        if (!tiene(ctx, Manifest.permission.READ_PHONE_STATE)) return false
        return try {
            ctx.getSystemService(TelecomManager::class.java).isInCall
        } catch (e: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    fun colgar(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        if (!tiene(ctx, Manifest.permission.ANSWER_PHONE_CALLS)) return false
        return try {
            ctx.getSystemService(TelecomManager::class.java).endCall()
        } catch (e: Exception) {
            false
        }
    }

    private fun soloDigitos(s: String) = s.filter { it.isDigit() }
}
