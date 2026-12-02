package com.example.agendamentos.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
private val FORMATO_LONGO = DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM", PT_BR)
private val FORMATO_CURTO = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)

/** Ex.: "Hoje · Quarta-feira, 02 de dezembro" */
fun formatarDataLonga(data: LocalDate): String {
    val texto = data.format(FORMATO_LONGO).replaceFirstChar { it.titlecase(PT_BR) }
    val hoje = LocalDate.now()
    return when (data) {
        hoje -> "Hoje · $texto"
        hoje.plusDays(1) -> "Amanhã · $texto"
        else -> texto
    }
}

fun formatarDataLonga(data: String): String =
    runCatching { formatarDataLonga(LocalDate.parse(data)) }.getOrDefault(data)

/** Ex.: "02/12/2026" */
fun formatarDataCurta(data: String): String =
    runCatching { LocalDate.parse(data).format(FORMATO_CURTO) }.getOrDefault(data)
