package net.anonbot.radiomod;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class RadioModMenuApi implements ModMenuApi {
   public ConfigScreenFactory<?> getModConfigScreenFactory() {
      return (parent) -> {
         RadioModClient instance = RadioModClient.getInstance();
         return instance == null ? null : new RadioSettingsScreen(instance, parent);
      };
   }
}
