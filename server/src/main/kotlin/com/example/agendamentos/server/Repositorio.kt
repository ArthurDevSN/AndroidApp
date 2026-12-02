package com.example.agendamentos.server

import com.example.agendamentos.shared.Agendamento
import com.example.agendamentos.shared.Horario
import com.example.agendamentos.shared.NovoAgendamento
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime

sealed interface Resultado {
    data class Criado(val agendamento: Agendamento) : Resultado
    data class Recusado(val status: HttpStatusCode, val mensagem: String) : Resultado
}

/**
 * Guarda os agendamentos em memória e salva tudo num arquivo JSON a cada mudança,
 * para que nada se perca quando o servidor for reiniciado.
 */
class Repositorio(
    private val arquivo: File?,
    private val relogio: Clock = Clock.systemDefaultZone(),
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val agendamentos = mutableListOf<Agendamento>()
    private val trava = Any()

    init {
        if (arquivo != null && arquivo.exists()) {
            agendamentos += json.decodeFromString<List<Agendamento>>(arquivo.readText())
        }
    }

    fun listar(data: String? = null): List<Agendamento> = synchronized(trava) {
        agendamentos
            .filter { data == null || it.data == data }
            .sortedWith(compareBy({ it.data }, { it.hora }))
    }

    fun horarios(data: LocalDate): List<Horario> = synchronized(trava) {
        if (!Agenda.abertoEm(data)) return emptyList()
        val ocupados = agendamentos.filter { it.data == data.toString() }.map { it.hora }.toSet()
        val agora = LocalDateTime.now(relogio)
        Agenda.gradeDeHorarios().map { hora ->
            val noPassado = LocalDateTime.of(data, Agenda.lerHora(hora)) <= agora
            Horario(hora = hora, disponivel = hora !in ocupados && !noPassado)
        }
    }

    fun criar(novo: NovoAgendamento): Resultado = synchronized(trava) {
        val data = Agenda.lerData(novo.data)
        val hora = Agenda.lerHora(novo.hora)
        when {
            novo.cliente.isBlank() -> recusar("Informe o nome do cliente")
            novo.servico !in Agenda.SERVICOS -> recusar("Serviço inválido")
            data == null -> recusar("Data inválida")
            hora == null || novo.hora !in Agenda.gradeDeHorarios() -> recusar("Horário inválido")
            !Agenda.abertoEm(data) -> recusar("Não atendemos aos domingos")
            LocalDateTime.of(data, hora) <= LocalDateTime.now(relogio) -> recusar("Esse horário já passou")
            agendamentos.any { it.data == novo.data && it.hora == novo.hora } ->
                Resultado.Recusado(HttpStatusCode.Conflict, "Esse horário acabou de ser ocupado. Escolha outro.")
            else -> {
                val agendamento = Agendamento(
                    id = (agendamentos.maxOfOrNull { it.id } ?: 0) + 1,
                    cliente = novo.cliente.trim(),
                    telefone = novo.telefone.trim(),
                    servico = novo.servico,
                    data = novo.data,
                    hora = novo.hora,
                    observacao = novo.observacao.trim(),
                )
                agendamentos += agendamento
                salvar()
                Resultado.Criado(agendamento)
            }
        }
    }

    fun cancelar(id: Long): Boolean = synchronized(trava) {
        val removido = agendamentos.removeIf { it.id == id }
        if (removido) salvar()
        removido
    }

    /** Apaga tudo e coloca a lista informada no lugar (usado para carregar os dados fake). */
    fun substituirTodos(novos: List<Agendamento>) = synchronized(trava) {
        agendamentos.clear()
        agendamentos += novos
        salvar()
    }

    fun quantidade(): Int = synchronized(trava) { agendamentos.size }

    private fun recusar(mensagem: String) = Resultado.Recusado(HttpStatusCode.BadRequest, mensagem)

    private fun salvar() {
        arquivo?.writeText(json.encodeToString(agendamentos.toList()))
    }
}
