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

$lines = [ordered]@{
    v_kill_1 = 'İndirdim onu!'
    v_kill_2 = 'Vurdum! Vurdum!'
    v_kill_3 = 'Biri gitti! Devam!'
    v_kill_4 = 'İşte bu!'
    v_hurt_1 = 'Vuruldum!'
    v_hurt_2 = 'Ah! Ateş altındayım!'
    v_hurt_3 = 'Yaralandım! Yaralandım!'
    v_help_1 = 'Yardım edin! Çabuk!'
    v_help_2 = 'Yardım lazım! Koşun!'
    v_nade_1 = 'Bomba! Bomba atıyorum!'
    v_nade_2 = 'Bomba geliyor! Kaçın!'
    v_win_red = 'Kırmızı takım kazandı!'
    v_win_blue = 'Mavi takım kazandı!'
    v_draw = 'Berabere!'
}
New-Item -ItemType Directory -Force $OutDir | Out-Null
foreach ($k in $lines.Keys) {
    $p = if ($k -like 'v_win*' -or $k -eq 'v_draw') { 'rate="+4%" pitch="+8%" volume="x-loud"' } else { 'rate="+10%" pitch="+12%" volume="x-loud"' }
    $ssml = '<speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis" xml:lang="tr-TR"><prosody ' + $p + '>' + $lines[$k] + '</prosody></speak>'
    $st = Wait-Op ($s.SynthesizeSsmlToStreamAsync($ssml)) ([Windows.Media.SpeechSynthesis.SpeechSynthesisStream])
    $r = New-Object Windows.Storage.Streams.DataReader($st.GetInputStreamAt(0))
    $n = Wait-Op ($r.LoadAsync([uint32]$st.Size)) ([uint32])
    $b = New-Object byte[] $n
    $r.ReadBytes($b)
    [IO.File]::WriteAllBytes((Join-Path $OutDir "$k.wav"), $b)
}
