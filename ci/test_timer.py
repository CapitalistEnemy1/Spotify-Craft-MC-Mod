"""Test real timer routing against fake players, without desktop access."""
from pathlib import Path
import subprocess
import tempfile

source = Path(__file__).resolve().parents[1] / "shared/common/dev/neonlyrics/lyrics"
fixtures = {
    "PartyPanel": "package dev.neonlyrics.gui; public class PartyPanel {public static void tick(){}}",
    "NeonLyrics": """package dev.neonlyrics;
public class NeonLyrics {
    static final NeonLyrics config=new NeonLyrics();
    public boolean demoLyrics;
    public static NeonLyrics cfg(){return config;}
}""",
    "Island": """package dev.neonlyrics.hud;
public class Island { public static void notify(String label,boolean good){} }""",
    "RadioModClient": """package net.anonbot.radiomod;
public class RadioModClient {
    static final RadioModClient instance=new RadioModClient();
    public boolean active;
    public int calls;
    public static RadioModClient getInstance(){return instance;}
    public boolean isRadioPlaying(){return active;}
    public void stopRadio(){calls++;active=false;}
}""",
    "TimerRouting": """package dev.neonlyrics.lyrics;
import dev.neonlyrics.NeonLyrics;
import net.anonbot.radiomod.RadioModClient;
class SpotifyClient {
    static final SpotifyClient session=new SpotifyClient();
    boolean playing=true;
    static boolean auto=true;
    static SpotifyClient now(){return session;}
    static boolean autoMode(){return auto;}
}
class LocalMedia {
    static int calls;
    static void command(String s){assert s.equals("pause");calls++;}
}
class Library {
    static int calls;
    static void pauseOnly(){calls++;}
}
public class TimerRouting {
    static void expire(){
        Listening.timer.start(System.nanoTime()-3600000000000L);
        Listening.tick();
        Listening.tick();
        assert !Listening.timer.running();
    }
    public static void main(String[] args){
        var radio=RadioModClient.getInstance();
        radio.active=true;
        expire();
        assert radio.calls==1 && LocalMedia.calls==0 && Library.calls==0;
        expire();
        assert LocalMedia.calls==1;
        SpotifyClient.auto=false;
        expire();
        assert Library.calls==1;
        SpotifyClient.session.playing=false;
        expire();
        SpotifyClient.session.playing=true;
        NeonLyrics.cfg().demoLyrics=true;
        expire();
        assert radio.calls==1 && LocalMedia.calls==1 && Library.calls==1;
        System.out.println("Radio, desktop, API, paused and demo timer routing passed");
    }
}""",
}

with tempfile.TemporaryDirectory() as temp:
    folder=Path(temp)
    for name, body in fixtures.items():
        (folder/(name+".java")).write_text(body,encoding="utf-8")
    subprocess.run(["javac","-proc:none","-d",temp,source/"SleepTimer.java",
                    source/"Listening.java",*folder.glob("*.java")],check=True)
    subprocess.run(["java","-ea","-cp",temp,"dev.neonlyrics.lyrics.TimerRouting"],check=True)
