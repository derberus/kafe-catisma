# Kartal'ın kurma kolu sesleri: gerçek mekanizma kayıtlarından (CC0) iki ses: aç (kaldır + çek) ve kapat (it + kilitle).
# Kullanım: python -P build_bolt.py <x_audio/audio/ogg> <res/raw>
# Zamanlar handpose.py bolt_turn / bolt_back ile aynı: aç .42'de, kapat .79'da çalınır.
import sys, subprocess, numpy as np
A, OUT = sys.argv[1:3]; SR = 44100
def rd(n, k=1.):
    a = np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{A}/{n}.ogg', '-ac', '1', '-ar', str(SR), '-f', 's16le', '-'], check=True, capture_output=True).stdout, '<i2') / 32768.; a = a / abs(a).max(); return np.interp(np.arange(0, len(a) - 1, k), np.arange(len(a)), a)
def cut(a, t0, t1, f=.012): a = a[int(t0 * SR):int(t1 * SR)].copy(); n = min(len(a) // 2, int(f * SR)); a[:n] *= np.linspace(0, 1, n); a[-n:] *= np.linspace(1, 0, n); return a
def mix(T, L):
    m = np.zeros(int(T * SR))
    for t, a, g in L: i = int(t * SR); a = a[:len(m) - i]; m[i:i + len(a)] += a * g
    w = np.fft.rfft(m); fr = np.fft.rfftfreq(len(m), 1 / SR); w *= 1 + .7 * np.exp(-((fr - 420) / 300) ** 2); w[fr < 70] = 0; m = np.fft.irfft(w, len(m))   # gövdeli, tok metal
    e = np.zeros(int(.05 * SR)); m = m + .16 * np.concatenate([np.zeros(int(.021 * SR)), m])[:len(m)] + .09 * np.concatenate([np.zeros(int(.037 * SR)), m])[:len(m)]; m = np.tanh(1.5 * m / abs(m).max()); n = int(.05 * SR); m[-n:] *= np.linspace(1, 0, n); return m / abs(m).max() * .92
m14 = rd('m14/m14_charge_hdl_01', .92); s2 = rd('m14/m14_charge_hdl_02', .95)
ac = mix(.46, [(.0, rd('fal/fal_foley_mech_02', .82), .75), (.07, rd('fal/fal_foley_mech_05', .9), .40), (.12, cut(m14, .09, .26), .85), (.235, rd('fal/fal_foley_boltforward_01', .80), .80)])
kap = mix(.50, [(.0, cut(s2, .05, .16), .70), (.085, rd('fal/fal_foley_boltforward_02', .88), 1.), (.17, rd('fal/fal_foley_mech_05', .8), .60), (.225, rd('fal/fal_foley_mech_01', .86), .75)])
for n, a in (('bolt_open', ac), ('bolt_close', kap)):
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '6', f'{OUT}/s_{n}.ogg'], input=(a * 32767).astype('<i2').tobytes(), check=True); k = 882; print(n, round(len(a) / SR, 2), ''.join(str(min(9, int(abs(a[i:i + k]).max() * 10))) for i in range(0, len(a), k)))
