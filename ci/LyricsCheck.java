import dev.neonlyrics.lyrics.LyricWords;
import dev.neonlyrics.lyrics.NowPlaying;
import java.util.List;

public class LyricsCheck {
    public static void main(String[] args) {
        String line = "青い空を見上げて、カタカナとひらがな";
        String[] words = LyricWords.split(line);
        check(words.length > 1 && String.join("",words).equals(line));
        check(LyricWords.split("a longwordhere").length == 2);
        check(LyricWords.split("   ").length == 0);
        check(LyricWords.split("青い　空").length == 2);
        var lines = List.of(new NowPlaying.Line(500, line, words),
                            new NowPlaying.Line(2300, "next", new String[]{"next"}));
        var np = new NowPlaying("local:check", "Song", "Artist", 4000, false, 2000,
                System.currentTimeMillis()-8000, lines, NowPlaying.LyricsState.SYNCED);
        check(np.progressNow(0)==2000 && np.progressNow(-2500)==0 && np.progressNow(3000)==4000);
        check(np.lineIndex(2300)==1 && np.lineIndex(501)==0 && np.lineIndex(499)==-1);
        check(np.lineEnd(0)==2300);
        System.out.println("Lyric splitting, pause, offset, bounds and seek checks passed.");
    }
    private static void check(boolean value) {
        if (!value) throw new AssertionError();
    }
}
