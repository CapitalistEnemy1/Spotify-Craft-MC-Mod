package net.anonbot.radiomod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.neonlyrics.gui.RadioCompat;
import dev.neonlyrics.lyrics.SpotifyClient;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class RadioModClient implements ClientModInitializer {
   private static RadioModClient INSTANCE;
   private static KeyMapping toggleRadioKey;
   private static final ExecutorService RADIO_EXECUTOR = Executors.newCachedThreadPool((var0) -> {
      Thread var1 = new Thread(var0, "RadioMod-Worker");
      var1.setDaemon(true);
      return var1;
   });
   public static final HttpClient HTTP_CLIENT;
   private RadioPlayer currentPlayer = null;
   private float globalVolume = 0.5F;
   private boolean showToast = true;
   private boolean showActionBar = true;
   private int toastDuration = 5;
   private int toastSize = 1;
   private boolean autoReconnect = true;
   private final LinkedList<String> songHistory = new LinkedList();
   private static final int MAX_HISTORY = 20;
   private final List<String> blacklist = new ArrayList();
   private String currentStationName = "";
   private String currentStationUrl = "";
   private String currentStationFavicon = "";
   private String lastSongName = "";
   private volatile String currentArtworkUrl = null;
   private int tickCounter = 0;
   public static final Identifier FALLBACK_ICON;
   private static final Map<String, Optional<Identifier>> iconCache;
   private static final Set<String> downloadingIcons;
   private static final Map<String, Integer> iconFailures;
   private static final Map<String, Long> iconFailureTime;
   private static final int MAX_ICON_RETRIES = 3;
   private static final long COOLDOWN_RETRY_MS = 60000L;
   private static final long COOLDOWN_MAXED_MS = 300000L;
   private final List<FavoriteStation> favorites = new ArrayList();

   public static String t(String var0, String var1) {
      if (Minecraft.getInstance() != null && Minecraft.getInstance().options != null) {
         return Minecraft.getInstance().options.languageCode.equals("pl_pl") ? var0 : var1;
      } else {
         return var1;
      }
   }

   public static Component tc(String var0, String var1) {
      return Component.literal(t(var0, var1));
   }

   public static Identifier getIcon(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         if (!var0.startsWith("http://") && !var0.startsWith("https://")) {
            return null;
         } else {
            Optional var1 = (Optional)iconCache.get(var0);
            if (var1 != null) {
               return (Identifier)var1.orElse((Object)null);
            } else {
               Integer var2 = (Integer)iconFailures.get(var0);
               if (var2 != null) {
                  Long var3 = (Long)iconFailureTime.get(var0);
                  long var4 = System.currentTimeMillis() - (var3 != null ? var3 : 0L);
                  if (var2 >= 3) {
                     if (var4 < 300000L) {
                        return null;
                     }

                     iconFailures.remove(var0);
                     iconFailureTime.remove(var0);
                  } else if (var4 < 60000L) {
                     return null;
                  }
               }

               if (downloadingIcons.contains(var0)) {
                  return null;
               } else {
                  downloadingIcons.add(var0);
                  RADIO_EXECUTOR.submit(() -> {
                     try {
                        URL iconUrl = URI.create(var0).toURL();
                        HttpURLConnection connection = (HttpURLConnection)iconUrl.openConnection();
                        connection.setConnectTimeout(5000);
                        connection.setReadTimeout(5000);
                        connection.setRequestProperty("User-Agent", "Mozilla/5.0");
                        int var3 = connection.getResponseCode();
                        InputStream var4 = connection.getInputStream();

                        label54: {
                           try {
                              BufferedImage var5 = ImageIO.read(var4);
                              if (var5 == null) {
                                 iconCache.put(var0, Optional.empty());
                                 iconFailures.remove(var0);
                                 iconFailureTime.remove(var0);
                                 downloadingIcons.remove(var0);
                                 System.err.println("[RadioMod] ImageIO nie rozpoznal formatu: " + var0);
                                 break label54;
                              }

                              int var6 = var5.getWidth();
                              int var7 = var5.getHeight();
                              ByteArrayOutputStream var8 = new ByteArrayOutputStream();
                              ImageIO.write(var5, "png", var8);
                              NativeImage var9 = NativeImage.read(new ByteArrayInputStream(var8.toByteArray()));
                              Minecraft.getInstance().execute(() -> {
                                 DynamicTexture texture = new DynamicTexture(() -> "radiomod_icon", var9);
                                 String hash = UUID.nameUUIDFromBytes(var0.getBytes(StandardCharsets.UTF_8)).toString().replace("-", "");
                                 Identifier iconId = Identifier.fromNamespaceAndPath("radiomod", "icon_" + hash);
                                 Minecraft.getInstance().getTextureManager().register(iconId, texture);
                                 iconCache.put(var0, Optional.of(iconId));
                                 iconFailures.remove(var0);
                                 iconFailureTime.remove(var0);
                                 downloadingIcons.remove(var0);
                              });
                           } catch (Throwable var11) {
                              if (var4 != null) {
                                 try {
                                    var4.close();
                                 } catch (Throwable var10) {
                                    var11.addSuppressed(var10);
                                 }
                              }

                              throw var11;
                           }

                           if (var4 != null) {
                              var4.close();
                           }

                           return;
                        }

                        if (var4 != null) {
                           var4.close();
                        }

                     } catch (Exception var12) {
                        downloadingIcons.remove(var0);
                        iconFailures.merge(var0, 1, Integer::sum);
                        iconFailureTime.put(var0, System.currentTimeMillis());
                        System.err.println("[RadioMod] Blad pobierania obrazka [" + var0 + "]: " + var12.getMessage());
                     }
                  });
                  return null;
               }
            }
         }
      } else {
         return null;
      }
   }

   public static String fetchArtworkUrl(String var0) {
      if (var0 != null && !var0.isBlank()) {
         try {
            int var2 = var0.indexOf(" - ");
            String var1;
            if (var2 > 0) {
               String var3 = var0.substring(0, var2).trim();
               String var4 = var0.substring(var2 + 3).trim();
               var1 = var3 + " " + var4;
            } else {
               var1 = var0.trim();
            }

            String var24 = URLEncoder.encode(var1, StandardCharsets.UTF_8);
            String var25 = "https://itunes.apple.com/search?term=" + var24 + "&media=music&limit=1";
            URL var5 = URI.create(var25).toURL();
            HttpURLConnection var6 = (HttpURLConnection)var5.openConnection();
            var6.setConnectTimeout(5000);
            var6.setReadTimeout(5000);
            var6.setRequestProperty("User-Agent", "Mozilla/5.0");
            int var7 = var6.getResponseCode();

            Object var26;
            try {
               InputStream var8 = var6.getInputStream();

               label179: {
                  label180: {
                     String var14;
                     try {
                        String var9 = new String(var8.readAllBytes(), StandardCharsets.UTF_8);
                        JsonObject var10 = JsonParser.parseString(var9).getAsJsonObject();
                        JsonArray var11 = var10.getAsJsonArray("results");
                        if (var11 == null || var11.size() == 0) {
                           var26 = null;
                           break label179;
                        }

                        JsonObject var12 = var11.get(0).getAsJsonObject();
                        if (!var12.has("artworkUrl100")) {
                           break label180;
                        }

                        String var13 = var12.get("artworkUrl100").getAsString().replace("100x100bb", "600x600bb");
                        var14 = var13;
                     } catch (Throwable var21) {
                        if (var8 != null) {
                           try {
                              var8.close();
                           } catch (Throwable var20) {
                              var21.addSuppressed(var20);
                           }
                        }

                        throw var21;
                     }

                     if (var8 != null) {
                        var8.close();
                     }

                     return var14;
                  }

                  if (var8 != null) {
                     var8.close();
                  }

                  return null;
               }

               if (var8 != null) {
                  var8.close();
               }
            } finally {
               var6.disconnect();
            }

            return (String)var26;
         } catch (Exception var23) {
            System.err.println("[RadioMod] Blad fetchArtworkUrl dla \"" + var0 + "\": " + var23.getMessage());
            return null;
         }
      } else {
         return null;
      }
   }

   public String getCurrentArtworkUrl() {
      return this.currentArtworkUrl;
   }

   public RadioModClient() {
      INSTANCE = this;
   }

   public static RadioModClient getInstance() {
      return INSTANCE;
   }

   public String getLastSongName() {
      return this.lastSongName;
   }

   public boolean isAutoReconnect() {
      return this.autoReconnect;
   }

   public void setAutoReconnect(boolean var1) {
      this.autoReconnect = var1;
      this.saveConfig();
   }

   public void onInitializeClient() {
      this.loadConfig();
      toggleRadioKey = new KeyMapping("Otwórz Menu Radia", Type.KEYBOARD, 82, Category.MISC);
      ClientTickEvents.END_CLIENT_TICK.register((ClientTickEvents.EndTick)(var1) -> {
         while(toggleRadioKey.consumeClick()) {
            if (RadioCompat.screen(var1) == null) {
               RadioCompat.setScreen(var1, new RadioScreen(this));
            }
         }

         if (this.currentPlayer != null && this.currentPlayer.isPlaying()) {
            ++this.tickCounter;
            if (this.tickCounter >= 200) {
               this.tickCounter = 0;
               if (this.showToast || this.showActionBar) {
                  this.checkCurrentSong();
               }
            }
         }

      });
   }

   public void playStation(String var1, String var2, String var3) {
      if (var2 != null && (var2.startsWith("http://") || var2.startsWith("https://"))) {
         this.stopRadio();
         SpotifyClient.pauseForRadio();
         this.currentStationName = var1;
         this.currentStationUrl = var2;
         this.currentStationFavicon = var3;
         this.lastSongName = null;
         this.currentArtworkUrl = null;
         this.tickCounter = 190;
         this.currentPlayer = new RadioPlayer(var2);
         this.currentPlayer.setVolume(this.globalVolume);
         this.currentPlayer.setAutoReconnect(this.autoReconnect);
         RadioPlayer var4 = this.currentPlayer;
         this.currentPlayer.setOnDisconnected(() -> Minecraft.getInstance().execute(() -> {
               if (this.currentPlayer == var4 && !var4.isPlaying()) {
                  this.currentStationUrl = "";
                  this.currentStationName = "";
                  this.currentStationFavicon = "";
                  this.lastSongName = "";
                  this.currentArtworkUrl = null;
                  if (Minecraft.getInstance().player != null) {
                     RadioCompat.setOverlayMessage(Minecraft.getInstance().gui, tc("§cUtracono połączenie ze stacją", "§cLost connection to station"), false);
                  }
               }

            }));
         RADIO_EXECUTOR.submit(this.currentPlayer);
         if (Minecraft.getInstance().player != null) {
            RadioCompat.setOverlayMessage(Minecraft.getInstance().gui, tc("§eŁączenie z nową stacją...", "§eConnecting to new station..."), false);
         }

      }
   }

   public void stopRadio() {
      if (this.currentPlayer != null && this.currentPlayer.isPlaying()) {
         this.currentPlayer.stopRadio();
         this.currentStationUrl = "";
         this.lastSongName = "";
         this.currentArtworkUrl = null;
         if (Minecraft.getInstance().player != null) {
            RadioCompat.setOverlayMessage(Minecraft.getInstance().gui, tc("§cRadio wyłączone", "§cRadio stopped"), false);
         }
      }

   }

   public float getVolume() {
      return this.globalVolume;
   }

   public void setVolume(float var1) {
      this.globalVolume = var1;
      if (this.currentPlayer != null && this.currentPlayer.isPlaying()) {
         this.currentPlayer.setVolume(var1);
      }

   }

   public boolean isShowToast() {
      return this.showToast;
   }

   public void setShowToast(boolean var1) {
      this.showToast = var1;
      this.saveConfig();
   }

   public boolean isShowActionBar() {
      return this.showActionBar;
   }

   public void setShowActionBar(boolean var1) {
      this.showActionBar = var1;
      this.saveConfig();
   }

   public int getToastDuration() {
      return this.toastDuration;
   }

   public void setToastDuration(int var1) {
      this.toastDuration = var1;
      this.saveConfig();
   }

   public int getToastSize() {
      return this.toastSize;
   }

   public void setToastSize(int var1) {
      this.toastSize = var1;
      this.saveConfig();
   }

   public LinkedList<String> getSongHistory() {
      return this.songHistory;
   }

   public List<String> getBlacklist() {
      return this.blacklist;
   }

   public boolean isFavorite(String var1) {
      return this.favorites.stream().anyMatch((var1x) -> var1x.url.equals(var1));
   }

   public void toggleFavorite(String var1, String var2, String var3) {
      if (this.isFavorite(var2)) {
         this.favorites.removeIf((var1x) -> var1x.url.equals(var2));
      } else {
         this.favorites.add(new FavoriteStation(var1, var2, var3));
      }

      this.saveConfig();
   }

   public List<FavoriteStation> getFavorites() {
      return this.favorites;
   }

   private boolean isBlacklisted(String var1) {
      String var2 = var1.toLowerCase();
      return this.blacklist.stream().anyMatch((var1x) -> var2.contains(var1x.toLowerCase()));
   }

   private String formatSongTitle(String var1) {
      if (var1 != null && !var1.isEmpty()) {
         long var2 = var1.chars().filter(Character::isUpperCase).count();
         long var4 = var1.chars().filter(Character::isLetter).count();
         if (var4 > 0L && (double)var2 / (double)var4 > 0.6) {
            String[] var6 = var1.toLowerCase().split(" ");
            StringBuilder var7 = new StringBuilder();

            for(String var11 : var6) {
               if (!var11.isEmpty()) {
                  var7.append(Character.toUpperCase(var11.charAt(0))).append(var11.substring(1)).append(" ");
               }
            }

            return var7.toString().trim();
         } else {
            return var1;
         }
      } else {
         return var1;
      }
   }

   private void checkCurrentSong() {
      String var1 = this.currentStationFavicon;
      String var2 = this.currentStationName;
      String var3 = this.currentStationUrl;
      RADIO_EXECUTOR.submit(() -> {
         String var4 = RadioPlayer.fetchCurrentSong(var3);
         if (var4 != null) {
            String var5 = var4.trim().isEmpty() ? t("Audycja na żywo / Reklama", "Live stream / AD") : var4.trim();
            String var6 = this.formatSongTitle(var5);
            if (!var6.equals(this.lastSongName)) {
               this.lastSongName = var6;
               if (!var6.equals(t("Audycja na żywo / Reklama", "Live stream / AD"))) {
                  this.songHistory.remove(var6);
                  this.songHistory.addFirst(var6);
                  if (this.songHistory.size() > 20) {
                     this.songHistory.removeLast();
                  }
               }

               if (this.isBlacklisted(var6)) {
                  return;
               }

               this.currentArtworkUrl = null;
               RADIO_EXECUTOR.submit(() -> {
                  String artwork = fetchArtworkUrl(var6);
                  if (var6.equals(this.lastSongName)) {
                     this.currentArtworkUrl = artwork;
                     if (artwork != null) {
                        getIcon(artwork);
                     }
                  }

               });
               Minecraft.getInstance().execute(() -> {
                  if (this.showToast) {
                     RadioCompat.getToastManager(Minecraft.getInstance()).addToast(new RadioToast(var2, var6, this.toastDuration, var1, this, this.toastSize));
                  }

                  if (this.showActionBar && Minecraft.getInstance().player != null) {
                     RadioCompat.setOverlayMessage(Minecraft.getInstance().gui, Component.literal("§b♪ " + var6), false);
                  }

               });
            }
         }

      });
   }

   public void saveConfig() {
      try {
         Path var1 = Path.of(Minecraft.getInstance().gameDirectory.getAbsolutePath(), "config", "radiomod.json");
         Files.createDirectories(var1.getParent());
         JsonObject var2 = new JsonObject();
         var2.addProperty("volume", this.globalVolume);
         var2.addProperty("showToast", this.showToast);
         var2.addProperty("showActionBar", this.showActionBar);
         var2.addProperty("toastDuration", this.toastDuration);
         var2.addProperty("toastSize", this.toastSize);
         var2.addProperty("autoReconnect", this.autoReconnect);
         JsonArray var3 = new JsonArray();

         for(FavoriteStation var5 : this.favorites) {
            JsonObject var6 = new JsonObject();
            var6.addProperty("name", var5.name);
            var6.addProperty("url", var5.url);
            var6.addProperty("favicon", var5.favicon);
            var3.add(var6);
         }

         var2.add("favorites", var3);
         JsonArray var8 = new JsonArray();

         for(String var10 : this.blacklist) {
            var8.add(var10);
         }

         var2.add("blacklist", var8);
         Files.writeString(var1, var2.toString());
      } catch (Exception var7) {
         System.err.println("[RadioMod] Blad zapisu konfiguracji: " + var7.getMessage());
      }

   }

   private void loadConfig() {
      try {
         Path var1 = Path.of(Minecraft.getInstance().gameDirectory.getAbsolutePath(), "config", "radiomod.json");
         if (Files.exists(var1, new LinkOption[0])) {
            JsonObject var2 = JsonParser.parseString(Files.readString(var1)).getAsJsonObject();
            if (var2.has("volume")) {
               this.globalVolume = var2.get("volume").getAsFloat();
            }

            if (var2.has("showToast")) {
               this.showToast = var2.get("showToast").getAsBoolean();
            }

            if (var2.has("showActionBar")) {
               this.showActionBar = var2.get("showActionBar").getAsBoolean();
            }

            if (var2.has("toastDuration")) {
               this.toastDuration = var2.get("toastDuration").getAsInt();
            }

            if (var2.has("toastSize")) {
               this.toastSize = var2.get("toastSize").getAsInt();
            }

            if (var2.has("autoReconnect")) {
               this.autoReconnect = var2.get("autoReconnect").getAsBoolean();
            }

            this.favorites.clear();
            if (var2.has("favorites")) {
               for(JsonElement var4 : var2.getAsJsonArray("favorites")) {
                  JsonObject var5 = var4.getAsJsonObject();
                  String var6 = var5.has("name") ? var5.get("name").getAsString() : "Nieznana";
                  String var7 = var5.has("url") ? var5.get("url").getAsString() : "";
                  String var8 = var5.has("favicon") ? var5.get("favicon").getAsString() : "";
                  if (!var7.isEmpty()) {
                     this.favorites.add(new FavoriteStation(var6, var7, var8));
                  }
               }
            }

            this.blacklist.clear();
            if (var2.has("blacklist")) {
               for(JsonElement var11 : var2.getAsJsonArray("blacklist")) {
                  this.blacklist.add(var11.getAsString());
               }
            } else {
               this.blacklist.add("reklama");
               this.blacklist.add("audycja na żywo");
               this.blacklist.add("ad");
            }
         }
      } catch (Exception var9) {
         System.err.println("[RadioMod] Blad odczytu konfiguracji: " + var9.getMessage());
      }

   }

   static {
      HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).executor(RADIO_EXECUTOR).build();
      FALLBACK_ICON = Identifier.fromNamespaceAndPath("radio-mod", "icon.png");
      iconCache = new ConcurrentHashMap();
      downloadingIcons = Collections.newSetFromMap(new ConcurrentHashMap());
      iconFailures = new ConcurrentHashMap();
      iconFailureTime = new ConcurrentHashMap();
   }

   public String getCurrentStationName() {
      return this.currentStationName;
   }

   public boolean isRadioPlaying() {
      return this.currentPlayer != null ? this.currentPlayer.isPlaying() : false;
   }

   public static class FavoriteStation {
      public String name;
      public String url;
      public String favicon;

      public FavoriteStation(String var1, String var2, String var3) {
         this.name = var1;
         this.url = var2;
         this.favicon = var3;
      }
   }
}
