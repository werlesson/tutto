# O que o Tutto+ tem na Vercel

## Entrar pelo celular (`public/entrar.html`)

O QR code da TV abre esta página. Ela guarda a lista no próprio celular, para não digitar de novo, e a entrega à TV pela rede de casa.
O endereço da TV e a lista andam depois do `#` do link, que o navegador não manda a servidor nenhum. Só aceita TV em rede doméstica.

## Função do TMDB

O Tutto+ pergunta a esta função, e ela pergunta ao TMDB. A chave fica só na Vercel, na variável `TMDB_API_KEY`:
não entra no app, no APK nem neste repositório.

- Só leitura, e só as consultas que o app faz (`api/tmdb.js`). O resto responde 404.
- `logo/movie/…` e `logo/tv/…` devolvem só o logo oficial do título, já escolhido no idioma certo.
- Respostas ficam um dia no cache da Vercel. Há um limite simples por endereço.
- Recebe título, ano e identificador do TMDB. Nunca a lista, o servidor, o usuário ou a senha.
- Sem a chave, responde 503 e o app funciona sem as informações extras.

## Função das legendas

`api/legendas.js` procura e baixa legendas do OpenSubtitles.com. As variáveis ficam só na Vercel, em Production:

| Variável | O que é |
|---|---|
| `OPENSUBTITLES_API_KEY` | Chave criada em opensubtitles.com/consumers. Sem ela, responde 503 e o app deixa a busca apagada |
| `TUTTO_CODIGO` | Código da casa, com 8 letras e números ou mais. Só quem o digita no app recebe legendas. Sem ele, a função fica fechada |
| `OPENSUBTITLES_USUARIO` e `OPENSUBTITLES_SENHA` | Opcionais. Com a conta, o limite de legendas por dia é maior |

Com a `TMDB_API_KEY`, acha antes o título exato no TMDB. Recebe título, ano, temporada e episódio. Nunca a lista, o servidor, o usuário ou a senha dela. Legenda já baixada fica um mês no
cache da Vercel e não gasta a cota de novo.

Testes: `npm test` nesta pasta. O endereço usado pelo app vem do segredo `TMDB_FUNCAO` do GitHub (ou do `android-native/local.properties`), nunca do código.
