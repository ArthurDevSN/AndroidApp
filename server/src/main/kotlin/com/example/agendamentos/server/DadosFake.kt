package com.example.agendamentos.server

import com.example.agendamentos.shared.Agendamento
import java.io.File
import java.time.LocalDate
import kotlin.random.Random

/**
 * Gera agendamentos fictícios para testar o app: da semana passada até daqui a duas semanas,
 * sempre a partir da data de hoje (assim os dados nunca ficam "velhos").
 *
 * Para gerar de novo, apagando o que existe: clique na seta verde ao lado de "fun main" abaixo,
 * ou rode ./gradlew :server:gerarDadosFake (com o servidor parado).
 */
object DadosFake {

    private val NOMES = listOf(
        "Ana", "Beatriz", "Camila", "Daniela", "Fernanda", "Gabriela", "Juliana", "Larissa",
        "Mariana", "Patrícia", "Renata", "Tatiane", "Bruno", "Carlos", "Diego", "Eduardo",
        "Felipe", "Gustavo", "Henrique", "João", "Lucas", "Marcelo", "Rafael", "Thiago",
    )
    private val SOBRENOMES = listOf(
        "Silva", "Santos", "Oliveira", "Souza", "Lima", "Pereira", "Costa", "Rodrigues",
        "Almeida", "Nascimento", "Carvalho", "Ribeiro", "Gomes", "Martins", "Araújo", "Barbosa",
    )
    private val OBSERVACOES = listOf(
        "Primeira vez", "Prefere atendimento rápido", "Cliente fiel", "Pode atrasar 10 min",
        "Pediu lembrete por WhatsApp", "Trazer referência de foto", "Pagamento no Pix",
    )

    fun gerar(
        hoje: LocalDate = LocalDate.now(),
        diasAtras: Long = 7,
        diasAFrente: Long = 14,
        aleatorio: Random = Random.Default,
    ): List<Agendamento> {
        val grade = Agenda.gradeDeHorarios()
        val lista = mutableListOf<Agendamento>()
        var id = 1L

        var dia = hoje.minusDays(diasAtras)
        while (!dia.isAfter(hoje.plusDays(diasAFrente))) {
            if (Agenda.abertoEm(dia)) {
                // dias mais próximos ficam mais cheios; sábado é mais movimentado
                val quantos = aleatorio.nextInt(4, 10) + if (dia.dayOfWeek.value == 6) 3 else 0
                grade.shuffled(aleatorio).take(quantos).sorted().forEach { hora ->
                    val nome = "${NOMES.random(aleatorio)} ${SOBRENOMES.random(aleatorio)}"
                    lista += Agendamento(
                        id = id++,
                        cliente = nome,
                        telefone = telefoneFake(aleatorio),
                        servico = Agenda.SERVICOS.random(aleatorio),
                        data = dia.toString(),
                        hora = hora,
                        observacao = if (aleatorio.nextInt(4) == 0) OBSERVACOES.random(aleatorio) else "",
                    )
                }
            }
            dia = dia.plusDays(1)
        }
        return lista
    }

    private fun telefoneFake(aleatorio: Random): String {
        val ddd = listOf(11, 21, 31, 41, 51, 61, 71, 81).random(aleatorio)
        return "($ddd) 9${aleatorio.nextInt(1000, 10000)}-${aleatorio.nextInt(1000, 10000)}"
    }
}

/** Gera um arquivo agendamentos.json novo, com dados fake (substitui o atual). */
fun main() {
    val arquivo = arquivoDeDados()
    val repositorio = Repositorio(arquivo)
    val dados = DadosFake.gerar()
    repositorio.substituirTodos(dados)
    println("${dados.size} agendamentos fake salvos em ${arquivo.absolutePath}")
}

/**
 * Onde fica o banco de dados (arquivo JSON): sempre em server/agendamentos.json,
 * quer o servidor seja iniciado pelo Gradle, quer pela seta verde do Android Studio.
 */
fun arquivoDeDados(): File {
    val pastaServer = File("server")
    return if (File(pastaServer, "build.gradle.kts").exists()) {
        File(pastaServer, "agendamentos.json")
    } else {
        File("agendamentos.json")
    }
}
