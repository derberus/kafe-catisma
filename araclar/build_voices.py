# make_voices.ps1 çıktısını işler: sessizlik kırpılır, takım konuşmaları telsiz gibi süzülür, ses düzeyi eşitlenir.
# Kullanım: python build_voices.py <wav klasörü> <res/raw>
import sys, os, glob, subprocess, wave, numpy as np
SRC, OUT = sys.argv[1:3]
SR = 32000
for p in sorted(glob.glob(os.path.join(SRC, 'v_*.wav'))):
    if p.endswith('_t.wav'): continue
    n = os.path.basename(p)[:-4]; radio = not (n.startswith('v_win') or n == 'v_draw'); t = os.path.join(SRC, n + '_t.wav')
    f = 'silenceremove=start_periods=1:start_threshold=-42dB,areverse,silenceremove=start_periods=1:start_threshold=-42dB,areverse'
    if radio: f += ',highpass=f=380,lowpass=f=3600'
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', p, '-af', f, '-ac', '1', '-ar', str(SR), t], check=True)
    w = wave.open(t); a = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16) / 32768.0; w.close()
    a = a / np.abs(a).max()
    a = np.tanh(a * (3.0 if radio else 1.8)); a *= 0.92 / np.abs(a).max()
    a = np.concatenate([a, np.zeros(int(.05 * SR))])
    w = wave.open(t, 'wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((a * 32767).astype(np.int16).tobytes()); w.close()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', t, '-c:a', 'libvorbis', '-q:a', '4', os.path.join(OUT, n + '.ogg')], check=True)
    print(n, round(len(a) / SR, 2), 's rms', round(float(np.sqrt((a ** 2).mean())), 3))
