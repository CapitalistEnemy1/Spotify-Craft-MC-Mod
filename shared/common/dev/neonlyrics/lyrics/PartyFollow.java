package dev.neonlyrics.lyrics;

import dev.neonlyrics.party.Room;
import dev.neonlyrics.config.Storage;
import dev.neonlyrics.compat.Compat;

import java.util.*;
import java.util.concurrent.*;
import java.nio.file.*;
import java.io.*;
import javax.sound.sampled.*;

/** Local user-initiated controls. Neither audio bytes nor playback credentials enter the room. */
public final class PartyFollow {

    private static final ExecutorService worker=Executors.newSingleThreadExecutor(r->{
        Thread t=new Thread(r,"SpotifyCraft-Follow");t.setDaemon(true);return t;
    });
    private static volatile boolean enabled;
    private static volatile long generation;
    private static volatile String message="Watching only";
    private static volatile Room.View latest;
    private static Room.View checked;
    private static long lastPress;
    private static volatile long verifiedRevision=-1;
    private static boolean confirmed(){
        var v=latest;
        return v!=null && verifiedRevision==v.revision() && System.nanoTime()-v.received()<3500000000L
            && FreeFollow.stillSynced(v);
    }
    private static Clip clip;
    private static String clipSong="";
    private static String tried="";
    private PartyFollow(){}
    public static boolean enabled(){return enabled;}
    public static String status(){
        if(message.equals("Desktop in sync")&&!confirmed())return "Checking current song...";
        return message;
    }
    public static Room.Sync report(){
        if(!enabled)return Room.Sync.WATCH;
        String s=status();
        if(s.equals("Desktop in sync"))return Room.Sync.MATCH;
        if(s.equals("Following local WAV"))return Room.Sync.LOCAL;
        if(s.equals("Waiting for host song link"))return Room.Sync.WAIT;
        if(s.equals("Host paused"))return Room.Sync.PAUSED;
        if(s.contains("...")||s.startsWith("Waiting"))return Room.Sync.SWITCH;
        return Room.Sync.HELP;
    }
    public static void reset(boolean follow){
        generation++;
        enabled=follow;latest=null;checked=null;verifiedRevision=-1;lastPress=0;
        message=follow?"Waiting for host":"Watching only";
        worker.execute(()->{closeClip();tried="";FreeFollow.reset();});
    }
    public static void folder(){
        worker.execute(()->{
            try{Compat.openUri(Files.createDirectories(directory()).toUri().toString());}
            catch(Exception e){message="Cannot open party music folder";}
        });
    }
    static Path directory(){return Storage.dir().resolve("party-music");}
    static String key(Room.Song s){return s.title()+"\n"+s.artist()+"\n"+s.trackId();}
    static boolean changed(Room.View before,Room.View after){
        if(before==null)return true;
        var a=before.song();var b=after.song();
        return before.revision()!=after.revision()||!key(a).equals(key(b))||!a.station().equals(b.station())||a.playing()!=b.playing()
            || Math.abs(before.playhead(after.received())-b.position())>2200;
    }
    public static void update(Room.View state,boolean force){
        if(state==null)return;
        if(force)enabled=true;
        if(!enabled)return;
        long now=System.nanoTime();
        boolean different=changed(checked,state);
        if(force&&!different&&lastPress!=0&&now-lastPress<1800000000L)return;
        if(force)lastPress=now;
        latest=state;
        boolean lost=message.equals("Desktop in sync")&&!confirmed();
        if(!force&&state==checked&&!lost)return;
        boolean reset=force||different||lost;
        if(reset)verifiedRevision=-1;
        checked=state;
        long token=++generation;
        if(reset)message="Matching host track...";
        worker.execute(()->{
            if(token!=generation)return;
            try{
                String result=apply(state,token,force);
                if(token==generation){
                    verifiedRevision=state.revision();
                    message=result;
                }
            }catch(Exception e){
                if(token==generation)message="Sync failed. Check player and retry";
            }
        });
    }
    private static long target(Room.View view){
        Room.View recent=latest;
        if(recent!=null && key(recent.song()).equals(key(view.song())))view=recent;
        return view.playhead(System.nanoTime());
    }
    private static void closeClip(){
        if(clip!=null){clip.stop();clip.close();clip=null;}
        clipSong="";
    }
    static Path matchFile(Path folder,Room.Song song)throws IOException{
        if(song.title().isBlank()||song.artist().isBlank()||!Files.isDirectory(folder))return null;
        String expected=song.artist()+" - "+song.title()+".wav";
        // Only compare directory entries. Received metadata is never used to construct a path.
        try(var files=Files.list(folder)){
            return files.limit(4096).filter(f->f.getFileName().toString().equalsIgnoreCase(expected)
                && Files.isRegularFile(f,LinkOption.NOFOLLOW_LINKS)).findFirst().orElse(null);
        }
    }
    private static Clip open(Path file)throws Exception{
        if(Files.size(file)>80L*1024*1024)throw new IOException("File too large");
        try(var stream=AudioSystem.getAudioInputStream(file.toFile())){
            AudioFormat f=stream.getFormat();
            if(!AudioFormat.Encoding.PCM_SIGNED.equals(f.getEncoding())||f.getSampleSizeInBits()!=16||
               f.getChannels()<1||f.getChannels()>2||f.getFrameSize()!=2*f.getChannels()||
               stream.getFrameLength()<=0||stream.getFrameLength()>80000000L/f.getFrameSize())throw new IOException();
            Clip c=AudioSystem.getClip();
            try{c.open(stream);return c;}catch(Exception e){c.close();throw e;}
        }
    }
    private static String apply(Room.View view,long token,boolean force)throws Exception{
        var s=view.song();
        if(clip!=null&&!clipSong.equals(key(s)))closeClip();
        if(!s.station().isBlank()||s.title().isBlank()){
            closeClip();tried="";FreeFollow.reset();
            return s.station().isBlank()?"Waiting for host music":"Select Find station in Radio";
        }
        if(clip==null&&(force||!tried.equals(key(s)))){
            tried=key(s);
            var file=matchFile(directory(),s);
            if(file!=null){
                Clip opened;
                try{opened=open(file);}catch(Exception e){tried="";return "Use a 16-bit PCM WAV under 80 MB";}
                if(token!=generation){opened.close();tried="";return "";}
                clip=opened;clipSong=key(s);
                if(SpotifyClient.autoMode())LocalMedia.command("spotifypause");
            }
        }
        if(token!=generation)return "";
        if(clip!=null){
            long pos=target(view)*1000L;
            if(pos>=clip.getMicrosecondLength()){clip.stop();return "Local copy is too short";}
            if(!s.playing())clip.stop();
            if(force||Math.abs(clip.getMicrosecondPosition()-pos)>250000L||(!clip.isRunning()&&s.playing()))
                clip.setMicrosecondPosition(pos);
            if(s.playing()&&!clip.isRunning())clip.start();
            return s.playing()?"Following local WAV":"Host paused";
        }
        if(!SpotifyClient.autoMode())return "Switch to Automatic for free sync";
        if(System.nanoTime()-view.received()>3500000000L)return "Waiting for host update...";
        return FreeFollow.sync(view,force);
    }
}
