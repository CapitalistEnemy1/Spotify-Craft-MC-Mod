package dev.neonlyrics.lyrics;

import com.google.gson.*;
import java.util.*;
import java.io.IOException;
import java.text.Normalizer;

final class LyricLookup {
    interface Request { Http.Response get(String url) throws Exception; }
    private static final String BASE="https://lrclib.net/api/";
    static String normalize(String name) {
        return Normalizer.normalize(name,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}\\p{M}]","");
    }
    static String clean(String title) {
        return title.replaceAll("(?i)\\s*(?:[-–—]\\s*|[\\[(])(?:feat\\.?|ft\\.?|with |remaster|\\d{4} remaster|radio edit|explicit|official (audio|video)).*$","").strip();
    }
    static String lead(String artist) {
        return artist.split("(?i)\\s*(?:;|,\\s+|\\s+&\\s+|\\s+(?:feat\\.?|ft\\.?|featuring)\\s+)",2)[0].strip();
    }
    static String text(JsonObject o,String field) {
        var v=o.get(field);
        return v!=null && v.isJsonPrimitive()?v.getAsString().strip():"";
    }
    static String query(String title,String artist) {
        return "track_name="+LyricsProvider.enc(title)+(artist.isBlank()?"":"&artist_name="+LyricsProvider.enc(artist));
    }
    static List<NowPlaying.Line> find(String title,String artist,String album,long ms,Request request) throws Exception {
        artist=artist==null?"":artist.strip();
        String bare=clean(title);
        if(bare.isBlank()) bare=title;
        String lead=lead(artist);
        var urls=new LinkedHashSet<String>();
        if(!artist.isBlank()) urls.add("get?"+query(title,artist)+(album==null||album.isBlank()?"":"&album_name="+LyricsProvider.enc(album))+(ms>0?"&duration="+Math.round(ms/1000.0):""));
        urls.add("search?"+query(bare,artist));
        if(!artist.equals(lead)) urls.add("search?"+query(bare,lead));
        Exception failure=null;
        for(String path:urls) {
            Http.Response response;
            try { response=request.get(BASE+path); }
            catch(InterruptedException e){ Thread.currentThread().interrupt(); throw e; }
            catch(IOException e){ failure=e; continue; }
            int code=response.code();
            if(code==429 || code==403) throw new IOException("LRCLIB HTTP "+code);
            if(code==404 || code==400) continue;
            if(code!=200) {failure=new IOException("LRCLIB HTTP "+code);continue;}
            try {
                var json=JsonParser.parseString(response.body());
                JsonArray rows=new JsonArray();
                if(json.isJsonObject()) rows.add(json);
                else if(json.isJsonArray()) rows=json.getAsJsonArray();
                else throw new JsonSyntaxException("Missing results");
                double best=Double.MAX_VALUE;
                List<NowPlaying.Line> result=null;
                for(var entry:rows) {
                    if(!entry.isJsonObject()) continue;
                    var row=entry.getAsJsonObject();
                    String synced=text(row,"syncedLyrics");
                    if(synced.isBlank()) continue;
                    String candidate=text(row,"trackName");
                    if(!candidate.isBlank() && !normalize(clean(candidate)).equals(normalize(bare))) continue;
                    String singer=text(row,"artistName");
                    if(!singer.isBlank() && !lead.isBlank() && !normalize(singer).equals(normalize(artist))
                        && !normalize(lead(singer)).equals(normalize(lead))) continue;
                    double diff=0;
                    if(ms>0 && !text(row,"duration").isBlank()) {
                        try {diff=Math.abs(Double.parseDouble(text(row,"duration"))-ms/1000.0);} catch(NumberFormatException e){continue;}
                        if(!Double.isFinite(diff)||diff>15) continue;
                    } else if(artist.isBlank()) continue;
                    if(diff>=best) continue;
                    var lines=LyricsProvider.parse(synced);
                    if(!lines.isEmpty()) { best=diff; result=lines; }
                }
                if(result!=null) return result;
            } catch(RuntimeException malformed) {failure=new IOException("Invalid lyric response",malformed);}
        }
        if(failure!=null) throw failure;
        return null;
    }
}
