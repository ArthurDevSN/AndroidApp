package com.example.agendamentos.ui

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.agendamentos.data.AgendamentoApi
import com.example.agendamentos.data.ENDERECO_SERVIDOR
import com.example.agendamentos.data.ErroDaApi
import com.example.agendamentos.shared.Agendamento
import com.example.agendamentos.shared.Horario
import com.example.agendamentos.shared.NovoAgendamento
import com.example.agendamentos.shared.PORTA_SERVIDOR
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

/** Tudo o que as telas precisam mostrar. */
data class EstadoUi(
    val carregando: Boolean = false,
    val agendamentos: List<Agendamento> = emptyList(),
    val servicos: List<String> = emptyList(),
    val dataSelecionada: LocalDate = proximoDiaUtil(LocalDate.now()),
    val horarios: List<Horario> = emptyList(),
    val carregandoHorarios: Boolean = false,
    val salvando: Boolean = false,
    val mensagem: String? = null,
    val enderecoServidor: String = ENDERECO_SERVIDOR,
)

/**
 * Completa o que o usuário digitou: "192.168.0.10" vira "http://192.168.0.10:8080".
 * Devolve null se ficar vazio.
 */
fun normalizarEndereco(texto: String): String? {
    var endereco = texto.trim().trimEnd('/')
    if (endereco.isEmpty()) return null
    if (!endereco.startsWith("http://") && !endereco.startsWith("https://")) endereco = "http://$endereco"
    val semProtocolo = endereco.substringAfter("://")
    if (!semProtocolo.contains(':')) endereco = "$endereco:$PORTA_SERVIDOR"
    return endereco
}

/** Hoje, ou segunda-feira se hoje for domingo (não há atendimento aos domingos). */
fun proximoDiaUtil(data: LocalDate): LocalDate =
    if (data.dayOfWeek == DayOfWeek.SUNDAY) data.plusDays(1) else data

class AgendamentosViewModel(application: Application) : AndroidViewModel(application) {

    // Guarda o endereço do servidor escolhido pelo usuário, mesmo depois de fechar o app
    private val preferencias = application.getSharedPreferences("config", Context.MODE_PRIVATE)
    private val enderecoSalvo = preferencias.getString(CHAVE_ENDERECO, null) ?: ENDERECO_SERVIDOR

    private val api = AgendamentoApi(enderecoSalvo)

    private val _estado = MutableStateFlow(EstadoUi(enderecoServidor = enderecoSalvo))
    val estado: StateFlow<EstadoUi> = _estado.asStateFlow()

    init {
        carregarAgendamentos()
    }

    /** Troca o servidor (ex.: IP do computador na rede Wi-Fi) e recarrega os dados. */
    fun alterarServidor(texto: String) {
        val endereco = normalizarEndereco(texto) ?: ENDERECO_SERVIDOR
        preferencias.edit { putString(CHAVE_ENDERECO, endereco) }
        api.baseUrl = endereco
        _estado.update { it.copy(enderecoServidor = endereco, agendamentos = emptyList(), servicos = emptyList()) }
        carregarAgendamentos()
    }

    fun carregarAgendamentos() = executar(
        antes = { it.copy(carregando = true) },
        depoisDoErro = { it.copy(carregando = false) },
    ) {
        val lista = api.listarAgendamentos()
        _estado.update { it.copy(carregando = false, agendamentos = lista) }
    }

    /** Chamado ao abrir a tela de novo agendamento. */
    fun prepararNovoAgendamento() {
        if (_estado.value.servicos.isEmpty()) {
            executar {
                val servicos = api.listarServicos()
                _estado.update { it.copy(servicos = servicos) }
            }
        }
        selecionarData(_estado.value.dataSelecionada)
    }

    fun selecionarData(data: LocalDate) = executar(
        antes = { it.copy(dataSelecionada = data, carregandoHorarios = true, horarios = emptyList()) },
        depoisDoErro = { it.copy(carregandoHorarios = false) },
    ) {
        val horarios = api.listarHorarios(data.toString())
        _estado.update {
            // ignora respostas atrasadas de uma data que o usuário já trocou
            if (it.dataSelecionada == data) it.copy(horarios = horarios, carregandoHorarios = false) else it
        }
    }

    fun salvar(novo: NovoAgendamento, aoSalvar: () -> Unit) = executar(
        antes = { it.copy(salvando = true) },
        depoisDoErro = { it.copy(salvando = false) },
        aoFalharNaApi = { selecionarData(_estado.value.dataSelecionada) }, // atualiza horários (ex.: alguém ocupou)
    ) {
        val criado = api.criar(novo)
        _estado.update {
            it.copy(
                salvando = false,
                agendamentos = (it.agendamentos + criado).sortedWith(compareBy<Agendamento>({ a -> a.data }, { a -> a.hora })),
                mensagem = "Agendamento confirmado: ${criado.hora} com ${criado.cliente}",
            )
        }
        aoSalvar()
    }

    fun cancelar(agendamento: Agendamento) = executar {
        api.cancelar(agendamento.id)
        _estado.update {
            it.copy(
                agendamentos = it.agendamentos.filterNot { a -> a.id == agendamento.id },
                mensagem = "Agendamento de ${agendamento.cliente} cancelado",
            )
        }
    }

    fun mensagemExibida() = _estado.update { it.copy(mensagem = null) }

    /** Roda uma chamada ao servidor e transforma qualquer falha numa mensagem para o usuário. */
    private fun executar(
        antes: (EstadoUi) -> EstadoUi = { it },
        depoisDoErro: (EstadoUi) -> EstadoUi = { it },
        aoFalharNaApi: () -> Unit = {},
        bloco: suspend () -> Unit,
    ) {
        _estado.update(antes)
        viewModelScope.launch {
            try {
                bloco()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ErroDaApi) {
                _estado.update { depoisDoErro(it).copy(mensagem = e.message) }
                aoFalharNaApi()
            } catch (e: Exception) {
                _estado.update {
                    depoisDoErro(it).copy(
                        mensagem = "Sem resposta do servidor em ${api.baseUrl}. Ele está rodando? " +
                            "Toque em \"Servidor\" para conferir o endereço."
                    )
                }
            }
        }
    }

    override fun onCleared() {
        api.fechar()
    }

    private companion object {
        const val CHAVE_ENDERECO = "endereco_servidor"
    }
}
