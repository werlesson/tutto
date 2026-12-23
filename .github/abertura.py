"""Abertura do Tutto+: uma só linha do tempo gera o desenho animado do Android (AVD) e a prévia em vídeo."""
import math,os,subprocess,sys
W,H=960,576; K1=.75
BG,FG,AC='#0A0E0D','#F4F7F6','#12CE8C'; AP1,AP2='#17241F','#1D2825'   # apagado: barras, play
S=lambda x,y:(480+(x-256)*K1, 288+(y-256)*K1)      # ícone (grade 512), no mesmo lugar e tamanho da tela de abertura do sistema
KW=1.16
P=lambda x,y:(480+(x-330)*KW, 288+(y-116)*KW)      # nome (grade 660 x 220)
R56,R42,R26=56*KW,42*KW,26*KW
def f(v): return ('%.2f'%v).rstrip('0').rstrip('.')
def poly(ps,fechar=True): return 'M'+'L'.join(f(x)+','+f(y) for x,y in ps)+('Z' if fechar else '')
def ret(m,x0,y0,x1,y1): return poly([m(x0,y0),m(x1,y0),m(x1,y1),m(x0,y1)])
# curvas
def bez(a,b,c,d):
    def g(t):
        lo,hi=0,1
        for _ in range(40):
            u=(lo+hi)/2; x=3*(1-u)**2*u*a+3*(1-u)*u*u*c+u**3
            if x<t: lo=u
            else: hi=u
        return 3*(1-u)**2*u*b+3*(1-u)*u*u*d+u**3
    return g
CUR={'sai':(bez(0,0,.2,1),'@android:interpolator/linear_out_slow_in'),'vai':(bez(.4,0,.2,1),'@android:interpolator/fast_out_slow_in'),
     'mola':(lambda t:(t-1)*(t-1)*(3*(t-1)+2)+1,'@android:interpolator/overshoot'),'reto':(lambda t:t,'@android:interpolator/linear')}
X=[]  # peças: nome, tipo, atributos fixos, animações [(prop,ini,dur,de,para,curva)]
def peca(n,attrs,an=(),grupo=None): X.append((n,attrs,list(an),grupo))
# 1. símbolo apagado: é a imagem parada que o sistema mostra antes
peca('ap1',dict(fill=AP1,d=ret(S,78,248,142,388)),[('fillAlpha',360,160,1,0,'reto')])
peca('ap2',dict(fill=AP1,d=ret(S,174,124,238,388)),[('fillAlpha',460,160,1,0,'reto')])
peca('ap3',dict(fill=AP2,d=poly([S(270,124),S(434,256),S(270,388)])),[('fillAlpha',560,160,1,0,'reto')])
# 2. o círculo do « o » nasce atrás do play
cx,cy=P(494,144)
peca('disco',dict(fill=FG,d=f'M{f(cx-R56)},{f(cy)}a{f(R56)},{f(R56)} 0 1,0 {f(2*R56)},0a{f(R56)},{f(R56)} 0 1,0 {f(-2*R56)},0Z',alpha=0),[('fillAlpha',1000,60,0,1,'reto')],('gd',cx,cy,[('scaleX',1000,260,.4,1,'sai'),('scaleY',1000,260,.4,1,'sai')]))
# 3. barras: sobem acesas e viram as hastes dos dois « t »
T1,T2=720,380
b1a,b1b,b1c=ret(S,78,388,142,388),ret(S,78,248,142,388),ret(P,272,62,300,161)
b2a,b2b,b2c=ret(S,174,388,238,388),ret(S,174,124,238,388),ret(P,358,20,386,161)
peca('b1',dict(fill=AC,d=b1a),[('pathData',60,360,b1a,b1b,'sai'),('pathData',T1,T2,b1b,b1c,'vai')])
peca('b2',dict(fill=AC,d=b2a),[('pathData',160,400,b2a,b2b,'sai'),('pathData',T1+40,T2,b2b,b2c,'vai')])
# 4. play: abre da esquerda e vai para dentro do « o »
q0=poly([S(270,124),S(270,256),S(270,388)]); q1=poly([S(270,124),S(434,256),S(270,388)]); q2=poly([P(476,112),P(530,144),P(476,176)])
peca('play',dict(fill=FG,d=q0),[('pathData',300,360,q0,q1,'sai'),('pathData',T1+60,T2,q1,q2,'vai'),('fillColor',1040,110,FG,BG,'reto')])
# 5. traços do nome, desenhados
def traco(n,pts,cor,ini,dur):  # pts: comandos já no lugar
    peca(n,dict(stroke=cor,d=pts,trim=0,larg=round(28*KW,2)),[('trimPathEnd',ini,dur,0,1,'vai'),('strokeAlpha',ini,1,0,1,'reto')])
def m(x,y): a,b=P(x,y); return f'{f(a)},{f(b)}'
v=lambda y:f(P(0,y)[1]); h=lambda x:f(P(x,0)[0])
traco('u',f'M{m(130,90)}V{v(144)}a{f(R42)},{f(R42)} 0 0,0 {f(2*R42)},0V{v(90)}',FG,880,360)
traco('t',f'M{m(50,62)}V{v(160)}a{f(R26)},{f(R26)} 0 0,0 {f(R26)},{f(R26)}H{h(92)}',FG,820,340)
traco('tc',f'M{m(22,104)}H{h(92)}',FG,960,220)
traco('p1',f'M{m(286,160)}a{f(R26)},{f(R26)} 0 0,0 {f(R26)},{f(R26)}H{h(328)}',AC,1060,180)
traco('p2',f'M{m(372,160)}a{f(R26)},{f(R26)} 0 0,0 {f(R26)},{f(R26)}H{h(414)}',AC,1100,180)
traco('cr',f'M{m(258,104)}H{h(414)}',AC,1000,280)
mx,my=P(606,104)
peca('mais',dict(fill=AC,d=ret(P,574,90,638,118)+ret(P,592,72,620,136),alpha=0),[('fillAlpha',1160,60,0,1,'reto')],('gm',mx,my,[('scaleX',1160,320,0,1,'mola'),('scaleY',1160,320,0,1,'mola')]))
FIM=1480; SOME=1500; DURA_SOME=260; TOTAL=SOME+DURA_SOME
# ---------- valor no tempo
def nums(d):
    import re; return re.findall(r'-?\d+\.?\d*|[A-Za-z]',d.replace(',',' '))
def mist(a,b,t):
    A,B=nums(a),nums(b); return ' '.join(x if x.isalpha() else f(float(x)+(float(y)-float(x))*t) for x,y in zip(A,B))
def cor(a,b,t): p=lambda c:[int(c[i:i+2],16) for i in(1,3,5)]; return '#%02X%02X%02X'%tuple(round(x+(y-x)*t) for x,y in zip(p(a),p(b)))
def val(an,prop,base,t):
    r=base
    for (p,i,d,a,b,c) in an:
        if p!=prop: continue
        if t<i: continue
        u=min(1,(t-i)/d); e=CUR[c][0](u)
        r=mist(a,b,e) if prop=='pathData' else cor(a,b,min(1,max(0,e))) if prop=='fillColor' else a+(b-a)*e
    return r
def comp(d):  # comprimento de um traço simples
    import re; tk=re.findall(r'([MVHa])([^MVHa]*)',d); x=y=0; L=0
    for c,a in tk:
        n=[float(z) for z in re.findall(r'-?\d+\.?\d*',a)]
        if c=='M': x,y=n
        elif c=='V': L+=abs(n[0]-y); y=n[0]
        elif c=='H': L+=abs(n[0]-x); x=n[0]
        elif c=='a': r=n[0]; dx,dy=n[-2:]; L+=math.pi*r*(1 if abs(dx)>=2*r-.1 else .5); x+=dx; y+=dy
    return L
def quadro(t):
    o=[]
    for n,a,an,g in X:
        d=val(an,'pathData',a['d'],t); s=''
        if 'fill' in a:
            c=val(an,'fillColor',a['fill'],t); al=val(an,'fillAlpha',a.get('alpha',1),t); s=f'<path d="{d}" fill="{c}" fill-opacity="{max(0,min(1,al)):.3f}"/>'
        else:
            e=val(an,'trimPathEnd',0,t); 
            if e>0: L=comp(a['d']); s=f'<path d="{d}" fill="none" stroke="{a["stroke"]}" stroke-width="{a["larg"]}" stroke-dasharray="{L*e:.2f} {L*2:.2f}"/>'
        if g and s: k=val(g[3],'scaleX',g[3][0][3],t); s=f'<g transform="translate({g[1]} {g[2]}) scale({k:.4f}) translate({-g[1]} {-g[2]})">{s}</g>'
        o.append(s)
    return ''.join(o)
def brilho(t): return .0 if t<200 else min(1,(t-200)/700)
def some(t): return 0 if t<SOME else min(1,(t-SOME)/DURA_SOME)
def svg(t,fundo=None):
    b=brilho(t); s=some(t); z=1+.05*s
    r=f'<image href="{fundo}" width="1920" height="1080"/>' if fundo and s>0 else ''
    return f'''<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="1920" height="1080" viewBox="0 0 1920 1080"><defs><radialGradient id="g"><stop offset="0" stop-color="{AC}" stop-opacity=".15"/><stop offset=".25" stop-color="{AC}" stop-opacity=".105"/><stop offset=".5" stop-color="{AC}" stop-opacity=".045"/><stop offset=".75" stop-color="{AC}" stop-opacity=".012"/><stop offset="1" stop-color="{AC}" stop-opacity="0"/></radialGradient></defs>{r.replace('href','xlink:href')}<g opacity="{1-s:.3f}"><rect width="1920" height="1080" fill="{BG}"/><ellipse cx="960" cy="540" rx="820" ry="560" fill="url(#g)" opacity="{b:.3f}"/><g transform="translate(960 540) scale({z:.4f}) translate(-480 -288)">{quadro(t)}</g></g></svg>'''
# ---------- Android
def avd():
    def anim(p,i,d,a,b,c):
        tp={'pathData':'pathType','fillColor':'colorType'}.get(p,'floatType'); g=(lambda v:v if isinstance(v,str) else f(float(v)))
        return f'<objectAnimator android:propertyName="{p}" android:startOffset="{i}" android:duration="{max(d,1)}" android:valueFrom="{g(a)}" android:valueTo="{g(b)}" android:valueType="{tp}" android:interpolator="{CUR[c][1]}"/>'
    corpo=[]; alvos=[]
    for n,a,an,g in X:
        if 'fill' in a: q=f'<path android:name="{n}" android:pathData="{a["d"]}" android:fillColor="{a["fill"]}"'+(f' android:fillAlpha="{a["alpha"]}"' if 'alpha' in a else '')+'/>'
        else: q=f'<path android:name="{n}" android:pathData="{a["d"]}" android:strokeColor="{a["stroke"]}" android:strokeWidth="{a["larg"]}" android:strokeAlpha="0" android:trimPathEnd="0"/>'
        if g: k=f(g[3][0][3]); q=f'<group android:name="{g[0]}" android:pivotX="{f(g[1])}" android:pivotY="{f(g[2])}" android:scaleX="{k}" android:scaleY="{k}">{q}</group>'; alvos.append((g[0],g[3]))
        corpo.append('                '+q); 
        if an: alvos.append((n,an))
    al='\n'.join(f'    <target android:name="{n}"><aapt:attr name="android:animation"><set android:ordering="together">\n'+'\n'.join('        '+anim(*x) for x in an)+'\n    </set></aapt:attr></target>' for n,an in alvos)
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Abertura do Tutto+ (gerado por .github/abertura.py; não editar à mão). As barras do símbolo viram os dois « t » e o play entra no « o ».
     Desenho animado do sistema: roda na linha de desenho da TV, então não engasga enquanto o app carrega por trás. -->
<animated-vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt">
    <aapt:attr name="android:drawable">
        <vector android:width="{W//2}dp" android:height="{H//2}dp" android:viewportWidth="{W}" android:viewportHeight="{H}">
'''+'\n'.join(corpo)+f'''
        </vector>
    </aapt:attr>
{al}
</animated-vector>
'''
if __name__=='__main__':
    if sys.argv[1]=='avd': open(sys.argv[2],'w').write(avd())
    else:
        ts=[int(x) for x in sys.argv[3].split(',')]
        for i,t in enumerate(ts): open(f'/tmp/abertura/q{i:03d}.svg','w').write(svg(t))
