import { test, beforeEach, afterEach } from 'node:test'
import assert from 'node:assert/strict'
import { GET, destino, passou } from './api/tmdb.js'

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
