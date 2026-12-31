"""Parse the Windows helper, then exercise only the party branch against a fake session."""
import json, pathlib, subprocess, tempfile, sys
if sys.platform!="win32": raise SystemExit("Run on Windows")
source=next(pathlib.Path("26.1.2/src").rglob("LocalMedia.java")).read_text(encoding="utf8")
literal=source.split("private static final String SCRIPT = ",1)[1].splitlines()[0].rstrip(";")
helper=json.loads(literal)
branch=helper[helper.index("  if ($cmd -cmatch '^party-"):helper.index("  if ($cmd -eq 'spotifypause')")]
assert branch.count("[System.Diagnostics.Process]::Start($request)")==1
branch=branch.replace("$null = [System.Diagnostics.Process]::Start($request)", "$script:captured = $request.FileName")
with tempfile.TemporaryDirectory() as temp:
    script=pathlib.Path(temp)/"fixture.ps1"
    (script.parent/"full.ps1").write_text(helper,encoding="utf-8-sig")
    script.write_text("""
$ErrorActionPreference="Stop"
$errors=$null
$null=[System.Management.Automation.Language.Parser]::ParseFile((Join-Path $PSScriptRoot "full.ps1"),[ref]$null,[ref]$errors)
if($errors.Count -gt 0){throw $errors}
class FakeSession {
    [string]$SourceAppUserModelId
    [long]$position=-1
    [bool]$playing=$false
    [bool]$canSeek=$true
    [object]GetPlaybackInfo(){return @{Controls=@{IsPlaybackPositionEnabled=$this.canSeek}}}
    [bool]TryChangePlaybackPositionAsync([long]$ticks){$this.position=$ticks;return $true}
    [bool]TryPauseAsync(){$this.playing=$false;return $true}
    [bool]TryPlayAsync(){$this.playing=$true;return $true}
}
$other=[FakeSession]::new()
$other.SourceAppUserModelId="Browser"
$spotify=[FakeSession]::new()
$spotify.SourceAppUserModelId="Spotify.exe"
$mgr=New-Object PSObject
Add-Member -InputObject $mgr -MemberType ScriptMethod -Name GetSessions -Value {return @($other,$spotify)}
function Await($op,$type){return $op}
function Test-PartyAction($cmd){
"""+branch+"""
}
Test-PartyAction "party-open:ABCDEFGHIJKLMNOPQRSTUV"
if($script:captured -cne "spotify:track:ABCDEFGHIJKLMNOPQRSTUV:play"){throw "track play"}
Test-PartyAction "party-link:ABCDEFGHIJKLMNOPQRSTUV"
if($script:captured -cne "spotify:track:ABCDEFGHIJKLMNOPQRSTUV"){throw "link fallback"}
$script:captured=""
Test-PartyAction "party-open:https://invalid.invalid"
if($script:captured){throw "unexpected URI"}
Test-PartyAction "party-play:0"
if(!$spotify.playing -or $other.playing){throw "play"}
Test-PartyAction "party-seek:42000"
if($spotify.position -ne 420000000 -or $other.position -ne -1){throw "seek"}
Test-PartyAction "party-pause:42000"
if($spotify.playing){throw "pause"}
$spotify.canSeek=$false
Test-PartyAction "party-seek:1"
if($spotify.position -ne 420000000){throw "blocked seek"}
Write-Output "Windows helper syntax, seek units, session selection, play, pause and blocked seek passed"
""",encoding="utf-8-sig")
    subprocess.run(["powershell.exe","-NoProfile","-NonInteractive","-File",script],check=True,timeout=20)
