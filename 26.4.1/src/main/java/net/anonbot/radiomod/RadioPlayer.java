package net.anonbot.radiomod;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.AudioFormat.Encoding;
import javax.sound.sampled.FloatControl.Type;

public class RadioPlayer implements Runnable {
   private String streamUrl;
   private SourceDataLine dataLine;
   private volatile boolean isPlaying = false;
   private float currentVolume = 0.5F;
   private boolean autoReconnect = true;
   private Runnable onDisconnected = null;

   public RadioPlayer(String var1) {
      this.streamUrl = var1;
   }

   public boolean isPlaying() {
      return this.isPlaying;
   }

   public void setAutoReconnect(boolean var1) {
      this.autoReconnect = var1;
   }

   public void setOnDisconnected(Runnable var1) {
      this.onDisconnected = var1;
   }

   public void run() {
      Thread.currentThread().setContextClassLoader(this.getClass().getClassLoader());
      this.isPlaying = true;
      HttpURLConnection var1 = null;

      try {
         URL var2 = URI.create(this.streamUrl).toURL();
         var1 = (HttpURLConnection)var2.openConnection();
         var1.setConnectTimeout(8000);
         var1.setReadTimeout(8000);
         var1.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
         var1.setInstanceFollowRedirects(true);
         var1.connect();

         try {
            int var3 = var1.getResponseCode();
            if (var3 != 200) {
               System.err.println("[RadioMod] Nieoczekiwany kod odpowiedzi: " + var3);
            }
         } catch (IOException var24) {
            System.err.println("[RadioMod] Błąd sprawdzania kodu odpowiedzi: " + var24.getMessage());
         }

         InputStream var29 = var1.getInputStream();

         try {
            BufferedInputStream var4 = new BufferedInputStream(var29);

            try {
               AudioInputStream var5 = AudioSystem.getAudioInputStream(var4);
               AudioFormat var6 = var5.getFormat();
               float var7 = var6.getSampleRate();
               if (var7 == -1.0F || var7 <= 0.0F) {
                  var7 = 44100.0F;
                  System.out.println("[RadioMod] SampleRate nie określony, używam 44100 Hz.");
               }

               int var8 = var6.getChannels();
               if (var8 == -1 || var8 <= 0) {
                  var8 = 2;
               }

               AudioFormat var9 = new AudioFormat(Encoding.PCM_SIGNED, var7, 16, var8, var8 * 2, var7, false);
               AudioInputStream var10 = AudioSystem.getAudioInputStream(var9, var5);
               DataLine.Info var11 = new DataLine.Info(SourceDataLine.class, var9);
               this.dataLine = (SourceDataLine)AudioSystem.getLine(var11);
               this.dataLine.open(var9);
               this.dataLine.start();
               this.updateVolumeControl();
               byte[] var12 = new byte[4096];

               int var13;
               while(this.isPlaying && (var13 = var10.read(var12, 0, var12.length)) != -1) {
                  this.dataLine.write(var12, 0, var13);
               }

               this.dataLine.drain();
               this.dataLine.stop();
               this.dataLine.close();
               var10.close();
            } catch (Throwable var25) {
               try {
                  var4.close();
               } catch (Throwable var23) {
                  var25.addSuppressed(var23);
               }

               throw var25;
            }

            var4.close();
         } catch (Throwable var26) {
            if (var29 != null) {
               try {
                  var29.close();
               } catch (Throwable var22) {
                  var26.addSuppressed(var22);
               }
            }

            throw var26;
         }

         if (var29 != null) {
            var29.close();
         }
      } catch (Exception var27) {
         if (this.isPlaying && this.autoReconnect) {
            System.err.println("[RadioMod] Strumień urwany, próba reconnectu: " + var27.getMessage());
            this.reconnectWithBackoff();
         } else {
            System.err.println("[RadioMod] Strumień zakończony: " + var27.getMessage());
         }
      } finally {
         this.isPlaying = false;
         if (var1 != null) {
            var1.disconnect();
         }

      }

   }

   private void reconnectWithBackoff() {
      int[] var1 = new int[]{2000, 5000, 15000};
      int var2 = 0;

      while(true) {
         if (var2 < var1.length && this.isPlaying) {
            label104: {
               try {
                  Thread.sleep((long)var1[var2]);
               } catch (InterruptedException var21) {
                  Thread.currentThread().interrupt();
                  break label104;
               }

               if (this.isPlaying) {
                  System.out.println("[RadioMod] Reconnect próba " + (var2 + 1) + "/" + var1.length + "...");
                  HttpURLConnection var3 = null;

                  try {
                     URL var4 = URI.create(this.streamUrl).toURL();
                     var3 = (HttpURLConnection)var4.openConnection();
                     var3.setConnectTimeout(8000);
                     var3.setReadTimeout(8000);
                     var3.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
                     var3.setInstanceFollowRedirects(true);
                     var3.connect();
                     InputStream var5 = var3.getInputStream();

                     try {
                        BufferedInputStream var6 = new BufferedInputStream(var5);

                        try {
                           AudioInputStream var7 = AudioSystem.getAudioInputStream(var6);
                           AudioFormat var8 = var7.getFormat();
                           float var9 = var8.getSampleRate();
                           if (var9 == -1.0F || var9 <= 0.0F) {
                              var9 = 44100.0F;
                           }

                           int var10 = var8.getChannels();
                           if (var10 == -1 || var10 <= 0) {
                              var10 = 2;
                           }

                           AudioFormat var11 = new AudioFormat(Encoding.PCM_SIGNED, var9, 16, var10, var10 * 2, var9, false);
                           AudioInputStream var12 = AudioSystem.getAudioInputStream(var11, var7);
                           DataLine.Info var13 = new DataLine.Info(SourceDataLine.class, var11);
                           this.dataLine = (SourceDataLine)AudioSystem.getLine(var13);
                           this.dataLine.open(var11);
                           this.dataLine.start();
                           this.updateVolumeControl();
                           byte[] var14 = new byte[4096];

                           int var15;
                           while(this.isPlaying && (var15 = var12.read(var14, 0, var14.length)) != -1) {
                              this.dataLine.write(var14, 0, var15);
                           }

                           this.dataLine.drain();
                           this.dataLine.stop();
                           this.dataLine.close();
                           var12.close();
                           var3.disconnect();
                        } catch (Throwable var18) {
                           try {
                              var6.close();
                           } catch (Throwable var17) {
                              var18.addSuppressed(var17);
                           }

                           throw var18;
                        }

                        var6.close();
                     } catch (Throwable var19) {
                        if (var5 != null) {
                           try {
                              var5.close();
                           } catch (Throwable var16) {
                              var19.addSuppressed(var16);
                           }
                        }

                        throw var19;
                     }

                     if (var5 != null) {
                        var5.close();
                     }

                     return;
                  } catch (Exception var20) {
                     if (var3 != null) {
                        var3.disconnect();
                     }

                     System.err.println("[RadioMod] Reconnect próba " + (var2 + 1) + " nieudana: " + var20.getMessage());
                     ++var2;
                     continue;
                  }
               }
            }
         }

         if (this.isPlaying) {
            System.err.println("[RadioMod] Reconnect nieudany po " + var1.length + " próbach.");
            if (this.onDisconnected != null) {
               this.onDisconnected.run();
            }
         }

         return;
      }
   }

   public void stopRadio() {
      this.isPlaying = false;
   }

   public void setVolume(float var1) {
      this.currentVolume = Math.max(0.0F, Math.min(var1, 1.0F));
      this.updateVolumeControl();
   }

   private void updateVolumeControl() {
      if (this.dataLine != null && this.dataLine.isOpen() && this.dataLine.isControlSupported(Type.MASTER_GAIN)) {
         FloatControl var1 = (FloatControl)this.dataLine.getControl(Type.MASTER_GAIN);
         float var2 = var1.getMinimum();
         float var3 = var1.getMaximum();
         float var4 = this.currentVolume == 0.0F ? var2 : (float)(Math.log10((double)this.currentVolume) * (double)20.0F);
         var4 = Math.max(var2, Math.min(var4, var3));
         var1.setValue(var4);
      }

   }

   public static String fetchCurrentSong(String var0) {
      HttpURLConnection var1 = null;

      try {
         try {
            InputStream var4;
            label284: {
               String var12;
               label285: {
                  URL var2 = URI.create(var0).toURL();
                  var1 = (HttpURLConnection)var2.openConnection();
                  var1.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
                  var1.setRequestProperty("Icy-MetaData", "1");
                  var1.setConnectTimeout(5000);
                  var1.setReadTimeout(5000);
                  var1.connect();
                  int var3 = var1.getHeaderFieldInt("icy-metaint", 0);
                  if (var3 == 0) {
                     Object var22 = null;
                     return (String)var22;
                  }

                  var4 = var1.getInputStream();

                  Object var7;
                  try {
                     int var5 = var3;

                     while(var5 > 0) {
                        long var6 = var4.skip((long)var5);
                        if (var6 <= 0L) {
                           if (var4.read() == -1) {
                              break;
                           }

                           --var5;
                        } else {
                           var5 = (int)((long)var5 - var6);
                        }
                     }

                     int var23 = var4.read() * 16;
                     if (var23 > 0 && var23 <= 4096) {
                        byte[] var24 = new byte[var23];

                        int var9;
                        for(int var8 = 0; var8 < var23; var8 += var9) {
                           var9 = var4.read(var24, var8, var23 - var8);
                           if (var9 == -1) {
                              break;
                           }
                        }

                        String var25 = new String(var24, StandardCharsets.UTF_8);
                        int var10 = var25.indexOf("StreamTitle='");
                        if (var10 == -1) {
                           break label284;
                        }

                        var10 += 13;
                        int var11 = var25.indexOf("';", var10);
                        if (var11 == -1) {
                           break label284;
                        }

                        var12 = var25.substring(var10, var11).trim();
                        break label285;
                     }

                     var7 = null;
                  } catch (Throwable var19) {
                     if (var4 != null) {
                        try {
                           var4.close();
                        } catch (Throwable var18) {
                           var19.addSuppressed(var18);
                        }
                     }

                     throw var19;
                  }

                  if (var4 != null) {
                     var4.close();
                  }

                  return (String)var7;
               }

               if (var4 != null) {
                  var4.close();
               }

               return var12;
            }

            if (var4 != null) {
               var4.close();
               return null;
            }
         } catch (Exception var20) {
         }

         return null;
      } finally {
         if (var1 != null) {
            var1.disconnect();
         }

      }
   }
}
