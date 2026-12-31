package dev.neonlyrics.lyrics;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Playlist browsing is on demand. Never persist account data or follow server-supplied URLs. */
public final class Library {
    private static final String ROOT="https://api.spotify.com/v1/me/";
    static final int LIMIT=8;
    public record Item(String name,String uri) {}
    public record Page(int offset,boolean next,List<Item> items) {}
    private static volatile Page page;
    private static volatile String message="Use your active Spotify device";
    private static volatile boolean busy;
    private static int generation;
    private Library() {}
    /** Only construct Spotify URLs from a validated ID. Never forward clipboard queries. */
    public static String playlistLink(String text) {
        if(text==null || text.length()>2048) return null;
        var m=java.util.regex.Pattern.compile("(?:spotify:playlist:|https://open\\.spotify\\.com/(?:intl-[a-zA-Z-]+/)?playlist/)([A-Za-z0-9]{22})/?(?:[?#][^\\s]*)?").matcher(text.strip());
        return m.matches() ? "https://open.spotify.com/playlist/"+m.group(1) : null;
    }
    public static String searchLink(String title,String artist) {
        return "https://open.spotify.com/search/"+java.net.URLEncoder.encode((title+" "+artist).strip(),java.nio.charset.StandardCharsets.UTF_8).replace("+","%20");
    }
    public static Page page() { return page; }
    public static String message() { return message; }

    static synchronized void reset() {
        generation++;
        busy=false;
        page=null; detail=null;
        message="Use your active Spotify device";
    }

    private interface Action { Runnable request(Map<String,String> headers) throws Exception; }

    private static synchronized void run(Action task) {
        if(busy) return;
        int token=generation;
        busy=true;
        message="Contacting Spotify...";
        SpotifyClient.libraryJob(()->{
            Runnable result;
            try {
                var headers=SpotifyClient.libraryAuth();
                result=headers==null ? ()->message="Reconnect Spotify Web API" : task.request(headers);
            } catch(Exception error) {
                result=()->message="Request failed. Check connection and retry";
            }
            synchronized(Library.class) {
                if(token!=generation) return;
                result.run();
                busy=false;
            }
        });
    }

    static String failure(int status) {
        return switch(status) {
            case 401 -> "Reconnect Spotify Web API";
            case 403 -> "Spotify denied access. Check permissions";
            case 404 -> "Start Spotify on a device first";
            case 429 -> "Spotify rate limit. Retry later";
            default -> "Spotify returned HTTP "+status;
        };
    }

    static Page parse(String body,int offset) {
        JsonObject root=JsonParser.parseString(body).getAsJsonObject();
        List<Item> items=new ArrayList<>();
        for(var entry:root.getAsJsonArray("items")) {
            if(!entry.isJsonObject()) continue;
            var o=entry.getAsJsonObject();
            if(!o.has("uri") || !o.get("uri").isJsonPrimitive()) continue;
            String uri=o.get("uri").getAsString();
            if(!uri.matches("spotify:playlist:[a-zA-Z0-9]+")) continue;
            String name=o.has("name") && o.get("name").isJsonPrimitive()?o.get("name").getAsString():"Playlist";
            items.add(new Item(name,uri));
        }
        return new Page(offset,root.has("next") && !root.get("next").isJsonNull(),List.copyOf(items));
    }

    public static void browse(int offset) {
        if(offset<0 || offset>100000) return;
        run(h->{
            var r=Http.get(ROOT+"playlists?limit="+LIMIT+"&offset="+offset,h);
            if(r.code()!=200) return ()->message=failure(r.code());
            var next=parse(r.body(),offset);
            return ()->{page=next; detail=null; message=next.items().isEmpty()?"No playlists on this page":"Choose a playlist to play";};
        });
    }
    public static void previous() { Page p=page; if(p!=null) browse(p.offset-LIMIT); }
    public static void next() { Page p=page; if(p!=null && p.next) browse(p.offset+LIMIT); }
    public record Song(String title,int position) {}
    public record Detail(Item playlist,int offset,boolean next,List<Song> songs) {}
    private static volatile Detail detail;
    public static Detail detail() { return detail; }

    static Detail parseTracks(Item playlist,int offset,String body) {
        var root=JsonParser.parseString(body).getAsJsonObject();
        List<Song> songs=new ArrayList<>();
        int index=offset;
        for (var row:root.getAsJsonArray("items")) {
            int position=index++;
            if(!row.isJsonObject()) continue;
            var entry=row.getAsJsonObject();
            var item=entry.has("item")?entry.get("item"):entry.get("track");
            if(item==null || !item.isJsonObject()) continue;
            var track=item.getAsJsonObject();
            if(!track.has("name") || !track.get("name").isJsonPrimitive()) continue;
            if(track.has("is_local") && track.get("is_local").getAsBoolean()) continue;
            if(track.has("is_playable") && !track.get("is_playable").getAsBoolean()) continue;
            String label=track.get("name").getAsString();
            if(track.has("artists") && track.get("artists").isJsonArray()) {
                var artists=track.getAsJsonArray("artists");
                if(!artists.isEmpty() && artists.get(0).isJsonObject()) {
                    var artist=artists.get(0).getAsJsonObject().get("name");
                    if(artist!=null && artist.isJsonPrimitive()) label+=" - "+artist.getAsString();
                }
            }
            songs.add(new Song(label,position));
        }
        return new Detail(playlist,offset,root.has("next") && !root.get("next").isJsonNull(),List.copyOf(songs));
    }

    public static void open(Item item,int offset) {
        if(page==null || !page.items.contains(item) || offset<0) return;
        run(h->{
            String id=item.uri.substring("spotify:playlist:".length());
            var r=Http.get("https://api.spotify.com/v1/playlists/"+id+"/items?limit="+LIMIT+"&offset="+offset,h);
            if(r.code()==403 || r.code()==404) {
                return ()->{detail=new Detail(item,0,false,List.of());message="Tracks hidden. Use Open in Spotify.";};
            }
            if(r.code()!=200) return ()->message=failure(r.code());
            var result=parseTracks(item,offset,r.body());
            return ()->{detail=result;message=result.songs.isEmpty()?"No playable tracks on this page":"Choose a track or play the playlist";};
        });
    }

    public static void back() {
        if(!busy) {detail=null;message="Choose a playlist";}
    }

    static String playback(Item item,int position) {
        JsonObject body=new JsonObject();
        body.addProperty("context_uri",item.uri);
        if(position>=0) {
            var offset=new JsonObject();
            offset.addProperty("position",position);
            body.add("offset",offset);
        }
        return body.toString();
    }
    public static void play(Item item,int position) {
        if(page==null || !page.items.contains(item)) return;
        run(h->update(h,"play",playback(item,position),"Playing "+item.name));
    }

    static String nextRepeat(String state) {
        return switch(state) { case "off" -> "context"; case "context" -> "track"; default -> "off"; };
    }
    static void pauseOnly() {
        SpotifyClient.libraryJob(()->{
            try {
                var h=SpotifyClient.libraryAuth();
                if(h!=null) {
                    var response=Http.empty("PUT",ROOT+"player/pause",h);
                    if(response.code()/100!=2) message=failure(response.code());
                } else message="Reconnect Spotify to pause playback";
            } catch(Exception e) { message="Could not pause Spotify"; }
        });
    }
    public static void mode(boolean shuffle) {
        run(h->{
            var r=Http.get(ROOT+"player",h);
            if(r.code()!=200) return ()->message=failure(r.code()==204?404:r.code());
            var player=JsonParser.parseString(r.body()).getAsJsonObject();
            if(shuffle) {
                boolean enabled=!player.get("shuffle_state").getAsBoolean();
                return update(h,"shuffle?state="+enabled,null,enabled?"Shuffle on":"Shuffle off");
            }
            String state=nextRepeat(player.get("repeat_state").getAsString());
            return update(h,"repeat?state="+state,null,"Repeat "+(state.equals("context")?"all":state));
        });
    }

    private static Runnable update(Map<String,String> h,String path,String body,String label) throws Exception {
        var r=body==null ? Http.empty("PUT",ROOT+"player/"+path,h) :
            Http.send("PUT",ROOT+"player/"+path,h,body,"application/json");
        return ()->message=r.code()/100==2 ? label : r.code()==403 ? "Playback denied. Try Open in Spotify" : failure(r.code());
    }
}
