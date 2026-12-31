package dev.neonlyrics.lyrics;

import com.google.gson.JsonParser;

public final class LibraryCheck {
    static void check(boolean ok) {
        if(!ok) throw new AssertionError("Unexpected Spotify response handling");
    }
    public static void main(String[] args) {
        String id="0123456789ABCDEFGHIJKL";
        String url="https://open.spotify.com/playlist/"+id;
        check(url.equals(Library.playlistLink(url+"?si=anything")));
        check(url.equals(Library.playlistLink("spotify:playlist:"+id)));
        check(Library.playlistLink(url+"/other")==null);
        check(Library.playlistLink("https://example.org/playlist/"+id)==null);
        check(Library.playlistLink("file:///playlist/"+id)==null);
        check(Library.searchLink("A/B","C & D").endsWith("A%2FB%20C%20%26%20D"));
        var timer=new SleepTimer();
        check(!timer.running() && timer.minutes()==30);
        timer.step(-3);
        timer.start(10L);
        check(timer.label(10L).equals("5:00") && !timer.expired(300000000009L));
        check(timer.expired(300000000010L) && !timer.expired(300000000011L));
        timer.step(-1);
        check(timer.minutes()==120);
        timer.start(0L);
        timer.cancel();
        check(!timer.expired(Long.MAX_VALUE));
        var page=Library.parse("""
          {"next":"https://invalid.example","items":[null,{"name":"Mix","uri":"spotify:playlist:abc123"},
          {"name":"bad","uri":"https://invalid.example"}]}
          """,0);
        check(page.next() && page.items().size()==1);
        var list=page.items().get(0);
        var tracks=Library.parseTracks(list,8,"""
          {"next":null,"items":[{"item":null},{"item":{"name":"Local","is_local":true}},
            {"item":{"name":"Song","artists":[{"name":"Artist"}]}},{"track":{"name":"Other"}}]}
          """);
        check(!tracks.next() && tracks.songs().size()==2);
        check(tracks.songs().get(0).position()==10);
        check(tracks.songs().get(0).title().equals("Song - Artist"));
        var request=JsonParser.parseString(Library.playback(list,10)).getAsJsonObject();
        check(request.getAsJsonObject("offset").get("position").getAsInt()==10);
        check(request.get("context_uri").getAsString().equals(list.uri()));
        check(!Library.playback(list,-1).contains("offset"));
        check(Library.nextRepeat("off").equals("context"));
        check(Library.nextRepeat("context").equals("track"));
        check(Library.nextRepeat("track").equals("off"));
        check(Library.failure(429).contains("limit"));
        System.out.println("Timer, playlist links, paging, track offsets, playback payload and repeat checks passed");
    }
}
