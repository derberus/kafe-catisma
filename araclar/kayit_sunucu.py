# Ses kayıt sayfası: SESLENDIRME.md'deki sözleri tek tek gösterir, mikrofondan kaydedip kayitlar/<kişi>/<söz>.wav olarak saklar.
# Yalnızca bu bilgisayardan açılır (127.0.0.1). Kullanım: python kayit_sunucu.py   sonra tarayıcıda http://localhost:8765
import http.server, json, os, re, urllib.parse
KOK = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'); OUT = os.path.join(KOK, 'kayitlar'); PORT = 8765
SOZ = [dict(n=int(n), s=s, h=h, k=k) for n, s, h, k in re.findall(r'^(\d+)\. (.+?) \*\((.+?)\)\* `(v_\w+)`', open(os.path.join(KOK, 'SESLENDIRME.md'), encoding='utf8').read(), re.M)]
IZIN = {f'localhost:{PORT}', f'127.0.0.1:{PORT}'}
def kisi(q):
    k = re.sub(r'[^\w-]', '', q.get('kisi', [''])[0])[:24]
    return k or None
class H(http.server.BaseHTTPRequestHandler):
    def yolla(self, kod, tur, veri):
        self.send_response(kod); self.send_header('Content-Type', tur); self.send_header('Content-Length', str(len(veri))); self.send_header('Cache-Control', 'no-store'); self.end_headers(); self.wfile.write(veri)
    def yol(self):
        u = urllib.parse.urlparse(self.path); q = urllib.parse.parse_qs(u.query); k = kisi(q); s = q.get('soz', [''])[0]
        return u.path, k, s if any(z['k'] == s for z in SOZ) else None
    def do_GET(self):
        if self.headers.get('Host') not in IZIN: return self.yolla(403, 'text/plain', b'')
        p, k, s = self.yol()
        if p == '/': return self.yolla(200, 'text/html; charset=utf-8', SAYFA.replace('__SOZ__', json.dumps(SOZ, ensure_ascii=False)).encode())
        if p == '/var' and k:
            d = os.path.join(OUT, k); return self.yolla(200, 'application/json', json.dumps([f[:-4] for f in os.listdir(d)] if os.path.isdir(d) else []).encode())
        f = os.path.join(OUT, k, s + '.wav') if k and s else ''
        if p == '/ses' and os.path.isfile(f): return self.yolla(200, 'audio/wav', open(f, 'rb').read())
        self.yolla(404, 'text/plain', b'')
    def do_POST(self):
        if self.headers.get('Host') not in IZIN or self.headers.get('Origin', '').removeprefix('http://') not in IZIN: return self.yolla(403, 'text/plain', b'')
        p, k, s = self.yol(); n = int(self.headers.get('Content-Length', 0))
        if p != '/kaydet' or not k or not s or not 44 < n < 8_000_000: return self.yolla(400, 'text/plain', b'')
        v = self.rfile.read(n)
        if v[:4] != b'RIFF': return self.yolla(400, 'text/plain', b'')
        os.makedirs(os.path.join(OUT, k), exist_ok=True); open(os.path.join(OUT, k, s + '.wav'), 'wb').write(v); self.yolla(200, 'text/plain', b'ok')
    def log_message(self, *a): pass
SAYFA = r'''<!DOCTYPE html><html lang="tr"><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>Ses kaydı</title><style>
body{margin:0;background:#14181f;color:#eef1f5;font:18px system-ui,sans-serif}main{max-width:760px;margin:auto;padding:28px 20px}
h1{font-size:22px;color:#ff9a2e;margin:0 0 18px}input{font:inherit;padding:12px;border-radius:8px;border:1px solid #556;background:#0d1015;color:#fff;width:240px}
button{font:inherit;font-weight:600;padding:13px 20px;border:0;border-radius:8px;background:#38414f;color:#fff;cursor:pointer}button:disabled{opacity:.4;cursor:default}button:focus-visible,input:focus-visible{outline:3px solid #7cc0ff}
#soz{font-size:44px;font-weight:700;line-height:1.15;margin:10px 0 6px}#his{color:#ffc46a;font-size:21px}#no{color:#9aa6b5}
.kart{background:#1e2530;border-radius:14px;padding:26px;margin:18px 0}.sira{display:flex;gap:10px;flex-wrap:wrap;margin-top:22px}
#kay{background:#d9362b;min-width:210px}#kay.on{background:#fff;color:#c11}
#cub{height:14px;background:#0d1015;border-radius:7px;overflow:hidden;margin-top:20px}#sev{height:100%;width:0;background:#46c46a}
#not{min-height:52px;margin-top:12px;color:#c9d2dd}#not.k{color:#ff9d90}#not.i{color:#7fe29b}#liste{display:flex;flex-wrap:wrap;gap:6px}#liste button{padding:8px 0;width:44px;font-size:16px}#liste .v{background:#2c7a45}#liste .s{outline:3px solid #ff9a2e}</style>
<main><h1>GUNS OF NEXUS ses kaydı</h1><div id="gir"><p>Kim okuyor? Her kişi için ayrı ad yaz (örnek: asker1, spiker).</p><div class="sira"><input id="ad" maxlength="24" aria-label="Okuyan kişinin adı" placeholder="asker1"><button id="basla">Mikrofonu aç</button></div><p id="hata" style="color:#ff9d90"></p></div>
<div id="is" hidden><div class="kart"><div id="no"></div><div id="soz"></div><div id="his"></div><div id="cub"><div id="sev"></div></div><div id="not" role="status"></div>
<div class="sira"><button id="kay">● Kaydet</button><button id="din">▶ Dinle</button><button id="geri">‹ Önceki</button><button id="ileri">Sonraki ›</button></div></div><div id="liste"></div><p id="ozet"></p><button id="degis">Başka kişi okuyacak</button></div></main><script>
const S=__SOZ__,$=i=>document.getElementById(i);let ad,i=0,var_=new Set(),ctx,on=false,buf=[],tepe=0,ses=new Audio(),mesgul=false
const url=(p)=>`/${p}?kisi=${encodeURIComponent(ad)}&soz=${S[i].k}`
function not(m,c){$('not').textContent=m;$('not').className=c||''}
function ciz(){const z=S[i];$('no').textContent=`${z.n} / ${S.length}  •  ${z.n<12?'asker sesi':'spiker sesi'}  •  ${ad}`;$('soz').textContent=z.s;$('his').textContent=z.h
$('din').disabled=on||!var_.has(z.k);$('geri').disabled=on||i==0;$('ileri').disabled=on||i==S.length-1;$('kay').textContent=on?'■ Bitir':var_.has(z.k)?'● Yeniden kaydet':'● Kaydet';$('kay').className=on?'on':''
$('liste').replaceChildren(...S.map((q,n)=>{const b=document.createElement('button');b.textContent=q.n;b.title=q.s;b.className=(var_.has(q.k)?'v ':'')+(n==i?'s':'');b.disabled=on;b.onclick=()=>git(n);return b}))
const n=[...var_].length;$('ozet').textContent=n==S.length?'Hepsi tamam! Sohbete "sesler hazır" yaz.':`${n} söz kaydedildi. Hepsini tek kişi okumak zorunda değil.`}
function git(n){ses.pause();i=n;not('Kaydet düğmesine ya da boşluk tuşuna bas, sözü söyle, tekrar bas.');ciz()}
$('basla').onclick=async()=>{ad=$('ad').value.trim().replace(/[^\p{L}\p{N}_-]/gu,'');if(!ad){$('hata').textContent='Önce bir ad yaz.';return}
try{if(!ctx){const st=await navigator.mediaDevices.getUserMedia({audio:{echoCancellation:false,noiseSuppression:false,autoGainControl:false,channelCount:1}});ctx=new AudioContext();const n=ctx.createScriptProcessor(2048,1,1),g=ctx.createGain();g.gain.value=0;ctx.createMediaStreamSource(st).connect(n);n.connect(g);g.connect(ctx.destination);window.tut=[st,n]
n.onaudioprocess=e=>{const x=e.inputBuffer.getChannelData(0);let m=0;for(const v of x)m=Math.max(m,Math.abs(v));$('sev').style.width=Math.min(100,m*100)+'%';$('sev').style.background=m>.97?'#e0483c':'#46c46a';if(on){buf.push(x.slice());tepe=Math.max(tepe,m);if(buf.length*2048/ctx.sampleRate>15)bitir()}}}
await ctx.resume();var_=new Set(await(await fetch('/var?kisi='+encodeURIComponent(ad))).json());$('gir').hidden=true;$('is').hidden=false;const k=S.findIndex(z=>!var_.has(z.k));git(k<0?0:k)}
catch(e){$('hata').textContent=e.name=='NotAllowedError'?'Mikrofona izin verilmedi. Adres çubuğundaki kilit simgesinden izin ver, sonra tekrar dene.':'Mikrofon açılamadı: '+e.message}}
function wav(){const n=buf.reduce((a,b)=>a+b.length,0),d=new DataView(new ArrayBuffer(44+n*2)),w=(o,s)=>[...s].forEach((c,k)=>d.setUint8(o+k,c.charCodeAt(0))),r=ctx.sampleRate;w(0,'RIFF');d.setUint32(4,36+n*2,true);w(8,'WAVEfmt ');d.setUint32(16,16,true);d.setUint16(20,1,true);d.setUint16(22,1,true);d.setUint32(24,r,true);d.setUint32(28,r*2,true);d.setUint16(32,2,true);d.setUint16(34,16,true);w(36,'data');d.setUint32(40,n*2,true);let o=44;for(const b of buf)for(const v of b){d.setInt16(o,Math.max(-1,Math.min(1,v))*32767,true);o+=2}return d.buffer}
async function bitir(){if(!on||mesgul)return;mesgul=true;await new Promise(r=>setTimeout(r,150));on=false
if(tepe<.02)not('Ses gelmedi ya da çok kısık. Mikrofona yaklaşıp yeniden dene.','k')
else try{const r=await fetch(url('kaydet'),{method:'POST',body:wav()});if(!r.ok)throw 0;var_.add(S[i].k);if(tepe>.985)not('Kaydedildi ama ses patladı. Biraz uzaklaşıp yeniden kaydet.','k');else if(tepe<.12)not('Kaydedildi ama kısık. Yaklaşıp daha yüksek sesle söylersen daha iyi olur.','k');else not('Kaydedildi, sesi iyi. Dinle ya da sonrakine geç.','i')}catch(e){not('Kaydedilemedi. Kayıt programı kapanmış olabilir, sohbete yaz.','k')}
mesgul=false;ciz()}
$('kay').onclick=()=>{$('kay').blur();if(on)return bitir();if(mesgul)return;ses.pause();buf=[];tepe=0;on=true;not('Kaydediliyor… söyle ve tekrar bas.');ciz()}
$('din').onclick=()=>{ses.src=url('ses')+'&t='+Date.now();ses.play()};$('geri').onclick=()=>git(i-1);$('ileri').onclick=()=>git(i+1)
$('degis').onclick=()=>{if(on)return;$('is').hidden=true;$('gir').hidden=false;$('ad').value='';$('ad').focus()}
$('ad').onkeydown=e=>{if(e.key=='Enter')$('basla').click()}
addEventListener('keydown',e=>{if($('is').hidden||e.repeat)return;if(e.code=='Space'){e.preventDefault();$('kay').click()}else if(e.key=='ArrowRight'&&!$('ileri').disabled)git(i+1);else if(e.key=='ArrowLeft'&&!$('geri').disabled)git(i-1)})
</script></html>'''
if __name__ == '__main__':
    print(len(SOZ), 'soz', f'http://localhost:{PORT}', flush=True)
    http.server.ThreadingHTTPServer(('127.0.0.1', PORT), H).serve_forever()
