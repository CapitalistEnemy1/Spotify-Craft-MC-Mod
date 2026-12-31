"""Exercise the real desktop-to-lyrics pipeline offline with fake game and HTTP endpoints."""
from pathlib import Path
import tempfile,os,subprocess,sys
v=sys.argv[1] if len(sys.argv)>1 else "26.1.2"
fixtures={
"Minecraft":"""package net.minecraft.client;
public class Minecraft {
  public static Minecraft getInstance(){ return new Minecraft(); }
  public void execute(Runnable work){work.run();}
}""",
"Config":"""package dev.neonlyrics.config;
public class Config {
 public boolean demoLyrics, skyShuffle, lyricsSky=true, titleCards=true;
 public int spotifyMode,sky;
}""",
"NeonLyrics":"""package dev.neonlyrics;
import dev.neonlyrics.config.Config;
public class NeonLyrics {public static Config cfg(){return new Config();}}""",
"Http":r"""package dev.neonlyrics.lyrics;
import java.util.*;
import java.util.concurrent.*;
class Http {
 record Response(int code,String body){}
 static CountDownLatch waiting=new CountDownLatch(1),go=new CountDownLatch(1);
 static Response get(String url,Map<String,String> headers) throws Exception {
    if(url.contains("Slow")){waiting.countDown();go.await(4,TimeUnit.SECONDS);}
    if(url.contains("Missing"))return new Response(404,"");
    return new Response(200,"{\"syncedLyrics\":\"[00:01.00]"+(url.contains("Slow")?"old":"fixture")+"\"}");
 }
}""",
"Flow":r"""package dev.neonlyrics.lyrics;
import java.util.concurrent.*;
class Flow {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static void play(String name,boolean mac) {
    var t=DesktopMedia.choose(String.join(DesktopMedia.SEP,mac?"Spotify":"spotify","Playing",name,"Artist","Album",
      mac?"240000":"240000000",mac?"5200":"5200000"),mac);
    LocalMedia.desktop(t,null);
 }
 static NowPlaying ready() throws Exception {
    for(int i=0;i<400;i++){
        var n=SpotifyClient.now();
        if(n.lyricsState!=NowPlaying.LyricsState.LOADING)return n;
        Thread.sleep(10);
    }
    throw new AssertionError("Timeout");
 }
 public static void main(String[] args) throws Exception {
    play("Mac",true);
    check(ready().lines.getFirst().timeMs()==1000);
    play("Slow",true);
    check(Http.waiting.await(3,TimeUnit.SECONDS));
    play("Linux",false);
    Http.go.countDown();
    var n=ready();
    check(n.title.equals("Linux") && n.durationMs==240000 && n.progressMs==5200);
    check(n.lines.getFirst().text().equals("fixture"));
    check(!MediaReport.copy().contains("Artist: Artist"));
    play("Missing",false);
    check(ready().lyricsState==NowPlaying.LyricsState.NOT_FOUND);
    check(LyricsProvider.cached(ready().trackId)==null);
    check(SpotifyClient.retryLyrics());
    check(SpotifyClient.pasteTimedLyrics("[00:02.42]local").contains("Applied"));
    Thread.sleep(150);
    check(ready().lines.getFirst().text().equals("local"));
    System.out.println("Desktop publication, sync, stale responses, negative caching, retry and manual LRC passed");
 }
}"""
}
with tempfile.TemporaryDirectory() as root:
    out=Path(root)
    for name,data in fixtures.items(): (out/(name+".java")).write_text(data,encoding="utf8")
    cp=os.pathsep.join([root,v+"/build/classes/java/main",v+"/deps/libs/*"])
    subprocess.run(["javac","-proc:none","-encoding","UTF-8","-cp",cp,"-d",root,*out.glob("*.java")],check=True)
    subprocess.run(["java","-cp",cp,"dev.neonlyrics.lyrics.Flow"],check=True)
