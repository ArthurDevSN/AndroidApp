package com.example.agendamentos.shared

import kotlinx.serialization.Serializable

/** Porta em que o servidor escuta. O app usa a mesma constante para se conectar. */
const val PORTA_SERVIDOR = 8080

/** Um agendamento salvo no servidor. Datas no formato AAAA-MM-DD e horas no formato HH:mm. */
@Serializable
data class Agendamento(
    val id: Long,
    val cliente: String,
    val telefone: String = "",
    val servico: String,
    val data: String,
    val hora: String,
    val observacao: String = "",
)

/** O que o app envia para criar um agendamento (o servidor gera o id). */
@Serializable
data class NovoAgendamento(
    val cliente: String,
    val telefone: String = "",
    val servico: String,
    val data: String,
    val hora: String,
    val observacao: String = "",
)

/** Um horário da agenda de um dia e se ele ainda está livre. */
@Serializable
data class Horario(
    val hora: String,
    val disponivel: Boolean,
)

/** Corpo das respostas de erro da API. */
@Serializable
data class Erro(
    val mensagem: String,
)
