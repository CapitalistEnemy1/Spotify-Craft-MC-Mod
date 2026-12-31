package dev.neonlyrics.gui;

import dev.neonlyrics.lyrics.Library;
import dev.neonlyrics.lyrics.MediaReport;
import dev.neonlyrics.lyrics.LocalMedia;
import dev.neonlyrics.compat.Compat;
import dev.neonlyrics.util.Fx;
import dev.neonlyrics.lyrics.SpotifyClient;

final class LibraryRows {
    private static boolean recent;
    private static long noticeUntil;
    private static String notice;
    private static void hint(String text) {
        notice=text;
        noticeUntil=System.nanoTime()+4000000000L;
    }
    static void draw(LyricsScreen ui) {
        ui.gStart("Lyrics and player",null);
        ui.linkRow("Retry lyrics",MediaReport.hint(),()->{
            if(!SpotifyClient.retryLyrics()) hint("Wait for a detected song");
        });
        if(SpotifyClient.autoMode()) ui.linkRow("Reconnect player","Restart desktop detection",LocalMedia::restart);
        ui.linkRow("Copy diagnostics",notice!=null && System.nanoTime()<noticeUntil ? notice : "No titles or account details",()->{
            Fx.clipboard(MediaReport.copy()); hint("Diagnostics copied");
        });
        ui.gEnd();
        ui.gStart("Spotify shortcuts",null);
        ui.linkRow("Open playlist link", "Use a copied Spotify playlist URL",()->{
            String url=Library.playlistLink(Fx.readClipboard());
            if(url==null) hint("Copy a Spotify playlist link first");
            else { Compat.openUri(url); hint("Sent to browser"); }
        });
        ui.linkRow("My playlists","Open Spotify in your browser",()->Compat.openUri("https://open.spotify.com/collection/playlists"));
        var now=SpotifyClient.now();
        if(now!=null && now.title!=null && !now.title.isBlank()) {
            String artist=now.artist==null?"":now.artist;
            ui.linkRow("Find song on Spotify",now.title,()->Compat.openUri(Library.searchLink(now.title,artist)));
            ui.linkRow("Copy song info","Title and artist",()->{Fx.clipboard(now.title+(artist.isBlank()?"":" - "+artist));hint("Song info copied");});
        }
        ui.gEnd();
        var timer=dev.neonlyrics.lyrics.Listening.timer;
        ui.gStart("Sleep timer",null);
        if(timer.running()) {
            ui.linkRow("Cancel timer",timer.label(System.nanoTime())+" remaining",timer::cancel);
        } else {
            ui.pickerRow("sleepDuration","Duration","Music or radio",timer.minutes()+" min",-1,()->timer.step(-1),()->timer.step(1));
            ui.linkRow("Start sleep timer","Pause music or stop radio",()->timer.start(System.nanoTime()));
        }
        ui.gEnd();
        ui.gStart("Recently played",null);
        ui.linkRow(recent?"Hide recent songs":"Show recent songs","Last 12 songs this session",()->recent=!recent);
        if(recent){
            var songs=SpotifyClient.history();
            if(songs.isEmpty()) ui.linkRow("No songs yet","Play music to start a list",()->recent=false);
            else {
                ui.linkRow("Copy song list","Titles and artists",()->{
                    Fx.clipboard(songs.stream().map(song->song.title()+" - "+song.artist()).collect(java.util.stream.Collectors.joining("\n")));
                    hint("Song list copied");
                });
                ui.linkRow("Clear recent songs","This session only",SpotifyClient::clearHistory);
                for(var song:songs)
                    ui.linkRow(song.title(),song.artist()+" - Find on Spotify",()->Compat.openUri(Library.searchLink(song.title(),song.artist())));
            }
        }
        ui.gEnd();
        if(SpotifyClient.autoMode() || SpotifyClient.status()!=SpotifyClient.Status.CONNECTED) return;
        ui.gStart("Spotify playback",null);
        ui.linkRow("Shuffle","Toggle on active device",()->Library.mode(true));
        ui.linkRow("Repeat","All / Track / Off",()->Library.mode(false));
        var page=Library.page();
        ui.linkRow(page==null?"Browse playlists":"Refresh playlists",Library.message(),()->Library.browse(0));
        ui.gEnd();
        if(page==null) return;
        var detail=Library.detail();
        ui.gStart("My playlists",null);
        if(detail==null) {
            if(page.offset()>0) ui.linkRow("Previous page",null,Library::previous);
            for(var item:page.items()) ui.linkRow(item.name(),"View tracks",()->Library.open(item,0));
            if(page.next()) ui.linkRow("Next page",null,Library::next);
        } else {
            var playlist=detail.playlist();
            ui.linkRow("Back to playlists",null,Library::back);
            String url=Library.playlistLink(playlist.uri());
            if(url!=null) {
                ui.linkRow("Open in Spotify",playlist.name(),()->Compat.openUri(url));
                ui.linkRow("Copy playlist link","Share without tracking parameters",()->{Fx.clipboard(url);hint("Playlist link copied");});
            }
            ui.linkRow("Play playlist","Web API playback requires Premium",()->Library.play(playlist,-1));
            if(detail.offset()>0) ui.linkRow("Previous tracks",null,()->Library.open(playlist,detail.offset()-8));
            for(var song:detail.songs())
                ui.linkRow(song.title(),null,()->Library.play(playlist,song.position()));
            if(detail.next()) ui.linkRow("More tracks",null,()->Library.open(playlist,detail.offset()+8));
        }
        ui.gEnd();
    }
}
