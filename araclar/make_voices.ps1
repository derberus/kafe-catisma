# Telsiz konuşmalarını Windows'un Türkçe sesiyle (Microsoft Tolga) WAV olarak kaydeder.
# Sonra araclar/build_voices.py bunları işleyip res/raw'a koyar.
# Kullanım: powershell -File araclar\make_voices.ps1 <çıktı klasörü>
param([string]$OutDir)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$null = [Windows.Media.SpeechSynthesis.SpeechSynthesizer, Windows.Media.SpeechSynthesis, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType = WindowsRuntime]
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
        $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Wait-Op($op, [Type]$t) { $task = $asTask.MakeGenericMethod($t).Invoke($null, @($op)); $task.Wait(); $task.Result }

$s = New-Object Windows.Media.SpeechSynthesis.SpeechSynthesizer
$s.Voice = [Windows.Media.SpeechSynthesis.SpeechSynthesizer]::AllVoices | Where-Object { $_.Language -like 'tr*' } | Select-Object -First 1

# Kısa, tek nefeslik ve seçilmesi kolay sözler
$lines = [ordered]@{
    v_kill_1 = 'Düşmanı vurdum!'
    v_kill_2 = 'Bir düşman öldü!'
    v_kill_3 = 'Onu indirdim!'
    v_kill_4 = 'Tamamdır, vurdum!'
    v_hurt_1 = 'Vuruldum!'
    v_hurt_2 = 'Ateş altındayım!'
    v_hurt_3 = 'Yaralandım!'
    v_help_1 = 'Yardım edin!'
    v_help_2 = 'Yardım lazım!'
    v_nade_1 = 'Bomba atıyorum!'
    v_nade_2 = 'Dikkat, bomba!'
    v_win_red = 'Kırmızı takım kazandı!'
    v_win_blue = 'Mavi takım kazandı!'
    v_draw = 'Berabere!'
    v_task_plant = 'Görev: Bombayı kur ve patlat!'
    v_task_defuse = 'Görev: Bombayı imha et!'
    v_bomb_planted = 'Bomba kuruldu!'
    v_bomb_defused = 'Bomba imha edildi!'
    v_bomb_boom = 'Bomba patladı!'
    v_kafa = 'Kafadan!'
    v_seri_2 = 'İkili!'
    v_seri_3 = 'Üçlü!'
    v_seri_4 = 'Dörtlü!'
}
New-Item -ItemType Directory -Force $OutDir | Out-Null
foreach ($k in $lines.Keys) {
    $p = 'rate="-4%" pitch="+6%" volume="x-loud"'
    $ssml = '<speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis" xml:lang="tr-TR"><prosody ' + $p + '>' + $lines[$k] + '</prosody></speak>'
    $st = Wait-Op ($s.SynthesizeSsmlToStreamAsync($ssml)) ([Windows.Media.SpeechSynthesis.SpeechSynthesisStream])
    $r = New-Object Windows.Storage.Streams.DataReader($st.GetInputStreamAt(0))
    $n = Wait-Op ($r.LoadAsync([uint32]$st.Size)) ([uint32])
    $b = New-Object byte[] $n
    $r.ReadBytes($b)
    [IO.File]::WriteAllBytes((Join-Path $OutDir "$k.wav"), $b)
}
