package com.launcherauto.app.futuro

import kotlinx.coroutines.flow.Flow

/*
 * PARA MÁS ADELANTE. Nada de esto se usa todavía: solo deja armado el lugar
 * donde van a vivir estas funciones, para no tener que reordenar la app después.
 */

// ---------- Datos de la camioneta por OBD2 (adaptador ELM327 por Bluetooth) ----------

data class DatosVehiculo(
    val rpm: Int?,
    val temperaturaMotor: Int?,
    val velocidadKmh: Int?,
    val codigosFalla: List<String>,
)

/** Una fuente de datos del auto. La primera implementación va a ser el ELM327 por Bluetooth. */
interface FuenteDatosVehiculo {
    val datos: Flow<DatosVehiculo?>
    suspend fun conectar(direccionBluetooth: String): Boolean
    fun desconectar()
}

// ---------- Registro de kilómetros y cargas de combustible ----------

data class CargaCombustible(
    val fechaMillis: Long,
    val kilometraje: Int,
    val litros: Double,
    val precioTotal: Double?,
    val tanqueLleno: Boolean,
)

interface RegistroCombustible {
    val cargas: Flow<List<CargaCombustible>>
    suspend fun agregar(carga: CargaCombustible)
    suspend fun borrar(carga: CargaCombustible)
}
