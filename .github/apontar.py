"""O celular de mentira: HTTPS com o certificado da TV, WebSocket e as mesmas mensagens da página /p."""
import base64, io, os, socket, ssl, subprocess, sys, time
from PIL import Image, ImageChops, ImageStat

IP, K = sys.argv[1:3]; AT = f"{IP}:8776"
ctx = ssl.create_default_context(); ctx.check_hostname = False; ctx.verify_mode = ssl.CERT_NONE   # como quem avança pelo aviso


def liga(tls=True):
    """Até o endereço da TV por dentro do aparelho simulado: o simulador não repassa portas para o Wi-Fi dele."""
    aqui, la = socket.socketpair()
    subprocess.Popen(["adb", "shell", "-T", f"nc {IP} {8776 if tls else 8766}"], stdin=la, stdout=la); la.close()
    aqui.settimeout(20)
    return ctx.wrap_socket(aqui, server_hostname=IP) if tls else aqui


def pega(caminho, tls=True):
    with liga(tls) as s:
        s.sendall(f"GET {caminho} HTTP/1.1\r\nHost: {AT}\r\n\r\n".encode())
        r = b""
        while b := s.recv(65536): r += b
    return r.decode(errors="replace")


def foto(nome):
    im = Image.open(io.BytesIO(subprocess.check_output(["adb", "exec-out", "screencap", "-p"]))).convert("RGB")
    p = im.copy(); p.thumbnail((960, 960)); o = io.BytesIO(); p.save(o, "JPEG", quality=70)
    t = base64.b64encode(o.getvalue()).decode()
    for i in range(0, len(t), 3000): print(f"FOTO|apontar-{nome}.jpg|{i // 3000}|{t[i:i + 3000]}")
    return im


def rotas():
    return subprocess.run("adb logcat -d -s TuttoTela", shell=True, capture_output=True, text=True).stdout.count("TuttoTela:")


falhas = []
def confere(nome, ok):
    print(f"RESULTADO|{nome}|{'ok' if ok else 'FALHOU'}"); ok or falhas.append(nome)


confere("controle comum", "Apontar" in pega(f"/r?k={K}", tls=False))
confere("ícone para a tela inicial", "image/png" in pega(f"/icone.png?k={K}") and "Controle Tutto+" in pega(f"/app.webmanifest?k={K}&p=1") and pega("/icone.png").startswith("HTTP/1.1 401"))
confere("página sem chave recusada", pega("/p").startswith("HTTP/1.1 401"))
confere("página abre", "deviceorientation" in pega(f"/p?k={K}"))
s = liga()
s.sendall((f"GET /ws?k={K} HTTP/1.1\r\nHost: {AT}\r\nOrigin: https://{AT}\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
           f"Sec-WebSocket-Key: {base64.b64encode(os.urandom(16)).decode()}\r\nSec-WebSocket-Version: 13\r\n\r\n").encode())
confere("conexão contínua", s.recv(4096).startswith(b"HTTP/1.1 101"))


def manda(t):
    m = os.urandom(4); b = t.encode()
    s.sendall(bytes([0x81, 0x80 | len(b)]) + m + bytes(c ^ m[i % 4] for i, c in enumerate(b)))


def pausa(seg):
    """Como a página: um sinal a cada 2 s, senão a TV encerra a conexão."""
    fim = time.time() + seg
    while time.time() < fim: manda("p"); time.sleep(min(1.5, max(0, fim - time.time())))


def vai(x, y, passos=30):
    """Do centro até (x, y), em frações da tela, a 60 mensagens por segundo."""
    manda("c")
    for _ in range(passos): manda(f"m {(x - .5) / passos:.5f} {(y - .5) * 9 / 16 / passos:.5f}"); time.sleep(1 / 60)
    time.sleep(.4)


def cursor(im, x, y):
    """A seta é clara, logo abaixo e à direita da ponta."""
    px, py = int(x * im.width), int(y * im.height)
    return any(min(im.getpixel((px + i, py + i))) > 225 for i in range(8, 26))


def mudou(a, b, caixa):
    """Quanto a imagem mudou dentro da caixa (frações da tela), de 0 a 255."""
    c = tuple(int(v * (a.width if i % 2 == 0 else a.height)) for i, v in enumerate(caixa))
    return ImageStat.Stat(ImageChops.difference(a.crop(c).convert("L"), b.crop(c).convert("L"))).mean[0]


FILEIRAS = (.1, .55, .95, .95)
foto("0-inicio")
# Seleção ainda no banner: rolar com o cursor não pode voltar sozinho ao topo.
vai(.5, .7); a = foto("0a-topo")
for _ in range(40): manda("s 0 -0.03"); time.sleep(1 / 60)
pausa(4); vai(.5, .7); b = foto("0b-desceu"); confere("rolou e ficou", mudou(a, b, FILEIRAS) > 8)
manda("k down"); pausa(2); c = foto("0c-seta"); confere("a seta seguiu dali", mudou(b, c, (.1, 0, .95, .3)) < 8)
for _ in range(40): manda("s 0 0.03"); time.sleep(1 / 60)
pausa(1.5)
vai(.7, .62); im = foto("1-cursor"); confere("cursor na posição", cursor(im, .7, .62))
n = rotas(); manda("t"); pausa(5); foto("2-clique"); confere("clique abriu uma tela", rotas() > n)
n = rotas(); manda("k back"); pausa(4); confere("voltar", rotas() > n)
vai(.5, .5)   # a volta deixa o Início no fim: primeiro sobe
for _ in range(40): manda("s 0 0.03"); time.sleep(1 / 60)
pausa(1.5); vai(.5, .7); a = foto("3-antes")
manda("h"); manda("m 0 0.3"); pausa(1.2); foto("4-borda-andando"); pausa(1.5); manda("u"); pausa(1)
b = foto("5-borda-depois"); confere("borda de baixo rolou", mudou(a, b, FILEIRAS) > 8)
vai(.5, .5)
for _ in range(40): manda("s 0 0.03"); time.sleep(1 / 60)
pausa(1.5); c = foto("6-dois-dedos"); confere("dois dedos rolaram de volta", mudou(b, c, FILEIRAS) > 8)
vai(.5, .6); a = foto("7-antes-lado"); manda("h"); manda("m 0.5 0"); pausa(2); manda("u"); pausa(1)
b = foto("8-lado"); confere("borda direita andou a fileira", mudou(a, b, FILEIRAS) > 8)
vai(.02, .3); manda("t"); pausa(5)
vai(.42, .21); manda("t"); pausa(8); foto("9-canal")
vai(.42, .21); manda("t"); pausa(12); a = foto("a-video")
vai(.5, .4); manda("t"); pausa(1); b = foto("b-video-clique")
pausa(6); foto("c-video-depois")
sys.exit(1 if falhas else 0)
