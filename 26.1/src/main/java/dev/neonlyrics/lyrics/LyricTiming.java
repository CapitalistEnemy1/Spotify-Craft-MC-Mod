package dev.neonlyrics.lyrics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class LyricTiming {
   public final long[][] wordStart;
   public final double beatMs;
   public final double beatPhase;
   public final float confidence;
   public final float sylPerSec;
   private static final Map<List<NowPlaying.Line>, LyricTiming> CACHE = Collections.synchronizedMap(new IdentityHashMap());

   private LyricTiming(long[][] ws, double beat, double phase, float conf, float sps) {
      this.wordStart = ws;
      this.beatMs = beat;
      this.beatPhase = phase;
      this.confidence = conf;
      this.sylPerSec = sps;
   }

   public static LyricTiming of(List<NowPlaying.Line> lines) {
      if (lines != null && !lines.isEmpty()) {
         LyricTiming t = (LyricTiming)CACHE.get(lines);
         if (t == null) {
            t = build(lines);
            if (CACHE.size() > 20) {
               CACHE.clear();
            }

            CACHE.put(lines, t);
         }

         return t;
      } else {
         return null;
      }
   }

   static float weight(String w) {
      float s = (float)NowPlaying.syllables(w);
      char last = w.charAt(w.length() - 1);
      if (last == ',' || last == '.' || last == '!' || last == '?' || last == ')') {
         s += 0.6F;
      }

      return s;
   }

   private static long nextStart(List<NowPlaying.Line> lines, int i) {
      return i + 1 < lines.size() ? ((NowPlaying.Line)lines.get(i + 1)).timeMs() : ((NowPlaying.Line)lines.get(i)).timeMs() + 5000L;
   }

   private static LyricTiming build(List<NowPlaying.Line> lines) {
      int n = lines.size();
      List<Float> rates = new ArrayList();

      for(int i = 0; i < n; ++i) {
         NowPlaying.Line l = (NowPlaying.Line)lines.get(i);
         if (l.words().length >= 3) {
            long gap = nextStart(lines, i) - l.timeMs();
            if (gap >= 900L && gap <= 9000L) {
               float syl = 0.0F;

               for(String w : l.words()) {
                  syl += weight(w);
               }

               rates.add(syl / ((float)gap * 0.85F / 1000.0F));
            }
         }
      }

      float sps = 4.0F;
      if (!rates.isEmpty()) {
         Collections.sort(rates);
         sps = (Float)rates.get(rates.size() / 2);
      }

      sps = Math.max(2.2F, Math.min(8.0F, sps));
      List<Long> starts = new ArrayList();

      for(NowPlaying.Line l : lines) {
         if (!l.text().isBlank()) {
            starts.add(l.timeMs());
         }
      }

      double bestBeat = (double)0.0F;
      double bestPhase = (double)0.0F;
      float bestScore = 0.0F;
      if (starts.size() >= 6) {
         for(double bpm = (double)60.0F; bpm <= (double)180.0F; bpm += (double)0.25F) {
            double p = (double)60000.0F / bpm;
            double sx = (double)0.0F;
            double sy = (double)0.0F;

            for(long t : starts) {
               double a = (Math.PI * 2D) * ((double)t % p) / p;
               sx += Math.cos(a);
               sy += Math.sin(a);
            }

            float r = (float)(Math.sqrt(sx * sx + sy * sy) / (double)starts.size());
            float pref = bpm >= (double)80.0F && bpm <= (double)150.0F ? 1.0F : 0.93F;
            if (r * pref > bestScore) {
               bestScore = r * pref;
               bestBeat = p;
               double ang = Math.atan2(sy, sx);
               if (ang < (double)0.0F) {
                  ang += (Math.PI * 2D);
               }

               bestPhase = ang / (Math.PI * 2D) * p;
            }
         }
      }

      boolean useGrid = bestScore >= 0.45F && bestBeat > (double)0.0F;
      long[][] ws = new long[n][];

      for(int i = 0; i < n; ++i) {
         NowPlaying.Line l = (NowPlaying.Line)lines.get(i);
         String[] words = l.words();
         ws[i] = new long[words.length];
         if (words.length != 0) {
            if (l.wordTimes() != null && l.wordTimes().length == words.length) {
               ws[i] = (long[])l.wordTimes().clone();
            } else {
               long start = l.timeMs();
               long gap = Math.min(nextStart(lines, i) - start, 7000L);
               float total = 0.0F;

               for(String w : words) {
                  total += weight(w);
               }

               double dur = Math.min((double)gap * 0.92, Math.max((double)300.0F, (double)(total / sps) * (double)1000.0F));
               double acc = (double)0.0F;
               double grid = (double)0.0F;
               if (useGrid) {
                  double perWord = dur / (double)words.length;
                  grid = perWord < bestBeat / (double)2.0F * (double)0.75F ? bestBeat / (double)4.0F : bestBeat / (double)2.0F;
               }

               long prev = start - 40L;

               for(int k = 0; k < words.length; ++k) {
                  double t = (double)start + acc / (double)total * dur;
                  if (k == 0) {
                     t = (double)start;
                  } else if (grid > (double)0.0F) {
                     double rel = t - bestPhase;
                     double snapped = bestPhase + (double)Math.round(rel / grid) * grid;
                     if (Math.abs(snapped - t) < grid * 0.6) {
                        t = snapped;
                     }
                  }

                  long ti = Math.max(prev + 40L, Math.round(t));
                  ti = Math.min(ti, start + (long)((double)gap * 0.97));
                  ws[i][k] = ti;
                  prev = ti;
                  acc += (double)weight(words[k]);
               }
            }
         }
      }

      return new LyricTiming(ws, useGrid ? bestBeat : (double)0.0F, bestPhase, useGrid ? Math.min(1.0F, bestScore) : 0.0F, sps);
   }

   public float wordPosition(int line, long progress, long lineEnd) {
      if (line >= 0 && line < this.wordStart.length) {
         long[] s = this.wordStart[line];
         if (s.length == 0) {
            return -1.0F;
         } else {
            int k = Arrays.binarySearch(s, progress);
            if (k < 0) {
               k = -k - 2;
            }

            if (k < 0) {
               return 0.0F;
            } else if (k >= s.length - 1) {
               long end = Math.max(s[s.length - 1] + 200L, Math.min(lineEnd, s[s.length - 1] + 900L));
               return (float)(s.length - 1) + Math.min(0.999F, (float)(progress - s[s.length - 1]) / (float)(end - s[s.length - 1]));
            } else {
               return (float)k + (float)(progress - s[k]) / (float)Math.max(1L, s[k + 1] - s[k]);
            }
         }
      } else {
         return -1.0F;
      }
   }

   public float beatPulse(long progress) {
      if (this.beatMs <= (double)0.0F) {
         return 0.0F;
      } else {
         double ph = (((double)progress - this.beatPhase) % this.beatMs + this.beatMs) % this.beatMs;
         return (float)Math.exp(-ph / (this.beatMs * 0.18)) * this.confidence;
      }
   }
}
