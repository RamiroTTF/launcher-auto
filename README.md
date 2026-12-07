# Launcher Auto

Launcher propio para la pantalla de la camioneta. Por ahora es la **versión preview**:
una app normal de Android, en horizontal, para probar el diseño en el celular.
La integración con Android Auto viene después (ver "Plan").

## Qué hace la preview

- **Reproductor** de lo que suene en cualquier app (Spotify, YouTube Music, etc.):
  portada, título, artista, barra de progreso (se toca para saltar), anterior, play/pausa,
  siguiente y barrita de volumen.
- **Barra translúcida** de atajos, abajo o a la izquierda. El ícono de grilla abre todas
  las apps y la Configuración.
- **Velocímetro** por GPS, escondido a la derecha: se abre con la pestañita del borde
  (tocándola o deslizando hacia la izquierda).
- **Configuración**: tema, tipografía, modo noche (automático, siempre, nunca), barra,
  velocímetro, volumen, brillo propio de la app, fondo (liso, imagen propia, fondo del
  celular) y atajos (agregar, quitar, ordenar).
- **Aviso de versión nueva** desde GitHub (hay que completar `REPO_GITHUB`, ver abajo).

## Dónde se cambia cada cosa

| Qué | Archivo |
|---|---|
| Colores y tipografías | `app/src/main/java/com/launcherauto/app/ui/tema/Tema.kt` |
| Íconos de línea | `app/src/main/java/com/launcherauto/app/ui/Comunes.kt` (objeto `Iconos`) |
| Repositorio para actualizaciones | `app/src/main/java/com/launcherauto/app/actualizaciones/Actualizaciones.kt` |
| Número de versión | `app/build.gradle.kts` (`versionCode` y `versionName`) |
| Lugar reservado para OBD2 y combustible | `app/src/main/java/com/launcherauto/app/futuro/Futuro.kt` |

## Permisos que pide

- **Acceso a notificaciones**: para ver y controlar lo que suena. Si Android no deja
  activarlo (pasa con apps instaladas por fuera de la Play Store): Ajustes > Apps >
  Launcher Auto > menú de tres puntos > *Permitir ajustes restringidos*.
- **Ubicación precisa**: solo para el velocímetro.
- **Archivos / Acceso a todos los archivos**: solo si se elige "Fondo del celular".
  En Android 14 o más nuevo puede no funcionar igual; usar "Imagen propia".
- Internet (actualizaciones) y volumen no piden nada al usuario.

## Cómo se compila

GitHub Actions compila el APK solo cada vez que se sube un cambio a `main` y lo deja
en el Release **preview** (siempre el mismo link: `releases/tag/preview`), para
bajarlo desde el celular.

Para publicar una versión estable: subir `versionCode`/`versionName`, y crear un tag
`vX.Y.Z` igual a `versionName`. El workflow crea el Release con el APK adjunto, y la
app avisa a las versiones viejas.

El APK se firma siempre con la misma clave (secretos `FIRMA_ARCHIVO_B64` y
`FIRMA_CLAVE` del repositorio), así cada versión se instala encima de la anterior.
La clave vive fuera del repositorio, en `C:\Proyectos\launcher-auto-firma`.

## Plan

1. Preview en el celular (esta versión).
2. Releases firmados y aviso de actualización funcionando.
3. Integración con Android Auto por el método no oficial (referencia: Fermata, GPL-3.0).
4. Abrir otras apps dentro del auto por espejado de pantalla.
5. Más adelante: registro de kilómetros y combustible, datos OBD2 (ELM327).
