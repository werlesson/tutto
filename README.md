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

Nunca coloque endereço, usuário ou senha da lista neste repositório.

## Conferir sem gerar APK

Em **Actions › Conferir código**, toque em **Run workflow**. Compila, roda os testes das telas e mostra no log o que falhou.

## Gerar o APK

Em **Actions › Gerar APK**, toque em **Run workflow**. Os APKs ficam em **Releases**, no fim da execução.
Para o Firestick, use o arquivo `TuttoPlus-Firestick-armeabi-v7a.apk`.

Para que uma versão atualize a outra, crie uma chave e salve estes segredos em
**Settings › Secrets and variables › Actions**: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

    keytool -genkeypair -v -keystore app.keystore -alias app -keyalg RSA -keysize 4096 -validity 10000
    base64 -w0 app.keystore

Guarde uma cópia da chave fora do GitHub.

## O que mudou em relação ao Ultra TV

- Telemetria desligada e endereços da nuvem do autor removidos. Por isso não funcionam: conta, sincronização,
  envio de lista pelo celular, Trakt, OpenSubtitles e as informações extras do TMDB.
- Atualização automática do Ultra TV desligada.
- Brasileirão A e B, Copa do Brasil, Libertadores e Sul-Americana, lidos direto da ESPN (API sem documentação oficial).
- Principais ligas europeias também lidas direto da ESPN.
- Reconhecimento de Premiere, SporTV, CazéTV e de títulos como "Flamengo x Palmeiras".
- Formato da imagem (Ajustar, Preencher, Zoom…) lembrado entre canais e filmes.
- Tradução para português do Brasil completada.
- Nome, ícone e cores próprios; Esportes ligado por padrão.

## Licenças

Código: MIT, ver `LICENSE` (mantenha este arquivo). Bibliotecas: ver `THIRD_PARTY_NOTICES.md`.
