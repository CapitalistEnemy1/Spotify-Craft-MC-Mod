package dev.neonlyrics.lyrics;

import dev.neonlyrics.NeonLyrics;

public final class MediaReport {
    private MediaReport(){}
    public static String hint() {
        if(NeonLyrics.cfg().demoLyrics) return "Disable demo lyrics first";
        if(SpotifyClient.autoMode() && LocalMedia.status()==LocalMedia.Status.FAILED) {
            if(DesktopMedia.MAC) return "Check Automation access to Spotify";
            if(DesktopMedia.LINUX) return "Check playerctl and session D-Bus";
            return "Desktop media unavailable";
        }
        var n=SpotifyClient.now();
        if(!n.hasTrack()) return "Waiting for a song";
        return switch(n.lyricsState){
            case SYNCED -> "Synced lines: "+n.lines.size();
            case LOADING -> "Searching for synced lyrics";
            case ERROR -> "Provider unavailable. Retry later";
            default -> "No synced match. Click to retry";
        };
    }
    public static String copy() {
        var n=SpotifyClient.now();
        boolean auto=SpotifyClient.autoMode();
        String os=DesktopMedia.MAC?"macOS":DesktopMedia.LINUX?"Linux":LocalMedia.WINDOWS?"Windows":"Other";
        String path=auto?(LocalMedia.WINDOWS?"Windows media":DesktopMedia.backend):"Web API";
        return "SpotifyCraft V23 / "+os+"\nSource: "+path+"\nPlayer: "+(auto?LocalMedia.status():SpotifyClient.status())+
            "\nTitle detected: "+!n.title.isBlank()+"\nArtist detected: "+!n.artist.isBlank()+
            "\nPlaying: "+n.playing+"\nDuration known: "+(n.durationMs>0)+
            "\nPosition reported: "+(!auto||LocalMedia.exactTime)+"\nLyrics: "+n.lyricsState+
            "\nSynced lines: "+n.lines.size()+"\nSky lyrics enabled: "+NeonLyrics.cfg().lyricsSky+
            "\nDemo: "+NeonLyrics.cfg().demoLyrics;
    }
}
