# Silah ve adım seslerini CC0 kayıtlardan katmanlayarak üretir (gövde + çatırtı + dış yankı).
# Kullanım: python build_sounds.py <x_audio/audio/ogg> <steps klasörü> <res/raw> <geçici klasör>
import sys, os, subprocess, wave, numpy as np
A, ST, OUT, TMP = sys.argv[1:5]
SR = 48000
os.makedirs(TMP, exist_ok=True)
def rd(path):
    w = os.path.join(TMP, os.path.basename(path) + '.wav')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', path, '-ac', '1', '-ar', str(SR), w], check=True)
    f = wave.open(w); a = np.frombuffer(f.readframes(f.getnframes()), dtype=np.int16) / 32768.0
    a = a - a.mean()
    return a / max(1e-6, abs(a).max())
def pitch(a, k): return np.interp(np.arange(0, len(a) - 1, k), np.arange(len(a)), a)
def lp(a, fc):
    al = 1 - np.exp(-2 * np.pi * fc / SR); y = np.empty_like(a); s = 0.0
    for i, x in enumerate(a): s += al * (x - s); y[i] = s
    return y
def hp(a, fc): return a - lp(a, fc)
def trim(a, th=0.03):
    i = int(np.argmax(abs(a) > th)); return a[max(0, i - 48):]
def put(mix, a, g, at=0):
    a = a[:len(mix) - at]; mix[at:at + len(a)] += g * a
def finish(mix, drive, fade, peak=0.95):
    mix = np.tanh(mix * drive) / np.tanh(drive)
    n = int(fade * SR); env = np.ones(len(mix)); env[-n:] = np.linspace(1, 0, n) ** 2; mix *= env
    return mix / abs(mix).max() * peak
def save(name, a):
    w = os.path.join(TMP, name + '.wav'); f = wave.open(w, 'wb'); f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR)
    f.writeframes((np.clip(a, -1, 1) * 32767).astype(np.int16).tobytes()); f.close()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', w, '-c:a', 'libvorbis', '-q:a', '5', os.path.join(OUT, name + '.ogg')], check=True)
    print(name, round(len(a) / SR, 2), 's rms', round(float(np.sqrt((a[:SR // 5] ** 2).mean())), 3))
def shot(body, refl, crack, n, gb=1.0, gr=0.55, gc=0.35, low=0.35, bp=1.0, rp=1.0, drive=1.3, fade=0.3):
    mix = np.zeros(int(n * SR))
    b = pitch(trim(rd(body)), bp); put(mix, b, gb)
    put(mix, lp(b, 260) / max(1e-6, abs(lp(b, 260)).max()), low)
    if crack: put(mix, hp(trim(rd(crack)), 1500), gc)
    if refl: put(mix, pitch(rd(refl), rp), gr, int(0.012 * SR))
    return finish(mix, drive, fade)
j = lambda *p: os.path.join(A, *p)
# Tabanca
for k in (1, 2, 3):
    save(f's_pistol_{k}', shot(j('M9', f'M9-{k}.ogg'), j('M9', f'M9-ExteriorReflectionLayer01-{k}.ogg'), j('9mm', f'9mm_Ext_Close-00{k}.ogg'), 1.1, gr=0.5, low=0.4))
# Hafif makineli (seri atış: kısa kuyruk)
for k in (1, 2, 3):
    save(f's_smg_{k}', shot(j('Mp5', f'MP5-{k}.ogg'), j('Mp5', f'Mp5_Reflection_Ext_Base_0{1 + k % 2}.ogg'), j('Mp5', f'mp5_punch_02_0{k}.ogg'), 0.6, gr=0.4, gc=0.5, low=0.35, fade=0.25))
# Piyade tüfeği
for k in (1, 2, 3):
    save(f's_rifle_{k}', shot(j('HK416', f'HK416-{k}.ogg'), j('HK416', f'HK416-ExteriorReflectionLayer01-{k + 1}.ogg'), j('556', f'556_Ext_Close-00{k}.ogg'), 0.8, gr=0.5, gc=0.3, low=0.45, fade=0.3))
# Pompalı: kalın gövde (M14 kalın perdeye çekilir), patlama ve uzun yankı
for k in (1, 2):
    save(f's_shotgun_{k}', shot(j('m14', f'm14_fire_0{k + 1}.ogg'), j('HK416', f'HK416-ExteriorReflectionLayer03-{k}.ogg'), j('762', f'762_Ext_Close-00{k + 3}.ogg'), 1.3, gb=1.0, gr=0.6, gc=0.45, low=0.8, bp=0.68, rp=0.8, drive=1.5, fade=0.45))
# TK-9, MK-10, KT-21, MD-14
for k in (1, 2):
    save(f's_tk9_{k}', shot(j('Glock', f'Glock-{k}.ogg'), j('M9', f'M9-ExteriorReflectionLayer01-{k}.ogg'), j('9mm', f'9mm_Ext_Close-00{k + 1}.ogg'), 0.7, gr=0.4, gc=0.45, low=0.3, bp=1.06, fade=0.25))
    save(f's_mk10_{k}', shot(j('UMP', ['UMP-1.ogg', 'UMP-2.ogg'][k - 1]), j('Mp5', f'Mp5_Reflection_Ext_Base_0{1 + k % 2}.ogg'), j('9mm', f'9mm_Ext_Close-00{k + 2}.ogg'), 0.5, gr=0.3, gc=0.45, low=0.45, bp=1.12, fade=0.2))
    save(f's_kt21_{k}', shot(j('g36c', f'g36c_fire_0{k}.ogg'), j('HK416', f'HK416-ExteriorReflectionLayer01-{k + 1}.ogg'), j('556', f'556_Ext_Close-00{k + 1}.ogg'), 0.75, gr=0.45, gc=0.35, low=0.4, bp=0.94, fade=0.3))
    save(f's_md14_{k}', shot(j('m14', f'm14_fire_0{k + 3}.ogg'), j('HK416', f'HK416-ExteriorReflectionLayer03-{k}.ogg'), j('762', f'762_Ext_Close-00{k + 1}.ogg'), 1.1, gr=0.55, gc=0.4, low=0.6, bp=0.92, drive=1.4, fade=0.4))
    # Yeni silahlar: ZK-17, SM-12, KR-7, SP-8, Kuzgun
    save(f's_zk17_{k}', shot(j('M9', f'M9-{k + 1}.ogg'), j('Glock', f'Glock-{k}.ogg'), j('9mm', f'9mm_Ext_Close-00{k + 1}.ogg'), 0.8, gr=0.35, gc=0.6, low=0.25, bp=1.14, fade=0.3))
    save(f's_sm12_{k}', shot(j('UMP', ['UMP-2.ogg', 'UMP-1.ogg'][k - 1]), j('M9', f'M9-ExteriorReflectionLayer01-{k}.ogg'), j('Mp5', f'mp5_punch_02_0{k}.ogg'), 0.6, gr=0.35, gc=0.4, low=0.6, bp=0.88, drive=1.4, fade=0.25))
    save(f's_kr7_{k}', shot(j('HK416', f'HK416-{k + 1}.ogg'), j('HK416', f'HK416-ExteriorReflectionLayer03-{k}.ogg'), j('762', f'762_Ext_Close-00{k + 1}.ogg'), 0.8, gr=0.5, gc=0.45, low=0.6, bp=0.88, drive=1.45, fade=0.3))
    save(f's_sp8_{k}', shot(j('m14', f'm14_fire_0{k}.ogg'), j('HK416', f'HK416-ExteriorReflectionLayer01-{k + 1}.ogg'), j('762', f'762_Ext_Close-00{k}.ogg'), 1.2, gr=0.5, gc=0.6, low=0.95, bp=0.60, rp=0.75, drive=1.7, fade=0.4))
    save(f's_kuzgun_{k}', shot(j('m14', f'm14_fire_0{k + 2}.ogg'), j('HK416', f'HK416-ExteriorReflectionLayer03-{k}.ogg'), j('762', f'762_Ext_Close-00{k + 2}.ogg'), 1.8, gr=0.8, gc=0.6, low=0.9, bp=0.74, rp=0.62, drive=1.8, fade=0.8))
def gurultu(n, seed): return np.random.default_rng(seed).normal(0, 1, int(n * SR))
# Bıçak: havayı kesen hışırtı; isabette kumaş ve et sesi. Tamamı hesapla üretilir.
for k in (1, 2):
    n = .26; t = np.arange(int(n * SR)) / SR; e = np.exp(-((t - .09) / .045) ** 2); a = gurultu(n, k); a = hp(lp(a, 2600 + 500 * k), 700) * e; save(f's_bicak_{k}', a / abs(a).max() * .55)
n = .3; t = np.arange(int(n * SR)) / SR; a = lp(gurultu(n, 5), 900) * np.exp(-t * 22) * 2.2 + hp(lp(gurultu(n, 6), 4200), 1500) * np.exp(-t * 48) * .5 + np.sin(2 * np.pi * (95 * t - 90 * t * t)) * np.exp(-t * 18) * .5; save('s_bicak_et', a / abs(a).max() * .8)
# Sis bombası: kapsülün açılması ve uzun tıslama
n = 3.2; t = np.arange(int(n * SR)) / SR; a = hp(lp(gurultu(n, 7), 5200), 900) * (1 - np.exp(-t * 14)) * np.exp(-t * .9) * .55 + lp(gurultu(n, 8), 420) * np.exp(-t * 26) * 2; a[-9600:] *= np.linspace(1, 0, 9600); save('s_sis', a / abs(a).max() * .6)
# Flaş: tok patlama; ardından kulak çınlaması ayrı kayıt (yalnızca kör olana çalınır)
save('s_flas', shot(j('m14', 'm14_fire_01.ogg'), j('HK416', 'HK416-ExteriorReflectionLayer03-1.ogg'), j('762', '762_Ext_Close-002.ogg'), 1.4, gb=1.0, gr=.7, gc=.8, low=.9, bp=1.25, drive=2.2, fade=.5))
n = 3.4; t = np.arange(int(n * SR)) / SR; a = (np.sin(2 * np.pi * 3150 * t) + .35 * np.sin(2 * np.pi * 3171 * t)) * np.minimum(1, t * 30) * np.exp(-t * 1.1); a[-9600:] *= np.linspace(1, 0, 9600); save('s_cinlama', a / abs(a).max() * .3)
# Uzak sesler
def far(src, n, p=1.0):
    mix = np.zeros(int(n * SR)); put(mix, pitch(trim(rd(src), 0.02), p), 1.0); return finish(mix, 1.2, 0.3, 0.8)
save('s_pistol_far', far(j('9mm', '9mm_Ext_Far-001.ogg'), 1.5))
save('s_smg_far', far(j('9mm', '9mm_Ext_Far-002.ogg'), 1.2))
save('s_rifle_far', far(j('556', '556_Ext_Far-001.ogg'), 1.6))
save('s_shotgun_far', far(j('762', '762_Ext_Far-003.ogg'), 1.8, 0.82))
# Adımlar: taş / çakıl kaydından ayakkabı topuğu gibi tok sesler (bas korunur, cızırtı kısılır)
src = [('stone01.ogg', 1.0), ('stone01.ogg', 0.9), ('gravel.ogg', 1.0), ('mud02.ogg', 1.1), ('stone01.ogg', 1.12), ('wood01.ogg', 1.0)]
for i, (f, p) in enumerate(src):
    a = pitch(trim(rd(os.path.join(ST, f)), 0.05), p)[:int(0.28 * SR)]
    a = lp(a, 3200) * 0.8 + lp(a, 500) * 0.6
    n = int(0.06 * SR); a[-n:] *= np.linspace(1, 0, n)
    save(f's_step_{i + 1}', a / abs(a).max() * 0.8)
