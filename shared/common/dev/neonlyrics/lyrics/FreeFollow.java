package dev.neonlyrics.lyrics;

import dev.neonlyrics.party.Room;
import java.util.regex.Pattern;
import com.google.gson.*;
import java.util.*;
import java.util.concurrent.*;

/** Only Spotify desktop transport commands and validated track IDs, never arbitrary links. */
public final class FreeFollow {
    private FreeFollow(){}
    private static final Pattern LINK=Pattern.compile("(?:spotify:track:|https://open\\.spotify\\.com/(?:intl-[a-zA-Z-]+/)?track/)([A-Za-z0-9]{22})(?:\\?[^\\s]*)?");
    private static String attached="",attachedTo="";
    private static final ScheduledExecutorService lookup=Executors.newSingleThreadScheduledExecutor(r->{
        Thread t=new Thread(r,"SpotifyCraft-TrackLookup");t.setDaemon(true);return t;
    });
    public static boolean useLookup=true;
    private static volatile String pending="",found="",lookupStatus="";
    private static volatile int generation;
    private static long rateLimit;
    private static final Map<String,String> remembered=new LinkedHashMap<>();
    private static void remember(String k,String id){
        if(remembered.size()>=100)remembered.remove(remembered.keySet().iterator().next());
        remembered.put(k,id);
    }
    public static synchronized void retryLookup(){remembered.remove(pending);++generation;pending=found=lookupStatus="";useLookup=true;}
    public static String hint(){return attached.isEmpty()?lookupStatus:"Track linked manually";}
    static String lookupId(String title,String artist,String album)throws Exception{
        JsonArray query=new JsonArray();
        String singer=LyricLookup.lead(artist);
        String bare=LyricLookup.clean(title).replaceFirst("(?i)\\s*[-(\\[]\\s*from\\s+.*$","").strip();
        for(String name:new LinkedHashSet<>(List.of(title,bare))){
            if(name.isBlank())continue;
            for(String who:new LinkedHashSet<>(List.of(singer,singer.replaceAll("[\\u201C\\u201D\"]","")))){
                for(String release:new LinkedHashSet<>(List.of(album,""))){
                    JsonObject row=new JsonObject();
                    row.addProperty("artist_name",who);
                    row.addProperty("release_name",release);
                    row.addProperty("track_name",name);
                    query.add(row);
                }
            }
        }
        int run=generation;
        String direct=firstId(request("spotify-id-from-metadata",query));
        if(!direct.isEmpty()||run!=generation)return direct;
        // Recording search is fuzzy. Only accept matching titles and artists.
        JsonArray search=new JsonArray();
        JsonObject term=new JsonObject();term.addProperty("query",singer+" "+title);search.add(term);
        JsonArray keys=new JsonArray();
        for(var result:request("recording-search",search)){
            if(!result.isJsonObject())continue;
            JsonObject row=result.getAsJsonObject();
            if(!LyricLookup.normalize(title).equals(LyricLookup.normalize(LyricLookup.text(row,"recording_name")))||
               !LyricLookup.normalize(singer).equals(LyricLookup.normalize(LyricLookup.lead(LyricLookup.text(row,"artist_credit_name")))))continue;
            String mbid=LyricLookup.text(row,"recording_mbid");
            if(!mbid.matches("[0-9a-fA-F-]{36}"))continue;
            JsonObject key=new JsonObject();key.addProperty("recording_mbid",mbid);keys.add(key);
            if(keys.size()>=5)break;
        }
        if(keys.size()==0||run!=generation)return "";
        return firstId(request("spotify-id-from-mbid",keys));
    }
    private static JsonArray request(String endpoint,JsonArray body)throws Exception{
        var r=Http.send("POST","https://labs.api.listenbrainz.org/"+endpoint+"/json",
            Map.of(),body.toString(),"application/json");
        if(r.code()==429)throw new java.io.IOException("Rate limited");
        if(r.code()!=200)throw new java.io.IOException("Metadata unavailable");
        return JsonParser.parseString(r.body()).getAsJsonArray();
    }
    private static String firstId(JsonArray rows){
        for(var item:rows){
            if(!item.isJsonObject())continue;
            var ids=item.getAsJsonObject().get("spotify_track_ids");
            if(ids!=null&&ids.isJsonArray())for(var id:ids.getAsJsonArray())
                if(id.isJsonPrimitive()&&id.getAsString().matches("[A-Za-z0-9]{22}"))return id.getAsString();
        }
        return "";
    }
    private static String current="",lastAction="";
    private static int switchStage;
    private static long nextCheck,deadline;
    private static int attempts;
    static String parse(String raw){
        var m=LINK.matcher(raw==null?"":raw.strip());
        return m.matches()?m.group(1):"";
    }
    private static String key(NowPlaying song){return song.title+"\n"+song.artist;}
    public static synchronized String attach(String raw){
        var song=SpotifyClient.now();
        String id=parse(raw);
        if(id.isEmpty())return "Copy a Spotify song link first";
        if(song.title.isBlank())return "Play the track on this device first";
        ++generation;attachedTo=key(song);attached=id;remember(attachedTo,id);
        return "Track linked for this song";
    }
    public static synchronized void clear(){
        ++generation;remembered.clear();attached=attachedTo=pending=found=lookupStatus="";
    }
    public static synchronized String hostId(NowPlaying song){
        String k=key(song);
        if(!attachedTo.equals(k))attached="";
        if(!pending.equals(k)&&!pending.isEmpty()){++generation;pending=found=lookupStatus="";}
        if(!attached.isEmpty())return attached;
        if(remembered.containsKey(k))return remembered.get(k);
        if(song.trackId!=null&&song.trackId.matches("[A-Za-z0-9]{22}"))return song.trackId;
        if(!useLookup||song.title.isBlank()||song.artist.isBlank())return "";
        if(!"Spotify".equalsIgnoreCase(LocalMedia.app())){lookupStatus="Use Spotify desktop or attach link";return "";}
        if(k.equals(pending))return found;
        if(!song.playing||System.currentTimeMillis()<rateLimit)return "";
        int ticket=++generation;
        rateLimit=System.currentTimeMillis()+1800;
        pending=k;found="";lookupStatus="Looking up Spotify track...";
        String album=LocalMedia.partyAlbum;
        lookup.execute(()->resolve(ticket,k,song,album,0));
        return "";
    }
    private static void resolve(int ticket,String k,NowPlaying song,String album,int attempt){
        if(generation!=ticket)return;
        String id="";
        try{id=lookupId(song.title,song.artist,album);}
        catch(Exception error){
            synchronized(FreeFollow.class){
                if(ticket!=generation)return;
                if(attempt==0){
                    lookupStatus="Lookup failed - retrying...";
                    lookup.schedule(()->resolve(ticket,k,song,album,1),
                        "Rate limited".equals(error.getMessage())?60:4,TimeUnit.SECONDS);
                    return;
                }
            }
        }
        synchronized(FreeFollow.class){
            if(ticket!=generation)return;
            found=id;
            if(!id.isEmpty())remember(k,id);
            lookupStatus=id.isEmpty()?"No ID - copy and attach song link":"Track matched - tap to override";
        }
    }
    static void reset(){current=lastAction="";switchStage=0;nextCheck=deadline=0;attempts=0;}
    static boolean matches(Room.Song s,NowPlaying local){
        String name=LyricLookup.normalize(s.title()),artist=LyricLookup.normalize(LyricLookup.lead(s.artist()));
        return !name.isEmpty()&&!artist.isEmpty()&&name.equals(LyricLookup.normalize(local.title))
            &&artist.equals(LyricLookup.normalize(LyricLookup.lead(local.artist)));
    }
    static boolean stillSynced(Room.View v){
        NowPlaying n=SpotifyClient.now();
        return "Spotify".equalsIgnoreCase(LocalMedia.app())&&LocalMedia.exactTime
            && System.currentTimeMillis()-n.fetchedAt<5000 && matches(v.song(),n)
            && n.playing==v.song().playing() && Math.abs(n.progressNow(0)-v.playhead(System.nanoTime()))<=950;
    }
    static String sync(Room.View v,boolean force)throws Exception{
        var song=v.song();
        var local=SpotifyClient.now();
        long now=System.nanoTime();
        String k=PartyFollow.key(song);
        if(!current.equals(k)){reset();current=k;}
        // A repeat press must not wind an outstanding pause or URI launch back to step zero.
        else if(force && (switchStage==0||now>=deadline && switchStage>=2)){
            reset();current=k;
        }
        boolean spotify="Spotify".equalsIgnoreCase(LocalMedia.app());
        if(!spotify && !(LocalMedia.WINDOWS && switchStage>0 && !local.hasTrack()))
            return "Open Spotify desktop and play a song";
        if(spotify&&System.currentTimeMillis()-local.fetchedAt>=5000)return "Waiting for fresh player data...";
        if(spotify && (local.title.equalsIgnoreCase("Advertisement") || local.title.equalsIgnoreCase("Spotify Ad")))
            return "Waiting for Spotify playback";
        if(!spotify||!matches(song,local)){
            attempts=0;
            if(!song.playing()){
                if(spotify && local.playing && now>=nextCheck){
                    control("pause",0);nextCheck=now+4000000000L;
                }
                return local.playing?"Checking desktop pause...":"Host paused";
            }
            if(song.trackId().isEmpty())return "Waiting for host song link";
            if(LocalMedia.WINDOWS){
                // Windows may just navigate when another song is already playing.
                // Wait for a new player sample before attempting the track URI.
                if(switchStage==0 && local.playing){
                    control("pause",0);switchStage=1;deadline=now+2500000000L;
                    return "Pausing previous song...";
                }
                if(switchStage==1 && local.playing && now<deadline)return "Pausing previous song...";
                if(switchStage<=1){
                    LocalMedia.command("party-open:"+song.trackId());
                    switchStage=2;deadline=now+5500000000L;
                    return "Opening Spotify track...";
                }
                if(switchStage==2 && now>=deadline){
                    LocalMedia.command("party-link:"+song.trackId());
                    switchStage=3;deadline=now+4500000000L;
                }
            }else if(switchStage==0){
                open(song.trackId());switchStage=2;deadline=now+8000000000L;
            }
            return now<deadline?"Opening Spotify track...":"Select host song and press Play";
        }
        if(switchStage!=0){attempts=0;nextCheck=0;lastAction="";}
        switchStage=0;
        long ms=Math.clamp(v.playhead(now),0L,86400000L);
        long diff=Math.abs(local.progressNow(0)-ms);
        boolean transport=local.playing!=song.playing();
        boolean seek=LocalMedia.exactTime && diff>950;
        if(!transport&&!seek){
            attempts=0;nextCheck=0;lastAction="";
            return LocalMedia.exactTime?"Desktop in sync":"No player clock - seek manually";
        }
        String action=transport?(song.playing()?"play":"pause"):"seek";
        if(!lastAction.equals(action)){lastAction=action;attempts=0;nextCheck=0;}
        if(attempts>=3)return "Player declined - adjust manually";
        if(now>=nextCheck){
            attempts++;nextCheck=now+4000000000L;
            control(action,ms);
        }
        return "Checking desktop "+action+"...";
    }
    private static void open(String id)throws Exception{
        if(!id.matches("[A-Za-z0-9]{22}"))throw new IllegalArgumentException();
        String uri="spotify:track:"+id;
        if(DesktopMedia.MAC)DesktopMedia.run("/usr/bin/osascript","-e","tell application \"Spotify\" to play track \""+uri+"\"");
        else DesktopMedia.run("playerctl","--player=spotify","open",uri);
    }
    private static void control(String action,long ms)throws Exception{
        if(LocalMedia.WINDOWS){LocalMedia.command("party-"+action+":"+ms);return;}
        String seconds=String.format(java.util.Locale.ROOT,"%.3f",ms/1000.0);
        if(DesktopMedia.MAC){
            String cmd=action.equals("seek")?"set player position to "+seconds:action;
            DesktopMedia.run("/usr/bin/osascript","-e","tell application \"Spotify\" to "+cmd);
        }else if(action.equals("seek"))DesktopMedia.run("playerctl","--player=spotify","position",seconds);
        else DesktopMedia.run("playerctl","--player=spotify",action);
    }
}