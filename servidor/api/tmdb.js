// Ponte entre o Tutto+ e o TMDB. A chave fica só aqui, na variável TMDB_API_KEY da Vercel: nunca no app nem no repositório.
// Só leitura, e só as consultas que o app faz. Nada é registrado.

const ID = '[1-9][0-9]{0,9}'
const CAMINHOS = [
  /^search\/(movie|tv|person)$/,
  new RegExp(`^(movie|tv)/${ID}$`),
  /^trending\/(movie|tv)\/week$/,
  new RegExp(`^(movie|tv)/${ID}/(recommendations|similar)$`),
  new RegExp(`^tv/${ID}/season/[0-9]{1,4}$`),
  new RegExp(`^person/${ID}$`),
  new RegExp(`^person/${ID}/combined_credits$`),
]

const PARAMETROS = {
  query: (v) => v.length <= 200,
  year: (v) => /^[0-9]{4}$/.test(v),
  first_air_date_year: (v) => /^[0-9]{4}$/.test(v),
  page: (v) => /^[1-3]$/.test(v),
  language: (v) => /^[a-z]{2}(-[A-Z]{2})?$/.test(v),
  include_video_language: (v) => /^[a-z,]{2,30}$/.test(v),
  append_to_response: (v) => v.split(',').every((p) => ['credits', 'videos', 'external_ids'].includes(p)),
}

/** Endereço no TMDB, ou null se não for uma consulta do Tutto+. */
export function destino(caminho, params) {
  if (!CAMINHOS.some((r) => r.test(caminho))) return null
  const url = new URL(`https://api.themoviedb.org/3/${caminho}`)
  for (const [nome, vale] of Object.entries(PARAMETROS)) {
    const v = params.get(nome)
    if (v === null) continue
    if (!vale(v)) return null
    url.searchParams.set(nome, v)
  }
  if (caminho.startsWith('search/') && !url.searchParams.get('query')?.trim()) return null
  return url
}

// Listas prontas de Filmes e Séries: o app pede pelo nome, e a receita fica aqui (dá para ajustar sem lançar versão nova).
const PAGINAS = 15   // 20 títulos cada: 300 no total
const STREAMING = { netflix: 8, prime: 119, globoplay: 307, max: 1899 }
const SEM_NOTICIA = '10763,10767'   // telejornais e programas de entrevista

const dia = (agora, dias) => new Date(agora + dias * 86_400_000).toISOString().slice(0, 10)

/** Consulta ao TMDB de uma lista, sem a página, ou null se ela não existir para esse tipo. */
export function receita(tipo, nome, agora = Date.now()) {
  const populares = (extra) => ({ caminho: `discover/${tipo}`, params: { sort_by: 'popularity.desc', ...(tipo === 'tv' ? { without_genres: SEM_NOTICIA } : {}), ...extra } })
  if (nome === 'momento') return { caminho: `trending/${tipo}/week`, params: {} }
  if (nome === 'hoje') return { caminho: `trending/${tipo}/day`, params: {} }
  if (nome === 'avaliados') return { caminho: `discover/${tipo}`, params: { sort_by: 'vote_average.desc', 'vote_count.gte': tipo === 'tv' ? '800' : '2500' } }
  if (nome === 'brasil') return populares({ with_origin_country: 'BR' })
  if (Object.hasOwn(STREAMING, nome)) return populares({ with_watch_providers: String(STREAMING[nome]), watch_region: 'BR', with_watch_monetization_types: 'flatrate' })
  if (nome === 'cinema' && tipo === 'movie') return populares({ region: 'BR', with_release_type: '2|3', 'release_date.gte': dia(agora, -180), 'release_date.lte': dia(agora, -21), 'primary_release_date.gte': dia(agora, -400) })   // sem relançamentos
  if (nome === 'semana' && tipo === 'tv') return populares({ 'air_date.gte': dia(agora, -6), 'air_date.lte': dia(agora, 0), 'vote_count.gte': '20' })
  return null
}

/** Só o que o app usa para achar o título na lista da pessoa. */
export function enxuga(tipo, paginas) {
  const [nome, original, data] = tipo === 'tv' ? ['name', 'original_name', 'first_air_date'] : ['title', 'original_title', 'release_date']
  const vistos = new Set()
  return paginas.flatMap((p) => p?.results ?? []).filter((x) => x[nome] && !vistos.has(x.id) && vistos.add(x.id))
    .map((x) => ({ id: x.id, [nome]: x[nome], [original]: x[original], [data]: x[data] }))
}

async function lista(tipo, nome, idioma, chave) {
  const l = receita(tipo, nome)
  if (!l) return responder(404, { error: 'not_found' })
  const paginas = await Promise.all(Array.from({ length: PAGINAS }, async (_, i) => {
    const url = new URL(`https://api.themoviedb.org/3/${l.caminho}`)
    for (const [k, v] of Object.entries({ ...l.params, language: idioma, page: String(i + 1) })) url.searchParams.set(k, v)
    const headers = autoriza(url, chave)
    try {
      const r = await fetch(url, { headers, signal: AbortSignal.timeout(10_000) })
      return r.ok ? await r.json() : null
    } catch { return null }
  }))
  if (!paginas[0]) return responder(502, { error: 'tmdb_error' })
  const inteira = paginas.every(Boolean)
  const guarda = nome === 'hoje' ? 3600 : 21600   // o ranking do dia não pode chegar velho
  return responder(200, { results: enxuga(tipo, paginas) }, { 'cache-control': `public, max-age=3600, s-maxage=${inteira ? guarda : 300}` })
}

// Logo oficial do título, já escolhido: o app recebe só o caminho da imagem.
const igual = (s) => (s ?? '').normalize('NFD').toLowerCase().replace(/[^\p{L}\p{N}]/gu, '')

/**
 * O logo é uma imagem com o nome escrito. Vem primeiro o do idioma e país do app, depois o do idioma sem país. O de outro idioma só serve
 * se o nome for o mesmo: "Shawshank Redemption" não pode aparecer em cima de "Um Sonho de Liberdade". Sem logo bom, null: fica o texto.
 */
export function escolheLogo(ficha, idioma) {
  const [lingua, pais] = idioma.split('-')
  const nome = igual(ficha.title ?? ficha.name)
  const ingles = ficha.translations?.translations?.find((t) => t.iso_639_1 === 'en' && t.iso_3166_1 === 'US')?.data
  const mesmoNome = nome !== '' && [ficha.original_title ?? ficha.original_name, ingles?.title ?? ingles?.name].some((n) => igual(n) === nome)
  const peso = (l) => {
    if (l.iso_639_1 === lingua && (!pais || l.iso_3166_1 === pais)) return 3
    if (l.iso_639_1 === lingua && !l.iso_3166_1) return 2
    return mesmoNome && (l.iso_639_1 === lingua || l.iso_639_1 === 'en' || !l.iso_639_1) ? 1 : 0
  }
  const bons = (ficha.images?.logos ?? []).filter((l) => /^\/[\w-]+\.png$/.test(l.file_path ?? '') && l.aspect_ratio >= 1 && peso(l) > 0)
  bons.sort((a, b) => peso(b) - peso(a) || (b.vote_average ?? 0) - (a.vote_average ?? 0) || (b.vote_count ?? 0) - (a.vote_count ?? 0))
  return bons[0]?.file_path ?? null
}

function enderecoDoLogo(titulo, idioma) {
  if (!PARAMETROS.language(idioma)) return null
  const url = new URL(`https://api.themoviedb.org/3/${titulo}`)
  url.search = new URLSearchParams({ language: idioma, append_to_response: 'images,translations', include_image_language: `${idioma.slice(0, 2)},en,null` })
  return url
}

/** Aceita os dois formatos do painel do TMDB: o token longo vai no cabeçalho, a API Key curta vai no endereço. */
export function autoriza(url, chave) {
  const headers = { accept: 'application/json' }
  if (chave.startsWith('eyJ')) headers.authorization = `Bearer ${chave}`
  else url.searchParams.set('api_key', chave)
  return headers
}

// Limite por endereço. Vale por instância da função: segura abuso simples, não um ataque de verdade.
const JANELA_MS = 60_000
const MAXIMO = 120
const uso = new Map()
export function passou(ip, agora = Date.now()) {
  const u = uso.get(ip)
  if (!u || agora - u.desde >= JANELA_MS) {
    if (uso.size > 5000) uso.clear()
    uso.set(ip, { desde: agora, n: 1 })
    return false
  }
  u.n += 1
  return u.n > MAXIMO
}

const responder = (status, corpo, extra = {}) =>
  new Response(JSON.stringify(corpo), { status, headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store', ...extra } })

export async function GET(req) {
  const pedido = new URL(req.url)
  const caminho = pedido.searchParams.get('caminho') ?? pedido.pathname.replace(/^\/api\/tmdb\/?/, '')
  const logo = new RegExp(`^logo/((?:movie|tv)/${ID})$`).exec(caminho)
  const idioma = pedido.searchParams.get('language') ?? 'pt-BR'
  const url = logo ? enderecoDoLogo(logo[1], idioma) : destino(caminho, pedido.searchParams)
  const pronta = /^lista\/(movie|tv)\/([a-z]{1,20})$/.exec(caminho)
  if (!url && !pronta) return responder(404, { error: 'not_found' })

  const chave = process.env.TMDB_API_KEY?.trim()
  if (!chave) return responder(503, { error: 'not_configured' })

  const ip = req.headers.get('x-real-ip') ?? 'desconhecido'
  if (passou(ip)) return responder(429, { error: 'rate_limited' }, { 'retry-after': '60' })

  if (pronta) {
    return PARAMETROS.language(idioma) ? lista(pronta[1], pronta[2], idioma, chave) : responder(404, { error: 'not_found' })
  }
  const headers = autoriza(url, chave)

  let r
  try {
    r = await fetch(url, { headers, signal: AbortSignal.timeout(10_000) })
  } catch {
    return responder(502, { error: 'tmdb_unreachable' })
  }
  if (r.status === 404) return responder(404, { error: 'not_found' }, { 'cache-control': 'public, s-maxage=86400' })
  if (r.status === 429) return responder(429, { error: 'rate_limited' }, { 'retry-after': r.headers.get('retry-after') ?? '10' })
  // Chave recusada pelo TMDB: não repassa a resposta dele.
  if (!r.ok) return responder(502, { error: 'tmdb_error', status: r.status })
  const guarda = { 'cache-control': 'public, max-age=3600, s-maxage=86400, stale-while-revalidate=604800' }
  if (logo) {
    const ficha = await r.json().catch(() => null)
    return ficha ? responder(200, { logo: escolheLogo(ficha, idioma) }, guarda) : responder(502, { error: 'tmdb_error' })
  }
  return new Response(await r.text(), { status: 200, headers: { 'content-type': 'application/json; charset=utf-8', ...guarda } })
}
