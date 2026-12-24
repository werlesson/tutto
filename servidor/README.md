# Função do TMDB

O Tutto+ pergunta a esta função, e ela pergunta ao TMDB. A chave fica só na Vercel, na variável `TMDB_API_KEY`:
não entra no app, no APK nem neste repositório.

- Só leitura, e só as consultas que o app faz (`api/tmdb.js`). O resto responde 404.
- Respostas ficam um dia no cache da Vercel. Há um limite simples por endereço.
- Recebe título, ano e identificador do TMDB. Nunca a lista, o servidor, o usuário ou a senha.
- Sem a chave, responde 503 e o app funciona sem as informações extras.

Testes: `npm test` nesta pasta. O endereço usado pelo app fica em `TMDB_FUNCAO`, no `android-native/gradle.properties`.
