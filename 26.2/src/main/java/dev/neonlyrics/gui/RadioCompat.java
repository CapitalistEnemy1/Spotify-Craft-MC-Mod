package dev.neonlyrics.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class RadioCompat {
   public static Screen screen(Minecraft var0) {
      return var0.gui.screen();
   }

   public static void setScreen(Minecraft var0, Screen var1) {
      var0.gui.setScreen(var1);
   }

   public static ToastManager getToastManager(Minecraft var0) {
      return var0.gui.toastManager();
   }

   public static void setOverlayMessage(Gui var0, Component var1, boolean var2) {
      var0.hud.setOverlayMessage(var1, var2);
   }
}
