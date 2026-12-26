// Ponte entre o Tutto+ e o OpenSubtitles.com. A chave (OPENSUBTITLES_API_KEY) e a conta opcional (OPENSUBTITLES_USUARIO e
// OPENSUBTITLES_SENHA, que aumenta o limite diário) ficam só na Vercel: nunca no app nem no repositório. Nada é registrado.
// Só atende quem manda o código da casa (TUTTO_CODIGO): a cota do dia é pequena, e o endereço desta função não é segredo.

import { createHash, timingSafeEqual } from 'node:crypto'
import { autoriza } from './tmdb.js'

const API = 'https://api.opensubtitles.com/api/v1'
const AGENTE = 'TuttoPlus v1.3'
const MAIOR = 2 * 1024 * 1024

const IDIOMAS = { pt: ['pt-br', 'pt-pt'] }   // o app fala « pt »; lá o português é separado

/** Consulta de busca no OpenSubtitles, ou null se faltar o título ou vier algo estranho. */
export function busca(params, comAno = true, tmdb = null) {
  const titulo = params.get('query')?.trim().toLowerCase()
  if (!titulo || titulo.length > 200) return null
  const linguas = (params.get('languages') || 'pt').split(',')
  if (linguas.length > 6 || linguas.some((l) => !/^[a-z]{2}$/.test(l))) return null
  const numero = (nome, maximo) => {
    const v = params.get(nome)
    if (v === null) return undefined
    return /^[0-9]{1,4}$/.test(v) && Number(v) <= maximo ? String(Number(v)) : null
  }
  const ano = numero('year', 2100), temporada = numero('season', 999), episodio = numero('episode', 9999)
  if ([ano, temporada, episodio].includes(null) || (temporada === undefined) !== (episodio === undefined)) return null
  const q = {
    ai_translated: 'exclude', languages: linguas.flatMap((l) => IDIOMAS[l] ?? [l]).sort().join(','), machine_translated: 'exclude',
    order_by: 'download_count', order_direction: 'desc', query: titulo, type: temporada === undefined ? 'movie' : 'episode',
  }
  if (temporada !== undefined) { q.season_number = temporada; q.episode_number = episodio } else if (ano && comAno) q.year = ano
  if (tmdb) { delete q.query; delete q.year; q[temporada === undefined ? 'tmdb_id' : 'parent_tmdb_id'] = String(tmdb) }
  const url = new URL(`${API}/subtitles`)
  for (const k of Object.keys(q).sort()) url.searchParams.set(k, q[k])   // em ordem, como a API pede, para não redirecionar
  return url
}

const liso = (t) => String(t ?? '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim()

/** O título certo entre os achados no TMDB: mesmo nome (em português ou original) e, no filme, ano igual ou vizinho. Na dúvida, null. */
export function escolhe(achados, titulo, ano) {
  const alvo = liso(titulo)
  const perto = (x) => !ano || Math.abs(Number(String(x.release_date ?? '').slice(0, 4)) - Number(ano)) <= 1
  return (achados ?? []).find((x) => alvo && perto(x) && [x.title, x.original_title, x.name, x.original_name].some((n) => n && liso(n) === alvo))?.id ?? null
}

/** Identificador do TMDB, para « Lost » não trazer « Lost Girl » e o nome em português valer. null = segue só pelo título. */
async function identifica(params) {
  const chave = process.env.TMDB_API_KEY?.trim()
  if (!chave) return null
  const titulo = params.get('query').trim()
  const url = new URL(`https://api.themoviedb.org/3/search/${params.has('season') ? 'tv' : 'movie'}`)
  url.searchParams.set('query', titulo); url.searchParams.set('language', 'pt-BR')
  try {
    const headers = autoriza(url, chave)
    const r = await fetch(url, { headers, signal: AbortSignal.timeout(6_000) })
    return r.ok ? escolhe((await r.json()).results, titulo, params.get('year')) : null
  } catch { return null }
}

/** Só o que o app mostra. Legenda partida em vários arquivos (CD1, CD2) não serve para um vídeo só. */
export const enxuga = (corpo) => (corpo?.data ?? []).map((x) => x?.attributes).filter((a) => a?.files?.length === 1 && a.files[0].file_id)
  .slice(0, 40).map((a) => ({ id: String(a.files[0].file_id), language: a.language ?? '', release: String(a.release || a.files[0].file_name || '').slice(0, 160), downloads: a.download_count ?? 0 }))

/** O link do arquivo só vale se for do próprio OpenSubtitles. */
export function confiavel(link) {
  try { const u = new URL(link); return u.protocol === 'https:' && (u.hostname === 'opensubtitles.com' || u.hostname.endsWith('.opensubtitles.com')) } catch { return false }
}

/** Maiúscula, espaço e traço não contam: o código é digitado no controle da TV. */
const limpo = (c) => String(c ?? '').toLowerCase().replace(/[\s-]/g, '')
const resumo = (c) => createHash('sha256').update(limpo(c)).digest()
export const daCasa = (enviado, codigo) => timingSafeEqual(resumo(enviado), resumo(codigo))

// Limite por endereço e por instância: segura abuso simples. O download é mais curto porque gasta a cota da conta.
const JANELA_MS = 60 * 60_000
const LIMITE = { buscar: 60, baixar: 15 }
const uso = new Map()
export function passou(ip, acao, agora = Date.now()) {
  const k = `${acao}|${ip}`, u = uso.get(k)
  if (!u || agora - u.desde >= JANELA_MS) {
    if (uso.size > 5000) uso.clear()
    uso.set(k, { desde: agora, n: 1 })
    return false
  }
  u.n += 1
  return u.n > LIMITE[acao]
}

let sessao = null   // { token, ate }: a conta entra uma vez, não a cada pedido
export const esquecer = () => { sessao = null }
async function token(cab) {
  const username = process.env.OPENSUBTITLES_USUARIO?.trim(), password = process.env.OPENSUBTITLES_SENHA
  if (!username || !password) return null
  if (sessao && Date.now() < sessao.ate) return sessao.token
  let t = null
  try {
    const r = await fetch(`${API}/login`, { method: 'POST', headers: cab, body: JSON.stringify({ username, password }), signal: AbortSignal.timeout(8_000) })
    if (r.ok) t = (await r.json()).token ?? null
  } catch { /* segue sem conta, com o limite menor */ }
  sessao = { token: t, ate: Date.now() + (t ? 12 : 1) * 3_600_000 }
  return t
}

const responder = (status, corpo, extra = {}) =>
  new Response(JSON.stringify(corpo), { status, headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store', ...extra } })

export async function GET(req) {
  const params = new URL(req.url).searchParams
  const acao = params.get('acao')
  const id = params.get('id')
  const url = acao === 'buscar' ? busca(params) : null
  if (!(url || (acao === 'baixar' && /^[1-9][0-9]{0,11}$/.test(id ?? '')))) return responder(404, { error: 'not_found' })

  const chave = process.env.OPENSUBTITLES_API_KEY?.trim()
  const codigo = process.env.TUTTO_CODIGO
  // Sem código, ou com um curto demais, fica fechada: melhor sem legenda do que aberta para qualquer um.
  if (!chave || limpo(codigo).length < 8) return responder(503, { error: 'not_configured' })
  if (!daCasa(req.headers.get('x-tutto-codigo'), codigo)) return responder(401, { error: 'code' })
  if (passou(req.headers.get('x-real-ip') ?? 'desconhecido', acao)) return responder(429, { error: 'rate_limited' })

  const cab = { 'api-key': chave, 'user-agent': AGENTE, accept: 'application/json', 'content-type': 'application/json' }
  try {
    return acao === 'buscar' ? await buscar(url, params, cab) : await baixar(Number(id), cab)
  } catch {
    return responder(502, { error: 'unreachable' })   // a mensagem original pode trazer dados do pedido
  }
}

async function buscar(url, params, cab) {
  const pedir = async (u) => {
    const r = await fetch(u, { headers: cab, signal: AbortSignal.timeout(10_000) })
    return r.ok ? enxuga(await r.json()) : null
  }
  const tmdb = await identifica(params)
  let results = tmdb ? await pedir(busca(params, false, tmdb)) : null
  if (!results?.length) results = await pedir(url)
  // O ano da lista às vezes erra por um: sem nada, tenta só pelo título.
  if (results?.length === 0 && url.searchParams.has('year')) results = await pedir(busca(params, false))
  if (!results) return responder(502, { error: 'upstream' })
  return responder(200, { results }, { vary: 'x-tutto-codigo', 'cache-control': `public, max-age=600, s-maxage=${results.length ? 86400 : 3600}` })
}

async function baixar(file_id, cab) {
  const pedir = (t) => fetch(`${API}/download`, {
    method: 'POST', headers: t ? { ...cab, authorization: `Bearer ${t}` } : cab, body: JSON.stringify({ file_id, sub_format: 'srt' }), signal: AbortSignal.timeout(10_000),
  })
  const t = await token(cab)
  let r = await pedir(t)
  if (r.status === 401 && t) { esquecer(); r = await pedir(await token(cab)) }
  if (r.status === 406 || r.status === 429) return responder(429, { error: 'quota' })
  const { link } = r.ok ? await r.json() : {}
  if (!confiavel(link)) return responder(502, { error: 'upstream' })
  const f = await fetch(link, { headers: { 'user-agent': AGENTE }, signal: AbortSignal.timeout(10_000) })
  if (!f.ok || Number(f.headers.get('content-length') ?? 0) > MAIOR) return responder(502, { error: 'upstream' })
  const texto = await f.text()
  if (texto.length > MAIOR || !texto.includes('-->')) return responder(502, { error: 'upstream' })
  // Guardada um mês na Vercel: ver de novo não gasta a cota do dia.
  return new Response(texto, { status: 200, headers: { 'content-type': 'text/plain; charset=utf-8', 'x-content-type-options': 'nosniff', vary: 'x-tutto-codigo', 'cache-control': 'public, max-age=86400, s-maxage=2592000' } })
}
