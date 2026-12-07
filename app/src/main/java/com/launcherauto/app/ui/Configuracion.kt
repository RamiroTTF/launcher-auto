package com.launcherauto.app.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.launcherauto.app.BuildConfig
import com.launcherauto.app.LauncherViewModel
import com.launcherauto.app.actualizaciones.REPO_GITHUB
import com.launcherauto.app.ajustes.ATAJO_MUSICA
import com.launcherauto.app.ajustes.Ajustes
import com.launcherauto.app.ajustes.ModoFondo
import com.launcherauto.app.ajustes.ModoNoche
import com.launcherauto.app.ajustes.PosicionBarra
import com.launcherauto.app.apps.AppInfo
import com.launcherauto.app.ui.tema.LocalTema
import com.launcherauto.app.ui.tema.Paletas
import com.launcherauto.app.ui.tema.Tipografias

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Configuracion(vm: LauncherViewModel, a: Ajustes, apps: List<AppInfo>) {
    val tema = LocalTema.current
    val context = LocalContext.current
    val volumen by vm.volumen.collectAsStateWithLifecycle()
    val permisoFondo by vm.permisoFondoCelular.collectAsStateWithLifecycle()
    var agregando by rememberSaveable { mutableStateOf(false) }

    val pedirUbicacion = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.permisoUbicacionDado()
    }
    val pedirArchivos = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.alVolver()
    }
    val elegirImagen = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.elegirImagen(uri)
    }
    val permisoUbicacion by vm.permisoUbicacion.collectAsStateWithLifecycle()

    val atajos = a.atajos ?: listOf(ATAJO_MUSICA)
    fun nombreAtajo(clave: String) =
        if (clave == ATAJO_MUSICA) "Música (reproductor)" else apps.firstOrNull { it.paquete == clave }?.nombre ?: clave
    fun mover(i: Int, d: Int) {
        val j = i + d
        if (j !in atajos.indices) return
        val l = atajos.toMutableList()
        l[i] = atajos[j]; l[j] = atajos[i]
        vm.cambiar { it.copy(atajos = l) }
    }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { Etiqueta("Configuración", color = tema.texto) }

        item {
            Fila("Tema") {
                Paletas.todas.forEach { p -> Opcion(p.nombre, a.paleta == p.id) { vm.cambiar { it.copy(paleta = p.id) } } }
            }
        }
        item {
            Fila("Tipografía") {
                Tipografias.todas.forEach { t -> Opcion(t.nombre, a.tipografia == t.id) { vm.cambiar { it.copy(tipografia = t.id) } } }
            }
        }
        item {
            Fila("Modo noche") {
                listOf(ModoNoche.AUTO to "Automático", ModoNoche.SIEMPRE to "Siempre", ModoNoche.NUNCA to "Nunca").forEach { (m, n) ->
                    Opcion(n, a.noche == m) { vm.cambiar { it.copy(noche = m) } }
                }
            }
        }
        item {
            Fila("Barra") {
                listOf(PosicionBarra.ABAJO to "Abajo", PosicionBarra.IZQUIERDA to "Izquierda").forEach { (p, n) ->
                    Opcion(n, a.barra == p) { vm.cambiar { it.copy(barra = p) } }
                }
            }
        }
        item {
            Fila("Velocímetro") {
                Opcion("Mostrar", a.velocimetro) {
                    vm.cambiar { it.copy(velocimetro = true) }
                    if (!permisoUbicacion) {
                        pedirUbicacion.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                }
                Opcion("Ocultar", !a.velocimetro) { vm.cambiar { it.copy(velocimetro = false) } }
                if (a.velocimetro && !permisoUbicacion) {
                    Opcion("Dar permiso de ubicación", true) {
                        pedirUbicacion.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                }
            }
        }
        item {
            FilaDeslizar("Volumen", volumen) { vm.fijarVolumen(it) }
        }
        item {
            // De 0.3 a 1: nunca se apaga del todo, para no quedarse sin ver nada.
            FilaDeslizar("Brillo de la app", (a.brillo - 0.3f) / 0.7f) { f -> vm.cambiar { it.copy(brillo = 0.3f + f * 0.7f) } }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Fila("Fondo") {
                    Opcion("Liso", a.fondo == ModoFondo.LISO) { vm.cambiar { it.copy(fondo = ModoFondo.LISO) } }
                    Opcion("Imagen propia", a.fondo == ModoFondo.PROPIA) {
                        elegirImagen.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    Opcion("Fondo del celular", a.fondo == ModoFondo.CELULAR) { vm.cambiar { it.copy(fondo = ModoFondo.CELULAR) } }
                }
                if (a.fondo == ModoFondo.CELULAR && !permisoFondo) {
                    Row(Modifier.padding(start = 196.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Texto(
                            "Para leer el fondo del celular Android pide permiso de archivos " +
                                "(desde Android 13, \"Acceso a todos los archivos\"). La app solo lo usa para eso. " +
                                "En Android 14 o más nuevo puede que igual no funcione: en ese caso usá Imagen propia.",
                            15.sp, Modifier.weight(1f), color = tema.suave, lineas = 4,
                        )
                        Opcion("Dar permiso", true) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            } else {
                                pedirArchivos.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                            }
                        }
                    }
                }
            }
        }

        item { Etiqueta("Atajos de la barra (en orden)", Modifier.padding(top = 8.dp)) }
        itemsIndexed(atajos, key = { _, c -> "atajo-$c" }) { i, clave ->
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                val icono = if (clave == ATAJO_MUSICA) Iconos.musica else iconoParaPaquete(clave)
                Box(Modifier.width(48.dp)) { if (icono != null) IconoLinea(icono, tema.texto, 24.dp) }
                Texto(nombreAtajo(clave), 18.sp, Modifier.weight(1f))
                BotonChico(Iconos.subir, "Subir") { mover(i, -1) }
                BotonChico(Iconos.bajar, "Bajar") { mover(i, 1) }
                if (clave != ATAJO_MUSICA) {
                    BotonChico(Iconos.quitar, "Quitar") { vm.cambiar { it.copy(atajos = atajos - clave) } }
                } else {
                    Box(Modifier.size(52.dp))
                }
            }
        }
        item {
            Opcion(if (agregando) "Cerrar lista" else "Agregar atajo", agregando) { agregando = !agregando }
        }
        if (agregando) {
            val disponibles = apps.filter { it.paquete !in atajos }
            itemsIndexed(disponibles, key = { _, app -> "agregar-${app.paquete}" }) { _, app ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable {
                            vm.cambiar { it.copy(atajos = (it.atajos ?: listOf(ATAJO_MUSICA)) + app.paquete) }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Image(app.icono, contentDescription = null, modifier = Modifier.size(36.dp))
                    Texto(app.nombre, 17.sp, Modifier.weight(1f))
                    IconoLinea(Iconos.agregar, tema.acento, 22.dp)
                }
            }
        }

        item {
            Texto(
                "Versión ${BuildConfig.VERSION_NAME}" + if (REPO_GITHUB.isBlank()) " · búsqueda de actualizaciones sin configurar" else " · github.com/$REPO_GITHUB",
                14.sp, Modifier.padding(top = 12.dp, bottom = 12.dp), color = tema.suave,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Fila(nombre: String, contenido: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Etiqueta(nombre, Modifier.width(196.dp))
        FlowRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            contenido()
        }
    }
}

@Composable
private fun FilaDeslizar(nombre: String, valor: Float, alCambiar: (Float) -> Unit) {
    val tema = LocalTema.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Etiqueta(nombre, Modifier.width(196.dp))
        Slider(
            value = valor.coerceIn(0f, 1f),
            onValueChange = alCambiar,
            modifier = Modifier.widthIn(max = 420.dp).weight(1f, fill = false).semantics { contentDescription = nombre },
            colors = SliderDefaults.colors(thumbColor = tema.acento, activeTrackColor = tema.acento, inactiveTrackColor = tema.linea),
        )
    }
}

@Composable
private fun BotonChico(trazo: String, nombre: String, alTocar: () -> Unit) {
    val tema = LocalTema.current
    Box(
        Modifier.size(52.dp).clickable(onClick = alTocar).semantics { contentDescription = nombre },
        contentAlignment = Alignment.Center,
    ) { IconoLinea(trazo, tema.suave, 22.dp, grosor = 1.8f) }
}
