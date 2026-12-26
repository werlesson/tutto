import { test, beforeEach, afterEach } from 'node:test'
import assert from 'node:assert/strict'
import { GET, busca, confiavel, daCasa, enxuga, escolhe, esquecer, passou } from './api/legendas.js'

const p = (s) => new URLSearchParams(s)
let n = 0
const pedir = (q, codigo = 'Casa-1234') => GET(new Request(`https://x.test/api/legendas?${q}`, { headers: { 'x-real-ip': `1.1.1.${n++}`, ...(codigo ? { 'x-tutto-codigo': codigo } : {}) } }))
const original = globalThis.fetch
const SRT = '1\n00:00:01,000 --> 00:00:02,000\nOi\n'
const achado = (id, extra = {}) => ({ attributes: { language: 'pt-BR', release: `R${id}`, download_count: id, files: [{ file_id: id }], ...extra } })
let chamadas, respostas
beforeEach(() => {
  chamadas = []; esquecer()
  process.env.OPENSUBTITLES_API_KEY = 'segredo123'
  process.env.TUTTO_CODIGO = 'casa1234'
  respostas = {}
  globalThis.fetch = async (u, o) => {
    chamadas.push([String(u), o])
    const r = Object.entries(respostas).find(([k]) => String(u).includes(k))?.[1]
    return typeof r === 'function' ? r(String(u), o) : r ?? new Response('{}', { status: 500 })
  }
})
afterEach(() => { globalThis.fetch = original; for (const k of ['API_KEY', 'USUARIO', 'SENHA']) delete process.env[`OPENSUBTITLES_${k}`]; delete process.env.TUTTO_CODIGO })

test('monta a busca de filme e de episódio', () => {
  assert.equal(busca(p('query=Matrix&year=1999&languages=pt,en')).search, '?ai_translated=exclude&languages=en%2Cpt-br%2Cpt-pt&machine_translated=exclude&order_by=download_count&order_direction=desc&query=matrix&type=movie&year=1999')
  const e = busca(p('query=Lost&season=1&episode=02')).searchParams
  assert.deepEqual([e.get('type'), e.get('season_number'), e.get('episode_number')], ['episode', '1', '2'])
  for (const q of ['', 'query=', 'query=a&season=1', 'query=a&year=x', 'query=a&languages=pt;en', `query=${'a'.repeat(201)}`]) assert.equal(busca(p(q)), null, q)
})

test('resultado enxuto, sem legenda partida', () => {
  assert.deepEqual(enxuga({ data: [achado(7), achado(8, { files: [{ file_id: 8 }, { file_id: 9 }] }), null] }), [{ id: '7', language: 'pt-BR', release: 'R7', downloads: 7 }])
  assert.deepEqual(enxuga(null), [])
})

test('sem resultado com o ano, tenta sem ele', async () => {
  respostas['/subtitles'] = (u) => Response.json({ data: u.includes('year=') ? [] : [achado(1)] })
  const r = await pedir('acao=buscar&query=Matrix&year=1999')
  assert.equal((await r.json()).results.length, 1)
  assert.equal(chamadas.length, 2)
})

test('baixa sem conta, e com conta entra uma vez só', async () => {
  respostas = { '/login': () => Response.json({ token: 'tk' }), '/download': () => Response.json({ link: 'https://www.opensubtitles.com/download/x' }), 'com/download/x': () => new Response(SRT) }
  respostas = Object.fromEntries([['com/download/x', respostas['com/download/x']], ['/login', respostas['/login']], ['v1/download', respostas['/download']]])
  const r = await pedir('acao=baixar&id=5')
  assert.equal(await r.text(), SRT)
  assert.equal(chamadas.length, 2)
  assert.equal(chamadas[1][1].headers['api-key'], undefined)
  process.env.OPENSUBTITLES_USUARIO = 'u'; process.env.OPENSUBTITLES_SENHA = 's'
  await pedir('acao=baixar&id=5'); await pedir('acao=baixar&id=6')
  assert.equal(chamadas.filter(([u]) => u.endsWith('/login')).length, 1)
  assert.equal(chamadas.at(-2)[1].headers.authorization, 'Bearer tk')
})

test('cota do dia, link estranho e nada de segredo na resposta', async () => {
  respostas['v1/download'] = () => new Response('segredo123', { status: 406 })
  let r = await pedir('acao=baixar&id=5')
  assert.equal(r.status, 429); assert.deepEqual(await r.json(), { error: 'quota' })
  respostas['v1/download'] = () => Response.json({ link: 'https://169.254.169.254/' })
  assert.equal((await pedir('acao=baixar&id=5')).status, 502)
  respostas['v1/download'] = () => { throw new Error('segredo123') }
  r = await pedir('acao=baixar&id=5')
  assert.equal(r.status, 502); assert.ok(!(await r.text()).includes('segredo'))
  assert.equal(confiavel('https://dl.opensubtitles.com/a'), true)
  for (const l of ['http://www.opensubtitles.com/a', 'https://evilopensubtitles.com', 'x', undefined]) assert.equal(confiavel(l), false)
})

test('sem chave, pedido inválido e limite', async () => {
  delete process.env.OPENSUBTITLES_API_KEY
  assert.equal((await pedir('acao=buscar&query=a')).status, 503)
  for (const q of ['', 'acao=baixar&id=0', 'acao=baixar&id=../1', 'acao=apagar']) assert.equal((await pedir(q)).status, 404, q)
  for (let i = 0; i < 15; i++) assert.equal(passou('9', 'baixar', 1000), false)
  assert.equal(passou('9', 'baixar', 1000), true)
})

test('identifica pelo TMDB e só mistura títulos se não achar', async () => {
  process.env.TMDB_API_KEY = 'tm'
  respostas['search/tv'] = () => Response.json({ results: [{ id: 5, name: 'Lost Girl' }, { id: 4607, name: 'Lost' }] })
  respostas['/subtitles'] = () => Response.json({ data: [achado(1)] })
  await pedir('acao=buscar&query=Lost&season=1&episode=2')
  delete process.env.TMDB_API_KEY
  assert.equal(chamadas.length, 2)
  const q = new URL(chamadas[1][0]).searchParams
  assert.deepEqual([q.get('parent_tmdb_id'), q.get('query'), q.get('season_number')], ['4607', null, '1'])
  const f = [{ id: 1, title: 'À Espera', original_title: 'Waiting', release_date: '1999-05-01' }]
  assert.equal(escolhe(f, 'a espera', '2000'), 1)
  assert.equal(escolhe(f, 'Waiting', '2010'), null)
  assert.equal(escolhe(f, 'Outro'), null)
  assert.equal(escolhe(null, 'x'), null)
})

test('só atende quem tem o código da casa', async () => {
  for (const c of [null, '', 'casa1235', 'casa']) assert.equal((await pedir('acao=buscar&query=a', c)).status, 401, String(c))
  assert.equal(chamadas.length, 0)
  respostas['/subtitles'] = () => Response.json({ data: [achado(1)] })
  const r = await pedir('acao=buscar&query=a', 'CASA 1234')
  assert.equal(r.status, 200)
  assert.equal(r.headers.get('vary'), 'x-tutto-codigo')
  for (const c of ['curto', '']) { process.env.TUTTO_CODIGO = c; assert.equal((await pedir('acao=buscar&query=a', c)).status, 503) }
  assert.equal(daCasa(null, 'casa1234'), false)
})
