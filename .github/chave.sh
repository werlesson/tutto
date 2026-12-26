#!/usr/bin/env bash
# Prepara a chave de assinatura a partir dos segredos do repositório e confere se é a chave do Tutto+.
# Para (sem gerar nada) se faltar algo: um APK com outra chave não instala por cima do anterior.
#
#   bash .github/chave.sh      só confere
#   source .github/chave.sh    confere e deixa a chave para o Gradle, só no passo que chamou
#
# Nos dois casos o arquivo é apagado quando o passo acaba: os outros passos, e as ações de terceiros, nunca veem a chave.
set -euo pipefail

# Impressão digital do certificado: é pública (vai dentro de todo APK).
ESPERADA="E4:74:A4:89:CA:20:EE:A7:96:B6:60:AB:ED:45:CB:51:EC:32:C8:D4:7C:80:F4:54:90:69:7F:95:76:92:EB:95"
APELIDO="tutto"

parar() { echo "::error::$1"; exit 1; }

[ -n "${KEYSTORE_BASE64:-}" ] || parar "Falta o segredo KEYSTORE_BASE64."
[ -n "${KEYSTORE_PASSWORD:-}" ] || parar "Falta o segredo KEYSTORE_PASSWORD."

# Copiar e colar no celular pode trazer espaço ou quebra de linha.
SENHA="$(printf '%s' "$KEYSTORE_PASSWORD" | tr -d '[:space:]')"
echo "::add-mask::$SENHA"
ARQUIVO="$(mktemp "$RUNNER_TEMP/tutto.XXXXXX")"
trap 'rm -f "$ARQUIVO"' EXIT
printf '%s' "$KEYSTORE_BASE64" | tr -d '[:space:]' | base64 -d > "$ARQUIVO" 2>/dev/null \
  || parar "KEYSTORE_BASE64 está incompleto ou foi colado errado."

export SENHA
LIDA="$(keytool -list -v -keystore "$ARQUIVO" -alias "$APELIDO" -storepass:env SENHA 2>/dev/null | sed -n 's/^[[:space:]]*SHA256: //p' | head -1)" || true
[ -n "$LIDA" ] || parar "A chave não abriu: confira KEYSTORE_BASE64 e KEYSTORE_PASSWORD."
[ "$LIDA" = "$ESPERADA" ] || parar "Esta não é a chave do Tutto+."
echo "Chave do Tutto+ conferida."

export ULTRA_KEYSTORE="$ARQUIVO" ULTRA_KEYSTORE_PASSWORD="$SENHA" ULTRA_KEY_ALIAS="$APELIDO" ULTRA_KEY_PASSWORD="$SENHA"
unset KEYSTORE_BASE64 KEYSTORE_PASSWORD
