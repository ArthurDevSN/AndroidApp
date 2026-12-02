package com.example.agendamentos.server

import com.example.agendamentos.shared.Erro
import com.example.agendamentos.shared.NovoAgendamento
import com.example.agendamentos.shared.PORTA_SERVIDOR
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * Back-end do app de agendamentos.
 *
 * Rode com ./gradlew :server:run (ou pela seta verde ao lado desta função no Android Studio).
 * Os dados ficam salvos no arquivo server/agendamentos.json. Se ele não existir,
 * é criado com dados fake (veja DadosFake.kt).
 */
fun main() {
    val arquivo = arquivoDeDados()
    val primeiraVez = !arquivo.exists()
    val repositorio = Repositorio(arquivo)
    if (primeiraVez) {
        // Na primeira execução, já começa com dados fake para o app ter o que mostrar
        repositorio.substituirTodos(DadosFake.gerar())
        println("Banco de dados criado com ${repositorio.quantidade()} agendamentos fake")
    }
    println("Dados em: ${arquivo.absolutePath}")
    println("Servidor de agendamentos em http://localhost:$PORTA_SERVIDOR")
    println("  - Emulador:  http://10.0.2.2:$PORTA_SERVIDOR")
    enderecosNaRede().forEach { ip ->
        println("  - Celular na mesma rede Wi-Fi:  http://$ip:$PORTA_SERVIDOR")
    }
    embeddedServer(Netty, port = PORTA_SERVIDOR, host = "0.0.0.0") {
        modulo(repositorio)
    }.start(wait = true)
}

/** IPs deste computador na rede local (ex.: 192.168.0.10), que o celular pode usar. */
private fun enderecosNaRede(): List<String> = try {
    NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback && !it.isVirtual }
        .flatMap { it.inetAddresses.toList() }
        .filter { it is Inet4Address && it.isSiteLocalAddress }
        .map { it.hostAddress }
        .distinct()
} catch (_: Exception) {
    emptyList()
}

fun Application.modulo(repositorio: Repositorio) {
    install(ContentNegotiation) { json() }
    install(CallLogging)
    install(StatusPages) {
        exception<BadRequestException> { call, _ ->
            call.respond(HttpStatusCode.BadRequest, Erro("Requisição inválida"))
        }
        exception<Throwable> { call, causa ->
            call.respond(HttpStatusCode.InternalServerError, Erro(causa.message ?: "Erro interno"))
        }
    }

    routing {
        get("/") {
            call.respondText("Servidor de agendamentos rodando")
        }

        // Lista de serviços oferecidos
        get("/servicos") {
            call.respond(Agenda.SERVICOS)
        }

        // Todos os agendamentos, ou só os de um dia: /agendamentos?data=2026-12-03
        get("/agendamentos") {
            call.respond(repositorio.listar(call.request.queryParameters["data"]))
        }

        // Horários do dia, com indicação de quais estão livres: /horarios?data=2026-12-03
        get("/horarios") {
            val data = Agenda.lerData(call.request.queryParameters["data"])
            if (data == null) {
                call.respond(HttpStatusCode.BadRequest, Erro("Informe a data no formato AAAA-MM-DD"))
            } else {
                call.respond(repositorio.horarios(data))
            }
        }

        // Cria um agendamento
        post("/agendamentos") {
            val novo = call.receive<NovoAgendamento>()
            when (val resultado = repositorio.criar(novo)) {
                is Resultado.Criado -> call.respond(HttpStatusCode.Created, resultado.agendamento)
                is Resultado.Recusado -> call.respond(resultado.status, Erro(resultado.mensagem))
            }
        }

        // Cancela (apaga) um agendamento
        delete("/agendamentos/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
            when {
                id == null -> call.respond(HttpStatusCode.BadRequest, Erro("Id inválido"))
                repositorio.cancelar(id) -> call.respond(HttpStatusCode.NoContent)
                else -> call.respond(HttpStatusCode.NotFound, Erro("Agendamento não encontrado"))
            }
        }
    }
}
