package com.example.agendamentos.server

import com.example.agendamentos.shared.Agendamento
import com.example.agendamentos.shared.Horario
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApiTest {
    // "Agora" fixo: segunda-feira, 07/12/2026, 09:10
    private val relogio = Clock.fixed(Instant.parse("2026-12-07T12:10:00Z"), ZoneId.of("America/Sao_Paulo"))

    private fun novo(hora: String, data: String = "2026-12-08") =
        """{"cliente":"Ana","servico":"Barba","data":"$data","hora":"$hora"}"""

    @Test
    fun fluxoCompleto() = testApplication {
        application { modulo(Repositorio(arquivo = null, relogio = relogio)) }

        // cria
        val criado = client.post("/agendamentos") {
            contentType(ContentType.Application.Json); setBody(novo("10:00"))
        }
        assertEquals(HttpStatusCode.Created, criado.status)
        val ag = Json.decodeFromString<Agendamento>(criado.bodyAsText())
        assertEquals(1, ag.id)

        // mesmo horário -> conflito
        val repetido = client.post("/agendamentos") {
            contentType(ContentType.Application.Json); setBody(novo("10:00"))
        }
        assertEquals(HttpStatusCode.Conflict, repetido.status)

        // horário ocupado aparece como indisponível
        val horarios = Json.decodeFromString<List<Horario>>(client.get("/horarios?data=2026-12-08").bodyAsText())
        assertEquals(20, horarios.size)
        assertFalse(horarios.first { it.hora == "10:00" }.disponivel)
        assertTrue(horarios.first { it.hora == "10:30" }.disponivel)

        // hoje: horários antes de 09:10 já passaram
        val hoje = Json.decodeFromString<List<Horario>>(client.get("/horarios?data=2026-12-07").bodyAsText())
        assertFalse(hoje.first { it.hora == "09:00" }.disponivel)
        assertTrue(hoje.first { it.hora == "09:30" }.disponivel)

        // domingo fechado
        assertEquals("[]", client.get("/horarios?data=2026-12-13").bodyAsText())
        assertEquals(HttpStatusCode.BadRequest, client.post("/agendamentos") {
            contentType(ContentType.Application.Json); setBody(novo("10:00", data = "2026-12-13"))
        }.status)

        // lista e cancela
        assertEquals(1, Json.decodeFromString<List<Agendamento>>(client.get("/agendamentos").bodyAsText()).size)
        assertEquals(HttpStatusCode.NoContent, client.delete("/agendamentos/1").status)
        assertEquals(HttpStatusCode.NotFound, client.delete("/agendamentos/1").status)
        assertEquals("[]", client.get("/agendamentos").bodyAsText())
    }
}
