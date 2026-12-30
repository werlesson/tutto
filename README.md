# Tutto+

Player IPTV para Fire TV e Android TV, baseado no [Ultra TV](https://github.com/vantaflow/ultra-tv) 1.3.86 (licença MIT).
O app não traz canais: ele reproduz a lista que você adiciona. Versão atual no arquivo `VERSION`; o que mudou em cada uma, em
[`NOVIDADES.md`](NOVIDADES.md).

## O que ele faz

- **Assistir:** TV ao vivo com guia, filmes e séries, com perfis, favoritos, Continuar assistindo, gravação e replay do que a lista arquiva.
- **Descobrir:** listas prontas (da semana, em alta nos streamings, saíram do cinema), títulos semelhantes, sinopse, elenco, nota, trailer e
  o logo oficial do título. Só aparece o que existe na sua lista.
- **Esportes:** placares, tabelas e o canal de cada jogo. Com o Meu time escolhido, avisa 10 minutos antes do jogo e a cada gol dele.
- **Legendas:** busca no OpenSubtitles para filmes e séries, com acerto do atraso.
- **Celular:** entrar na TV sem digitar a lista de novo, e backup completo por QR code.
- **Teste de conexão:** em Configurações › Lista e canais, diz se o travamento vem da sua internet ou da lista.

## Instalar

Precisa de Fire TV ou Android TV com Android 7.1 ou mais novo. Baixe o APK em [Releases](https://github.com/werlesson/tutto/releases):

| Aparelho | Arquivo |
|---|---|
| Fire TV Stick e a maioria das TVs | `TuttoPlus-Firestick-armeabi-v7a.apk` |
| Celular | `TuttoPlus-celular-arm64-v8a.apk` |

Depois da primeira instalação, o próprio app avisa quando sai versão nova.

## Mudar nome, pacote ou servidor

Edite o fim de `android-native/gradle.properties`:

| Campo | O que é |
|---|---|
| `APP_NOME` | Nome que aparece na TV |
| `APP_PACOTE` | Identificador do app. Não mude depois de instalar, ou vira outro app |
| `SERVIDOR_PADRAO` | Endereço já preenchido no login. Fica vazio: cada pessoa digita o seu |
| `REPO_ATUALIZACOES` | Vazio = sem atualização automática |
| `TMDB_FUNCAO` | Deixe vazio aqui. O endereço da sua função (pasta `servidor/`) vai no segredo `TMDB_FUNCAO` do GitHub ou no `local.properties` |

Nunca coloque endereço, usuário ou senha da lista neste repositório.

## Conferir sem gerar APK

Em **Actions › Conferir código**, toque em **Run workflow**. Compila, roda os testes das telas e mostra no log o que falhou.
Para rodar só uma parte, preencha o campo com os grupos, como `ui.live.* data.sport.*`.

## Função na Vercel

A pasta `servidor/` guarda a parte que precisa de chaves: informações do TMDB, legendas e a página "Entrar pelo celular". As chaves ficam
só na Vercel. O app funciona sem ela, mas sem sinopses, notas, listas prontas, logos e legendas. Como configurar: [`servidor/README.md`](servidor/README.md).

O app acha a função pelo segredo `TMDB_FUNCAO` do GitHub, com o endereço completo (`https://…`). As legendas só saem para quem digita
o código da casa, o mesmo da variável `TUTTO_CODIGO` da Vercel.

## Gerar o APK

Antes, aumente o número em `VERSION` e conte a versão em `NOVIDADES.md`; sem isso, a geração para e avisa.

Em **Actions › Gerar APK**, toque em **Run workflow**. Os APKs ficam em **Releases**, no fim da execução.

Ele depende de três segredos, em **Settings › Secrets and variables › Actions**:

| Segredo | O que é |
|---|---|
| `KEYSTORE_BASE64` e `KEYSTORE_PASSWORD` | A chave do Tutto+, para cada versão instalar por cima da anterior. Para conferir, rode **Actions › Conferir chave** |
| `TMDB_FUNCAO` | O endereço da função na Vercel |

Guarde uma cópia da chave fora do GitHub e nunca coloque a chave ou a senha dela neste repositório.

## O que mudou em relação ao Ultra TV

- Telemetria desligada e endereços da nuvem do autor removidos. Por isso não funcionam: conta, sincronização e Trakt.
- Lista e backup pelo celular, direto pela rede de casa, com QR code.
- Celular como controle, e como mouse ao mexer o aparelho (em teste).
- Séries e filmes do momento, sugestões e títulos semelhantes, só com o que existe na lista.
- Resumo, elenco, nota, trailer e logos do TMDB, e legendas do OpenSubtitles, por uma função própria (pasta `servidor/`). As chaves ficam só nela.
- Avisos de gol e de jogo do Meu time, e teste de conexão.
- Atualização pelas versões publicadas neste repositório, por dentro do app.
- Brasileirão A e B, Copa do Brasil, Libertadores, Sul-Americana, estaduais (SP, RJ, MG, RS) e Copa do Nordeste, lidos direto da ESPN (API sem documentação oficial).
- Principais ligas europeias também lidas direto da ESPN.
- Reconhecimento de Premiere, SporTV, CazéTV e de títulos como "Flamengo x Palmeiras".
- Formato da imagem (Ajustar, Preencher, Zoom…) lembrado entre canais e filmes.
- Tradução para português do Brasil completada.
- Nome, ícone e cores próprios; Esportes ligado por padrão.

## Licenças

Código: MIT, ver `LICENSE` (mantenha este arquivo). Bibliotecas: ver `THIRD_PARTY_NOTICES.md`.
