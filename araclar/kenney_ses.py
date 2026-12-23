# Kenney seslendirme paketlerinden (CC0) oyunun sözlerini hazırlar: kırpar, düzeyi eşitler, e_*.ogg yazar.
# Kullanım: python -I kenney_ses.py <kaynaklar/ses_kenney> <res/raw>
import sys, os, subprocess, tempfile, numpy as np, soundfile as sf
SRC, OUT = sys.argv[1:3]; TMP = tempfile.mkdtemp()
A = {'e_kill_1': 'war_target_destroyed', 'e_hurt_1': 'war_cover_me', 'e_hurt_2': 'war_watch_my_back', 'e_help_1': 'war_medic', 'e_help_2': 'war_call_for_backup', 'e_nade_1': 'war_fire_in_the_hole', 'e_go_1': 'war_go_go_go'}
B = {'e_multi': 'multi_kill', 'e_win': 'you_win', 'e_lose': 'you_lose', 'e_draw': "it's_a_tie", 'e_ready': 'prepare_yourself'}
C = {'e_goal': 'objective_achieved', 'e_done': 'mission_completed', 'e_fail': 'mission_failed', 'e_hurry': 'hurry_up'}
for ad, p in [(k, f'a/Male/{v}.ogg') for k, v in {**A, **C}.items()] + [(k, f'b/Audio/{v}.ogg') for k, v in B.items()]:
    x, sr = sf.read(os.path.join(SRC, p)); x = x.mean(1) if x.ndim > 1 else x; x = x / np.abs(x).max()
    on = np.flatnonzero(np.abs(x) > .015); x = x[max(0, on[0] - sr // 100):on[-1] + sr // 12]
    ses = np.abs(x) > .05; g = .30 / np.sqrt((x[ses] ** 2).mean()); g = min(g, 2.2); y = x * g
    y = np.where(np.abs(y) > .75, np.sign(y) * (.75 + .22 * np.tanh((np.abs(y) - .75) / .22)), y)
    k = sr // 200; y[:k] *= np.linspace(0, 1, k); y[-4 * k:] *= np.linspace(1, 0, 4 * k); t = os.path.join(TMP, ad + '.wav'); sf.write(t, y, sr, subtype='PCM_16')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', t, '-c:a', 'libvorbis', '-q:a', '6', os.path.join(OUT, ad + '.ogg')], check=True)
    z, _ = sf.read(os.path.join(OUT, ad + '.ogg')); print(f'{ad:10s} {sr} Hz {len(z) / sr:.2f} sn kazanc {g:.2f} rms {np.sqrt((z ** 2).mean()):.2f} tepe {np.abs(z).max():.2f}')
