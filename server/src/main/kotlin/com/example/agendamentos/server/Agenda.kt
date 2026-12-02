package com.example.agendamentos.server

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/** Regras da agenda: serviços, horário de funcionamento e intervalo entre horários. */
object Agenda {
    val SERVICOS = listOf("Corte de cabelo", "Barba", "Corte + barba", "Manicure", "Consulta")

    private val ABERTURA: LocalTime = LocalTime.of(8, 0)
    private val FECHAMENTO: LocalTime = LocalTime.of(18, 0)
    private const val INTERVALO_MINUTOS = 30L

    val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /** Não atendemos aos domingos. */
    fun abertoEm(data: LocalDate): Boolean = data.dayOfWeek != DayOfWeek.SUNDAY

    /** Todos os horários de um dia de funcionamento: 08:00, 08:30, ... 17:30. */
    fun gradeDeHorarios(): List<String> =
        generateSequence(ABERTURA) { it.plusMinutes(INTERVALO_MINUTOS) }
            .takeWhile { it < FECHAMENTO }
            .map { it.format(FORMATO_HORA) }
            .toList()

    fun lerData(texto: String?): LocalDate? = try {
        texto?.let(LocalDate::parse)
    } catch (_: DateTimeParseException) {
        null
    }

    fun lerHora(texto: String): LocalTime? = try {
        LocalTime.parse(texto, FORMATO_HORA)
    } catch (_: DateTimeParseException) {
        null
    }
}
