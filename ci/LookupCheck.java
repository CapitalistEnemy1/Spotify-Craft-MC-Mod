package dev.neonlyrics.lyrics;
import java.util.*;
import java.io.IOException;

public final class LookupCheck {
    static void check(boolean ok) { if(!ok) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        String valid="""
            [{"trackName":"Other","artistName":"Artist","duration":210,"syncedLyrics":"[00:00]wrong"},
             {"trackName":"Example","artistName":"Other","duration":210,"syncedLyrics":"[00:00]wrong"},
             {"trackName":"Example","artistName":"Artist","duration":240,"syncedLyrics":"[00:00]wrong"},
             {"trackName":"Example","artistName":"Artist","duration":211,"syncedLyrics":"[00:02.50]test"}]
            """;
        var requests=new ArrayList<String>();
        var lines=LyricLookup.find("Example (feat. Guest)","Artist, Guest","Album",210000,url->{
            requests.add(url);
            return new Http.Response(200,requests.size()==1?"<bad>":requests.size()==2?"[]":valid);
        });
        check(requests.size()==3 && requests.get(2).endsWith("artist_name=Artist"));
        check(lines.size()==1 && lines.get(0).timeMs()==2500 && lines.get(0).text().equals("test"));
        check(LyricLookup.find("Example","Other artist","",210000,url->new Http.Response(200,valid))==null);
        check(LyricLookup.find("Example","Artist","",210000,url->new Http.Response(404,""))==null);
        check(LyricLookup.normalize("ＡｂＣ 星").equals("abc星"));
        check(LyricLookup.clean("Title - Part Two").equals("Title - Part Two"));
        check(LyricLookup.clean("Title - 2019 Remaster").equals("Title"));
        try {
            LyricLookup.find("Example","Artist","",210000,url->new Http.Response(429,""));
            throw new AssertionError();
        } catch(IOException expected){}
        var fallback=LyricLookup.find("Example","Artist","",210000,url->{
            if(url.contains("/get?")) throw new IOException("offline");
            return new Http.Response(200,valid);
        });
        check(fallback.size()==1);
        System.out.println("Mock lyric matching, error recovery and metadata checks passed");
    }
}
