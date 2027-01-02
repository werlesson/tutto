# Sistema de design do Tutto+

Valem para todas as telas da TV. Os valores ficam em `ui/design/Tokens.kt`, `Design.kt` (`Ux`) e `Palette.kt`; o teste
`DesignSystemTest` falha se uma tela usar tamanho de texto, cor ou canto solto.

## Textos (`Txt`), em px de uma tela 1920 × 1080

| Nome | Tamanho | Uso |
| --- | --- | --- |
| `CAPTION` | 20 | Horário, metadados, selos, dicas. É o mínimo |
| `BODY` | 24 | Texto corrido, nome de item, botão |
| `SUBTITLE` | 28 | Título de seção |
| `TITLE` | 34 | Título de tela |
| `HEADLINE` | 42 | O que está em destaque: programa, jogo |
| `DISPLAY` | 56 | Ficha de filme e boas-vindas |

`CLOCK` (132) é só do relógio do descanso de tela.

Escala medida na TV (a primeira, 20% maior, ficou grande demais). Quem quer outra usa Configurações › Aparência › Tamanho do texto:
Pequeno, Normal, Grande ou Extragrande.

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

Favoritos, com o coração (não "Minha lista" nem "salvos"; "salvar" é para arquivos e configurações), Lista (não "fonte"), Buscar (não "pesquisar"), Configurações (não "ajustes"), Assistir, Gravar, Lembrar. Hora em 24 h.

## Ao vivo e Guia

São duas formas de ver a mesma coisa e dividem uma só entrada do menu. O topo é a peça `LiveHeader` (título e, ao lado, a troca
Canais | Guia), igual e no mesmo ponto nas duas, com a hora na ponta. Na lista de canais, Direita leva direto à troca.

Lista enxuta, na TV: uma linha por canal, com as qualidades juntas (aparecem no canal em foco; a primeira é a que o OK abre). Emissora
regional mostra a sigla do estado no lugar do logo, igual em todas (`StationRegion`), e as do estado da pessoa ficam no topo. A linha
diz o programa e até quando vai; andamento e próximos ficam só na prévia. As categorias perdem o prefixo repetido e se dividem em TV
aberta, Por tema e Outros (`arrangeLiveCategories`). Programa com mais de 8 horas é erro do guia e não aparece (`EpgSanity`).

A prévia do canal fica sempre na tela, à direita, em 16:9: o vídeo quando toca, senão o logo do canal. Vem ligada e pode ser
desligada em Configurações.

## Cartaz (filme e série)

Selos em cima: `Novo` em verde e, embaixo, o áudio (Dublado, Legendado, Dual áudio) ou, se a lista não diz, o idioma; `4K` à
direita. O pé fica livre para o andamento e "Visto". Sem capa, o nome aparece no próprio cartaz. O selo só diz o que a lista
diz (`PosterTags`): "Novo" exige data de entrada nos últimos 14 dias; "Legendado" some se houver outra cópia do mesmo filme.

## Gestos do controle

| Onde | Gesto | O que faz |
| --- | --- | --- |
| Lista de canais | Segurar OK | Favoritar, outras qualidades, minha região |
| Canal em tela cheia | OK | Lista de canais |
| Canal em tela cheia | Segurar OK | Volta ao canal anterior |
| Canal em tela cheia | Baixo (Esquerda, se Cima / Baixo trocam de canal) | Troca rápida (`QuickStrip`) |
| Episódio em tela cheia | Baixo | Faixa de episódios (`QuickEpisodes`) |
| Ao vivo ou episódio | Menu | A mesma faixa (`QuickFrame`), sempre |
| Vídeo com o aviso do Meu time na tela | OK | Vai ao jogo (o primeiro 1,5 s não conta) |
| Linhas do Início | Segurar OK | Opções da linha, a primeira tira o título dali |
| Jogo em Esportes | Segurar OK | Lances e outros canais |

Cursor do celular (`RemoteCursor`): segurar e mexer move, toque curto clica, dois dedos rolam, e segurar na borda faz a tela andar para
aquele lado. É uma seta clara, verde com o dedo segurando ; o item embaixo ganha contorno fino, sem tirar o foco do lugar. Com vídeo em
tela cheia, o primeiro clique mostra os botões. Some depois de 5 s parado. Tela rolada
pelo cursor fica onde está, e a primeira seta leva o foco ao último item em que ele passou (`CursorTrail`). Com ele escondido, o primeiro
toque só o mostra. O celular tem três abas (Setas, Apontar, Buscar), nas cores da paleta escura. A página `/p` vai em HTTPS com certificado da própria TV, porque o navegador só libera o sensor assim.

## Depois de assistir

No fim do filme: até três parecidos e "Voltar à página do filme". Nada começa sozinho. Entre episódios, depois de 3 seguidos ou de
90 minutos sem ninguém mexer no controle, o próximo espera a resposta a "Ainda está assistindo?". Sem resposta em 5 minutos,
volta para a página da série. Pode ser desligado em Configurações.

## Ícone na tela inicial do Firestick

O Firestick põe o ícone quadrado no centro de um bloco cinza e ignora a arte larga de app instalado por fora da loja. Por isso a
TV usa um ícone sem fundo (`mipmap-television-nodpi`): símbolo e nome direto no cinza, com sombra leve. No celular vale o ícone
de sempre. O Firestick pode ignorar a pasta de TV e pegar o ícone do celular; por isso o APK dele é gerado à parte, só com o ícone
sem fundo (`src/firestick/res`, `-PFIRESTICK=true`). O banner continua para Android TV e Google TV.

## Destaque de Filmes e Séries

A arte deitada aparece inteira (16:9), no canto direito, do topo da tela até a primeira fileira, com degradê para o texto. Se a
lista não tem essa arte, entra a capa inteira. Capa vertical nunca é recortada em faixa. Onde ela precisa caber num quadro deitado
pequeno (Continuar assistindo), fica a parte de cima, onde estão os rostos.

## Logo do título
Na ficha e no destaque do Início, o nome em texto dá lugar ao logo oficial, quando existe em português ou quando o nome é o mesmo no
original (quem escolhe é a função da Vercel). Logo preto ganha a cor do texto; sem contraste, fica o nome (`LogoInkLogic`). Os botões não
saem do lugar quando ele chega.

## Abertura

Menos de 2 segundos, por cima do app já carregando; qualquer botão dispensa. O símbolo apagado da tela do sistema acende, as barras
viram os dois "t" e o play entra no "o". O desenho sai de `.github/abertura.py` (`python3 .github/abertura.py avd
android-native/app/src/main/res/drawable/abertura.xml`).

## Movimento (`Motion.kt`)
- Um movimento só existe para mostrar de onde algo veio ou para onde foi. Nada se mexe sozinho com a tela parada.
- Tudo é camada por cima ou camada que já existia: nenhuma tela é montada de novo a cada quadro. Por isso vale também em aparelho modesto; só sai com Animações desligadas (`Animations.motion`).
- Um quadro atrasado não faz a animação pular (`MotionMath.MAX_STEP_MS`).
- **Foco:** um contorno para a janela inteira (`FocusGlide`), 280 ms, sem passar do ponto. Quem perde o foco encolhe em 220 ms (`rememberFocusZoom`), nunca de uma vez. `FocusSurface` já o usa; componente com contorno próprio usa `GlideTo` + `glideTarget`. Capas têm o reflexo de luz (`sheen`). Além de 62% da largura da tela ele aparece no lugar novo, sem atravessar.
- **Capa que vira tela:** `PosterZoom`, 470 ms na ida e 360 ms na volta. Chamar `open` no OK de toda capa que abre uma ficha.
- **Fileiras:** usar `GlideRow` (ou `smoothScroll` na lista que já tem estado). A rolagem do Compose ignora a duração pedida e corre em uns 150 ms; a nossa anda no tempo do contorno.
- **Tela nova:** clareia a partir do fundo em 180 ms (`screenAppear`); a tela antiga não fica montada junto.
- **Troca de canal:** `ZapCurtain`: faixas pretas por cima do vídeo, linha de luz e barras do símbolo. O canal não espera por ela.
- **Volta:** o foco cai no item que abriu a tela (`ScreenEntry`). Tela com regra própria chama `handleOwnReturn` (Ao vivo).

## Tela da série
- Topo de 768 px: arte inteira, título, dados, resumo de 3 linhas, botões. As temporadas começam em 768 e os episódios aparecem na beira da tela.
- Com o foco nos episódios, as temporadas sobem para 150 e a arte escurece. Ordem para baixo: botões, episódios, baixar, elenco. Para cima dos episódios: temporadas, depois botões.
- Episódio sem imagem própria: a arte da série escurecida com o número grande.

## Continuar assistindo
Uma entrada por série: o episódio parado no meio ou, se o último visto terminou (faltam menos de 5% ou de 1 minuto), o seguinte. O
seguinte mostra "Próximo episódio", sem barra. Tirar daqui vale para a série inteira, até ela ser vista de novo.

## Fileiras do Início
44 px entre fileiras, 24 do título aos cartões e 24 entre cartões, em todas (`ROW_GAP`, `TITLE_GAP`, `CARD_GAP`). A capa em foco cresce 6%,
e o nome aparece sobre o pé dela: nada fica reservado embaixo.

## Banner do Início
- Até quatro, nesta ordem: Continuar, jogo do dia, filme no ar, série ou filme da semana (um dia cada). Um grande e, à direita, o próximo.
- Nada troca sozinho. OK no cartão traz o próximo e põe o foco no botão principal dele; avançar e retroceder trocam; Voltar vai ao primeiro.
- Exceção: jogo ao vivo com canal. O cartão diz « Assistir » e OK abre a transmissão. Nos outros casos, o cartão tem uma seta.
- Com o foco no cartão, um banner que chega depois não muda o que está nele.

## Cartão de canal e favoritos
- Canal no Início: nome, programa, barra e, embaixo, « Próx. 22:30 · programa ». Sem programa seguinte no guia, o cartão fica como era.
- Capa em Favoritos: barra no pé e uma linha sob o nome (« Faltam 32 min », « T2 E4 » ou « Próximo: T2 E5 »). Título não começado não ganha nada.

## Configurações
- Oito seções, sem rolar: Principais, Lista e canais, Aparência, Assistir, Esportes, Perfis e família, Aparelho e backup, Avançado.
- Principais fala a língua de quem usa: a pergunta ou a tarefa no nome, o que acontece embaixo. No máximo 8 linhas.
- Opção técnica mora só em Avançado. Cada opção aparece em uma seção; Principais é a única que repete.
- Memória, Mensagens e Atualizações são páginas próprias, abertas de Aparelho e backup.
- Terceira coluna (`SettingsSide`): explica a linha em foco e traz as escolhas. Na linha ficam só o nome e o valor. Direita ou OK entram, OK escolhe, Esquerda ou Voltar saem sem mudar nada.
- Opção com escolhas usa `ChoicePrefRow`; no celular e no tablet ela abre a janela. Em janela, só o que precisa de espaço ou teclado: listas, PIN, time, fileiras, QR code.
- Toda opção que não se explica sozinha leva uma frase (`hint`), em até duas linhas.
- Quem chega para acertar a lista cai em Lista e canais (`StartupNav.openLists`).

## Ficha do TMDB
Só entra a ficha confirmada pelo nome (`TitleMatch`). Sem confirmação, fica o que a lista manda: vazio é melhor que errado. Avançado › Conferir títulos mostra o efeito na lista da pessoa.

## Backup
Na TV, só pelo celular (QR code). Restaurar acrescenta, nunca apaga. Senha errada não muda nada.

## Fileiras de Filmes e Séries
- Com o foco numa fileira, um painel de 500 px no alto mostra nome, dados, resumo e a arte do título em foco. A arte só é pedida quando o foco para (420 ms).

## Descanso de tela (`ui/saver`)
- Só na TV, com o app na frente e nada tocando. Enquanto conta, o app segura a tela acesa para a galeria do Fire TV (5 minutos) não entrar antes; aberto há 30 minutos, solta, e a TV pode dormir.
- É a exceção ao « nada se mexe sozinho »: o título troca a cada 20 s, a linha de baixo a cada 10 s, e os textos andam alguns pixels por minuto para não marcar a tela.
- Só arte deitada e grande. Título sem ela fica de fora.
- A primeira tecla nunca chega à tela de baixo. OK abre o título; as outras só fecham; volume passa.
- A cidade fica no aparelho. A busca pela internet da casa (GeoJS) só acontece depois de « Permitir »; o Fire TV não tem serviço de localização, por isso o app não pede a permissão do Android.
