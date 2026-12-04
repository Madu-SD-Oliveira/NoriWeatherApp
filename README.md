# Nori Weather

**Previsão do tempo que vira decisão.** O Nori Weather é um app Android nativo, feito em Kotlin e Jetpack Compose, que mostra o clima e diz o que fazer com ele: o que vestir, se é para levar guarda-chuva, qual a melhor hora para sair, correr ou pedalar.

Projeto da equipe **The Bug Busters** 👻 para o **Hackathon 2026** da [Escola Nova Era Tech](https://github.com/Escola-Nova-Era).

<p align="center">
  <img src="docs/screenshots/home-light.png" alt="Tela Clima no tema claro" width="280">
  &nbsp;&nbsp;&nbsp;
  <img src="docs/screenshots/home-dark.png" alt="Tela Clima no tema escuro" width="280">
</p>
<p align="center"><sub>Tela Clima (Home) nos temas claro e escuro. Versão inicial, com dados de exemplo.</sub></p>

---

## Sumário

- [O problema](#o-problema)
- [A solução](#a-solução)
- [Funcionalidades](#funcionalidades)
- [Tech stack](#tech-stack)
- [Arquitetura](#arquitetura)
- [Como rodar o projeto](#como-rodar-o-projeto)
- [Testes](#testes)
- [Como contribuir](#como-contribuir)
- [Roadmap](#roadmap)
- [Equipe](#equipe)
- [Créditos](#créditos)

---

## O problema

A maioria dos apps de clima entrega números: 23°, 80% de chuva, UV 7, vento de 12 km/h. Quem precisa transformar esses números numa decisão é a pessoa, todo dia, com pressa:

- *Saio de casaco ou não?*
- *Dá para ir de bicicleta ou volto molhado?*
- *Qual a melhor hora para correr hoje?*
- *Preciso de protetor solar?*

O dado existe, mas a resposta para a pergunta do dia a dia não.

## A solução

O Nori responde a essas perguntas a partir da previsão real:

- **Dicas do dia:** roupa, guarda-chuva e atividades, calculadas por regras a partir da previsão.
- **Janela seca:** o melhor horário do dia para sair, com menos chuva, UV mais baixo e temperatura confortável.
- **Assistente de clima com IA:** um chat que conversa usando os dados reais da previsão e as preferências da pessoa (caminhada, bike, corrida, skincare, lavar roupa…).
- **Visual que acompanha o tempo:** cada condição do tempo tem uma paleta de cores, e cada período do dia (manhã, tarde, noite) uma tonalidade.

### Princípios

1. **Útil primeiro:** cada tela responde a uma decisão do dia a dia.
2. **Funciona sem IA e sem login:** IA e autenticação são camadas plugáveis, nunca dependências do núcleo. Se a IA falhar, as dicas por regras assumem.
3. **Leve e seguro:** poucas bibliotecas, todas mantidas e populares, e nenhuma chave dentro do repositório.
4. **Pronto para crescer:** interfaces que permitem trocar a implementação (regras por Gemini, convidado por conta) sem reescrever as telas.

---

## Funcionalidades

Legenda: ✅ pronto · 🧪 funcionando com dados de exemplo · ⏳ planejado

| Funcionalidade | Status |
|---|---|
| Tela Clima: temperatura, sensação, máx/mín, dicas, Janela seca, próximas horas e 7 dias | 🧪 |
| Tema claro e escuro, salvo no aparelho | ✅ |
| Skeleton com shimmer durante o carregamento e tela de erro com "Tentar de novo" | ✅ |
| Busca de cidades por nome, com salvar nas favoritas | 🧪 |
| Cidades favoritas com a temperatura de cada uma | 🧪 |
| Chat Clima IA (resposta por regras, sem IA ainda) | 🧪 |
| Previsão real pela Open-Meteo, com cache offline e aviso "Atualizado há X min" | ⏳ |
| Fundo em gradiente pela condição do tempo e pelo período do dia | ⏳ |
| Localização atual (com permissão) | ⏳ |
| Detalhes: umidade, vento e rajadas, pressão, visibilidade, qualidade do ar, nascer e pôr do sol | ⏳ |
| Configurações: unidade (°C/°F), tamanho da fonte, idioma e preferências do assistente | ⏳ |
| Dicas e chat com Gemini, com fallback automático para as regras | ⏳ |
| Ícones animados (Lottie) | ⏳ |

**Futuro (fora do hackathon, já previsto na arquitetura):** login com Google, sincronização de favoritas e preferências, notificações de chuva, widget, alertas severos, inglês e espanhol.

---

## Tech stack

| Camada | Tecnologia | Versão |
|---|---|---|
| Linguagem | Kotlin | 2.5.0 |
| UI | Jetpack Compose (BOM) + Material 3 | 2026.12.00 |
| Navegação | Navigation Compose com rotas tipadas | 2.10.2 |
| Estado | Lifecycle ViewModel + `collectAsStateWithLifecycle` | 2.11.1 |
| Assíncrono | Kotlin Coroutines + Flow | 1.11.0 |
| Rede | Retrofit + OkHttp | 3.0.0 / 5.5.1 |
| JSON | kotlinx.serialization | 1.13.0 |
| Banco local | Room (com KSP) | 2.8.5 |
| Preferências | DataStore Preferences | 1.3.0 |
| Injeção de dependência | Koin | 4.2.2 |
| Testes | JUnit 4, MockK, coroutines-test, MockWebServer | — |
| Build | Gradle 9.9.3 · Android Gradle Plugin 9.5.3 · R8 | — |
| API de clima | [Open-Meteo](https://open-meteo.com/) (previsão, qualidade do ar e geocodificação) | — |

As versões ficam centralizadas em [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

**Evitado de propósito:** Gson, RxJava, Material Icons Extended, bibliotecas de gráfico e de shimmer. O gráfico de próximas horas é desenhado com o Canvas do Compose, o shimmer é um `Modifier` próprio e os ícones são vector drawables do Material Symbols.

**Compatibilidade:** Android 8.0 (API 26) ou superior.

---

## Arquitetura

MVVM com fluxo de dados em uma direção. Cada tela observa um `StateFlow<UiState>` exposto pelo seu ViewModel.

```
UI (Compose) ──eventos──► ViewModel ──► Repository (interface) ──► API / Room / DataStore
     ▲                        │
     └──── StateFlow<UiState> ┘
```

`UiState` tem quatro estados: `Loading`, `Success` (com aviso de dado antigo), `Empty` e `Error`. Todas as telas tratam os quatro.

Os repositórios são interfaces. Enquanto a API real não está ligada, o app usa **repositórios fake** com dados determinísticos, para que cada pessoa da equipe consiga trabalhar na sua tela sem depender das outras.

### Estrutura de pacotes

```
com.thebugbusters.noriweatherapp
├── ai/              Assistente: AiAssistant, regras, fallback e contexto enviado à IA
├── auth/            Sessão (convidado hoje; conta Google no futuro)
├── core/
│   ├── common/      UiState, DataResult, ErrorType, dispatchers
│   ├── designsystem/ Tema, cores, tipografia, componentes, shimmer e animações
│   └── network/     OkHttp, Retrofit e nova tentativa automática
├── data/
│   ├── fake/        Repositórios fake usados durante o desenvolvimento
│   ├── local/       Room: entidades, DAOs e banco
│   └── repository/  Implementações (DataStore e, em breve, Open-Meteo)
├── di/              Módulos do Koin
├── domain/          Modelos e interfaces dos repositórios
├── feature/         Uma pasta por tela: home, search, favorites, chat
└── navigation/      Rotas, barra inferior e NavHost
```

### Segurança e privacidade

- Somente HTTPS: tráfego em texto puro bloqueado pelo `network_security_config`.
- Nenhuma chave no Git. A chave do Gemini, quando entrar, fica em `local.properties`.
- Logs de rede apenas em debug.
- Os dados ficam no aparelho. Para a IA vai só o necessário (cidade, números da previsão e preferências), nunca as coordenadas exatas.

---

## Como rodar o projeto

### Pré-requisitos

- [Android Studio](https://developer.android.com/studio) em versão recente, com suporte ao Android Gradle Plugin 9.5
- JDK 21 (o Android Studio já traz um; pelo terminal, o Gradle exige Java 21)
- Android SDK Platform **API 37.2** (compileSdk), instalável pelo SDK Manager do Android Studio
- Um emulador ou aparelho com Android 8.0 ou superior

### Passo a passo

1. Clone o repositório:

   ```bash
   git clone git@github.com:Madu-SD-Oliveira/NoriWeatherApp.git
   cd NoriWeatherApp
   ```

2. Abra a pasta no Android Studio e espere o **Gradle Sync** terminar.
3. Escolha um emulador ou aparelho e clique em **Run ▶**.

Por enquanto não é preciso nenhuma chave de API: a Open-Meteo é gratuita e não usa chave, e o app ainda roda com dados de exemplo.

### Pelo terminal

```bash
./gradlew :app:assembleDebug        # gera o APK de debug
./gradlew :app:installDebug         # instala no emulador ou aparelho conectado
./gradlew :app:testDebugUnitTest    # roda os testes unitários
./gradlew :app:assembleRelease      # gera o APK de release (R8 + shrink de recursos)
```

O APK fica em `app/build/outputs/apk/`. O de release sai sem assinatura; para instalar, assine com a sua chave de debug ou de release.

---

## Testes

Os testes unitários ficam em `app/src/test` e cobrem hoje:

- mapeamento de exceções para `ErrorType` (sem internet, timeout, 404, 5xx, JSON inesperado);
- nova tentativa automática do OkHttp, com MockWebServer;
- fallback do assistente de IA para as regras;
- mapper dos dados de clima para a tela Clima;
- `SearchViewModel` (debounce, favoritas e erro), com tempo virtual do `runTest`.

```bash
./gradlew :app:testDebugUnitTest
```

O relatório fica em `app/build/reports/tests/testDebugUnitTest/index.html`.

---

## Como contribuir

- **Plano de trabalho:** as tarefas, as fases e as decisões estão em [`docs/PLANO_IMPLEMENTACAO.md`](docs/PLANO_IMPLEMENTACAO.md). Marque os checkboxes ao concluir.
- **Branches:** uma por tarefa, a partir de `master`, com prefixo do tipo (`feat/`, `fix/`, `refactor/`, `docs/`).
- **Commits:** [Conventional Commits](https://www.conventionalcommits.org/pt-br/), por exemplo `feat(search): add city search with debounce`.
- **Pull requests:** pequenos e focados, com "o que muda" e "como testar". Todo PR passa por review antes do merge.
- **Antes de abrir o PR:** rode `./gradlew :app:testDebugUnitTest :app:assembleDebug` e confira a tela nos temas claro e escuro.
- **README:** quando uma funcionalidade ficar pronta, atualize a tabela de [Funcionalidades](#funcionalidades) e, se mudar o visual, os prints.

### Como organizar uma tela

Cada tela fica numa pasta própria em `feature/`. O arquivo `*Screen.kt` só **monta** a tela; cada parte visual vira um componente na subpasta `components/`. Assim fica mais fácil reutilizar, revisar e mudar uma parte sem mexer no resto.

```
feature/home/
├── HomeScreen.kt          monta a tela e trata os estados (carregando, sucesso, vazio, erro)
├── HomeViewModel.kt       expõe o StateFlow<UiState> e recebe os eventos da tela
├── HomeUiState.kt         dados que a tela mostra
├── HomeMapper.kt          converte o modelo de domínio para o estado da tela
└── components/            uma parte da tela por arquivo
    ├── HomeHeader.kt
    ├── AdviceCard.kt
    ├── DryWindowCard.kt
    ├── HourlyForecastSection.kt
    ├── WeeklyForecastSection.kt
    └── HomeSkeleton.kt
```

- **Usado só nessa tela:** vai em `feature/<tela>/components/`.
- **Usado em mais de uma tela** (cards, controle segmentado, shimmer, telas de erro e vazio): vai em `core/designsystem/component/`.
- **Cores, fontes, espaçamentos e formas:** use sempre os tokens do tema (`MaterialTheme` e `NoriTheme`), nunca valores soltos no componente.
- **Componentes sem estado:** recebem os dados e os eventos por parâmetro (por exemplo `onRetry: () -> Unit`). Só o `*Screen.kt` conhece o ViewModel.
- **Preview:** o `*Screen.kt` tem `@Preview` nos temas claro e escuro, com dados de exemplo. Componentes maiores podem ganhar um preview próprio.
- **Textos:** sempre em `res/values/strings.xml`, nunca escritos direto no código.

A Home é o exemplo de referência para as outras telas.

---

## Roadmap

| Fase | Entrega | Status |
|---|---|---|
| 0 | Base do projeto: pacotes, HTTPS, R8, ícones | ✅ |
| 1 | Esqueleto: arquitetura, DI, Room, DataStore e as 4 abas com dados fake | ✅ |
| 2 | Home e Busca com dados reais da Open-Meteo e cache offline | ⏳ |
| 3 | Favoritas no Room, com a temperatura de todas numa requisição só | ⏳ |
| 4 | Detalhes, localização e Configurações | ⏳ |
| 5 | IA (Gemini com fallback) e polimento visual | ⏳ |
| 6 | Testes, acessibilidade, tamanho do APK e entrega | ⏳ |

---

## Equipe

**The Bug Busters** 👻

| Nome | GitHub |
|---|---|
| Maria Eduarda Oliveira | [@Madu-SD-Oliveira](https://github.com/Madu-SD-Oliveira) |
| Jilvan Candido da Silva | — |
| Renan Borges | [@borgesrenan](https://github.com/borgesrenan) |
| Jenniffer Martins | [@jenniffermartinsf](https://github.com/jenniffermartinsf) |
| Ailson Guedes | — |

---

## Créditos

- Dados meteorológicos: [Open-Meteo](https://open-meteo.com/), licença [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)
- Ícones: [Material Symbols](https://fonts.google.com/icons), do Google, licença Apache 2.0
- Fonte: [Poppins](https://fonts.google.com/specimen/Poppins), licença SIL Open Font License 1.1

Projeto desenvolvido para o Hackathon 2026 da [Escola Nova Era Tech](https://github.com/Escola-Nova-Era).
