package com.launcherauto.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.launcherauto.app.llamadas.Contacto
import com.launcherauto.app.llamadas.Llamadas
import com.launcherauto.app.llamadas.Reciente
import com.launcherauto.app.llamadas.TipoLlamada
import com.launcherauto.app.ui.tema.LocalTema
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class Pestana(val titulo: String) { RECIENTES("Recientes"), FAVORITOS("Favoritos"), CONTACTOS("Contactos"), TECLADO("Teclado") }

/** Rojo apagado, solo para llamadas perdidas y el botón de colgar. */
private val ROJO = Color(0xFFFF6B6B)

/**
 * Marcador propio: recientes, favoritos, contactos y teclado.
 * Llama directo desde acá porque Android Auto no deja abrir la app de teléfono del celular.
 */
@Composable
fun PantallaLlamadas(alAvisar: (String) -> Unit) {
    val tema = LocalTema.current
    val ctx = LocalContext.current
    var pestana by rememberSaveable { mutableStateOf(Pestana.RECIENTES) }
    var recarga by remember { mutableIntStateOf(0) }
    var faltan by remember { mutableStateOf(Llamadas.faltanPermisos(ctx)) }

    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        faltan = Llamadas.faltanPermisos(ctx)
        recarga++
    }
    // Al volver a la app (por ejemplo después de cortar) se actualiza la lista.
    LifecycleResumeEffect(Unit) {
        faltan = Llamadas.faltanPermisos(ctx)
        recarga++
        onPauseOrDispose { }
    }

    val contactos by produceState(emptyList<Contacto>(), recarga) {
        value = withContext(Dispatchers.IO) { Llamadas.contactos(ctx) }
    }
    val recientes by produceState(emptyList<Reciente>(), recarga) {
        value = withContext(Dispatchers.IO) { Llamadas.recientes(ctx) }
    }
    // ¿Hay una llamada en curso? Se revisa cada segundo y medio.
    val enLlamada by produceState(false) {
        while (true) {
            value = Llamadas.enLlamada(ctx)
            delay(1500)
        }
    }
    LaunchedEffect(enLlamada) { if (!enLlamada) recarga++ }

    val llamar: (String) -> Unit = { numero ->
        if (!Llamadas.llamar(ctx, numero)) {
            alAvisar("No se pudo llamar. Revisá el permiso de llamadas en el celular.")
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Pestana.entries.forEach { p ->
                Opcion(p.titulo, elegida = p == pestana) { pestana = p }
            }
        }

        if (enLlamada) {
            BarraEnLlamada(alColgar = {
                if (!Llamadas.colgar(ctx)) alAvisar("No se pudo cortar desde acá. Cortá desde Android Auto o el volante.")
            })
        }

        if (faltan && pestana != Pestana.TECLADO) {
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Texto("Para ver tus contactos y llamar desde acá, la app necesita permiso.", 18.sp, lineas = 2)
                Texto(
                    "Si el pedido no aparece en la pantalla del auto, abrí Launcher Auto en el celular y entrá a Llamadas.",
                    15.sp, color = tema.suave, lineas = 2,
                )
                Box { Opcion("Dar permiso", elegida = true) { pedir.launch(Llamadas.PERMISOS) } }
            }
            return@Column
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (pestana) {
                Pestana.RECIENTES -> ListaRecientes(recientes, llamar)
                Pestana.FAVORITOS -> ListaContactos(contactos.filter { it.favorito }, "No tenés contactos favoritos. Marcalos con la estrella en la app de contactos.", llamar)
                Pestana.CONTACTOS -> ListaContactos(contactos, "No hay contactos con número.", llamar)
                Pestana.TECLADO -> Teclado(llamar)
            }
        }
    }
}

@Composable
private fun BarraEnLlamada(alColgar: () -> Unit) {
    val tema = LocalTema.current
    val forma = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(tema.vidrio)
            .border(1.dp, ROJO.copy(alpha = 0.6f), forma)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Texto("Llamada en curso", 17.sp, Modifier.weight(1f), peso = FontWeight.Medium)
        BotonRedondo(Iconos.llamadas, ROJO, girado = true, tam = 52, alTocar = alColgar)
    }
}

@Composable
private fun ListaRecientes(lista: List<Reciente>, llamar: (String) -> Unit) {
    val tema = LocalTema.current
    if (lista.isEmpty()) {
        Texto("No hay llamadas recientes.", 17.sp, color = tema.suave)
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(lista) { r ->
            val detalle = when (r.tipo) {
                TipoLlamada.PERDIDA -> "Perdida"
                TipoLlamada.SALIENTE -> "Saliente"
                TipoLlamada.ENTRANTE -> "Entrante"
            } + " · " + cuando(r.fecha)
            Fila(
                titulo = r.nombre ?: r.numero,
                detalle = if (r.nombre != null) "$detalle · ${r.numero}" else detalle,
                colorTitulo = if (r.tipo == TipoLlamada.PERDIDA) ROJO else tema.texto,
                alTocar = { llamar(r.numero) },
            )
        }
    }
}

@Composable
private fun ListaContactos(lista: List<Contacto>, vacio: String, llamar: (String) -> Unit) {
    val tema = LocalTema.current
    if (lista.isEmpty()) {
        Texto(vacio, 17.sp, color = tema.suave, lineas = 2)
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(lista) { c ->
            Fila(titulo = c.nombre, detalle = c.numero, colorTitulo = tema.texto, alTocar = { llamar(c.numero) })
        }
    }
}

/** Una fila grande, fácil de tocar: inicial, nombre, detalle y el teléfono a la derecha. */
@Composable
private fun Fila(titulo: String, detalle: String, colorTitulo: Color, alTocar: () -> Unit) {
    val tema = LocalTema.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = alTocar)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).border(1.dp, tema.linea, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Texto(titulo.take(1).uppercase(), 18.sp, color = tema.acento) }
        Column(Modifier.weight(1f)) {
            Texto(titulo, 19.sp, color = colorTitulo, peso = FontWeight.Medium)
            Texto(detalle, 14.sp, color = tema.suave)
        }
        IconoLinea(Iconos.llamadas, tema.acento, 26.dp)
    }
}

@Composable
private fun Teclado(llamar: (String) -> Unit) {
    val tema = LocalTema.current
    var numero by rememberSaveable { mutableStateOf("") }
    val filas = listOf("123", "456", "789", "*0#")
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.fillMaxHeight().width(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            filas.forEach { fila ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fila.forEach { tecla ->
                        val forma = RoundedCornerShape(14.dp)
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(forma)
                                .border(1.dp, tema.linea, forma)
                                .clickable { if (numero.length < 20) numero += tecla },
                            contentAlignment = Alignment.Center,
                        ) { Texto(tecla.toString(), 26.sp) }
                    }
                }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Texto(
                numero.ifEmpty { "Marcá un número" }, if (numero.isEmpty()) 18.sp else 30.sp,
                color = if (numero.isEmpty()) tema.suave else tema.texto, alineacion = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                BotonRedondo(Iconos.quitar, tema.suave, tam = 56) { numero = numero.dropLast(1) }
                BotonRedondo(Iconos.llamadas, tema.acento, tam = 72) { if (numero.isNotEmpty()) llamar(numero) }
            }
        }
    }
}

@Composable
private fun BotonRedondo(icono: String, color: Color, tam: Int, girado: Boolean = false, alTocar: () -> Unit) {
    Box(
        Modifier
            .size(tam.dp)
            .clip(CircleShape)
            .border(1.5.dp, color, CircleShape)
            .clickable(onClick = alTocar),
        contentAlignment = Alignment.Center,
    ) {
        IconoLinea(icono, color, (tam * 0.42f).dp, Modifier.rotate(if (girado) 135f else 0f), grosor = 1.8f)
    }
}

/** "14:32" si es de hoy, "ayer 14:32", y si no la fecha corta. */
private fun cuando(fecha: Long): String {
    val hoy = Calendar.getInstance()
    val c = Calendar.getInstance().apply { timeInMillis = fecha }
    val hora = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(fecha))
    val mismoAnio = hoy.get(Calendar.YEAR) == c.get(Calendar.YEAR)
    val dias = hoy.get(Calendar.DAY_OF_YEAR) - c.get(Calendar.DAY_OF_YEAR)
    return when {
        mismoAnio && dias == 0 -> hora
        mismoAnio && dias == 1 -> "ayer $hora"
        else -> SimpleDateFormat("d/M", Locale.getDefault()).format(Date(fecha)) + " $hora"
    }
}
