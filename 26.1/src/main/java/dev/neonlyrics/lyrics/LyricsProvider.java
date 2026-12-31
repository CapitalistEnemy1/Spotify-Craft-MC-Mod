package dev.neonlyrics.lyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LyricsProvider {
   private static final String BASE = "https://lrclib.net/api";
   private static final Pattern LRC = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2}(?:[.:]\\d{1,3})?)]");
   private static final Map<String, List<NowPlaying.Line>> CACHE = new HashMap();
   private static final Pattern WORD_TAG = Pattern.compile("<(\\d{1,3}):(\\d{1,2}(?:[.:]\\d{1,3})?)>");

   private LyricsProvider() {
   }

   public static synchronized List<NowPlaying.Line> cached(String trackId) {
      return (List)CACHE.get(trackId);
   }

   static synchronized void forget(String id) { CACHE.remove(id); }

   public static List<NowPlaying.Line> fetch(String trackId,String title,String artist,String album,long durationMs) throws Exception {
      var existing=cached(trackId);
      if(existing!=null) return existing;
      var lines=LyricLookup.find(title,artist,album,durationMs,url->Http.get(url,Map.of()));
      if(lines!=null) synchronized(LyricsProvider.class) {
         if(CACHE.size()>=60) CACHE.clear();
         CACHE.put(trackId,lines);
      }
      return lines;
   }

   public static List<NowPlaying.Line> parse(String lrc) {
      List<NowPlaying.Line> out = new ArrayList();

      Matcher offsetTag=Pattern.compile("(?im)^\\s*\\[offset:\\s*([+-]?\\d{1,7})\\s*\\]").matcher(lrc);
      long offset=offsetTag.find()?Long.parseLong(offsetTag.group(1)):0;
      for(String raw : lrc.split("\\r?\\n")) {
         Matcher m = LRC.matcher(raw);
         List<Long> times = new ArrayList();

         int end;
         for(end = 0; m.find() && m.start() == end; end = m.end()) {
            long min = Long.parseLong(m.group(1));
            double sec = Double.parseDouble(m.group(2).replace(':', '.'));
            times.add(min * 60000L + Math.round(sec * (double)1000.0F));
         }

         if (!times.isEmpty()) {
            String text = raw.substring(end).trim();

            for(long t : times) {
               NowPlaying.Line ln=text.indexOf(60)>=0?enhancedLine(t,text):line(t,text);
               long[] wt=ln.wordTimes();
               if(wt!=null)for(int j=0;j<wt.length;j++)wt[j]=Math.max(0L,wt[j]-offset);
               out.add(new NowPlaying.Line(Math.max(0L,t-offset),ln.text(),ln.words(),wt));
            }
         }
      }

      out.sort((a, b) -> Long.compare(a.timeMs(), b.timeMs()));
      return out;
   }

   static NowPlaying.Line enhancedLine(long t, String text) {
      Matcher m = WORD_TAG.matcher(text);
      List<String> words = new ArrayList();
      List<Long> times = new ArrayList();
      int last = -1;

      long lastT;
      for(lastT = t; m.find(); last = m.end()) {
         if (last >= 0) {
            addWords(text.substring(last, m.start()), lastT, words, times);
         }

         lastT = Long.parseLong(m.group(1)) * 60000L + Math.round(Double.parseDouble(m.group(2).replace(':', '.')) * (double)1000.0F);
      }

      if (last >= 0) {
         addWords(text.substring(last), lastT, words, times);
      }

      String clean = WORD_TAG.matcher(text).replaceAll("").replaceAll("\\s+", " ").trim();
      if (words.isEmpty()) {
         return line(t, clean);
      } else {
         long[] wt = new long[times.size()];

         for(int i = 0; i < wt.length; ++i) {
            wt[i] = Math.max(t, (Long)times.get(i));
         }

         return new NowPlaying.Line(t, clean, (String[])words.toArray(new String[0]), wt);
      }
   }

   private static void addWords(String chunk, long time, List<String> words, List<Long> times) {
      for(String w : chunk.trim().split("\\s+")) {
         if (!w.isBlank()) {
            words.add(w);
            times.add(time);
         }
      }

   }

   public static NowPlaying.Line line(long t, String text) {
      String[] words = LyricWords.split(text);
      return new NowPlaying.Line(t, text, words);
   }

   private static String str(JsonObject o, String k) {
      if (o.has(k) && !o.get(k).isJsonNull()) {
         String v = o.get(k).getAsString();
         return v.isBlank() ? null : v;
      } else {
         return null;
      }
   }

   static String enc(String s) {
      return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
   }

   public static List<NowPlaying.Line> demo() {
      String[] text = new String[]{"Neon lights across a frozen sky", "every block a little brighter tonight", "auction's open, put your money down", "highest bid takes the purple crown", "snow is falling on the spawner farm", "sixty four skellys safe from harm", "pay me once and I will pay you twice", "if you win the gamble, that's the price", "time is ticking, only ten to go", "sold to you in the falling snow"};
      List<NowPlaying.Line> l = new ArrayList();
      long t = 1500L;

      for(String s : text) {
         l.add(line(t, s));
         t += 3400L;
      }

      l.add(line(t, ""));
      return l;
   }
}
