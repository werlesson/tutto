# Tutto+

Player IPTV para Fire TV e Android TV, baseado no [Ultra TV](https://github.com/vantaflow/ultra-tv) 1.3.86 (licença MIT).
O app não traz canais: ele reproduz a lista que você adiciona.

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

## Gerar o APK

Em **Actions › Gerar APK**, toque em **Run workflow**. Os APKs ficam em **Releases**, no fim da execução.
Para o Firestick, use o arquivo `TuttoPlus-Firestick-armeabi-v7a.apk`.

O APK só sai com a chave do Tutto+, para cada versão instalar por cima da anterior. Ela fica em dois segredos, em
**Settings › Secrets and variables › Actions**: `KEYSTORE_BASE64` e `KEYSTORE_PASSWORD`. Para conferir se estão certos,
rode **Actions › Conferir chave**.

Guarde uma cópia da chave fora do GitHub e nunca coloque a chave ou a senha dela neste repositório.

## O que mudou em relação ao Ultra TV

- Telemetria desligada e endereços da nuvem do autor removidos. Por isso não funcionam: conta, sincronização e Trakt.
- Lista e backup pelo celular, direto pela rede de casa, com QR code.
- Séries e filmes do momento, sugestões e títulos semelhantes, só com o que existe na lista.
- Legendas do OpenSubtitles para filmes e séries, também por uma função própria.
- Resumo, elenco, nota e trailer do TMDB por uma função própria (pasta `servidor/`). A chave fica só nela.
- Atualização pelas versões publicadas neste repositório, por dentro do app.
- Brasileirão A e B, Copa do Brasil, Libertadores, Sul-Americana, estaduais (SP, RJ, MG, RS) e Copa do Nordeste, lidos direto da ESPN (API sem documentação oficial).
- Principais ligas europeias também lidas direto da ESPN.
- Reconhecimento de Premiere, SporTV, CazéTV e de títulos como "Flamengo x Palmeiras".
- Formato da imagem (Ajustar, Preencher, Zoom…) lembrado entre canais e filmes.
- Tradução para português do Brasil completada.
- Nome, ícone e cores próprios; Esportes ligado por padrão.

## Licenças

Código: MIT, ver `LICENSE` (mantenha este arquivo). Bibliotecas: ver `THIRD_PARTY_NOTICES.md`.
