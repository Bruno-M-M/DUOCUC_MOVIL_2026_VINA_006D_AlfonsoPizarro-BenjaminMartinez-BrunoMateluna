package com.fundaciontextil.ui.chat

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatoChatTest {

    private val santiago = ZoneId.of("America/Santiago")
    private val hoy = LocalDate.of(2026, 12, 10)

    private fun mensaje(clave: String, instante: String) =
        MensajeEnPantalla(clave, null, "x", true, Instant.parse(instante))

    @Test
    fun `en la bandeja se ve la hora de hoy, ayer o la fecha`() {
        assertEquals("12:30", cuandoFue(Instant.parse("2026-12-10T15:30:00Z"), santiago, hoy))
        assertEquals("Ayer", cuandoFue(Instant.parse("2026-12-09T15:30:00Z"), santiago, hoy))
        assertEquals("1 dic", cuandoFue(Instant.parse("2026-12-01T15:30:00Z"), santiago, hoy).removeSuffix("."))
    }

    @Test
    fun `los mensajes se separan por dia`() {
        val elementos = agruparPorDia(
            listOf(
                mensaje("a", "2026-12-09T15:00:00Z"),
                mensaje("b", "2026-12-10T15:00:00Z"),
                mensaje("c", "2026-12-10T16:00:00Z"),
            ),
            santiago,
            hoy,
        )

        assertEquals(
            listOf("Ayer", "a", "Hoy", "b", "c"),
            elementos.map {
                when (it) {
                    is ElementoChat.Dia -> it.titulo
                    is ElementoChat.Burbuja -> it.mensaje.clave
                }
            },
        )
    }

    @Test
    fun `un dia anterior lleva el nombre del dia`() {
        assertEquals("Lunes 7 de diciembre", tituloDelDia(LocalDate.of(2026, 12, 7), hoy))
    }
}
