package com.launcherauto.app.media

import android.service.notification.NotificationListenerService

/**
 * No hace nada con las notificaciones. Android exige que exista este servicio
 * (y que el usuario le dé "Acceso a notificaciones") para dejar que la app
 * vea y controle lo que suena en Spotify, YouTube Music, etc.
 */
class ListenerNotificaciones : NotificationListenerService()
