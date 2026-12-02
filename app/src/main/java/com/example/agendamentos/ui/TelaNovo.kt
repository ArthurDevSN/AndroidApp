package com.example.agendamentos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.agendamentos.R
import com.example.agendamentos.shared.NovoAgendamento
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Formulário para criar um agendamento: cliente, serviço, data e um horário livre. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TelaNovo(
    estado: EstadoUi,
    snackbar: SnackbarHostState,
    aoVoltar: () -> Unit,
    aoSelecionarData: (LocalDate) -> Unit,
    aoSalvar: (NovoAgendamento) -> Unit,
) {
    var cliente by rememberSaveable { mutableStateOf("") }
    var telefone by rememberSaveable { mutableStateOf("") }
    var servico by rememberSaveable { mutableStateOf<String?>(null) }
    var hora by rememberSaveable { mutableStateOf<String?>(null) }
    var observacao by rememberSaveable { mutableStateOf("") }
    var mostrarCalendario by remember { mutableStateOf(false) }

    // Se o horário escolhido deixou de estar livre (ex.: alguém agendou antes), desmarca
    LaunchedEffect(estado.horarios) {
        if (hora != null && estado.horarios.isNotEmpty() &&
            estado.horarios.none { it.hora == hora && it.disponivel }
        ) {
            hora = null
        }
    }

    val podeSalvar = cliente.isNotBlank() && servico != null && hora != null && !estado.salvando

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Novo agendamento") },
                navigationIcon = {
                    IconButton(onClick = aoVoltar) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Voltar")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = cliente,
                onValueChange = { cliente = it },
                label = { Text("Nome do cliente") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = telefone,
                onValueChange = { telefone = it },
                label = { Text("Telefone (opcional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )

            Secao("Serviço")
            if (estado.servicos.isEmpty()) {
                Text("Carregando serviços…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    estado.servicos.forEach { opcao ->
                        FilterChip(
                            selected = servico == opcao,
                            onClick = { servico = opcao },
                            label = { Text(opcao) },
                        )
                    }
                }
            }

            Secao("Data")
            OutlinedButton(onClick = { mostrarCalendario = true }, modifier = Modifier.fillMaxWidth()) {
                Text(formatarDataLonga(estado.dataSelecionada))
            }

            Secao("Horário")
            when {
                estado.carregandoHorarios -> CircularProgressIndicator(Modifier.size(32.dp))
                estado.horarios.none { it.disponivel } -> Text(
                    "Nenhum horário livre nesta data. Escolha outro dia.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    estado.horarios.forEach { horario ->
                        FilterChip(
                            selected = hora == horario.hora,
                            onClick = { hora = horario.hora },
                            enabled = horario.disponivel,
                            label = { Text(horario.hora) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = observacao,
                onValueChange = { observacao = it },
                label = { Text("Observação (opcional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val servicoEscolhido = servico
                    val horaEscolhida = hora
                    if (servicoEscolhido != null && horaEscolhida != null) {
                        aoSalvar(
                            NovoAgendamento(
                                cliente = cliente,
                                telefone = telefone,
                                servico = servicoEscolhido,
                                data = estado.dataSelecionada.toString(),
                                hora = horaEscolhida,
                                observacao = observacao,
                            )
                        )
                    }
                },
                enabled = podeSalvar,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                if (estado.salvando) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Confirmar agendamento")
                }
            }
        }
    }

    if (mostrarCalendario) {
        val estadoCalendario = rememberDatePickerState(
            initialSelectedDateMillis = estado.dataSelecionada.paraMillisUtc(),
            selectableDates = DiasDeAtendimento,
        )
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    estadoCalendario.selectedDateMillis?.let { millis ->
                        val dia = millisUtcParaData(millis)
                        if (dia != estado.dataSelecionada) {
                            hora = null
                            aoSelecionarData(dia)
                        }
                    }
                    mostrarCalendario = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
            },
        ) {
            DatePicker(state = estadoCalendario)
        }
    }
}

@Composable
private fun Secao(titulo: String) {
    Text(
        titulo,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/** No calendário só dá para escolher de hoje em diante, e nunca domingo. */
@OptIn(ExperimentalMaterial3Api::class)
private object DiasDeAtendimento : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
        val dia = millisUtcParaData(utcTimeMillis)
        return !dia.isBefore(LocalDate.now()) && dia.dayOfWeek != DayOfWeek.SUNDAY
    }

    override fun isSelectableYear(year: Int): Boolean = year >= LocalDate.now().year
}

// O DatePicker trabalha com meia-noite em UTC
private fun LocalDate.paraMillisUtc(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun millisUtcParaData(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
