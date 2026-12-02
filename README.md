# Agendamentos

App de agendamentos com front-end Android e back-end próprio, tudo no mesmo projeto do Android Studio.

## Módulos

| Módulo    | O que é                                                                 |
|-----------|-------------------------------------------------------------------------|
| `app`     | App Android (Kotlin + Jetpack Compose): lista, novo agendamento, cancelar |
| `server`  | Servidor Ktor que roda no computador e guarda os agendamentos            |
| `shared`  | Modelos de dados (`Agendamento`, `Horario`...) usados pelos dois         |

## Como rodar

1. **Inicie o servidor**: abra `server/src/main/kotlin/.../Application.kt` e clique na seta verde ao lado de `fun main()`.
   Pelo terminal do Android Studio também funciona: `./gradlew :server:run`.
   Teste no navegador: <http://localhost:8080/servicos>
2. **Rode o app**: selecione a configuração `app` e clique em **Run ▶** com o emulador aberto.

O emulador acessa o computador pelo endereço `10.0.2.2`.

## Dados fake

Na primeira vez que o servidor sobe (sem `server/agendamentos.json`), ele já cria cerca de
120 agendamentos fictícios, da semana passada até daqui a duas semanas.
Para recriar os dados a qualquer momento (com o servidor parado):

- clique na seta verde ao lado de `fun main()` em `server/.../DadosFake.kt`, ou
- rode `./gradlew :server:gerarDadosFake`.

Para começar com o banco vazio, deixe `server/agendamentos.json` contendo apenas `[]`
(se você apagar o arquivo, o servidor cria os dados fake de novo).

## Usar num celular Android de verdade

1. No celular: **Configurações › Sobre o telefone** › toque 7 vezes em **Número da versão**.
   Depois, em **Opções do desenvolvedor**, ative **Depuração USB**.
2. Ligue o celular no Mac com o cabo, aceite o aviso no celular e escolha o aparelho
   na barra do Android Studio. Clique em **Run ▶**: o app é instalado no celular.
3. Conecte o app ao servidor de um destes jeitos:
   - **Mesmo Wi-Fi:** o servidor mostra no console `Celular na mesma rede Wi-Fi: http://192.168.x.x:8080`.
     No app, toque em **Servidor** e digite esse IP. Se o macOS perguntar, permita conexões de entrada para o Java.
   - **Pelo cabo (sem depender do Wi-Fi):** no terminal do Android Studio, rode
     `adb reverse tcp:8080 tcp:8080` e, no app, use o endereço `localhost`.
     (Precisa repetir o comando sempre que reconectar o cabo.)

Para mandar o app para alguém sem cabo: **Build › Generate App Bundles or APKs › Generate APKs**
e envie o arquivo `app-debug.apk`. O celular precisa permitir instalar apps de fontes desconhecidas.

## API do servidor

| Método | Rota                          | Descrição                                   |
|--------|-------------------------------|---------------------------------------------|
| GET    | `/servicos`                   | Serviços oferecidos                         |
| GET    | `/agendamentos[?data=AAAA-MM-DD]` | Lista agendamentos                      |
| GET    | `/horarios?data=AAAA-MM-DD`   | Horários do dia e se estão livres           |
| POST   | `/agendamentos`               | Cria (409 se o horário já estiver ocupado)  |
| DELETE | `/agendamentos/{id}`          | Cancela                                     |

Os dados ficam em `server/agendamentos.json`.

## Regras da agenda

Ficam em `server/.../Agenda.kt`: atendimento de segunda a sábado, das 08:00 às 18:00,
com horários a cada 30 minutos. Mude ali a lista de serviços, o horário de funcionamento ou o intervalo.

## Testes do servidor

`./gradlew :server:test`
