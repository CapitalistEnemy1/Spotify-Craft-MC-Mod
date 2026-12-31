package dev.neonlyrics.lyrics;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/** Desktop playback adapter. No shell interpolation or work on the render thread. */
final class DesktopMedia {
    static final String OS=System.getProperty("os.name","").toLowerCase(Locale.ROOT);
    static final boolean MAC=OS.contains("mac") || OS.contains("darwin");
    static final boolean LINUX=OS.contains("linux");
    static final String SEP="\u001f";
    private static final String DBUS="org.mpris.MediaPlayer2.";
    private static final String IFACE=DBUS+"Player";
    private static final String PROP="org.freedesktop.DBus.Properties.Get";
    private static final Pattern BUS=Pattern.compile("org\\.mpris\\.MediaPlayer2\\.[\\w.-]+");
    private static final Pattern NUMBER=Pattern.compile("(?:int64|uint64|int32|uint32) (\\d+)");
    private static final Pattern QUOTED=Pattern.compile("(['\"])((?:\\\\.|(?!\\1).)*)\\1");
    private static final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t=new Thread(r,"SpotifyCraft-Desktop"); t.setDaemon(true); return t;
    });
    private static ScheduledFuture<?> task;
    private static int generation;
    private static volatile Track selected;
    static volatile String backend="waiting";
    private static long retryPlayerctl;
    private static final PositionClock clock=new PositionClock();
    // Some Spotify MPRIS sessions report a fixed position while playback advances.
    static final class PositionClock {
        Track previous;
        long at;
        long base;
        Track sample(Track t,long millis) {
            Track old=previous;
            previous=t;
            if(t==null || t.position<0 || !t.playing || old==null || !old.playing
                || !t.id.equals(old.id) || !t.title.equals(old.title) || !t.artist.equals(old.artist)
                || t.position!=old.position || millis<at) {
                at=millis;
                base=t==null?0:t.position;
                return t;
            }
            long adjusted=base+millis-at;
            if(t.duration>0) adjusted=Math.min(adjusted,t.duration);
            return new Track(t.id,t.title,t.artist,t.album,true,t.duration,adjusted);
        }
    }

    record Track(String id,String title,String artist,String album,boolean playing,long duration,long position) {}

    static synchronized void start() {
        if (task!=null || !(MAC || LINUX)) return;
        int token=++generation;
        task=worker.scheduleWithFixedDelay(() -> {
            try {
                Track track=MAC ? apple() : linux();
                synchronized(DesktopMedia.class) {
                    if (token!=generation) return;
                    track=clock.sample(track,System.nanoTime()/1000000L);
                    selected=track;
                    LocalMedia.desktop(track,null);
                }
            } catch(Exception e) {
                synchronized(DesktopMedia.class) {
                    if(token==generation) { selected=null; LocalMedia.desktop(null,e.toString()); }
                }
            }
        },0,750,TimeUnit.MILLISECONDS);
    }

    static synchronized void stop() {
        if(task==null) return;
        generation++;
        task.cancel(true);
        task=null;
        clock.sample(null,0);
        retryPlayerctl=0;
        selected=null;
    }

    static void command(String command) {
        Track track=selected;
        if(track==null) return;
        if(command.equals("spotifypause") && (!track.id.toLowerCase(Locale.ROOT).contains("spotify") || !track.playing)) return;
        String action=switch(command) {
            case "next" -> "Next";
            case "previous" -> "Previous";
            case "playpause" -> "PlayPause";
            case "spotifypause", "pause" -> "Pause";
            default -> "";
        };
        if(action.isEmpty()) return;
        worker.execute(() -> {
            try {
                if(selected==null || !selected.id.equals(track.id)) return;
                if(MAC) {
                    String app=track.id.equals("Spotify")?"Spotify":"Music";
                    String instruction=switch(action) {
                        case "Next" -> "next track";
                        case "Previous" -> "previous track";
                        case "Pause" -> "pause";
                        default -> "playpause";
                    };
                    run("/usr/bin/osascript","-e","if application \""+app+"\" is running then tell application \""+app+"\" to "+instruction);
                } else if(track.id.startsWith(DBUS)) bus(track.id,IFACE+"."+action);
                else run("playerctl","--player="+track.id,action.equals("PlayPause")?"play-pause":action.toLowerCase(Locale.ROOT));
            } catch(Exception e) { LocalMedia.desktopError(e.toString()); }
        });
    }

    static Track parse(String line,boolean apple) {
        String[] f=line.split(SEP,-1);
        if(f.length!=7 || f[2].isBlank() || !(f[1].equalsIgnoreCase("playing") || f[1].equalsIgnoreCase("paused"))) return null;
        long scale=apple?1:1000;
        return new Track(f[0],f[2],f[3],f[4],f[1].equalsIgnoreCase("playing"),Math.max(0,value(f[5])/scale),f[6].matches("[0-9]+")?value(f[6])/scale:-1);
    }
    private static long value(String s) {
        try { return Long.parseLong(s); } catch(NumberFormatException e) { return 0; }
    }

    static Track choose(String data,boolean apple) {
        Track paused=null,active=null;
        for(String line:data.split("\\R")) {
            Track t=parse(line,apple);
            if(t==null) continue;
            if(t.playing) {
                if(t.id.toLowerCase(Locale.ROOT).contains("spotify")) return t;
                if(active==null) active=t;
            } else if(paused==null) paused=t;
        }
        return active!=null?active:paused;
    }

    private static Track apple() throws Exception {
        Track paused=null;
        IOException failure=null;
        for(String app:List.of("Spotify","Music")) {
            String duration=app.equals("Spotify")?"duration of current track":"((duration of current track) * 1000)";
            // Read independent fields. A missing album or timeline must not hide the title.
            String script="if application \""+app+"\" is running then\n"+
                "set delim to character id 31\nset ar to \"\"\nset al to \"\"\nset d to 0\nset p to -1\n"+
                "tell application \""+app+"\"\nset st to player state\n"+
                "if st is playing or st is paused then\nset stateText to \"Paused\"\nif st is playing then set stateText to \"Playing\"\n"+
                "set nm to name of current track as text\n"+
                "try\nset ar to artist of current track as text\nend try\n"+
                "try\nset al to album of current track as text\nend try\n"+
                "try\nset d to round ("+duration+")\nend try\n"+
                "try\nset p to round (player position * 1000)\nend try\n"+
                "return \""+app+"\" & delim & stateText & delim & nm & delim & ar & delim & al & delim & (d as text) & delim & (p as text)\n"+
                "end if\nend tell\nend if";
            backend="AppleScript";
            try {
                Track t=choose(run("/usr/bin/osascript","-e",script),true);
                if(t!=null && t.playing) { backend="AppleScript "+app; return t; }
                if(t!=null) paused=t;
            } catch(IOException e) { failure=e; }
        }
        if(paused==null && failure!=null) throw failure;
        return paused;
    }

    private static Track linux() throws Exception {
        if(retryPlayerctl==0 || System.nanoTime()/1000000L>=retryPlayerctl) {
            backend="playerctl";
            String format=String.join(SEP,"{{playerInstance}}","{{status}}","{{title}}","{{artist}}","{{album}}","{{mpris:length}}","{{position}}");
            try {
                Track t=choose(run("playerctl","--all-players","--format="+format,"metadata"),false);
                if(t!=null && !t.id.isBlank() && !t.artist.isBlank()) return t;
                if(t!=null) {
                    try { Track alt=linuxBus(); if(alt!=null && alt.title.equals(t.title) && !alt.artist.isBlank()) return alt; }
                    catch(IOException ignored) {}
                    backend="playerctl";
                    return t;
                }
            } catch(IOException e) {
                retryPlayerctl=System.nanoTime()/1000000L+15000;
            }
        }
        return linuxBus();
    }

    private static Track linuxBus() throws Exception {
        backend="MPRIS / gdbus";
        String names=run("gdbus","call","--session","--dest","org.freedesktop.DBus","--object-path","/org/freedesktop/DBus","--method","org.freedesktop.DBus.ListNames");
        Matcher players=BUS.matcher(names);
        Track paused=null,active=null;
        while(players.find()) {
            String id=players.group();
            try {
                String state=field(bus(id,PROP,IFACE,"PlaybackStatus"),"");
                if(!state.equals("Playing") && !state.equals("Paused")) continue;
                String meta=bus(id,PROP,IFACE,"Metadata");
                String title=field(meta,"xesam:title");
                if(title.isBlank()) continue;
                long pos=-1;
                try { pos=micros(bus(id,PROP,IFACE,"Position"),""); } catch(IOException ignored) {}
                Track track=new Track(id,title,field(meta,"xesam:artist"),field(meta,"xesam:album"),state.equals("Playing"),
                    Math.max(0,micros(meta,"mpris:length")),pos);
                if(track.playing) {
                    if(id.toLowerCase(Locale.ROOT).contains("spotify")) return track;
                    if(active==null) active=track;
                } else if(paused==null) paused=track;
            } catch(IOException ignored) { /* Player closed between enumeration and read. */ }
        }
        return active!=null?active:paused;
    }

    static String field(String data,String key) {
        int i=data.indexOf(key);
        if(i<0) return "";
        int start=data.indexOf('<',i+key.length());
        if(start<0) return "";
        Matcher m=QUOTED.matcher(data);
        if(!m.find(start) || data.substring(start,m.start()).contains(">")) return "";
        return m.group(2).replace("\\'","'").replace("\\\"","\"").replace("\\\\","\\");
    }

    static long micros(String data,String key) {
        int i=data.indexOf(key);
        Matcher m=NUMBER.matcher(data);
        return i>=0 && m.find(i)?value(m.group(1))/1000:-1;
    }

    private static String bus(String id,String method,String... args) throws Exception {
        var cmd=new ArrayList<>(List.of("gdbus","call","--session","--dest",id,"--object-path","/org/mpris/MediaPlayer2","--method",method));
        cmd.addAll(List.of(args));
        return run(cmd.toArray(String[]::new));
    }

    static String run(String... cmd) throws Exception {
        if(LINUX && (cmd[0].equals("playerctl") || cmd[0].equals("gdbus"))) {
            for(String dir:List.of("/usr/bin/","/bin/","/usr/local/bin/")) {
                if(new File(dir+cmd[0]).canExecute()) {cmd[0]=dir+cmd[0]; break;}
            }
        }
        ProcessBuilder pb=new ProcessBuilder(cmd).redirectErrorStream(true);
        if(LINUX) pb.environment().put("LC_ALL","C.UTF-8");
        Process p=pb.start();
        try {
            p.getOutputStream().close();
            var bytes=new ByteArrayOutputStream();
            var stream=p.getInputStream();
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
            do {
                while(stream.available()>0) {
                    bytes.write(stream.readNBytes(Math.min(8192,stream.available())));
                    if(bytes.size()>262144) throw new IOException("Media response too large");
                }
                if(System.nanoTime()>deadline) throw new IOException("Media player timeout");
            } while(!p.waitFor(30,TimeUnit.MILLISECONDS));
            bytes.write(stream.readNBytes(262144));
            String result=bytes.toString(StandardCharsets.UTF_8);
            if(p.exitValue()!=0) throw new IOException(result.isBlank()?cmd[0]+" unavailable":result);
            return result;
        } finally {
            if(p.isAlive()) p.destroyForcibly();
            p.getInputStream().close();
        }
    }
}
