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

   public RadioPlayer(String streamUrl) {
      this.streamUrl = streamUrl;
   }

   public boolean isPlaying() {
      return this.isPlaying;
   }

   public void setAutoReconnect(boolean v) {
      this.autoReconnect = v;
   }

   public void setOnDisconnected(Runnable r) {
      this.onDisconnected = r;
   }

   public void run() {
      Thread.currentThread().setContextClassLoader(this.getClass().getClassLoader());
      this.isPlaying = true;
      HttpURLConnection conn = null;

      try {
         URL url = URI.create(this.streamUrl).toURL();
         conn = (HttpURLConnection)url.openConnection();
         conn.setConnectTimeout(8000);
         conn.setReadTimeout(8000);
         conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
         conn.setInstanceFollowRedirects(true);
         conn.connect();

         try {
            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
               System.err.println("[RadioMod] Nieoczekiwany kod odpowiedzi: " + responseCode);
            }
         } catch (IOException e) {
            System.err.println("[RadioMod] Błąd sprawdzania kodu odpowiedzi: " + e.getMessage());
         }

         InputStream rawStream = conn.getInputStream();

         try {
            BufferedInputStream bufferedStream = new BufferedInputStream(rawStream);

            try {
               AudioInputStream in = AudioSystem.getAudioInputStream(bufferedStream);
               AudioFormat baseFormat = in.getFormat();
               float sampleRate = baseFormat.getSampleRate();
               if (sampleRate == -1.0F || sampleRate <= 0.0F) {
                  sampleRate = 44100.0F;
                  System.out.println("[RadioMod] SampleRate nie określony, używam 44100 Hz.");
               }

               int channels = baseFormat.getChannels();
               if (channels == -1 || channels <= 0) {
                  channels = 2;
               }

               AudioFormat decodedFormat = new AudioFormat(Encoding.PCM_SIGNED, sampleRate, 16, channels, channels * 2, sampleRate, false);
               AudioInputStream decodedInputStream = AudioSystem.getAudioInputStream(decodedFormat, in);
               DataLine.Info info = new DataLine.Info(SourceDataLine.class, decodedFormat);
               this.dataLine = (SourceDataLine)AudioSystem.getLine(info);
               this.dataLine.open(decodedFormat);
               this.dataLine.start();
               this.updateVolumeControl();
               byte[] buffer = new byte[4096];

               int bytesRead;
               while(this.isPlaying && (bytesRead = decodedInputStream.read(buffer, 0, buffer.length)) != -1) {
                  this.dataLine.write(buffer, 0, bytesRead);
               }

               this.dataLine.drain();
               this.dataLine.stop();
               this.dataLine.close();
               decodedInputStream.close();
            } catch (Throwable var25) {
               try {
                  bufferedStream.close();
               } catch (Throwable var23) {
                  var25.addSuppressed(var23);
               }

               throw var25;
            }

            bufferedStream.close();
         } catch (Throwable var26) {
            if (rawStream != null) {
               try {
                  rawStream.close();
               } catch (Throwable var22) {
                  var26.addSuppressed(var22);
               }
            }

            throw var26;
         }

         if (rawStream != null) {
            rawStream.close();
         }
      } catch (Exception e) {
         if (this.isPlaying && this.autoReconnect) {
            System.err.println("[RadioMod] Strumień urwany, próba reconnectu: " + e.getMessage());
            this.reconnectWithBackoff();
         } else {
            System.err.println("[RadioMod] Strumień zakończony: " + e.getMessage());
         }
      } finally {
         this.isPlaying = false;
         if (conn != null) {
            conn.disconnect();
         }

      }

   }

   private void reconnectWithBackoff() {
      int[] delays = new int[]{2000, 5000, 15000};
      int attempt = 0;

      while(true) {
         if (attempt < delays.length && this.isPlaying) {
            label104: {
               try {
                  Thread.sleep((long)delays[attempt]);
               } catch (InterruptedException var21) {
                  Thread.currentThread().interrupt();
                  break label104;
               }

               if (this.isPlaying) {
                  System.out.println("[RadioMod] Reconnect próba " + (attempt + 1) + "/" + delays.length + "...");
                  HttpURLConnection conn = null;

                  try {
                     URL url = URI.create(this.streamUrl).toURL();
                     conn = (HttpURLConnection)url.openConnection();
                     conn.setConnectTimeout(8000);
                     conn.setReadTimeout(8000);
                     conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
                     conn.setInstanceFollowRedirects(true);
                     conn.connect();
                     InputStream rawStream = conn.getInputStream();

                     try {
                        BufferedInputStream bufferedStream = new BufferedInputStream(rawStream);

                        try {
                           AudioInputStream in = AudioSystem.getAudioInputStream(bufferedStream);
                           AudioFormat baseFormat = in.getFormat();
                           float sampleRate = baseFormat.getSampleRate();
                           if (sampleRate == -1.0F || sampleRate <= 0.0F) {
                              sampleRate = 44100.0F;
                           }

                           int channels = baseFormat.getChannels();
                           if (channels == -1 || channels <= 0) {
                              channels = 2;
                           }

                           AudioFormat decodedFormat = new AudioFormat(Encoding.PCM_SIGNED, sampleRate, 16, channels, channels * 2, sampleRate, false);
                           AudioInputStream decodedInputStream = AudioSystem.getAudioInputStream(decodedFormat, in);
                           DataLine.Info info = new DataLine.Info(SourceDataLine.class, decodedFormat);
                           this.dataLine = (SourceDataLine)AudioSystem.getLine(info);
                           this.dataLine.open(decodedFormat);
                           this.dataLine.start();
                           this.updateVolumeControl();
                           byte[] buffer = new byte[4096];

                           int bytesRead;
                           while(this.isPlaying && (bytesRead = decodedInputStream.read(buffer, 0, buffer.length)) != -1) {
                              this.dataLine.write(buffer, 0, bytesRead);
                           }

                           this.dataLine.drain();
                           this.dataLine.stop();
                           this.dataLine.close();
                           decodedInputStream.close();
                           conn.disconnect();
                        } catch (Throwable var18) {
                           try {
                              bufferedStream.close();
                           } catch (Throwable var17) {
                              var18.addSuppressed(var17);
                           }

                           throw var18;
                        }

                        bufferedStream.close();
                     } catch (Throwable var19) {
                        if (rawStream != null) {
                           try {
                              rawStream.close();
                           } catch (Throwable var16) {
                              var19.addSuppressed(var16);
                           }
                        }

                        throw var19;
                     }

                     if (rawStream != null) {
                        rawStream.close();
                     }

                     return;
                  } catch (Exception reconnectError) {
                     if (conn != null) {
                        conn.disconnect();
                     }

                     System.err.println("[RadioMod] Reconnect próba " + (attempt + 1) + " nieudana: " + reconnectError.getMessage());
                     ++attempt;
                     continue;
                  }
               }
            }
         }

         if (this.isPlaying) {
            System.err.println("[RadioMod] Reconnect nieudany po " + delays.length + " próbach.");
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

   public void setVolume(float volume) {
      this.currentVolume = Math.max(0.0F, Math.min(volume, 1.0F));
      this.updateVolumeControl();
   }

   private void updateVolumeControl() {
      if (this.dataLine != null && this.dataLine.isOpen() && this.dataLine.isControlSupported(Type.MASTER_GAIN)) {
         FloatControl volumeControl = (FloatControl)this.dataLine.getControl(Type.MASTER_GAIN);
         float minimum = volumeControl.getMinimum();
         float maximum = volumeControl.getMaximum();
         float db = this.currentVolume == 0.0F ? minimum : (float)(Math.log10((double)this.currentVolume) * (double)20.0F);
         db = Math.max(minimum, Math.min(db, maximum));
         volumeControl.setValue(db);
      }

   }

   public static String fetchCurrentSong(String streamUrl) {
      HttpURLConnection conn = null;

      try {
         try {
            InputStream is;
            label284: {
               String var12;
               label285: {
                  URL url = URI.create(streamUrl).toURL();
                  conn = (HttpURLConnection)url.openConnection();
                  conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
                  conn.setRequestProperty("Icy-MetaData", "1");
                  conn.setConnectTimeout(5000);
                  conn.setReadTimeout(5000);
                  conn.connect();
                  int metaInt = conn.getHeaderFieldInt("icy-metaint", 0);
                  if (metaInt == 0) {
                     Object var22 = null;
                     return (String)var22;
                  }

                  is = conn.getInputStream();

                  Object var7;
                  try {
                     int bytesToSkip = metaInt;

                     while(bytesToSkip > 0) {
                        long skipped = is.skip((long)bytesToSkip);
                        if (skipped <= 0L) {
                           if (is.read() == -1) {
                              break;
                           }

                           --bytesToSkip;
                        } else {
                           bytesToSkip = (int)((long)bytesToSkip - skipped);
                        }
                     }

                     int metaLen = is.read() * 16;
                     if (metaLen > 0 && metaLen <= 4096) {
                        byte[] metaData = new byte[metaLen];

                        int read;
                        for(int bytesRead = 0; bytesRead < metaLen; bytesRead += read) {
                           read = is.read(metaData, bytesRead, metaLen - bytesRead);
                           if (read == -1) {
                              break;
                           }
                        }

                        String metaString = new String(metaData, StandardCharsets.UTF_8);
                        int start = metaString.indexOf("StreamTitle='");
                        if (start == -1) {
                           break label284;
                        }

                        start += 13;
                        int end = metaString.indexOf("';", start);
                        if (end == -1) {
                           break label284;
                        }

                        var12 = metaString.substring(start, end).trim();
                        break label285;
                     }

                     var7 = null;
                  } catch (Throwable var19) {
                     if (is != null) {
                        try {
                           is.close();
                        } catch (Throwable var18) {
                           var19.addSuppressed(var18);
                        }
                     }

                     throw var19;
                  }

                  if (is != null) {
                     is.close();
                  }

                  return (String)var7;
               }

               if (is != null) {
                  is.close();
               }

               return var12;
            }

            if (is != null) {
               is.close();
               return null;
            }
         } catch (Exception var20) {
         }

         return null;
      } finally {
         if (conn != null) {
            conn.disconnect();
         }

      }
   }
}
