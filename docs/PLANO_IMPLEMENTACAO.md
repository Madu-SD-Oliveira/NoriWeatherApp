# Nori Weather — Plano de implementação

Equipe The Bug Busters · Hackathon 2026 · Escola Nova Era Tech
Base: *Requisitos Técnicos e Arquitetura v1.0 (03/12/2026)* · Última atualização: 12/12/2026

Este plano compara o requisito técnico com o estado atual do repositório e divide o trabalho em
fases alinhadas ao cronograma de 10 dias. Atualize os checkboxes conforme as tarefas forem
concluídas.

---

## 1. Divergências entre o requisito e o código

| # | O requisito pede | Situação | Decisão / ação |
|---|---|---|---|
| 0 | Pacote `com.thebugbusters.noriweather` (seção 8) | O projeto usa `com.thebugbusters.noriweatherapp` | ✅ Decidido: manter `noriweatherapp` |
| 1 | Pacotes `core/`, `data/`, `domain/`, `feature/`, `navigation/`, `di/` (seção 8) | ✅ Fase 0: `core/designsystem`, `feature/home` e `navigation/` criados | `data/`, `domain/`, `ai/`, `auth/` e `di/` nascem na fase 1 |
| 2 | `NoriApp.kt` como `Application` que inicia o Koin | ✅ Fase 0: `NoriApp : Application` registrado no manifest; a raiz da UI virou `navigation/AppNavHost.kt` | `startKoin` entra na fase 1 |
| 3 | Não usar Material Icons Extended (seção 6) | ✅ Fase 0: dependência removida; ícones do Material Symbols (Apache 2.0) em `res/drawable/ic_*.xml` | ✅ Ícones de clima animados com Lottie (Meteocons) no topo da tela Clima |
| 4 | Embutir só 3 pesos de fonte (seção 10.1) | São 4 pesos: Light foi adicionado para a temperatura grande do Figma | ✅ Decidido: manter os 4 pesos. Light (~160 KB) só na temperatura de destaque, para ficar fiel ao Figma; a meta de 15 MB tem folga (release atual: 1,5 MB) |
| 5 | Gradientes da seção 10.1 (`#FFB347 → #FF7E5F`…) | O código segue o design system (`#F2BA85 → #EE7B46`…), que bate com o Figma | ✅ Decidido: **cada clima tem uma paleta e cada período do dia uma tonalidade**. O design system é a fonte das cores. `WeatherGradients.brushFor(condition, period)` modela isso e o `AtmosphereBackground` da Home usa essa paleta desde a fase 2 (PR #9) |
| 6 | Home com métricas (vento, UV), chips de dica, «Ver dicas do dia» e ilustração animada | O Figma tem abas Roupa/Saída/Vento & UV, Janela seca e seletor Manhã/Tarde/Noite | Seguir o Figma: cartão de dicas = RF-10, Janela seca = RF-09. O seletor Manhã/Tarde/Noite troca a tonalidade do período (ver item 5) e mostra a previsão do período (decisão 3) |
| 7 | RF-03: previsão das próximas 24 h | ✅ 24 horas em rolagem horizontal | Feito na fase 2, com a curva acompanhando |
| 8 | R8 e shrink de recursos em release | ✅ Fase 0: `isMinifyEnabled` e `isShrinkResources` ativos; release testado no emulador (APK de 1,5 MB na fase 0; 2,7 MB em 14/12/2026) | Revalidar a cada nova biblioteca |
| 9 | Somente HTTPS | ✅ Fase 0: `usesCleartextTraffic="false"` + `network_security_config.xml` | — |
| 10 | `targetSdk` = `compileSdk` = estável mais recente | target 36, compile 37 | Confirmar se a API 37 é estável e alinhar os dois |
| 11 | Room com KSP | ✅ Room 2.8.5 com KSP 2.3.15, Kotlin 2.5.0 e AGP 9.5.3 | — |
| 12 | Tema e tamanho da fonte salvos (DataStore) | ✅ Tema, unidade, idioma e tamanho da letra do chat salvos no DataStore | Unidade e idioma no diálogo de Configurações; tamanho da letra e chips nas preferências do chat |
| 13 | Testes com Turbine (seção 14) | Até agora sem Turbine: os testes coletam o `StateFlow` em `backgroundScope` | Avaliar o artigo citado no requisito. `StateFlow` de ViewModel pode ser testado sem Turbine (`backgroundScope` + `UnconfinedTestDispatcher`). Decidir no dia 1 |
| 14 | Branches `feature/<nome>` | Branch atual: `feat/home-screen-weather` | Padronizar o prefixo (`feature/` ou `feat/`) |

---

## 2. Fases

### Fase 0 — Consolidar o que existe (dia 0–1 · Tech Lead)

- [x] Commit da Home e do tema (`feat(home): …`)
- [x] Reorganizar pacotes: `ui/theme` e `ui/components` → `core/designsystem/{theme,component}`, `ui/home` → `feature/home`, `ui/nav` → `navigation/` (`Routes.kt`, `BottomBar.kt`, `AppNavHost.kt`)
- [x] Trocar Material Icons Extended por vector drawables e remover a dependência
- [x] `NoriApp : Application`, `usesCleartextTraffic="false"` e Network Security Config
- [x] Release com R8 + shrink de recursos e `proguard-rules.pro` documentado
- [x] `gradlew` com permissão de execução no Git

**Pronto quando:** o app compila em debug e release, a Home aparece igual e as abas navegam no build de release.

### Fase 1 — Esqueleto (dia 1 · Tech Lead)

- [x] `libs.versions.toml` com versões fixas: lifecycle-viewmodel-compose, lifecycle-runtime-compose, Retrofit, OkHttp + logging-interceptor, converter kotlinx-serialization, Room + KSP, DataStore Preferences, Koin (BOM, android, compose), play-services-location, core-splashscreen, lottie-compose
  - location, splashscreen e lottie estão no catálogo, mas só entram em `dependencies` nas fases em que forem usadas. Hoje entraram o lottie e o splashscreen (fase 6); a localização usa o `LocationManager` do sistema, sem Play Services
- [x] Bibliotecas de teste: JUnit, MockK, coroutines-test, MockWebServer, Compose UI Test (+ Turbine, se aprovado)
  - Turbine ainda não entrou: os testes de ViewModel coletam o `StateFlow` em `backgroundScope` (ver `SearchViewModelTest`)
- [x] `core/common`: `UiState`, `ErrorType`, `AppDispatchers`, mapeamento de exceção para `ErrorType`
- [x] `core/network`: OkHttp (timeout 10 s, 1 nova tentativa, log só em debug), Retrofit com `Json { ignoreUnknownKeys = true }`
- [x] `domain/model` (seção 9.3) e interfaces `WeatherRepository`, `GeocodingRepository`, `FavoritesRepository`, `SettingsRepository`
- [x] `data/fake`: repositórios fake (reaproveitando `HomeSampleData`) para destravar os outros devs
- [x] Room v1: `favorite_city`, `weather_cache`, `chat_message` com `ownerId`; `exportSchema` em `app/schemas`
- [x] Configurações em DataStore (`DataStoreSettingsRepository`, chaves prefixadas pelo `ownerId`); o tema claro/escuro já é salvo e sobrevive ao fechar o app
- [x] `auth`: `Session`, `AuthRepository`, `GuestAuthRepository`
- [x] `ai`: interface `AiAssistant` e esqueleto do `RuleBasedAssistant`
- [x] `di`: módulos Koin e `startKoin` no `NoriApp`
- [x] `core/designsystem`: `Modifier.shimmer()` e detecção de «reduzir animações»

**Pronto quando:** as 4 abas têm ViewModel e `UiState` e funcionam com os repositórios fake.

✅ Concluída. Validado em debug e release (R8) no emulador: Home com skeleton, Busca com debounce, salvar e remover favoritas, Chat respondendo pelo `RuleBasedAssistant` e tema persistido. 22 testes unitários passando (`ErrorType`, `RetryInterceptor` com MockWebServer, `FallbackAssistant`, mapper da Home, `SearchViewModel`).

Adiantado da fase 2 (com fakes): `HomeViewModel` com `SavedStateHandle`, `HomeSkeleton`, estado de erro com «Tentar de novo» e `SearchViewModel` com `debounce(300)` + `flatMapLatest`. Falta ligar à Open-Meteo.

### Fase 2 — Home com dados reais e Busca (dias 2–3 · em dupla)

**Home (Tech Lead + Dev UI)**
- [x] `WeatherApi` e `AirQualityApi` (Open-Meteo), DTOs e mapper `weather_code` → `WeatherCondition` (tabela WMO)
- [x] `WeatherRepositoryImpl` offline-first: emite o `weather_cache` (com `isStale` acima de 30 min), atualiza pela rede, salva e emite o dado novo; mantém o cache se a rede falhar
- [x] `domain/rules`: `BestWindow`, `TipRules`, `UnitConverter`, com testes unitários
- [x] `HomeViewModel` com `StateFlow<UiState>`, `SavedStateHandle` (período, aba, hora selecionada) e refresh
- [x] `HomeScreen` ligada ao ViewModel: `HomeSkeleton`, erro com «Tentar de novo», aviso «Atualizado há X min», `PullToRefreshBox`
- [x] Próximas horas com 24 h em rolagem horizontal
- [x] Fundo da Home: paleta pela condição do tempo e tonalidade pelo período (Manhã/Tarde/Noite), via `WeatherGradients`
  - Manhã usa a tonalidade de amanhecer, Tarde a de dia e Noite a de noite; parcialmente nublado usa a paleta de sol
- [x] Seletor Manhã/Tarde/Noite: o período atual mostra agora; os outros, a previsão das 9h, 15h e 21h (a próxima ocorrência)

✅ Concluída. Home e Busca com dados reais entraram no PR #6, e as correções da revisão do #6 no PR #7: previsão a partir da hora atual, cancelamento de coroutines, aviso quando a atualização falha, curva alinhada às horas, `null` nas séries da API e um único limite de chuva.

**Busca (Dev Funcionalidades)**
- [x] `GeocodingApi`, `SearchViewModel` com `debounce(300)` + `flatMapLatest`
- [x] Lista de resultados com botão de salvar

### Fase 3 — Favoritas (dia 4 · Dev Funcionalidades)

- [x] Room com `position`: `RoomFavoritesRepository` salva no fim da lista (numa transação) e remove pelo `ownerId` da sessão; salvar de novo a mesma cidade não muda a posição
- [x] Previsão de todas as favoritas em uma única requisição (várias coordenadas) — RF-07: `currentConditions` com `latitude`/`longitude` separadas por vírgula; a API responde objeto para uma cidade e lista para várias
- [x] Pull to refresh e estado vazio com ação; aviso quando a atualização falha, mantendo os últimos valores
- [x] Visual do protótipo (`Favoritas.png`): cabeçalho com contagem e botão "+", cartões com período e condição, dica (`QuickTip`), barra de mínima e máxima na mesma escala e brilho da condição; remover arrastando, com "Desfazer"

✅ Concluída. Reordenar arrastando não entrou: a ordem é a de inclusão. Abrir uma favorita na tela Clima e o "Local atual" entraram junto com a localização da fase 4.

### Fase 4 — Detalhes, localização e Configurações (dia 5)

- [x] Detalhes: cards de umidade, vento e rajadas, pressão, visibilidade, IQA (com classificação) e sol
  - Feito no PR #17. O índice exibido é o americano (US AQI, da Open-Meteo), com as faixas dele: o rótulo é «AQI EUA», não «IQA», que é o índice brasileiro e tem outras faixas.
  - Ajustes do review (PRs #18 e #19): os Detalhes abrem para a cidade da tela Clima e usam os dados que ela já carregou, sem barra inferior e com o voltar em todos os estados; pressão ao nível do mar (`pressure_msl`), não a da superfície; escolher outra cidade abre a tela Clima do topo.
- [x] Localização: `ACCESS_COARSE_LOCATION`, pedida ao tocar em «Localização atual»; `FusedLocationProvider.getCurrentLocation`; sem permissão, cidade padrão e orientação ao usuário
  - Feito com `AndroidLocationRepository` (`LocationManager` do sistema, sem Play Services, e nome da cidade pelo `Geocoder`): chip «Local atual» na Busca e cidade automática da tela Clima. A permissão é pedida pela Busca; a tela Clima só usa se já foi dada.
- [x] Cidade escolhida no DataStore (Busca e Favoritas), com a ordem escolhida → localização → São Paulo (`ActiveCityResolver`)
- [x] Temperatura de agora medida pela estação mais próxima (METAR do Aviation Weather Center): até 25 km, até 90 min e até 300 m de diferença de altitude; idade pesa como distância (10 min = 1 km). Sensação, "Agora" das próximas horas e máxima e mínima de hoje acompanham (`ObservedTemperature`)
  - Busca e Favoritas também usam a medição (`StationReadingsSource`: uma consulta por cidade, 6 em paralelo, cache de 5 min, limite de 5 s com resultado parcial)
  - Condição do tempo pelo boletim (`metarCondition`): TS, SN, RA/SH, DZ, FG e cobertura de nuvens; VC e RE não contam
- [x] Configurações no DataStore: unidade, tamanho da fonte, idioma, `aiPreferences`, `themeMode`, ligados ao tema
  - Diálogo aberto pelo botão da tela Clima (`feature/settings`): idioma (pt, en, es), unidade (°C/°F) e "Sobre o app" retrátil. O tamanho da letra (`TextSize`, com `scale` em float) e os chips ficam nas preferências do chat.
  - Idioma: `MainActivity.attachBaseContext` aplica o idioma salvo e a Activity se recria quando ele muda. Textos em `values`, `values-en` e `values-es`.
  - Unidade: os estados de tela guardam Celsius e a conversão acontece ao exibir (`LocalTemperatureUnit`, `inDisplayUnit()` e `TemperatureArg` no `UiText`).
- [x] Atribuição ao Open-Meteo em Configurações ("Sobre o app", com os demais créditos)

**Dia 6 — congelar o MVP.** Checklist manual (seção 14): sem internet, permissão negada, rotação, tema escuro, fonte grande, tela pequena.

### Fase 5 — IA e polimento (dias 7–8)

**Dia 7 — IA**
- [x] `WeatherContextBuilder` (sem coordenadas exatas)
- [x] `RuleBasedAssistant` completo, `GeminiAssistant` e `FallbackAssistant`
  - Gemini pela API REST com o OkHttp do app (sem SDK). Chave `GEMINI_API_KEY` e modelo `GEMINI_MODEL` (padrão `gemini-3.5-flash-lite`) no `local.properties`; sem chave, o app usa só as regras
  - A chave vai no header `x-goog-api-key` com `X-Android-Package` e `X-Android-Cert`, para poder ser restrita ao app no Google Cloud
  - As regras do chat reconhecem o assunto (chuva, roupa, atividade, UV, lavar roupa, vento) e respondem com os números da previsão
- [x] Cache das dicas por contexto (mesma hora e mesma previsão) e limite de 10 mensagens enviadas por pergunta
- [x] Respostas em streaming (`streamGenerateContent?alt=sse`), canceladas junto com a coroutine
- [x] Dicas do dia da tela Clima com o Gemini (`dailyTips` pronto no assistente; a Home ainda usa `TipRules`)
  - O Gemini devolve uma dica por aba (roupa, saída, vento e UV) e o `HomeViewModel` troca a das regras; offline, sem chave ou com erro, ficam as regras (`TipRules`). O selo "IA" só aparece com dica do Gemini.
- [x] Tela de Chat com chips rápidos e histórico em `chat_message`
  - `RoomChatHistoryRepository`: a pergunta é salva ao enviar e a resposta quando o streaming termina. Nas preferências do chat: mostrar ou ocultar os chips (numa `Row` com rolagem), tamanho da letra e apagar a conversa.

**Dia 8 — polimento**
- [x] Gradiente por condição e período: feito na fase 2 (PR #9), com `WeatherGradients.brushFor`
- [x] Ícones Lottie, com autor e licença registrados: Meteocons (Bas Milius, MIT) no topo da tela Clima, com versões de dia e de noite; licença em `assets/licenses/meteocons.txt` e créditos no README
- [x] Microanimações e estados vazio e erro em todas as telas
  - PR #34 (14/12/2026): `AnimatedContent` com fade entre carregando, conteúdo, vazio e erro em todas as telas, `animateItem` nas listas, vazio próprio no Clima e nos Detalhes, "Limpar filtro" na Busca e erro com "Tentar de novo" no histórico do Chat

### Fase 6 — Qualidade e entrega (dias 9–10)

- [x] Testes unitários: regras, mappers, ViewModels
  - Completados em 14/12/2026 com `SettingsViewModel`, `AppViewModel`, `RoomChatHistoryRepository`, `RoomApiKeyRepository`, mapper WMO, `Forecast.kt` e `WeatherContextBuilder`; 213 testes
- [x] MockWebServer: sucesso, 500, timeout, JSON inesperado
  - `data/remote`: `WeatherNetworkTest`, `GeocodingNetworkTest` e `MetarNetworkTest`, com o `FakeApiServer` respondendo por caminho
- [x] Um teste de Compose UI por tela principal
  - PR #35: 31 testes em `app/src/androidTest` (Clima 3, Busca 6, Detalhes 5, Favoritas 5, Chat 12); rodar com `./gradlew :app:connectedDebugAndroidTest`
- [x] Acessibilidade (contraste AA, `contentDescription`, fonte grande, reduzir animações)
  - PR #33: contraste AA no texto secundário, nos avisos e no placeholder da busca; próximas horas, semana e topo prontos para fonte grande; `contentDescription` e "Remover animações" já estavam cobertos
- [x] R8 e medição do APK de release (meta abaixo de 15 MB)
  - 2,7 MB (download estimado de 2,3 MB) em 14/12/2026; release testado no emulador em todas as telas, sem regra nova do R8. Medição e comando no README ("Como rodar o projeto")
- [x] Ícone do app: logo da Nori Weather como ícone adaptável (`mipmap-anydpi`)
- [x] README com prints da Home com dados reais
- [x] Splash, política de privacidade e créditos
  - Splash com `core-splashscreen` até as preferências carregarem; política no app (Configurações, 3 idiomas) e em `docs/POLITICA_DE_PRIVACIDADE.md`; créditos no "Sobre o app" desde a fase 4

---

## 3. Divisão por papel

| Papel | Responsabilidades |
|---|---|
| Tech Lead | Fases 0 e 1, camada de dados, `AiAssistant`, preparação de auth, revisão de PRs |
| Dev UI | Home, componentes visuais, skeleton, animações, tema |
| Dev Funcionalidades | Busca, Favoritas, Detalhes, Configurações, Room e DataStore |

Dev UI e Dev Funcionalidades começam com as interfaces e os `UiState` prontos da fase 1, usando os repositórios fake.

---

## 4. Decisões em aberto

1. **Pacote:** ✅ manter `com.thebugbusters.noriweatherapp` (o requisito cita `noriweather`; vale o nome do projeto).
2. **Fonte Light:** ✅ manter os 4 pesos (Light só na temperatura de destaque).
3. **Seletor Manhã/Tarde/Noite:** ✅ troca a tonalidade do fundo e mostra a previsão da hora representativa do período (9h, 15h e 21h). O período atual mostra o «agora»; um período que já passou mostra o dia seguinte.
4. **Cidade padrão:** ✅ São Paulo, quando não há cidade escolhida nem permissão de localização (`DefaultCity`).
5. **Gemini:** ✅ REST direto com a chave em `local.properties`, sem biblioteca nova, restrita ao pacote e ao SHA-1 do app e com fallback para as regras. Para publicar na Play Store, migrar para o Firebase AI Logic com App Check (a chave não fica no APK) trocando só o `GeminiAssistant`.
6. **Turbine:** usar ou testar `StateFlow` sem ele?
7. **Prefixo de branches:** `feature/` (requisito) ou `feat/` (atual)?
