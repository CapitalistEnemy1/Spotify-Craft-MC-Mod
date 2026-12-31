"""Explicit beta test. Uses synthetic data and an in-memory clipboard, never the system clipboard."""
from pathlib import Path
import os,sys,tempfile,subprocess
if sys.argv[1:]!=["--live-beta"]:raise SystemExit("Pass --live-beta to test on EMQX.")
sources={
"Fx":"""package dev.neonlyrics.util;
public class Fx{
 public static String myName(){return "Tester";}
 public static String data="";
 public static void clipboard(String s){data=s;}
 public static String readClipboard(){return data;}
}""",
"SpotifyClient":"""package dev.neonlyrics.lyrics;
public class SpotifyClient {
 public static volatile NowPlaying player=NowPlaying.EMPTY;
 public static NowPlaying now(){return player;}
 public static boolean autoMode(){return true;}
 public static void set(String name,long position,boolean run){
   player=new NowPlaying("local:"+name,name,"Artist",240000,run,position,System.currentTimeMillis(),java.util.List.of(),NowPlaying.LyricsState.NONE);
 }
}""",
"Storage":"""package dev.neonlyrics.config;
public class Storage { public static java.nio.file.Path dir(){return java.nio.file.Path.of(System.getProperty("fixture"));} }""",
"LocalMedia":"""package dev.neonlyrics.lyrics;
public class LocalMedia {
 public static boolean WINDOWS=true,exactTime=true;
 public static String partyAlbum="";
 public static String app(){return "Spotify";}
 public static volatile int step;
 public static void command(String command){
    if(step==0 && command.startsWith("party-pause:")){SpotifyClient.set("Previous",140000,false);step++;}
    else if(step==1 && command.equals("party-open:ABCDEFGHIJKLMNOPQRSTUV")){SpotifyClient.set("Target",0,false);step++;}
    else if(step==2 && command.startsWith("party-play:")){SpotifyClient.set("Target",0,true);step++;}
    else if(step==3 && command.startsWith("party-seek:")){
       long ms=Long.parseLong(command.split(":")[1]);
       if(ms>=35000 && ms<70000){SpotifyClient.set("Target",ms,true);step++;}
    }else if(step>=4){
       int index=step/4;
       String name="Song"+index;
       if(step%4==0 && command.startsWith("party-pause:")){
          SpotifyClient.set(SpotifyClient.now().title,32000,false);step++;
       }else if(step%4==1 && command.equals("party-open:ABCDEFGHIJKLMNOPQRSTU"+index)){
          SpotifyClient.set(name,0,false);step++;
       }else if(step%4==2 && command.startsWith("party-play:")){
          SpotifyClient.set(name,0,true);step++;
       }else if(step%4==3 && command.startsWith("party-seek:")){
          long ms=Long.parseLong(command.split(":")[1]);
          if(ms>=12000 && ms<45000){SpotifyClient.set(name,ms,true);step++;}
       }
    }
 }
}""",
"RadioModClient":"""package net.anonbot.radiomod;
public class RadioModClient {
 public static RadioModClient getInstance(){return null;}
 public String getCurrentStationName(){return "";}
 public boolean isRadioPlaying(){return false;}
}""",
"LyricsScreen":"""package dev.neonlyrics.gui;
import java.util.*;
class LyricsScreen {
 Map<String,Runnable> rows=new HashMap<>();
 void gStart(String a,String b){}
 void gEnd(){}
 void note(String msg){}
 String partySkin(){return "";}
 void linkRow(String title,String subtitle,Runnable click){rows.put(title,click);}
 void partyMember(dev.neonlyrics.party.Room.Member m,int idx){}
 void partyRadio(String name){}
}""",
"MenuCheck":"""package dev.neonlyrics.gui;
import dev.neonlyrics.party.Room;
import dev.neonlyrics.util.Fx;
public class MenuCheck{
 static LyricsScreen ui=new LyricsScreen();
 static void click(String name)throws Exception{
   for(int i=0;i<180;i++){
      PartyPanel.tick();ui.rows.clear();PartyPanel.draw(ui);
      if(ui.rows.containsKey(name)){ui.rows.get(name).run();return;}
      Thread.sleep(100);
   }
   throw new AssertionError(name);
 }
 public static void main(String[] args)throws Exception{
   click("Host party");
   if(!dev.neonlyrics.lyrics.FreeFollow.useLookup)throw new AssertionError("Matching off");
   for(int i=0;i<180 && Fx.data.isEmpty();i++){PartyPanel.tick();Thread.sleep(100);}
   if(!Room.valid(Fx.data))throw new AssertionError("Host clipboard");
   String code=Fx.data;Fx.data="";click("Copy party code");
   if(!Fx.data.equals(code))throw new AssertionError("Copy");
   click("End party");
   try(var host=Room.connect(new Room.Member("Synthetic",""),null)){
      Fx.data=host.invite();click("Watch only");click("Leave party");
   }
   try(var host=Room.connect(new Room.Member("Synthetic",""),null)){
      dev.neonlyrics.lyrics.SpotifyClient.set("Previous",140000,true);
      host.song(new Room.Song("Target","Artist","",35000,true));
      Fx.data=host.invite();click("Join & Follow");
      var me=new Room.Member("Tester","");
      long started=System.nanoTime();
      boolean needsLink=false,ok=false;
      while(System.nanoTime()-started<35000000000L){
         PartyPanel.tick();
         if(host.label(me).equals("Need link"))needsLink=true;
         if(needsLink){
           host.song(new Room.Song("Target","Artist","",35000+(System.nanoTime()-started)/1000000L,true,"ABCDEFGHIJKLMNOPQRSTUV"));
         }
         if(host.label(me).equals("In sync") && dev.neonlyrics.lyrics.LocalMedia.step==4){ok=true;break;}
         Thread.sleep(75);
      }
      if(!ok)throw new AssertionError(host.label(me)+" "+dev.neonlyrics.lyrics.PartyFollow.status()+" step "+dev.neonlyrics.lyrics.LocalMedia.step);
      long lastSong=0;
      for(int i=1;i<=3;i++){
        long at=System.nanoTime();lastSong=at;
        int goal=4*(i+1);
        String title="Song"+i;
        boolean matched=false;
        while(System.nanoTime()-at<20000000000L){
           long elapsed=(System.nanoTime()-at)/1000000L;
           host.song(new Room.Song(title,"Artist","",12000+elapsed,true,"ABCDEFGHIJKLMNOPQRSTU"+i));
           PartyPanel.tick();
           if(host.label(me).equals("In sync")){
              if(dev.neonlyrics.lyrics.LocalMedia.step!=goal || !dev.neonlyrics.lyrics.SpotifyClient.now().title.equals(title))
                 throw new AssertionError("Stale confirmation for "+title);
              matched=true;break;
           }
           if(elapsed<4500 && i==2)click("Sync now");
           Thread.sleep(75);
        }
        if(!matched)throw new AssertionError("Missed transition "+i+" at step "+dev.neonlyrics.lyrics.LocalMedia.step+" "+dev.neonlyrics.lyrics.PartyFollow.status());
      }
      // Guest skips independently while the host remains on the fourth song.
      dev.neonlyrics.lyrics.LocalMedia.step=12;
      dev.neonlyrics.lyrics.SpotifyClient.set("Guest skip",9000,true);
      boolean invalidated=false,recovered=false;
      long skipped=System.nanoTime();
      while(System.nanoTime()-skipped<18000000000L){
          long elapsed=(System.nanoTime()-skipped)/1000000L;
          host.song(new Room.Song("Song3","Artist","",12000+(System.nanoTime()-lastSong)/1000000L,true,"ABCDEFGHIJKLMNOPQRSTU3"));
          PartyPanel.tick();
          if(!host.label(me).equals("In sync"))invalidated=true;
          if(invalidated && host.label(me).equals("In sync") && dev.neonlyrics.lyrics.LocalMedia.step==16){
              recovered=true;break;
          }
          Thread.sleep(60);
      }
      if(!recovered)throw new AssertionError("Guest skip recovery: "+host.label(me)+" "+dev.neonlyrics.lyrics.PartyFollow.status());
      System.out.println("Independent guest skip cleared status and returned to the host song.");
      click("Leave party");
      System.out.println("Four songs in one room, including repeated Sync now clicks, passed.");
      System.out.println("Join & Follow over relay: late track ID, pause, track switch, resume, seek and host confirmation passed");
   }
   System.out.println("Host, automatic code copy, copy again, end, clipboard join and leave passed");
 }
}"""
}
with tempfile.TemporaryDirectory() as tmp:
    for name,text in sources.items(): (Path(tmp)/(name+".java")).write_text(text,encoding="utf8")
    cp=os.pathsep.join([tmp,"26.1.2/build/classes/java/main","26.1.2/deps/libs/*"])
    subprocess.run(["javac","-proc:none","-encoding","UTF-8","-d",tmp,"-cp",cp,*Path(tmp).glob("*.java")],check=True)
    subprocess.run(["java","-Dfixture="+tmp,"-cp",cp,"dev.neonlyrics.gui.MenuCheck"],check=True,timeout=160)
