package com.example.agendamentos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.agendamentos.ui.AgendamentosViewModel
import com.example.agendamentos.ui.TelaLista
import com.example.agendamentos.ui.TelaNovo
import com.example.agendamentos.ui.theme.AgendamentosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AgendamentosTheme {
                AgendamentosApp()
            }
        }
    }
}

enum class Tela { LISTA, NOVO }

@Composable
fun AgendamentosApp(viewModel: AgendamentosViewModel = viewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var tela by rememberSaveable { mutableStateOf(Tela.LISTA) }
    val snackbar = remember { SnackbarHostState() }

    // Mostra avisos e erros vindos do ViewModel (ex.: "Agendamento confirmado")
    LaunchedEffect(estado.mensagem) {
        estado.mensagem?.let {
            snackbar.showSnackbar(it)
            viewModel.mensagemExibida()
        }
    }

    // Botão Voltar do celular volta para a lista
    BackHandler(enabled = tela == Tela.NOVO) { tela = Tela.LISTA }

    when (tela) {
        Tela.LISTA -> TelaLista(
            estado = estado,
            snackbar = snackbar,
            aoAtualizar = viewModel::carregarAgendamentos,
            aoNovo = {
                viewModel.prepararNovoAgendamento()
                tela = Tela.NOVO
            },
            aoCancelar = viewModel::cancelar,
            aoAlterarServidor = viewModel::alterarServidor,
        )

        Tela.NOVO -> TelaNovo(
            estado = estado,
            snackbar = snackbar,
            aoVoltar = { tela = Tela.LISTA },
            aoSelecionarData = viewModel::selecionarData,
            aoSalvar = { novo -> viewModel.salvar(novo) { tela = Tela.LISTA } },
        )
    }
}
