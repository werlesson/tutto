"""Lista de TV de mentira para testar o Tutto+ no Android simulado: títulos, capas, artes e canais inventados.
Uso: python3 servidor.py <porta>  (os canais são os arquivos canal-*.ts desta pasta)"""
import io, json, os, re, sys, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse
from PIL import Image, ImageDraw, ImageFont
AQUI = os.path.dirname(os.path.abspath(__file__)); PORTA = int(sys.argv[1]); BASE = f'http://10.0.2.2:{PORTA}'
ART = ['farol', 'orbita', 'serra', 'linha9', 'mares', 'vento', 'feira', 'vidro']
SERIES = ['O Farol do Norte', 'Órbita Baixa', 'Serra Acima', 'Linha 9', 'Marés', 'Vento Sul', 'Noite de Feira', 'Cidade de Vidro']
FILMES = ['A Última Travessia', 'Sinal de Marte', 'Sol de Inverno', 'Estação Terminal', 'Além do Cais', 'Areia Quente', 'Barraca 12', 'Andar 40']
RESUMO = ['Três faroleiros descobrem que a luz do farol guia mais do que barcos. Cada noite, alguém responde.', 'Uma equipe fica presa em órbita quando a estação perde contato com a Terra.',
          'Dois irmãos sobem a serra para cumprir a promessa do pai.', 'O último trem da noite para em uma estação que não está no mapa.', 'Um barco volta ao porto dez anos depois, sem ninguém a bordo.',
          'Uma mensageira cruza o deserto contra o vento para entregar uma carta.', 'Uma feira aparece na cidade uma vez por ano, sempre de madrugada.', 'Em uma torre de vidro, cada andar guarda um segredo.']
def cats(ns): return [{'category_id': str(i + 1), 'category_name': n, 'parent_id': 0} for i, n in enumerate(ns)]
def fonte(t):
    for p in ('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',):
        if os.path.exists(p): return ImageFont.truetype(p, t)
    return ImageFont.load_default(t)
def capa(k, nome, w=400, h=600):
    im = Image.open(f'{AQUI}/art/{k}.jpg').convert('RGB'); s = h / im.height; im = im.resize((int(im.width * s), h)); x = (im.width - w) // 2; im = im.crop((x, 0, x + w, h))
    v = Image.new('L', (1, h)); [v.putpixel((0, y), max(0, int((y / h - .55) / .45 * 230))) for y in range(h)]; im.paste((4, 8, 7), (0, 0, w, h), v.resize((w, h)))
    d = ImageDraw.Draw(im); f = fonte(40); linhas = ['']
    for p in nome.split():
        if d.textlength(linhas[-1] + ' ' + p, f) > w - 50: linhas.append(p)
        else: linhas[-1] = (linhas[-1] + ' ' + p).strip()
    for i, l in enumerate(linhas): d.text((26, h - 34 - 48 * (len(linhas) - i)), l, font=f, fill=(244, 247, 246))
    b = io.BytesIO(); im.save(b, 'JPEG', quality=88); return b.getvalue()
def quadro(k, n):
    im = Image.open(f'{AQUI}/art/{k}.jpg').convert('RGB'); w = 760 + n * 60; h = w * 9 // 16; x = (n * 137) % (1280 - w); y = (n * 71) % (720 - h)
    b = io.BytesIO(); im.crop((x, y, x + w, y + h)).resize((640, 360)).save(b, 'JPEG', quality=85); return b.getvalue()
def series():
    return [{'num': c * 10 + i, 'name': SERIES[j] + ['', ': Origens', ': O Retorno'][c], 'series_id': c * 100 + j + 1, 'cover': f'{BASE}/capa/s{j}.jpg', 'plot': RESUMO[j], 'cast': 'Nora Valim, Tomás Reis, Ana Quil, Ian Queiroz', 'genre': 'Suspense, Drama',
             'releaseDate': f'{2026 - j % 4}-03-0{j + 1}', 'rating': str(8.6 - j * .3), 'backdrop_path': [f'{BASE}/arte/{ART[j]}.jpg'], 'category_id': str(c + 1), 'last_modified': str(1790000000 - j)} for c in range(3) for i, j in enumerate([(k * (c * 2 + 1) + c) % 8 for k in range(8)])]
def filmes():
    return [{'num': c * 10 + i, 'name': FILMES[j], 'stream_id': 1000 + c * 100 + j, 'stream_icon': f'{BASE}/capa/f{j}.jpg', 'rating': str(8.4 - j * .25), 'year': str(2026 - j % 5), 'added': str(1790000000 - j), 'category_id': str(c + 1), 'container_extension': 'mp4'} for c in range(3) for i, j in enumerate([(k * (c * 2 + 1) + c) % 8 for k in range(8)])]
CANAIS = ['Arena Mundo', 'Canal da Praia', 'Litoral Notícias', 'Serra TV', 'Cine Farol', 'Infantil Maré']
def api(q):
    a = q.get('action', [''])[0]; agora = int(time.time())
    if a == '': return {'user_info': {'username': 'demo', 'password': 'demo', 'auth': 1, 'status': 'Active', 'exp_date': str(agora + 9_000_000), 'is_trial': '0', 'active_cons': str(TELAS), 'max_connections': '3', 'allowed_output_formats': ['ts', 'm3u8']},
                        'server_info': {'url': '10.0.2.2', 'port': str(PORTA), 'https_port': '', 'server_protocol': 'http', 'timezone': 'America/Fortaleza', 'timestamp_now': agora}}
    if a == 'get_live_categories': return cats(['Abertos', 'Esportes'])
    if a == 'get_live_streams': return [{'num': 101 + i, 'name': n, 'stream_type': 'live', 'stream_id': 11 + i, 'stream_icon': '', 'epg_channel_id': f'c{i}', 'added': '1', 'category_id': '1' if i != 0 else '2', 'tv_archive': 0, 'tv_archive_duration': 0} for i, n in enumerate(CANAIS)]
    if a == 'get_vod_categories': return cats(['Lançamentos', 'Ação', 'Drama'])
    if a == 'get_vod_streams': return filmes()
    if a == 'get_vod_info':
        j = int(q['vod_id'][0]) % 100
        return {'info': {'plot': RESUMO[j], 'cast': 'Nora Valim, Tomás Reis, Ana Quil', 'director': 'Lia Porto', 'genre': 'Aventura, Drama', 'duration': '01:52:00', 'releasedate': '2026-04-02', 'rating': '8.1', 'backdrop_path': [f'{BASE}/arte/{ART[j]}.jpg'], 'movie_image': f'{BASE}/capa/f{j}.jpg'}, 'movie_data': {'stream_id': q['vod_id'][0], 'container_extension': 'mp4'}}
    if a == 'get_series_categories': return cats(['Novas', 'Suspense', 'Para maratonar'])
    if a == 'get_series': return series()
    if a == 'get_series_info':
        j = (int(q['series_id'][0]) - 1) % 100; nomes = ['O primeiro turno', 'Luz alta', 'Quem respondeu', 'Maré de março', 'A outra margem', 'Neblina']
        return {'seasons': [], 'info': series()[0] | {'name': SERIES[j], 'plot': RESUMO[j], 'backdrop_path': [f'{BASE}/arte/{ART[j]}.jpg'], 'cover': f'{BASE}/capa/s{j}.jpg'},
                'episodes': {str(t): [{'id': str(j * 1000 + t * 100 + n), 'episode_num': n, 'title': f'{SERIES[j]} - S0{t}E0{n} - {nomes[n - 1]}', 'container_extension': 'mp4', 'season': t,
                                       'info': {'plot': f'{nomes[n - 1]}: ' + RESUMO[(j + n) % 8], 'duration': f'00:{42 + n}:00', 'movie_image': f'{BASE}/quadro/{j}-{n + t}.jpg'}} for n in range(1, 7)] for t in (1, 2)}}
    return []
TELAS = 0   # canais abertos agora, como o provedor conta
def conta(n):
    global TELAS; TELAS += n; print('telas', TELAS, flush=True)
class H(BaseHTTPRequestHandler):
    protocol_version = 'HTTP/1.1'
    def log_message(self, f, *a): print('http', self.path[:110], flush=True)
    def manda(self, corpo, tipo):
        self.send_response(200); self.send_header('Content-Type', tipo); self.send_header('Content-Length', str(len(corpo))); self.end_headers()
        if self.command == 'GET': self.wfile.write(corpo)
    def do_HEAD(self): self.do_GET()
    def do_GET(self):
        u = urlparse(self.path); p = u.path
        try:
            if p == '/player_api.php': return self.manda(json.dumps(api(parse_qs(u.query)), ensure_ascii=False).encode(), 'application/json')
            if p == '/xmltv.php': return self.manda(b'<?xml version="1.0"?><tv></tv>', 'application/xml')
            m = re.match(r'/capa/([sf])(\d)\.jpg', p)
            if m: j = int(m[2]); return self.manda(capa(ART[j], (SERIES if m[1] == 's' else FILMES)[j]), 'image/jpeg')
            m = re.match(r'/quadro/(\d)-(\d+)\.jpg', p)
            if m: return self.manda(quadro(ART[int(m[1])], int(m[2])), 'image/jpeg')
            m = re.match(r'/arte/(\w+)\.jpg', p)
            if m: return self.manda(open(f'{AQUI}/art/{m[1]}.jpg', 'rb').read(), 'image/jpeg')
            m = re.match(r'/live/[^/]+/[^/]+/(\d+)', p)
            if m:
                time.sleep(1.2)   # como uma lista de verdade: o canal leva um instante para começar
                d = open(f'{AQUI}/canal-{int(m[1]) % 3}.ts', 'rb').read(); passo = 188 * 700
                self.send_response(200); self.send_header('Content-Type', 'video/mp2t'); self.send_header('Connection', 'close'); self.end_headers()
                ritmo = len(d) / 90.0; t0 = time.time(); env = 0; conta(1)
                try:
                    for i in range(0, len(d), passo):
                        self.wfile.write(d[i:i + passo]); env += passo
                        falta = env / ritmo - 4 - (time.time() - t0)
                        if falta > 0: time.sleep(falta)
                finally: conta(-1)
                return
            self.send_response(404); self.send_header('Content-Length', '0'); self.end_headers()
        except (BrokenPipeError, ConnectionResetError): pass
if __name__ == '__main__': ThreadingHTTPServer(('0.0.0.0', PORTA), H).serve_forever()
