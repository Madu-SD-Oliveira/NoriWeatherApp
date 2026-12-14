# Política de privacidade do Nori Weather

*Vigente desde 14/12/2026.*

O Nori Weather é um app de clima feito pela equipe The Bug Busters para o Hackathon 2026 da Escola Nova Era Tech. Esta política explica quais dados o app usa, para onde eles vão e como você controla cada um. A mesma política está no app, em **Configurações → Política de privacidade**.

## Resumo

- O app não tem conta nem login, não mostra anúncios e não usa ferramentas de análise ou de rastreamento.
- A equipe não tem servidor: nenhum dado seu chega até nós.
- O que você salva (favoritas, conversa, preferências) fica no seu aparelho.
- Para mostrar a previsão e responder no chat, o app consulta três serviços externos, descritos abaixo. Cada um recebe só o necessário.

## Localização

- O app pede a **localização aproximada** (não a precisa) só quando você toca em **Local atual** na Busca. Sem a permissão, ele usa a cidade que você escolher ou São Paulo.
- Com a permissão, o app usa a localização para descobrir a sua cidade e mostrar a previsão dela. O nome da cidade vem do serviço de geocodificação do próprio Android (`Geocoder`), que pode consultar o provedor do sistema, como o Google.
- As coordenadas da cidade vão para a Open-Meteo e o Aviation Weather Center, para buscar a previsão e as medições (veja abaixo). Elas **nunca** vão para a inteligência artificial.
- Você pode retirar a permissão a qualquer momento nas configurações do Android.

## Serviços externos

| Serviço | Para quê | O que recebe |
|---|---|---|
| [Open-Meteo](https://open-meteo.com/en/terms) | Previsão do tempo, qualidade do ar e busca de cidades | Coordenadas da cidade ou o texto digitado na Busca. Como qualquer site, recebe também o endereço IP; a Open-Meteo registra o IP e o endereço da requisição para acompanhar o uso da API |
| [Aviation Weather Center](https://aviationweather.gov/) (NOAA, governo dos EUA) | Temperatura medida pelas estações de aeroportos próximas | Uma área de cerca de 25 km em volta da cidade e o endereço IP |
| [Google Gemini](https://ai.google.dev/gemini-api/terms) | Respostas do Chat Clima IA e dicas do dia | Nome da cidade, hora local, números da previsão, os interesses escolhidos no chat, o idioma do app e, no chat, as últimas 10 mensagens da conversa. Nunca as coordenadas |

**Sobre o Gemini:** o app usa o plano gratuito da API do Gemini. Nesse plano, os termos do Google permitem que o conteúdo enviado e as respostas sejam usados para melhorar os produtos do Google, e que revisores humanos os leiam. Por isso, **não escreva no chat dados pessoais ou sensíveis** (nome completo, endereço, documentos, saúde). Se você salvar a sua própria chave do Gemini, valem os termos da sua conta no Google.

Sem internet, sem chave ou quando o Gemini falha, o chat e as dicas são calculados por regras dentro do aparelho, e nada é enviado.

## O que fica no aparelho

- **Cidades favoritas** e a cidade escolhida (nome e coordenadas).
- **Última previsão** de cada cidade, para o app funcionar offline.
- **Histórico do chat.**
- **Preferências:** tema, idioma, unidade de temperatura, interesses do chat, tamanho da letra e chips de perguntas rápidas.
- **Chave do Gemini**, se você salvar uma.

Esses dados não saem do aparelho, exceto pelo **backup automático do Android**: se ele estiver ativo no seu aparelho, o Android pode copiar os dados do app, criptografados, para a sua conta do Google, e restaurá-los num aparelho novo. Você controla esse backup nas configurações do Android.

## O que o app não faz

- Não vende nem compartilha dados com anunciantes.
- Não coleta nome, e-mail, telefone, contatos, fotos nem identificadores de publicidade.
- Não guarda registros de uso. Os registros técnicos de rede só existem na versão de desenvolvimento (debug).
- Toda a comunicação usa HTTPS; conexões sem criptografia são bloqueadas.

## Seus controles

- **Localização:** retire a permissão nas configurações do Android.
- **Conversa:** Chat IA → Preferências → **Apagar conversa**.
- **Chave do Gemini:** Chat IA → Preferências → **Remover chave**.
- **Favoritas:** arraste o cartão para o lado na tela Favoritas.
- **Tudo:** limpe os dados do app nas configurações do Android ou desinstale o app.

Como a equipe não recebe nem guarda dados seus, pedidos sobre dados tratados pela Open-Meteo, pelo Aviation Weather Center ou pelo Google devem ser feitos diretamente a cada serviço, pelos links da tabela acima. Os direitos previstos na Lei Geral de Proteção de Dados (LGPD, Lei 13.709/2018) valem para esses pedidos.

## Crianças

O app não é direcionado a crianças e não coleta de propósito dados de menores de idade. O chat com IA não deve receber dados pessoais de ninguém.

## Mudanças e contato

Quando esta política mudar, a nova versão sai numa atualização do app e neste arquivo, com a data no topo. O histórico de mudanças fica no Git do projeto.

Dúvidas ou pedidos: abra uma *issue* no [repositório do projeto](https://github.com/Madu-SD-Oliveira/NoriWeatherApp/issues).
