package com.example.agendamentos.data

import com.example.agendamentos.shared.Agendamento
import com.example.agendamentos.shared.Erro
import com.example.agendamentos.shared.Horario
import com.example.agendamentos.shared.NovoAgendamento
import com.example.agendamentos.shared.PORTA_SERVIDOR
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Endereço padrão do servidor. No emulador, 10.0.2.2 aponta para o computador.
 * Num celular de verdade, troque pelo botão "Servidor" na tela inicial do app
 * (o servidor mostra o endereço certo no console ao iniciar).
 */
const val ENDERECO_SERVIDOR = "http://10.0.2.2:$PORTA_SERVIDOR"

/** Erro devolvido pelo servidor (ex.: horário ocupado), com mensagem pronta para mostrar. */
class ErroDaApi(mensagem: String) : Exception(mensagem)

/** Todas as chamadas que o app faz ao back-end. */
class AgendamentoApi(var baseUrl: String = ENDERECO_SERVIDOR) {

    private val client = HttpClient(Android) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        engine {
            connectTimeout = 5_000
            socketTimeout = 10_000
        }
    }

    suspend fun listarAgendamentos(): List<Agendamento> =
        client.get("$baseUrl/agendamentos").corpoOuErro()

    suspend fun listarServicos(): List<String> =
        client.get("$baseUrl/servicos").corpoOuErro()

    suspend fun listarHorarios(data: String): List<Horario> =
        client.get("$baseUrl/horarios") { parameter("data", data) }.corpoOuErro()

    suspend fun criar(novo: NovoAgendamento): Agendamento =
        client.post("$baseUrl/agendamentos") {
            contentType(ContentType.Application.Json)
            setBody(novo)
        }.corpoOuErro()

    suspend fun cancelar(id: Long) {
        val resposta = client.delete("$baseUrl/agendamentos/$id")
        if (!resposta.status.isSuccess()) throw ErroDaApi(resposta.mensagemDeErro())
    }

    fun fechar() = client.close()
}

private suspend inline fun <reified T> HttpResponse.corpoOuErro(): T =
    if (status.isSuccess()) body() else throw ErroDaApi(mensagemDeErro())

private suspend fun HttpResponse.mensagemDeErro(): String =
    runCatching { body<Erro>().mensagem }.getOrDefault("Erro ${status.value} no servidor")
