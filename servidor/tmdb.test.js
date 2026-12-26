import { test, beforeEach, afterEach } from 'node:test'
import assert from 'node:assert/strict'
import { GET, destino, enxuga, escolheLogo, passou, receita } from './api/tmdb.js'

const p = (s = '') => new URLSearchParams(s)
const pedir = (c, ip = '1.1.1.1') => GET(new Request(`https://x.test/api/tmdb?caminho=${c}`, { headers: { 'x-real-ip': ip } }))
const original = globalThis.fetch
let chamadas
beforeEach(() => {
  chamadas = []
  process.env.TMDB_API_KEY = 'segredo123'
  globalThis.fetch = async (u, o) => { chamadas.push([String(u), o]); return new Response('{"id":1}', { status: 200 }) }
})
afterEach(() => { globalThis.fetch = original; delete process.env.TMDB_API_KEY })

test('aceita só as consultas do app', () => {
  for (const c of ['movie/603', 'tv/1399', 'tv/1399/season/0', 'movie/603/similar', 'person/6384/combined_credits', 'person/6384', 'trending/tv/week', 'trending/movie/week']) assert.ok(destino(c, p()), c)
  assert.ok(destino('search/tv', p('query=Lost&first_air_date_year=2004')))
  for (const c of ['', 'account', 'authentication/token/new', 'movie/603/rating', '../4/list/1', 'movie/603/../../4', 'movie/0', 'movie/abc', 'trending/all/week', 'trending/person/week', 'trending/tv/year', 'https://x', 'search/movie']) assert.equal(destino(c, p()), null, c)
})

test('parâmetro desconhecido não passa, e valor errado recusa', () => {
  const u = destino('movie/603', p('language=pt-BR&session_id=1&api_key=outra'))
  assert.equal(u.search, '?language=pt-BR')
  assert.equal(destino('movie/603', p('language=<script>')), null)
  assert.ok(destino('trending/tv/week', p('language=pt-BR&page=3')))
  assert.equal(destino('trending/tv/week', p('page=400')), null)
  assert.equal(destino('movie/603', p('append_to_response=credits,account_states')), null)
})

test('a chave vai para o TMDB e nunca volta na resposta', async () => {
  const r = await pedir('movie/603&language=pt-BR')
  assert.equal(r.status, 200)
  assert.match(chamadas[0][0], /^https:\/\/api\.themoviedb\.org\/3\/movie\/603\?language=pt-BR&api_key=segredo123$/)
  assert.ok(!(await r.text()).includes('segredo') && !JSON.stringify([...r.headers]).includes('segredo'))
})

test('token longo vai no cabeçalho', async () => {
  process.env.TMDB_API_KEY = 'eyJabc'
  await pedir('movie/603', '2.2.2.2')
  assert.equal(chamadas[0][1].headers.authorization, 'Bearer eyJabc')
  assert.ok(!chamadas[0][0].includes('eyJ'))
})

test('sem chave, chave recusada e TMDB fora do ar', async () => {
  delete process.env.TMDB_API_KEY
  assert.equal((await pedir('movie/603')).status, 503)
  process.env.TMDB_API_KEY = 'segredo123'
  globalThis.fetch = async () => new Response('{"status_message":"Invalid API key: segredo123"}', { status: 401 })
  const r = await pedir('movie/603')
  assert.equal(r.status, 502)
  assert.ok(!(await r.text()).includes('segredo'))
  globalThis.fetch = async () => { throw new Error('api_key=segredo123') }
  const q = await pedir('movie/603')
  assert.equal(q.status, 502)
  assert.ok(!(await q.text()).includes('segredo'))
})

test('limite por endereço', () => {
  for (let i = 0; i < 120; i++) assert.equal(passou('9.9.9.9', 1000), false)
  assert.equal(passou('9.9.9.9', 1000), true)
  assert.equal(passou('9.9.9.9', 62_000), false)
})

test('receitas das listas', () => {
  const hoje = Date.parse('2026-12-24T12:00:00Z')
  assert.equal(receita('tv', 'momento').caminho, 'trending/tv/week')
  assert.equal(receita('movie', 'hoje').caminho, 'trending/movie/day')
  assert.equal(receita('movie', 'globoplay').params.with_watch_providers, '307')
  assert.equal(receita('movie', 'cinema', hoje).params['release_date.lte'], '2026-12-03')
  assert.equal(receita('tv', 'semana', hoje).params['air_date.gte'], '2026-12-18')
  for (const [t, n] of [['tv', 'cinema'], ['movie', 'semana'], ['movie', 'constructor'], ['movie', 'xyz']]) assert.equal(receita(t, n), null)
})

test('lista junta as páginas, sem repetir e sem mandar o resto', async () => {
  globalThis.fetch = async (u) => {
    chamadas.push(String(u))
    const n = Number(new URL(u).searchParams.get('page'))
    return n === 3 ? new Response('{}', { status: 500 }) : Response.json({ results: [{ id: n, name: `S${n}`, original_name: `O${n}`, first_air_date: '2024-01-01', overview: 'x' }, { id: 1, name: 'S1' }] })
  }
  const r = await pedir('lista/tv/netflix&language=pt-BR', '3.3.3.3')
  const { results } = await r.json()
  assert.equal(chamadas.length, 15)
  assert.equal(results.length, 14)
  assert.deepEqual(results[0], { id: 1, name: 'S1', original_name: 'O1', first_air_date: '2024-01-01' })
  assert.match(r.headers.get('cache-control'), /s-maxage=300$/)
  assert.equal((await pedir('lista/tv/xyz', '3.3.3.3')).status, 404)
  assert.deepEqual(enxuga('movie', [null]), [])
})

test('ranking do dia fica só uma hora no cache', async () => {
  globalThis.fetch = async () => Response.json({ results: [{ id: 1, title: 'A' }] })
  const guarda = async (l) => (await pedir(`lista/movie/${l}&language=pt-BR`, '5.5.5.5')).headers.get('cache-control')
  assert.match(await guarda('hoje'), /s-maxage=3600$/)
  assert.match(await guarda('momento'), /s-maxage=21600$/)
})

const L = (file_path, iso_639_1, iso_3166_1 = null, vote_average = 0, aspect_ratio = 3) => ({ file_path, iso_639_1, iso_3166_1, vote_average, aspect_ratio })
const ficha = (title, original_title, logos, en) => ({ title, original_title, images: { logos }, translations: { translations: en ? [{ iso_639_1: 'en', iso_3166_1: 'US', data: { title: en } }] : [] } })

test('logo: o brasileiro ganha, e o de outro idioma só com o mesmo nome', () => {
  const todos = [L('/en.png', 'en', 'US', 9), L('/pt.png', 'pt', 'PT', 9), L('/br.png', 'pt', 'BR', 1), L('/br2.png', 'pt', 'BR', 5)]
  assert.equal(escolheLogo(ficha('Um Sonho de Liberdade', 'The Shawshank Redemption', todos), 'pt-BR'), '/br2.png')
  assert.equal(escolheLogo(ficha('Um Sonho de Liberdade', 'The Shawshank Redemption', todos.slice(0, 2)), 'pt-BR'), null)
  assert.equal(escolheLogo(ficha('Matrix', 'MATRIX', todos.slice(0, 1)), 'pt-BR'), '/en.png')
  assert.equal(escolheLogo(ficha('Demon Slayer', '鬼滅の刃', todos.slice(0, 1), 'Demon Slayer'), 'pt-BR'), '/en.png')
  assert.equal(escolheLogo({ name: 'Dark', original_name: 'Dark', images: { logos: [L('/n.png', null)] } }, 'pt-BR'), '/n.png')
})

test('logo: só PNG deitado, e ficha vazia não quebra', () => {
  assert.equal(escolheLogo(ficha('A', 'A', [L('/a.svg', 'pt', 'BR'), L('/alto.png', 'pt', 'BR', 9, 0.5), L('https://x/y.png', 'pt', 'BR')]), 'pt-BR'), null)
  assert.equal(escolheLogo({}, 'pt-BR'), null)
})

test('logo: uma consulta, só o caminho na resposta', async () => {
  globalThis.fetch = async (u) => { chamadas.push(String(u)); return Response.json({ ...ficha('A', 'A', [L('/a.png', 'pt', 'BR')]), overview: 'x' }) }
  const r = await pedir('logo/movie/603&language=pt-BR', '4.4.4.4')
  assert.deepEqual(await r.json(), { logo: '/a.png' })
  assert.equal(chamadas.length, 1)
  assert.match(chamadas[0], /movie\/603\?language=pt-BR&append_to_response=images%2Ctranslations&include_image_language=pt%2Cen%2Cnull&api_key=/)
  for (const c of ['logo/movie/0', 'logo/person/1', 'logo/movie/603&language=<x>']) assert.equal((await pedir(c, '4.4.4.4')).status, 404, c)
})
