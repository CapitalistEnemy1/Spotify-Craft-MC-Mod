package dev.neonlyrics.lyrics;

import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.config.Storage;
import dev.neonlyrics.hud.Island;
import dev.neonlyrics.util.Fx;
import java.util.ArrayList;
import java.util.List;

public final class Favorites {
   private static Data data;

   private Favorites() {
   }

   private static Data data() {
      if (data == null) {
         data = (Data)Storage.load("favorites.json", Data.class, Data::new);
         if (data.list == null) {
            data.list = new ArrayList();
         }
      }

      return data;
   }

   public static List<Entry> all() {
      return data().list;
   }

   public static void saveCurrent() {
      NowPlaying np = SpotifyClient.now();
      if (np.hasTrack() && !np.lines.isEmpty()) {
         long p = np.progressNow(NeonLyrics.cfg().lyricsOffsetMs);
         int li = np.lineIndex(p);
         if (li >= 0 && !((NowPlaying.Line)np.lines.get(li)).text().isBlank()) {
            String text = ((NowPlaying.Line)np.lines.get(li)).text();

            for(Entry e : data().list) {
               if (e.line.equals(text) && e.title.equals(np.title)) {
                  Island.notify(Fx.t("neonlyrics.fav.already"), true);
                  return;
               }
            }

            Entry e = new Entry();
            e.line = text;
            e.title = np.title;
            e.artist = np.artist;
            e.time = System.currentTimeMillis();
            data().list.add(0, e);

            while(data().list.size() > 200) {
               data().list.remove(data().list.size() - 1);
            }

            Storage.save("favorites.json", data());
            Island.notify(Fx.t("neonlyrics.fav.saved"), true);
         } else {
            Island.notify(Fx.t("neonlyrics.fav.noline"), false);
         }
      } else {
         Island.notify(Fx.t("neonlyrics.media.nolyrics"), false);
      }
   }

   public static void remove(Entry e) {
      data().list.remove(e);
      Storage.save("favorites.json", data());
   }

   public static final class Entry {
      public String line = "";
      public String title = "";
      public String artist = "";
      public long time;
   }

   private static final class Data {
      List<Entry> list = new ArrayList();
   }
}
