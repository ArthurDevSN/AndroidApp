package com.example.agendamentos.server

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DadosFakeTest {
    @Test
    fun dadosRespeitamAsRegrasDaAgenda() {
        val hoje = LocalDate.of(2026, 12, 2)
        val dados = DadosFake.gerar(hoje = hoje, aleatorio = Random(42))

        assertTrue(dados.size > 50)
        assertEquals(dados.size, dados.map { it.id }.toSet().size, "ids repetidos")
        assertEquals(dados.size, dados.map { it.data to it.hora }.toSet().size, "horários em conflito")
        assertTrue(dados.none { LocalDate.parse(it.data).dayOfWeek == DayOfWeek.SUNDAY })
        assertTrue(dados.all { it.hora in Agenda.gradeDeHorarios() && it.servico in Agenda.SERVICOS })
        assertTrue(dados.any { LocalDate.parse(it.data) < hoje } && dados.any { LocalDate.parse(it.data) > hoje })
    }
}
