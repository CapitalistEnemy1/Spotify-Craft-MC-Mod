"""Optional public beta connectivity test. Sends synthetic encrypted profiles only."""
from pathlib import Path
import tempfile, subprocess, sys
if sys.argv[1:] != ["--live-beta"]:
    raise SystemExit("Run with --live-beta to use the public EMQX test service")
with tempfile.TemporaryDirectory() as temp:
    sources=Path("shared/common/dev/neonlyrics/party")
    subprocess.run(["javac","-proc:none","-encoding","UTF-8","-d",temp,*sources.glob("*.java"),"ci/PartyCheck.java"],check=True)
    subprocess.run(["java","-cp",temp,"dev.neonlyrics.party.PartyCheck","--live-beta"],timeout=80,check=True)
