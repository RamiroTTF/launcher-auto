package com.launcherauto.app.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/** Lo que está sonando ahora, en cualquier app del celular. */
data class EstadoMedia(
    val titulo: String,
    val artista: String,
    val portada: Bitmap?,
    val app: String,
    val reproduciendo: Boolean,
    val posicionMs: Long,
    val duracionMs: Long,
    val actualizadoEn: Long,
    val velocidad: Float,
)

/**
 * Lee el reproductor activo del celular (MediaSession) y lo controla.
 * Elige la sesión que está sonando; si ninguna suena, la última usada.
 */
class Reproduccion(private val context: Context) {

    private val _estado = MutableStateFlow<EstadoMedia?>(null)
    val estado: StateFlow<EstadoMedia?> = _estado

    private val componente = ComponentName(context, ListenerNotificaciones::class.java)
    private val principal = Handler(Looper.getMainLooper())
    private var manager: MediaSessionManager? = null
    private var controlador: MediaController? = null

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publicar()
        override fun onPlaybackStateChanged(state: PlaybackState?) = elegir()
        override fun onSessionDestroyed() = elegir()
    }

    private val alCambiarSesiones = MediaSessionManager.OnActiveSessionsChangedListener { elegir() }

    fun tieneAcceso(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun iniciar() {
        if (manager != null || !tieneAcceso()) return
        val m = context.getSystemService(MediaSessionManager::class.java) ?: return
        try {
            m.addOnActiveSessionsChangedListener(alCambiarSesiones, componente, principal)
            manager = m
            elegir()
        } catch (e: SecurityException) {
            // Todavía sin acceso a notificaciones.
        }
    }

    fun detener() {
        manager?.removeOnActiveSessionsChangedListener(alCambiarSesiones)
        manager = null
        controlador?.unregisterCallback(callback)
        controlador = null
    }

    private fun elegir() {
        val m = manager ?: return
        val sesiones = try {
            m.getActiveSessions(componente)
        } catch (e: SecurityException) {
            emptyList()
        }
        val nuevo = sesiones.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sesiones.firstOrNull()
        if (nuevo?.sessionToken != controlador?.sessionToken) {
            controlador?.unregisterCallback(callback)
            controlador = nuevo
            nuevo?.registerCallback(callback, principal)
        }
        publicar()
    }

    private fun publicar() {
        val c = controlador
        if (c == null) {
            _estado.value = null
            return
        }
        val md = c.metadata
        val ps = c.playbackState
        val pm = context.packageManager
        val nombreApp = try {
            pm.getApplicationLabel(pm.getApplicationInfo(c.packageName, 0)).toString()
        } catch (e: Exception) {
            c.packageName
        }
        _estado.value = EstadoMedia(
            titulo = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: "Sin título",
            artista = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: "",
            portada = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
            app = nombreApp,
            reproduciendo = ps?.state == PlaybackState.STATE_PLAYING,
            posicionMs = ps?.position ?: 0L,
            duracionMs = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            actualizadoEn = ps?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(),
            velocidad = ps?.playbackSpeed ?: 1f,
        )
    }

    /** Posición actual estimada (el reproductor no avisa cada segundo, así que se calcula). */
    fun posicionAhora(e: EstadoMedia): Long {
        val pos = if (e.reproduciendo) {
            e.posicionMs + ((SystemClock.elapsedRealtime() - e.actualizadoEn) * e.velocidad).toLong()
        } else {
            e.posicionMs
        }
        return if (e.duracionMs > 0) pos.coerceIn(0L, e.duracionMs) else pos.coerceAtLeast(0L)
    }

    fun playPausa() {
        val c = controlador ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
        else c.transportControls.play()
    }

    fun siguiente() {
        controlador?.transportControls?.skipToNext()
    }

    fun anterior() {
        controlador?.transportControls?.skipToPrevious()
    }

    fun irA(ms: Long) {
        controlador?.transportControls?.seekTo(ms)
    }
}

/** Volumen de la música (el mismo que suena por el auto cuando está conectado). */
class Volumen(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val maximo get() = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

    fun fraccion(): Float = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maximo

    fun fijar(f: Float) {
        val nivel = (f * maximo).roundToInt().coerceIn(0, maximo)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, nivel, 0)
    }
}
