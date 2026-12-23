# Sistema de design do Tutto+

Valem para todas as telas da TV. Os valores ficam em `ui/design/Tokens.kt`, `Design.kt` (`Ux`) e `Palette.kt`; o teste
`DesignSystemTest` falha se uma tela usar tamanho de texto, cor ou canto solto.

## Textos (`Txt`), em px de uma tela 1920 × 1080

| Nome | Tamanho | Uso |
| --- | --- | --- |
| `CAPTION` | 24 | Horário, metadados, selos, dicas. É o mínimo: menor que isso não se lê do sofá |
| `BODY` | 28 | Texto corrido, nome de item, botão |
| `SUBTITLE` | 34 | Título de seção |
| `TITLE` | 40 | Título de tela |
| `HEADLINE` | 48 | O que está em destaque: programa, jogo |
| `DISPLAY` | 64 | Ficha de filme e boas-vindas |

Sora nos títulos, Manrope no resto. Seções em frase normal, sem letras maiúsculas.

## Cores (`Ux`)

| Significado | Cor |
| --- | --- |
| Ação principal da tela | `Accent` (verde) com `primaryInk` |
| Item escolhido (aba, filtro, menu) | `pickBg` / `pickInk` (verde-escuro) |
| Item em foco | `Cta` (claro) com anel verde. Nenhum item parado usa essa cor |
| AO VIVO e gravação em curso | `Live` (vermelho). Nada mais usa vermelho cheio |
| Atenção, erro, aviso | `Warn`, `Danger`, `Info`, com letra `OnState` |
| Texto sobre foto ou vídeo | `OnImage`, `OnImage2` sobre `VeilSoft`, `Veil` ou `VeilStrong` |

## Cantos (`Radius`)

Selo 8, logo 12, linha 18, cartão 28, janela 32. Botão e filtro sempre redondos: `RoundedCornerShape(50)`.

## Palavras

Lista (não "fonte"), Buscar (não "pesquisar"), Configurações (não "ajustes"), Assistir, Gravar, Lembrar. Hora em 24 h.

## Ao vivo e Guia

São duas formas de ver a mesma coisa e dividem uma só entrada do menu. O topo é a peça `LiveHeader` (título e, ao lado, a troca
Canais | Guia), igual e no mesmo ponto nas duas. Na lista de canais, Direita leva direto à troca.
