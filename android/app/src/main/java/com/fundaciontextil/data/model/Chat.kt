package com.fundaciontextil.data.model

import java.time.Instant

data class Conversacion(
    val id: Long,
    val emprendedoraId: Long,
    val contraparte: String,
    val soyEmprendedora: Boolean,
    val ultimoMensaje: String?,
    val actualizadaEn: Instant,
    val noLeidos: Long,
)

data class Mensaje(
    val id: Long,
    val texto: String,
    val propio: Boolean,
    val leido: Boolean,
    val creadoEn: Instant,
)
