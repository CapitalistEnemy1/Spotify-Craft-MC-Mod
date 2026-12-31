"""Exercise the compiled guest controller offline with fake players."""
import os, subprocess, tempfile
from pathlib import Path
with tempfile.TemporaryDirectory() as temp:
    root=Path(temp)
    cp=os.pathsep.join([temp,"26.1.2/build/classes/java/main","26.1.2/deps/libs/*"])
    (root/"Storage.java").write_text("""package dev.neonlyrics.config;
public class Storage { public static java.nio.file.Path dir(){return java.nio.file.Path.of(System.getProperty("partytest"));} }
""")
    (root/"Check.java").write_text(r"""package dev.neonlyrics.lyrics;
import dev.neonlyrics.party.Room;
import java.util.*;
import java.nio.file.*;
import com.google.gson.*;
class SpotifyClient {
    static boolean auto=true;
    static NowPlaying player;
    static boolean autoMode(){return auto;}
    static NowPlaying now(){return player;}
}
class LocalMedia {
    static boolean WINDOWS=true,exactTime=true;
    static String last="",partyAlbum="Album",source="Spotify";
    static String app(){return source;}
    static void command(String s){last=s;}
}
class DesktopMedia {
    static boolean MAC;
    static String run(String...args){return LocalMedia.last=String.join(" ",args);}
}
class Http {
    record Response(int code,String body){}
    static Response send(String method,String url,Map<String,String> h,String data,String type){
        assert method.equals("POST")&&url.contains("listenbrainz.org/")&&h.isEmpty();
        if(url.contains("recording-search"))return new Response(200,"[{'recording_name':'Fallback','artist_credit_name':'Artist','recording_mbid':'e97f805a-ab48-4c52-855e-07049142113d'}]");
        if(url.contains("spotify-id-from-mbid"))return new Response(200,"[{'spotify_track_ids':['ABCDEFGHIJKLMNOPQRSTUV']}]");
        if(data.contains("Fallback")||data.contains("Unrelated"))return new Response(200,"[]");
        assert JsonParser.parseString(data).getAsJsonArray().size()==2;
        return new Response(200,"[{\"spotify_track_ids\":[\"invalid\",\"ABCDEFGHIJKLMNOPQRSTUV\"]}]");
    }
}
public class Check {
    static Room.View view(String name,String id,int ms,boolean playing){
        return new Room.View(List.of(),new Room.Song(name,"Artist","",ms,playing,id),0,System.nanoTime());
    }
    static void local(String title,int ms,boolean playing){
        SpotifyClient.player=new NowPlaying("local:"+title,title,"Artist",240000,playing,ms,System.currentTimeMillis(),List.of(),NowPlaying.LyricsState.NONE);
    }
    static void expect(String text)throws Exception{
        for(int i=0;i<500&&!PartyFollow.status().equals(text);i++)Thread.sleep(10);
        assert PartyFollow.status().equals(text):PartyFollow.status();
    }
    public static void main(String[] args)throws Exception{
        String id="ABCDEFGHIJKLMNOPQRSTUV";
        var v=view("Test",id,42000,true);
        local("Test",0,true);
        assert FreeFollow.parse("https://open.spotify.com/track/"+id+"?si=example").equals(id);
        assert FreeFollow.parse("https://example.org/track/"+id).isEmpty();
        assert FreeFollow.lookupId("Test","Artist","Album").equals(id);
        assert FreeFollow.lookupId("Fallback","Artist","Album").equals(id);
        assert FreeFollow.lookupId("Unrelated","Artist","Album").isEmpty();
        PartyFollow.reset(false);PartyFollow.update(v,false);expect("Watching only");assert LocalMedia.last.isEmpty();
        PartyFollow.reset(true);PartyFollow.update(v,false);expect("Checking desktop seek...");
        assert LocalMedia.last.startsWith("party-seek:")&&Long.parseLong(LocalMedia.last.split(":")[1])>=42000;
        local("Test",42000,true);PartyFollow.update(view("Test",id,42000,true),true);expect("Desktop in sync");
        PartyFollow.update(view("Test",id,42000,false),true);expect("Checking desktop pause...");
        assert LocalMedia.last.startsWith("party-pause:");
        local("Test",42000,false);PartyFollow.update(view("Test",id,42000,true),true);expect("Checking desktop play...");
        assert LocalMedia.last.startsWith("party-play:");
        local("Test",42000,true);PartyFollow.update(view("Test",id,2000,true),true);expect("Checking desktop seek...");
        assert Long.parseLong(LocalMedia.last.split(":")[1])<3000;
        // A host sends metadata before the matched ID arrives. The guest is playing a different song.
        local("Previous",140000,true);
        LocalMedia.last="";
        PartyFollow.update(view("Host","",35000,true),true);
        expect("Waiting for host song link");
        assert PartyFollow.report()==Room.Sync.WAIT && LocalMedia.last.isEmpty();
        PartyFollow.update(view("Host",id,36000,true),false);
        expect("Pausing previous song...");
        assert LocalMedia.last.equals("party-pause:0");
        local("Previous",141000,false);
        PartyFollow.update(view("Host",id,37000,true),false);
        expect("Opening Spotify track...");
        assert LocalMedia.last.equals("party-open:"+id);
        assert PartyFollow.report()==Room.Sync.SWITCH;
        local("Host",0,false);
        PartyFollow.update(view("Host",id,38000,true),false);
        expect("Checking desktop play...");
        assert LocalMedia.last.startsWith("party-play:");
        local("Host",1200,true);
        PartyFollow.update(view("Host",id,39000,true),false);
        expect("Checking desktop seek...");
        assert LocalMedia.last.startsWith("party-seek:") && Long.parseLong(LocalMedia.last.split(":")[1])>=39000;
        local("Host",40000,true);
        PartyFollow.update(view("Host",id,40000,true),false);
        expect("Desktop in sync");
        assert PartyFollow.report()==Room.Sync.MATCH;
        local("Skipped on guest",40000,true);
        assert PartyFollow.report()!=Room.Sync.MATCH;
        assert !PartyFollow.status().equals("Desktop in sync");
        PartyFollow.reset(false);
        PartyFollow.update(view("Skipped",id,0,true),false);
        assert PartyFollow.report()==Room.Sync.WATCH;
        // The real controller serializes reset and sync on its own executor.
        var field=PartyFollow.class.getDeclaredField("worker");
        field.setAccessible(true);
        ((java.util.concurrent.ExecutorService)field.get(null)).submit(()->{}).get();
        // A URI handler can open a page without switching playback.
        local("Previous",140000,false);
        var stuck=view("Target",id,5000,true);
        assert FreeFollow.sync(stuck,true).equals("Opening Spotify track...");
        assert LocalMedia.last.equals("party-open:"+id);
        var deadlineField=FreeFollow.class.getDeclaredField("deadline");
        deadlineField.setAccessible(true);
        deadlineField.setLong(null,System.nanoTime()-1000L);
        assert FreeFollow.sync(stuck,false).equals("Opening Spotify track...");
        assert LocalMedia.last.equals("party-link:"+id);
        deadlineField.setLong(null,System.nanoTime()-1000L);
        assert FreeFollow.sync(stuck,false).equals("Select host song and press Play");
        assert LocalMedia.last.equals("party-link:"+id);
        LocalMedia.WINDOWS=false;
        PartyFollow.update(view("New",id,15000,true),true);expect("Opening Spotify track...");
        assert LocalMedia.last.equals("playerctl --player=spotify open spotify:track:"+id);
        DesktopMedia.MAC=true;
        PartyFollow.update(view("Mac song",id,15000,true),true);expect("Opening Spotify track...");
        for(int i=0;i<100&&!LocalMedia.last.contains("osascript");i++)Thread.sleep(10);
        assert LocalMedia.last.contains("osascript")&&LocalMedia.last.contains("spotify:track:"+id);
        LocalMedia.last="";PartyFollow.update(view("New","",0,true),true);expect("Waiting for host song link");
        assert LocalMedia.last.isEmpty();
        LocalMedia.source="Chrome";PartyFollow.update(v,true);expect("Open Spotify desktop and play a song");
        assert LocalMedia.last.isEmpty();
        Path dir=Files.createDirectories(PartyFollow.directory());
        Path f=Files.createFile(dir.resolve("Artist - Test.wav"));
        assert PartyFollow.matchFile(dir,v.song()).equals(f);
        assert PartyFollow.matchFile(dir,view("../Test","",0,true).song())==null;
        var lines=LyricsProvider.parse("[offset:+250]\n[00:01.00]one two\n[00:03.00]next");
        assert lines.getFirst().timeMs()==750;
        assert LyricTiming.of(lines).wordStart[0][0]==750;
        assert LyricsProvider.parse("[offset:-250]\n[00:01.00]one").getFirst().timeMs()==1250;
        System.out.println("Free desktop follow, link matching, transport, drift, local copy and lyric timing passed");
    }
}
""")
    subprocess.run(["javac","-proc:none","-cp",cp,"-d",temp,*root.glob("*.java")],check=True)
    subprocess.run(["java","-ea","-Dpartytest="+temp,"-cp",cp,"dev.neonlyrics.lyrics.Check"],check=True,timeout=30)
