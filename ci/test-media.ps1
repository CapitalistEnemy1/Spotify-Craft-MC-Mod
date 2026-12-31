$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot
$scriptText = $null
foreach ($version in @('1.21.11','26.1','26.1.1','26.1.2','26.2','26.3','26.4','26.4.1')) {
    $file = Join-Path $root "$version/src/main/java/dev/neonlyrics/lyrics/LocalMedia.java"
    $literal = (Select-String -LiteralPath $file -Pattern 'String SCRIPT = (".*");').Matches[0].Groups[1].Value
    $body = ConvertFrom-Json -InputObject $literal
    $errorsFound = $null
    $null = [System.Management.Automation.Language.Parser]::ParseInput($body, [ref]$null, [ref]$errorsFound)
    if ($errorsFound) { throw "$version failed script parsing $errorsFound" }
    if (!$body.Contains("TryPauseAsync") -or !$body.Contains("elseif (`$cmd -eq 'pause')")) { throw "Missing pause action $version" }
    $pause = [regex]::Match($body,'(?s)function Do-Command.*?(?=while \(\$true\))').Value
    if (!$pause -or ($pauseText -and $pause -ne $pauseText)) { throw "Pause handler mismatch in $version" }
    $pauseText = $pause
    $selector = [regex]::Match($body, '(?s)function Select-Player.*?(?=function Do-Command)').Value
    if (!$selector -or ($scriptText -and $selector -ne $scriptText)) { throw "Selector mismatch in $version" }
    $scriptText = $selector
}
# The selector and command use mock sessions. No live player is contacted.
. ([scriptblock]::Create($scriptText))
class MockSession {
    [string]$Name
    [string]$State
    [object]GetPlaybackInfo() {return @{PlaybackStatus=$this.State}}
}
class MockManager {
    [object]$Current
    [object[]]$Sessions
    [object]GetCurrentSession() {return $this.Current}
    [object[]]GetSessions() {return $this.Sessions}
}
$spotify = [MockSession]@{Name='Spotify'; State='Paused'}
$browser = [MockSession]@{Name='Browser'; State='Playing'}
$m = [MockManager]@{Current=$spotify; Sessions=@($spotify,$browser)}
if ((Select-Player $m) -ne $browser) { throw 'Paused Spotify took priority' }
$m.Current=$browser
$spotify.State='Playing'
if ((Select-Player $m) -ne $browser) { throw 'Current playing session lost priority' }
$browser.State='Paused'
if ((Select-Player $m) -ne $spotify) { throw 'Playing Spotify was ignored' }
$spotify.State='Paused'
if ((Select-Player $m) -ne $browser) { throw 'Paused current session lost priority' }
$m.Current=$null
$m.Sessions=@()
if ($null -ne (Select-Player $m)) { throw 'Unexpected session' }
# Isolate just the pause branch. Never execute fallback media keys.
$branch=[regex]::Match($pauseText, 'elseif \(\$cmd -eq ''pause''\) \{([^}]+)\}').Groups[1].Value
if (!$branch -or $branch.Trim() -ne '$done = Await ($s.TryPauseAsync()) ([bool])') { throw 'Unsafe pause fallback' }
class PauseSession {
    [int] $Count
    [bool] TryPauseAsync() { $this.Count++; return $true }
}
function Await($operation, $type) { return $operation }
$s = [PauseSession]::new()
. ([scriptblock]::Create($branch))
if (!$done -or $s.Count -ne 1) { throw 'Pause check failed' }
Write-Output '8 scripts parsed, 5 media selection checks and pause check passed.' 
