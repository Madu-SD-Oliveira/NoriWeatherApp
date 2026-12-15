# Nori Weather

**Previsão do tempo que vira decisão.** O Nori Weather é um app Android nativo, feito em Kotlin e Jetpack Compose, que mostra o clima e diz o que fazer com ele: o que vestir, se é para levar guarda-chuva, qual a melhor hora para sair, correr ou pedalar.

Projeto da equipe **The Bug Busters** 👻 para o **Hackathon 2026** da [Escola Nova Era Tech](https://github.com/Escola-Nova-Era).

<p align="center">
  <a href="https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases/latest/download/nori-weather.apk"><b>⬇️ Baixar o APK (Android 8 ou mais novo)</b></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases/latest">Todas as versões</a>
  <br>
  <sub>Versão atual: <a href="https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases/tag/v1.1.0">1.1.0</a>, de 15/12/2026 · 2,8 MB</sub>
</p>

<p align="center">
  <img src="docs/screenshots/demo.gif" alt="Demonstração do Nori Weather: splash, seletor Manhã/Tarde/Noite, previsão da semana, Detalhes, Busca, Favoritas, uma pergunta no Chat IA e a troca para o tema escuro" width="270">
  &nbsp;&nbsp;&nbsp;
  <img src="docs/screenshots/home-light.png" alt="Tela Clima no tema claro" width="270">
  &nbsp;&nbsp;&nbsp;
  <img src="docs/screenshots/home-dark.png" alt="Tela Clima no tema escuro" width="270">
</p>
<p align="center"><sub>O app funcionando (o vídeo está acelerado em 1,5x) e a tela Clima nos temas claro e escuro, com dados reais da Open-Meteo.</sub></p>

### Instalar no celular

1. No celular Android, abra o link **[Baixar o APK](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases/latest/download/nori-weather.apk)**. A página de cada versão fica em [Releases](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases).
2. Abra o arquivo baixado. Na primeira vez, o Android pede para permitir a instalação de apps desta fonte (o navegador ou o gerenciador de arquivos): permita e volte.
3. Toque em **Instalar**. O Google Play Protect pode avisar que não conhece o app, porque ele não veio da Play Store: toque em **Mais detalhes → Instalar mesmo assim**.

O APK não traz chave do Gemini: o chat e as dicas respondem por regras. Para ligar a IA, crie uma chave gratuita no [Google AI Studio](https://aistudio.google.com/apikey) e cole em **Chat IA → Preferências do chat → Chave da API do Gemini**. Veja a [política de privacidade](docs/POLITICA_DE_PRIVACIDADE.md).

---

## Sumário

- [Instalar no celular](#instalar-no-celular)
- [Telas](#telas)
- [O problema](#o-problema)
- [A solução](#a-solução)
- [Funcionalidades](#funcionalidades)
- [Status do projeto](#status-do-projeto)
- [Tech stack](#tech-stack)
- [Arquitetura](#arquitetura)
- [Como rodar o projeto](#como-rodar-o-projeto)
- [Testes](#testes)
- [Como contribuir](#como-contribuir)
- [Roadmap](#roadmap)
- [Equipe](#equipe)
- [Créditos](#créditos)

---

## Telas

Todas as telas nos temas claro (em cima) e escuro (embaixo). O tema segue o do sistema até a pessoa escolher no botão da tela Clima.

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home-light.png" alt="Clima, tema claro" width="120"><br><sub>Clima</sub></td>
    <td align="center"><img src="docs/screenshots/home-forecast-light.png" alt="Próximas horas e semana, tema claro" width="120"><br><sub>Próximas horas e semana</sub></td>
    <td align="center"><img src="docs/screenshots/details-light.png" alt="Detalhes, tema claro" width="120"><br><sub>Detalhes</sub></td>
    <td align="center"><img src="docs/screenshots/search-light.png" alt="Busca, tema claro" width="120"><br><sub>Busca</sub></td>
    <td align="center"><img src="docs/screenshots/favorites-light.png" alt="Favoritas, tema claro" width="120"><br><sub>Favoritas</sub></td>
    <td align="center"><img src="docs/screenshots/chat-light.png" alt="Chat IA, tema claro" width="120"><br><sub>Chat IA</sub></td>
    <td align="center"><img src="docs/screenshots/settings-light.png" alt="Configurações, tema claro" width="120"><br><sub>Configurações</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/home-dark.png" alt="Clima, tema escuro" width="120"><br><sub>Clima</sub></td>
    <td align="center"><img src="docs/screenshots/home-forecast-dark.png" alt="Próximas horas e semana, tema escuro" width="120"><br><sub>Próximas horas e semana</sub></td>
    <td align="center"><img src="docs/screenshots/details-dark.png" alt="Detalhes, tema escuro" width="120"><br><sub>Detalhes</sub></td>
    <td align="center"><img src="docs/screenshots/search-dark.png" alt="Busca, tema escuro" width="120"><br><sub>Busca</sub></td>
    <td align="center"><img src="docs/screenshots/favorites-dark.png" alt="Favoritas, tema escuro" width="120"><br><sub>Favoritas</sub></td>
    <td align="center"><img src="docs/screenshots/chat-dark.png" alt="Chat IA, tema escuro" width="120"><br><sub>Chat IA</sub></td>
    <td align="center"><img src="docs/screenshots/settings-dark.png" alt="Configurações, tema escuro" width="120"><br><sub>Configurações</sub></td>
  </tr>
</table>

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

Legenda: ✅ pronto · 🚧 parcial · 🧪 funcionando com dados de exemplo · ⏳ planejado

| Funcionalidade | Status |
|---|---|
| Tela Clima com previsão real da Open-Meteo: temperatura, sensação, máx/mín, dicas, Janela seca, próximas 24 horas e 7 dias | ✅ |
| Cache offline da previsão, aviso "Atualizado há X min" e pull-to-refresh | ✅ |
| Temperatura e condição de agora medidas pela estação mais próxima (boletins METAR de aeroportos), na tela Clima, na Busca e nas Favoritas, quando há uma a até 25 km com medição de até 90 min; senão, a previsão da Open-Meteo | ✅ |
| Dicas do dia (roupa, saída, vento e UV) e Janela seca calculadas por regras | ✅ |
| Seletor Manhã/Tarde/Noite: o período atual mostra agora, os outros a previsão das 9h, 15h e 21h | ✅ |
| Tema claro e escuro, salvo no aparelho | ✅ |
| Skeleton com shimmer durante o carregamento, estados vazio e erro em todas as telas (com "Tentar de novo", "Atualizar" ou "Limpar filtro") e transição suave entre eles | ✅ |
| Acessibilidade: contraste AA (4,5:1), fonte grande sem quebrar o layout, descrição nos botões só com ícone e animações que respeitam "Remover animações" | ✅ |
| "Céu limpo" e ícone de lua à noite, em vez de "Ensolarado", na tela Clima, na Busca e nas Favoritas | ✅ |
| Busca de cidades por nome, com a geocodificação da Open-Meteo, capitais sugeridas com o campo vazio e filtros por clima | ✅ |
| Cidades favoritas salvas no aparelho, com temperatura, condição, período local, mínima e máxima e uma dica de cada uma, numa requisição só | ✅ |
| Fundo em gradiente pela condição do tempo e pelo período do dia, com as paletas do design system | ✅ |
| Chat Clima IA com Gemini em streaming, usando a previsão real da cidade e os interesses da pessoa; sem chave ou se o Gemini falhar, responde por regras | ✅ |
| Histórico do chat salvo no aparelho (`chat_message`), chips de perguntas rápidas que podem ser ocultados, tamanho da letra (pequena, média, grande) e "Apagar conversa" nas preferências do chat | ✅ |
| Escolher a cidade da tela Clima tocando nela na Busca ou nas Favoritas; sem escolha, segue a localização do aparelho e, sem permissão, São Paulo | ✅ |
| Localização atual (com permissão), na Busca e na tela Clima | ✅ |
| Detalhes: umidade e ponto de orvalho, vento com direção e rajadas, pressão ao nível do mar com tendência, visibilidade, qualidade do ar (índice americano, US AQI), nascer e pôr do sol | ✅ |
| Configurações (botão da tela Clima): idioma do app (português, inglês e espanhol), unidade de temperatura (°C/°F) em todas as telas e "Sobre o app" com equipe, créditos e versão | ✅ |
| Dicas do dia da tela Clima com o Gemini, no idioma e na unidade do app; offline ou sem chave, as dicas por regras (`TipRules`) | ✅ |
| Ícone do app com o logo da Nori Weather | ✅ |
| Splash com o logo, no tema claro ou escuro escolhido, até as preferências carregarem | ✅ |
| Política de privacidade em português, inglês e espanhol, nas Configurações ([versão completa](docs/POLITICA_DE_PRIVACIDADE.md)) | ✅ |
| Ícone de clima animado no topo da tela Clima (Lottie, versões de dia e de noite) | ✅ |

**Futuro (fora do hackathon, já previsto na arquitetura):** login com Google, sincronização de favoritas e preferências, notificações de chuva, widget e alertas severos.

---

## Status do projeto

*Atualizado em 15/12/2026.* Esta seção é atualizada a cada PR que muda o que o app faz. Os detalhes de cada tarefa estão em [`docs/PLANO_IMPLEMENTACAO.md`](docs/PLANO_IMPLEMENTACAO.md).

### Versões

| Versão | Data | Destaques | Download |
|---|---|---|---|
| [1.1.0](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases/tag/v1.1.0) | 15/12/2026 | Acessibilidade (contraste AA e fonte grande), estados vazio e erro com transições em todas as telas, "Céu limpo" com lua à noite e testes de UI | [`nori-weather.apk`](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases/download/v1.1.0/nori-weather.apk) (2,8 MB, Android 8+) |
| [1.0.0](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases/tag/v1.0.0) | 14/12/2026 | Primeira versão pública: Clima, Detalhes, Busca, Favoritas, Chat IA (regras ou Gemini com chave própria), Configurações em 3 idiomas, splash e política de privacidade | [`nori-weather.apk`](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases/download/v1.0.0/nori-weather.apk) (2,8 MB, Android 8+) |

### Já feito

- **Base e arquitetura (fases 0 e 1):** pacotes por camada, MVVM com `UiState`, Koin, Room, DataStore, HTTPS obrigatório, R8 e as 4 abas navegando.
- **Rede:** APIs da Open-Meteo (previsão, qualidade do ar e geocodificação), DTOs e mapeamento dos códigos de tempo WMO.
- **Tela Clima com dados reais (fase 2 concluída):** repositório offline-first (mostra o cache e atualiza pela rede), aviso de dado antigo ou de falha na atualização, pull-to-refresh, próximas 24 horas com rolagem e curva de temperatura, seletor Manhã/Tarde/Noite com a previsão de cada período e fundo com as paletas do design system.
- **Regras do domínio:** Janela seca (`BestWindow`), dicas do dia (`TipRules`) e conversão de unidades, com testes. As regras devolvem só dados; os textos ficam no `strings.xml` e a tela os monta com `UiText`.
- **Ícone animado:** a condição do período escolhido aparece em uma animação Lottie no topo da tela Clima, na versão noturna antes do nascer e depois do pôr do sol.
- **Busca:** visual do protótipo. Com o campo vazio, mostra capitais sugeridas; ao digitar, cidades pela geocodificação da Open-Meteo, com debounce. Cada cartão mostra a condição (ícone e brilho com a paleta do design system, lua à noite), o período local, um resumo ("Chuva às 17h", "Parcialmente nublado") e a temperatura, numa única requisição para todos, e pode ser salvo nas favoritas. Chips e o botão de filtros filtram por clima (Todas, Sol, Chuva, Nublado), e o filtro é mantido quando o Android encerra o app. O chip "Local atual" pede a permissão de localização aproximada e coloca a cidade do aparelho no topo da lista. A busca cobre o mundo todo: nos resultados, região e país diferenciam cidades com o mesmo nome. Tocar numa cidade a abre na tela Clima.
- **Cidade da tela Clima e do Clima IA:** a escolhida na Busca ou nas Favoritas, salva no DataStore com as coordenadas; sem escolha, a localização do aparelho (se a permissão foi dada); sem as duas, São Paulo. Tocar no cartão "Local atual" da Busca volta ao automático.
- **Favoritas (fase 3 concluída):** salvas no Room, na ordem em que foram salvas e separadas por dono; previsão de todas numa única requisição à Open-Meteo. Visual do protótipo: período e condição, temperatura grande, dica do momento ("Chuva às 17h • Leve guarda-chuva"), barra de mínima e máxima e brilho com a paleta da condição. Arrastar o cartão para o lado remove, com "Desfazer"; pull-to-refresh, aviso quando a atualização falha e estado vazio com "Buscar cidade".
- **Temperatura medida:** a temperatura atual da Open-Meteo vem de modelo e, num dia de tempestade, chegou a ficar 5 °C longe do que as estações mediam. A tela Clima, a Busca e as Favoritas agora usam a medição da estação mais próxima (boletins METAR do Aviation Weather Center, gratuitos e sem chave), quando há uma a até 25 km, com até 300 m de diferença de altitude e medição de até 90 minutos. Entre as estações válidas, cada 10 minutos de idade contam como 1 km a mais de distância. A condição do tempo também vem do boletim: trovoada, chuva, garoa, neblina ou a cobertura de nuvens; fenômenos só nas vizinhanças (VC) ou recentes (RE) não contam. A sensação térmica, o "Agora" das próximas horas e a máxima e a mínima de hoje acompanham a medição. Na Busca e nas Favoritas é uma consulta pequena por cidade (uma área grande volta com estações faltando), no máximo 6 ao mesmo tempo, com cache de 5 minutos e limite de 5 s; a cidade que não responder a tempo fica com a previsão. Sem estação perto, vale a previsão.
- **Assistente com IA (Gemini):** o chat usa o Gemini (`gemini-3.5-flash-lite`, plano gratuito do Google AI Studio) pela API REST, com respostas em streaming. Vai para a IA só a cidade, a hora local, os números da previsão e os interesses, nunca as coordenadas. Sem chave, sem internet ou com a cota esgotada, o `FallbackAssistant` responde com as regras, que reconhecem o assunto da pergunta (chuva, roupa, atividade, UV, lavar roupa, vento). O histórico enviado é limitado às últimas 10 mensagens.
- **Detalhes ("Ver detalhes" na tela Clima):** cards de umidade com ponto de orvalho, vento com direção e rajadas, pressão ao nível do mar com tendência, visibilidade, qualidade do ar (US AQI, com classificação e conselho) e nascer e pôr do sol. A tela abre para a cidade que a tela Clima está mostrando e usa os mesmos dados, sem nova requisição; a hora do cabeçalho atualiza a cada minuto. Não tem barra inferior: volta pelo botão do cabeçalho, que aparece também no carregamento e no erro. Escolher uma cidade na Busca ou nas Favoritas abre sempre a tela Clima, do topo.
- **Configurações (fase 4):** o botão da tela Clima abre um diálogo, no mesmo estilo das preferências do chat, com o idioma do app (português, inglês e espanhol, com todos os textos em `res/values`, `res/values-en` e `res/values-es`), a unidade de temperatura (°C ou °F, aplicada em todas as telas e nas respostas do assistente) e o "Sobre o app" retrátil, com a descrição do app, a equipe, os créditos com links e a versão. Trocar o idioma recria a tela com os textos novos; a escolha fica salva no DataStore.
- **IA na tela Clima e no chat (fase 5):** as dicas do dia (Roupa, Saída, Vento & UV) vêm do Gemini, no idioma e na unidade do app, com o selo "IA" só quando a dica é dele; offline, sem chave ou com a cota esgotada, voltam as regras (`TipRules`). O chat salva o histórico no Room (`chat_message`) e o mostra ao reabrir; nas preferências do chat dá para ocultar os chips de perguntas rápidas, escolher o tamanho da letra (pequena, média ou grande, como multiplicador da escala de fonte) e apagar a conversa. As respostas por regras também saem em português, inglês ou espanhol.
- **Testes de rede (fase 6):** todas as APIs (previsão, qualidade do ar, busca de cidades e estações METAR) testadas com MockWebServer passando pelo Retrofit e pelo OkHttp do app: sucesso, erro 500, timeout e JSON inesperado viram o `ErrorType` certo, com uma nova tentativa, sem salvar dado errado no cache e, nas estações, sem derrubar a previsão.
- **Testes unitários (fase 6):** regras, mappers, ViewModels e repositórios cobertos, incluindo as Configurações, o histórico do chat, a chave do Gemini e o resumo da previsão enviado à IA (217 testes).
- **Splash e política de privacidade (fase 6):** a splash (`core-splashscreen`, igual do Android 8 ao 16) mostra o logo sobre o fundo do app e fica até o DataStore responder, para a primeira tela já abrir com o tema escolhido. A política de privacidade está num cartão retrátil das Configurações, nos três idiomas, e por completo em [`docs/POLITICA_DE_PRIVACIDADE.md`](docs/POLITICA_DE_PRIVACIDADE.md): o que vai para a Open-Meteo, o Aviation Weather Center e o Gemini (plano gratuito, que o Google pode usar para melhorar os produtos), o que fica no aparelho e como apagar cada dado.
- **Release 1.0.0 publicada (14/12/2026):** [v1.0.0](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases/tag/v1.0.0) no GitHub, com o APK assinado com o keystore de release da equipe (fora do Git), sem chave do Gemini, e o vídeo do app. O APK foi gerado da `master`, conferido (assinatura, nenhuma chave do Google dentro) e instalado do zero no emulador. O link "Baixar o APK" do topo sempre aponta para a versão mais recente. README com todas as telas nos temas claro e escuro e um vídeo do app funcionando.
- **Release 1.1.0 (15/12/2026):** [v1.1.0](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases/tag/v1.1.0) com os PRs #33 a #36, assinada com a mesma chave da 1.0.0 (`versionCode` 2). Conferida no emulador: instala por cima da 1.0.0 sem perder os dados e não tem chave do Google dentro.
- **APK de release (fase 6):** 2,7 MB com R8 e shrink de recursos (meta: abaixo de 15 MB). O release foi testado no emulador em todas as telas (Clima, Detalhes, Configurações, Busca, Favoritas e Chat IA), sem nenhuma regra nova no `proguard-rules.pro`.
- **Acessibilidade (fase 6, [PR #33](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/pull/33)):** contraste AA (4,5:1) no texto secundário sobre o gradiente da tela Clima, no laranja dos avisos do tema claro e no placeholder da busca. Com a fonte no máximo, as colunas das próximas horas crescem com a escala (a curva continua alinhada), a semana não quebra linha e um nome de cidade longo no topo é encurtado com "…" sem empurrar os botões. Os botões só com ícone já tinham descrição, e o Compose, o Lottie e o shimmer já respeitam "Remover animações" do sistema.
- **Estados vazio e erro com transições (fase 5, [PR #34](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/pull/34)):** todas as telas trocam entre carregando, conteúdo, vazio e erro com um fade de 220 a 250 ms (`AnimatedContent`), e os itens novos das listas aparecem com fade (`animateItem`). Clima e Detalhes ganharam um estado vazio próprio com "Atualizar", a Busca explica o que fazer quando não acha a cidade ou quando o filtro não deixa nenhuma, com "Limpar filtro", e o Chat mostra erro com "Tentar de novo" quando o histórico não carrega. O aviso de dado antigo virou `WeatherUpdateBanner`.
- **Testes de UI (fase 6, [PR #35](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/pull/35)):** 31 testes de Compose UI nas telas principais: Clima (3), Busca (6), Detalhes (5), Favoritas (5) e Chat (12, com preferências, idioma, tamanho da letra e histórico). Todos passam no emulador com Android 16 (conferido de novo em 15/12/2026, junto com o teste de exemplo: 32 de 32).
- **Céu limpo à noite ([PR #36](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/pull/36)):** depois do pôr do sol, céu sem nuvens aparece como "Céu limpo", com o ícone de lua, em vez de "Ensolarado". Vale para a condição de agora, as próximas horas (pelo nascer e pôr do sol de cada dia), a Busca e as Favoritas.
- **Revisão do PR #6:** correções do [PR #7](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/pull/7) (previsão a partir da hora atual, cancelamento de coroutines, aviso quando a atualização falha, curva alinhada às horas e outras).

### Falta fazer

Todas as tarefas das fases 0 a 6 do hackathon estão concluídas e publicadas na 1.1.0. Os próximos passos estão em **Futuro**, na seção [Funcionalidades](#funcionalidades).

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
| Testes | JUnit 4, MockK, coroutines-test, MockWebServer, Koin Test | — |
| Build | Gradle 9.9.3 · Android Gradle Plugin 9.5.3 · R8 | — |
| API de clima | [Open-Meteo](https://open-meteo.com/) (previsão, qualidade do ar e geocodificação) e [Aviation Weather Center](https://aviationweather.gov/data/api/) (temperatura medida nos aeroportos) | — |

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

Os repositórios são interfaces, o que permite trocar a implementação sem mexer nas telas. Previsão e busca usam a Open-Meteo, a temperatura medida vem dos boletins METAR do Aviation Weather Center, a localização vem do `LocationManager` do Android, as favoritas usam o Room e as preferências, o DataStore. Os repositórios fake ficam só para previews e testes.

### Estrutura de pacotes

```
com.thebugbusters.noriweatherapp
├── ai/              Assistente: AiAssistant, regras, fallback, contexto enviado à IA e Gemini (gemini/)
├── auth/            Sessão (convidado hoje; conta Google no futuro)
├── core/
│   ├── common/      UiState, DataResult, ErrorType, dispatchers
│   ├── designsystem/ Tema, cores, tipografia, componentes, shimmer e animações
│   └── network/     OkHttp, Retrofit e nova tentativa automática
├── data/
│   ├── fake/        Repositórios fake (previews e testes)
│   ├── local/       Room: entidades, DAOs, banco e cache da previsão
│   ├── remote/      APIs da Open-Meteo e do METAR, DTOs e mapeamento dos códigos WMO
│   └── repository/  Implementações: previsão, busca, estações METAR, favoritas (Room), localização e DataStore
├── di/              Módulos do Koin
├── domain/
│   ├── city/        Qual cidade a tela Clima mostra (ActiveCityResolver)
│   ├── model/       Modelos (Weather, City, preferências)
│   ├── repository/  Interfaces dos repositórios
│   └── rules/       Regras: Janela seca, dicas do dia, unidades, métricas dos Detalhes e temperatura medida
├── feature/         Uma pasta por tela: home, details, search, favorites, chat e settings (diálogo)
└── navigation/      Rotas, barra inferior e NavHost
```

### Segurança e privacidade

- Somente HTTPS: tráfego em texto puro bloqueado pelo `network_security_config`.
- Nenhuma chave no Git. A chave do Gemini fica em `local.properties` e vai no header da requisição, nunca na URL. Ela pode ser restrita no Google Cloud ao pacote e ao certificado do app (o app manda `X-Android-Package` e `X-Android-Cert`).
- Logs de rede apenas em debug.
- Os dados ficam no aparelho. Para a IA vai só o necessário (cidade, números da previsão e preferências), nunca as coordenadas exatas.
- Política de privacidade: [`docs/POLITICA_DE_PRIVACIDADE.md`](docs/POLITICA_DE_PRIVACIDADE.md), com a versão curta no app (Configurações → Política de privacidade). Ao mudar o que o app envia ou guarda, atualize as duas.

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

Não é preciso nenhuma chave de API para rodar: a Open-Meteo é gratuita e não usa chave. O app precisa de internet na primeira abertura; depois, mostra a última previsão salva quando estiver offline.

### Chave do Gemini (opcional)

Sem chave, o chat Clima IA responde por regras. Para usar o Gemini:

1. Entre no [Google AI Studio](https://aistudio.google.com/apikey) com uma conta Google e clique em **Create API key**. O plano gratuito não pede cartão.
2. Coloque no `local.properties` da raiz do projeto (o arquivo não vai para o Git):

   ```properties
   GEMINI_API_KEY=sua_chave_aqui
   # Opcional: outro modelo, por exemplo gemini-3.8-flash
   # GEMINI_MODEL=gemini-3.5-flash-lite
   ```

3. Rode **Sync** e o app de novo.

Cada pessoa da equipe usa a própria chave: os limites do plano gratuito são por projeto do Google Cloud e podem mudar; confira em **AI Studio → Rate limits**. Quando a cota acaba, o app volta para as regras sozinho.

### Pelo terminal

```bash
./gradlew :app:assembleDebug        # gera o APK de debug
./gradlew :app:installDebug         # instala no emulador ou aparelho conectado
./gradlew :app:testDebugUnitTest    # roda os testes unitários
./gradlew :app:assembleRelease      # gera o APK de release (R8 + shrink de recursos)
```

O APK fica em `app/build/outputs/apk/`. Sem o keystore de release (abaixo), o de release sai sem assinatura (`app-release-unsigned.apk`).

### Gerar uma release para o GitHub

O APK publicado em [Releases](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/releases) é assinado com o keystore de release da equipe, que **não fica no Git**. Quem gera a release coloca no `local.properties`:

```properties
NORI_KEYSTORE_FILE=/caminho/absoluto/nori-release.jks
NORI_KEYSTORE_PASSWORD=senha_do_keystore
NORI_KEY_ALIAS=nori
```

Com isso, `./gradlew :app:assembleRelease` gera `app/build/outputs/apk/release/app-release.apk` já assinado. Todas as versões precisam da **mesma** chave, senão o Android não instala a atualização por cima: guarde um backup do `.jks` e da senha e compartilhe só por um canal seguro.

Antes de publicar:

1. Suba `versionCode` e `versionName` em `app/build.gradle.kts`.
2. Confira que o `local.properties` **não** tem `GEMINI_API_KEY`: a chave ficaria dentro do APK público, e qualquer pessoa poderia extraí-la.
3. Gere o APK, instale num aparelho limpo e passe pelas telas.
4. Crie a release com a tag `vX.Y.Z` e anexe o APK com o nome `nori-weather.apk`, que é o nome do link "Baixar o APK" deste README.

**Tamanho do APK de release** (medido em 14/12/2026, meta abaixo de 15 MB):

| | Tamanho |
|---|---|
| APK de release (R8 + shrink de recursos) | 2,7 MB |
| Download estimado (`apkanalyzer apk download-size`) | 2,3 MB |
| APK de debug, para comparar | 18,2 MB |

Dentro do APK de release, o código (`classes.dex`) ocupa 1,8 MB comprimido, as 4 fontes 285 KB, o `resources.arsc` 300 KB e cada animação Lottie poucos KB. Para medir de novo:

```bash
./gradlew :app:assembleRelease
$ANDROID_HOME/cmdline-tools/latest/bin/apkanalyzer apk file-size app/build/outputs/apk/release/app-release.apk
$ANDROID_HOME/cmdline-tools/latest/bin/apkanalyzer apk download-size app/build/outputs/apk/release/app-release.apk
```

---

## Testes

Os testes unitários ficam em `app/src/test` e cobrem hoje:

- mapeamento de exceções para `ErrorType` (sem internet, timeout, 404, 5xx, JSON inesperado);
- nova tentativa automática do OkHttp, com MockWebServer;
- rede de ponta a ponta com MockWebServer (Retrofit, OkHttp com nova tentativa e o JSON do app) na previsão, na qualidade do ar, na condição de várias cidades, na busca de cidades e nas estações METAR: sucesso, erro 500 (com e sem cache), 404, timeout e JSON inesperado (não JSON, tipo trocado, campo obrigatório ausente, resposta cortada);
- fallback do assistente de IA para as regras, respostas por regras do chat e `GeminiAssistant` com MockWebServer (streaming, chave no header, sem coordenadas no prompt, limite de histórico, cota esgotada, resposta vazia e cache das dicas);
- mapper dos dados de clima para a tela Clima, incluindo a previsão de cada período, os textos das dicas e da Janela seca e a hora escolhida nas próximas horas;
- regras de Janela seca, dicas do dia e conversão de unidades;
- métricas dos Detalhes (ponto de orvalho, direção do vento, tendência da pressão, faixas de visibilidade e de qualidade do ar), mapper da tela de Detalhes (incluindo a visibilidade perto de 10 km) e `WeatherDetailsViewModel` (cidade da rota, sem nova requisição depois do cache, tentar de novo);
- escolha da estação para a temperatura medida (distância, idade do boletim, altitude), condição pelo boletim METAR e ajuste da sensação, da hora atual e da máxima e mínima; fonte das estações (cache, ordem das cidades, falha e tempo limite parcial); no repositório, medição recente aplicada (também na Busca e nas Favoritas), boletim velho ignorado, falha e resposta 204 das estações sem derrubar a previsão, e medição salva no cache;
- repositório da previsão (cache, falha na rede, campos ausentes e `null` nas séries da API, condição de várias cidades numa requisição) e `HomeViewModel` (indicador de refresh e cidade que a tela Clima passa aos Detalhes);
- favoritas: repositório do Room (dono da sessão e ordem), dica rápida de cada cidade (`QuickTip`) e `FavoritesViewModel` (estado vazio, remover a última e desfazer, falha no refresh, valores mantidos ao remover uma cidade e montagem do cartão);
- ordem da cidade da tela Clima (`ActiveCityResolver`), cidade escolhida salva no DataStore e troca de cidade no `HomeViewModel`;
- `SearchViewModel` (debounce, capitais sugeridas, homônimos, favoritas, filtros de clima, erro na previsão, filtro salvo, "Local atual" e resumo de cada cidade), com tempo virtual do `runTest`;
- configurações: `SettingsViewModel` (valores salvos, salvar unidade e idioma, falha ao salvar sem derrubar o app) e `AppViewModel` (tema, unidade e idioma antes e depois do DataStore, alternar o tema);
- histórico do chat e chave do Gemini no Room (`RoomChatHistoryRepository` e `RoomApiKeyRepository`: dono da sessão, papéis das mensagens, chave sem espaços e chave em branco);
- tabela de códigos WMO da Open-Meteo, fuso da cidade e próximas horas (`Forecast.kt`) e resumo da previsão enviado à IA (`WeatherContextBuilder`: próximas 12 horas, UV à frente, estação que mediu e nenhuma coordenada).

```bash
./gradlew :app:testDebugUnitTest
```

O relatório fica em `app/build/reports/tests/testDebugUnitTest/index.html`.

Os testes de interface (Compose UI) ficam em `app/src/androidTest` e precisam de um emulador ou celular conectado. São 31, nas telas Clima, Busca, Detalhes, Favoritas e Chat:

```bash
./gradlew :app:connectedDebugAndroidTest
```

No fim, o Gradle desinstala o app do aparelho, e os dados salvos nele se perdem. Prefira rodar num emulador. Com mais de um aparelho conectado, escolha o emulador com `ANDROID_SERIAL=emulator-5554`. O relatório fica em `app/build/reports/androidTests/connected/`.

---

## Como contribuir

- **Plano de trabalho:** as tarefas, as fases e as decisões estão em [`docs/PLANO_IMPLEMENTACAO.md`](docs/PLANO_IMPLEMENTACAO.md). Marque os checkboxes ao concluir.
- **Branches:** uma por tarefa, a partir de `master`, com prefixo do tipo (`feat/`, `fix/`, `refactor/`, `docs/`).
- **Commits:** [Conventional Commits](https://www.conventionalcommits.org/pt-br/), por exemplo `feat(search): add city search with debounce`.
- **Pull requests:** pequenos e focados, com "o que muda" e "como testar". Todo PR passa por review antes do merge.
- **Antes de abrir o PR:** rode `./gradlew :app:testDebugUnitTest :app:assembleDebug` e confira a tela nos temas claro e escuro.
- **README sempre atualizado:** todo PR que muda o que o app faz atualiza, no mesmo PR, a tabela de [Funcionalidades](#funcionalidades), o [Status do projeto](#status-do-projeto) (com a data) e, se mudar o visual, os prints. Marque também os checkboxes do plano.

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
    ├── AnimatedWeatherIcon.kt
    ├── StaleDataBanner.kt
    ├── AdviceCard.kt
    ├── DryWindowCard.kt
    ├── HourlyForecastSection.kt
    ├── WeeklyForecastSection.kt
    ├── WeatherVisuals.kt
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
| 2 | Home e Busca com dados reais da Open-Meteo e cache offline | ✅ |
| 3 | Favoritas no Room, com a temperatura de todas numa requisição só | ✅ |
| 4 | Detalhes, localização e Configurações | ✅ |
| 5 | IA (Gemini com fallback) e polimento visual | ✅ |
| 6 | Testes, acessibilidade, tamanho do APK e entrega (release 1.0.0 publicada) | ✅ |

---

## Equipe

**The Bug Busters** 👻

| Nome | GitHub |
|---|---|
| Maria Eduarda Oliveira | [@Madu-SD-Oliveira](https://github.com/Madu-SD-Oliveira) |
| Jilvan Candido da Silva | [@jilvanx](https://github.com/jilvanx) |
| Renan Borges | [@borgesrenan](https://github.com/borgesrenan) |
| Jenniffer Martins | [@jenniffermartinsf](https://github.com/jenniffermartinsf) |

---

## Créditos

- Dados meteorológicos: [Open-Meteo](https://open-meteo.com/), licença [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)
- Medições das estações: boletins METAR do [Aviation Weather Center](https://aviationweather.gov/) (NOAA, governo dos EUA), domínio público
- Ícones: [Material Symbols](https://fonts.google.com/icons), do Google, licença Apache 2.0
- Ícones de clima animados: [Meteocons](https://github.com/basmilius/weather-icons), de Bas Milius, licença MIT (texto da licença em `app/src/main/assets/licenses/meteocons.txt`)
- Fonte: [Poppins](https://fonts.google.com/specimen/Poppins), licença SIL Open Font License 1.1

Projeto desenvolvido para o Hackathon 2026 da [Escola Nova Era Tech](https://github.com/Escola-Nova-Era).
