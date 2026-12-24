// Guarda a lista no celular e a entrega à TV pela rede de casa.
// O endereço e a chave da TV chegam depois do « # » do QR code, parte que o navegador nunca manda ao servidor. A lista vai do mesmo
// jeito para a página da própria TV. Esta página não faz nenhum pedido à internet.
(function () {
  var CHAVE = 'tutto.listas', MAX = 5
  function el(i) { return document.getElementById(i) }

  /** Só uma TV da rede de casa: um QR code falso não pode mandar a lista para um site. */
  function tvDe(hash) {
    var p = new URLSearchParams(hash.replace(/^#/, '')), t = p.get('t') || '', k = p.get('k') || ''
    var m = /^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3}):(\d{2,5})$/.exec(t)
    if (!m || !/^[0-9a-f]{16,64}$/i.test(k)) return null
    var n = m.slice(1, 5).map(Number)
    if (n.some(function (x) { return x > 255 }) || +m[5] > 65535) return null
    var casa = n[0] === 10 || (n[0] === 172 && n[1] >= 16 && n[1] <= 31) || (n[0] === 192 && n[1] === 168)
    return casa ? { host: t, k: k } : null
  }

  function ler() {
    try {
      var l = JSON.parse(localStorage.getItem(CHAVE) || '[]')
      return Array.isArray(l) ? l.filter(function (x) { return x && x.url && x.user && x.pass }).slice(0, MAX) : []
    } catch (e) { return [] }
  }
  function gravar(l) { try { localStorage.setItem(CHAVE, JSON.stringify(l.slice(0, MAX))); return true } catch (e) { return false } }
  function mesma(a, b) { return a.url === b.url && a.user === b.user }

  function base64(o) {
    var b = '', bytes = new TextEncoder().encode(JSON.stringify(o))
    for (var i = 0; i < bytes.length; i++) b += String.fromCharCode(bytes[i])
    return btoa(b).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
  }
  function entrar(x) {
    if (!tv) return
    location.href = 'http://' + tv.host + '/lista?k=' + tv.k + '#l=' + base64({ url: x.url, user: x.user, pass: x.pass, name: x.name || '' })
  }

  var tv = tvDe(location.hash)

  function mostrar() {
    var l = ler(), casa = el('salvas')
    casa.textContent = ''
    l.forEach(function (x) {
      var d = document.createElement('div'); d.className = 'lista'
      var b = document.createElement('b'); b.textContent = x.name || 'Minha lista'
      var s = document.createElement('span'); s.textContent = x.user + ' · ' + x.url.replace(/^https?:\/\//, '')
      var e = document.createElement('button'); e.className = 'p'; e.type = 'button'; e.textContent = 'Entrar'; e.hidden = !tv
      e.onclick = function () { entrar(x) }
      var q = document.createElement('button'); q.className = 't'; q.type = 'button'; q.textContent = 'Esquecer neste celular'
      q.onclick = function () { gravar(ler().filter(function (y) { return !mesma(x, y) })); mostrar() }
      d.append(b, s, e, q); casa.append(d)
    })
    el('f').hidden = !tv || l.length > 0
    el('outra').hidden = !tv || l.length === 0
    el('sub').textContent = !tv ? 'Na TV, escolha adicionar uma lista e aponte a câmera do celular para o QR code.'
      : l.length ? 'Escolha a lista. A TV conecta sozinha.' : 'Preencha uma vez. Depois, é só tocar em Entrar.'
  }

  el('outra').onclick = function () { el('f').hidden = false; el('outra').hidden = true; el('url').focus() }
  el('f').onsubmit = function (ev) {
    ev.preventDefault()
    var x = { url: el('url').value.trim(), user: el('user').value.trim(), pass: el('pass').value.trim(), name: el('nome').value.trim() }
    if (x.url && x.url.indexOf('://') < 0) x.url = 'http://' + x.url
    var u = null
    try { u = new URL(x.url) } catch (e) {}
    if (!u || !/^https?:$/.test(u.protocol)) { el('msg').textContent = 'Confira o endereço do servidor.'; el('url').focus(); return }
    // Colou o link inteiro do provedor: usuário e senha saem dele.
    if (!x.user) x.user = u.searchParams.get('username') || ''
    if (!x.pass) x.pass = u.searchParams.get('password') || ''
    if (u.searchParams.get('username')) x.url = u.origin
    if (!x.user) { el('msg').textContent = 'Falta o usuário.'; el('user').focus(); return }
    if (!x.pass) { el('msg').textContent = 'Falta a senha.'; el('pass').focus(); return }
    el('msg').textContent = ''
    if (el('guardar').checked) gravar([x].concat(ler().filter(function (y) { return !mesma(x, y) })))
    entrar(x)
  }
  window.addEventListener('hashchange', function () { tv = tvDe(location.hash); mostrar() })
  mostrar()
})()
