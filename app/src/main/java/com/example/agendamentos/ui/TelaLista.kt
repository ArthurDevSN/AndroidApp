package com.example.agendamentos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.agendamentos.shared.Agendamento
import com.example.agendamentos.ui.theme.AgendamentosTheme

/** Tela inicial: agendamentos agrupados por dia. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaLista(
    estado: EstadoUi,
    snackbar: SnackbarHostState,
    aoAtualizar: () -> Unit,
    aoNovo: () -> Unit,
    aoCancelar: (Agendamento) -> Unit,
    aoAlterarServidor: (String) -> Unit,
) {
    var paraCancelar by remember { mutableStateOf<Agendamento?>(null) }
    var editandoServidor by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Agendamentos") },
                actions = {
                    TextButton(onClick = { editandoServidor = true }) { Text("Servidor") }
                    TextButton(onClick = aoAtualizar) { Text("Atualizar") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = aoNovo) { Text("+  Novo agendamento") }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                estado.carregando && estado.agendamentos.isEmpty() ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))

                estado.agendamentos.isEmpty() ->
                    Text(
                        "Nenhum agendamento ainda.\nToque em \"Novo agendamento\" para criar o primeiro.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                    )

                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    estado.agendamentos.groupBy { it.data }.forEach { (data, doDia) ->
                        item(key = "dia-$data") {
                            Text(
                                formatarDataLonga(data),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                            )
                        }
                        items(doDia, key = { it.id }) { agendamento ->
                            CartaoAgendamento(agendamento, aoCancelar = { paraCancelar = agendamento })
                        }
                    }
                }
            }
            if (estado.carregando && estado.agendamentos.isNotEmpty()) {
                LinearProgressIndicator(
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    }

    paraCancelar?.let { agendamento ->
        AlertDialog(
            onDismissRequest = { paraCancelar = null },
            title = { Text("Cancelar agendamento?") },
            text = {
                Text(
                    "${agendamento.servico} de ${agendamento.cliente} em " +
                        "${formatarDataCurta(agendamento.data)} às ${agendamento.hora}."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    aoCancelar(agendamento)
                    paraCancelar = null
                }) { Text("Cancelar agendamento") }
            },
            dismissButton = {
                TextButton(onClick = { paraCancelar = null }) { Text("Voltar") }
            },
        )
    }

    if (editandoServidor) {
        DialogoServidor(
            enderecoAtual = estado.enderecoServidor,
            aoConfirmar = {
                aoAlterarServidor(it)
                editandoServidor = false
            },
            aoFechar = { editandoServidor = false },
        )
    }
}

/** Janela para digitar o endereço do servidor (IP do computador na rede Wi-Fi). */
@Composable
private fun DialogoServidor(enderecoAtual: String, aoConfirmar: (String) -> Unit, aoFechar: () -> Unit) {
    var texto by remember { mutableStateOf(enderecoAtual) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Endereço do servidor") },
        text = {
            Column {
                Text(
                    "No emulador: 10.0.2.2\n" +
                        "No celular: o IP que o servidor mostra ao iniciar (ex.: 192.168.0.10)\n" +
                        "Celular no cabo USB com adb reverse: localhost",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    singleLine = true,
                    label = { Text("Endereço") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
            }
        },
        confirmButton = { TextButton(onClick = { aoConfirmar(texto) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } },
    )
}

@Composable
private fun CartaoAgendamento(agendamento: Agendamento, aoCancelar: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Text(
                agendamento.hora,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(agendamento.cliente, style = MaterialTheme.typography.titleMedium)
                Text(agendamento.servico, style = MaterialTheme.typography.bodyMedium)
                if (agendamento.telefone.isNotBlank()) {
                    Text(
                        agendamento.telefone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (agendamento.observacao.isNotBlank()) {
                    Text(
                        agendamento.observacao,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(onClick = aoCancelar) { Text("Cancelar") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TelaListaPreview() {
    AgendamentosTheme {
        TelaLista(
            estado = EstadoUi(
                agendamentos = listOf(
                    Agendamento(1, "Maria Souza", "11 99999-0000", "Manicure", "2026-12-04", "09:00"),
                    Agendamento(2, "João Lima", "", "Corte de cabelo", "2026-12-04", "14:30", "Primeira vez"),
                    Agendamento(3, "Ana Paula", "", "Barba", "2026-12-05", "10:00"),
                )
            ),
            snackbar = remember { SnackbarHostState() },
            aoAtualizar = {},
            aoNovo = {},
            aoCancelar = {},
            aoAlterarServidor = {},
        )
    }
}
