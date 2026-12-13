package com.fundaciontextil.ui.chat

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ESPANOL = Locale.forLanguageTag("es-CL")
private val HORA = DateTimeFormatter.ofPattern("HH:mm", ESPANOL)
private val FECHA_CORTA = DateTimeFormatter.ofPattern("d MMM", ESPANOL)
private val FECHA_LARGA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ESPANOL)

internal sealed interface ElementoChat {
    data class Dia(val titulo: String) : ElementoChat
    data class Burbuja(val mensaje: MensajeEnPantalla) : ElementoChat
}

internal fun horaDe(instante: Instant, zona: ZoneId = ZoneId.systemDefault()): String =
    instante.atZone(zona).format(HORA)

// Bandeja: la hora si es de hoy, "Ayer" o la fecha corta.
internal fun cuandoFue(
    instante: Instant,
    zona: ZoneId = ZoneId.systemDefault(),
    hoy: LocalDate = LocalDate.now(zona),
): String {
    val fecha = instante.atZone(zona)
    return when (fecha.toLocalDate()) {
        hoy -> fecha.format(HORA)
        hoy.minusDays(1) -> "Ayer"
        else -> fecha.format(FECHA_CORTA)
    }
}

internal fun tituloDelDia(fecha: LocalDate, hoy: LocalDate): String = when (fecha) {
    hoy -> "Hoy"
    hoy.minusDays(1) -> "Ayer"
    else -> fecha.format(FECHA_LARGA).replaceFirstChar { it.titlecase(ESPANOL) }
}

internal fun agruparPorDia(
    mensajes: List<MensajeEnPantalla>,
    zona: ZoneId = ZoneId.systemDefault(),
    hoy: LocalDate = LocalDate.now(zona),
): List<ElementoChat> = buildList {
    var diaActual: LocalDate? = null
    for (mensaje in mensajes) {
        val dia = mensaje.hora.atZone(zona).toLocalDate()
        if (dia != diaActual) {
            add(ElementoChat.Dia(tituloDelDia(dia, hoy)))
            diaActual = dia
        }
        add(ElementoChat.Burbuja(mensaje))
    }
}
