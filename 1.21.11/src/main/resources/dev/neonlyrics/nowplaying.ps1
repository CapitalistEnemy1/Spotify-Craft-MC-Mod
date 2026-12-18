$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Runtime.WindowsRuntime

$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
  $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
})[0]

function Await($WinRtTask, $ResultType) {
  $asTask = $asTaskGeneric.MakeGenericMethod($ResultType)
  $netTask = $asTask.Invoke($null, @($WinRtTask))
  $netTask.Wait(3000) | Out-Null
  return $netTask.Result
}

[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime] | Out-Null
[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime] | Out-Null

$out = [Console]::Out

while ($true) {
  try {
    $mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) `
                ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
    $session = $mgr.GetCurrentSession()
    if ($null -eq $session) {
      $out.WriteLine('{"active":false}')
    } else {
      $info = Await ($session.TryGetMediaPropertiesAsync()) `
                   ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
      $playback = $session.GetPlaybackInfo()
      $timeline = $session.GetTimelineProperties()

      $thumbB64 = ""
      if ($info.Thumbnail) {
        try {
          $stream = Await ($info.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
          $size = [uint32]$stream.Size
          if ($size -gt 0 -and $size -lt 8MB) {
            $reader = New-Object Windows.Storage.Streams.DataReader($stream)
            Await ($reader.LoadAsync($size)) ([uint32]) | Out-Null
            $bytes = New-Object byte[] $size
            $reader.ReadBytes($bytes)
            $thumbB64 = [Convert]::ToBase64String($bytes)
          }
        } catch { }
      }

      $posMs = 0
      $durMs = 0
      try { $posMs = [int64]([Math]::Floor($timeline.Position.TotalMilliseconds)) } catch { }
      try { $durMs = [int64]([Math]::Floor($timeline.EndTime.TotalMilliseconds)) } catch { }

      $obj = [PSCustomObject]@{
        active   = $true
        appId    = [string]$session.SourceAppUserModelId
        title    = [string]$info.Title
        artist   = [string]$info.Artist
        album    = [string]$info.AlbumTitle
        status   = [string]$playback.PlaybackStatus
        posMs    = $posMs
        durMs    = $durMs
        thumbB64 = $thumbB64
      }
      $out.WriteLine(($obj | ConvertTo-Json -Compress -Depth 3))
    }
  } catch {
    $out.WriteLine('{"active":false}')
  }
  $out.Flush()
  Start-Sleep -Milliseconds 2000
}
