package net.anonbot.radiomod;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class RadioModMenuApi implements ModMenuApi {
   public ConfigScreenFactory<?> getModConfigScreenFactory() {
      return (var0) -> {
         RadioModClient var1 = RadioModClient.getInstance();
         return var1 == null ? null : new RadioSettingsScreen(var1, var0);
      };
   }
}
