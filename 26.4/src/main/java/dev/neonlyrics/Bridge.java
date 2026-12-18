package dev.neonlyrics;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundEvent;

public class Bridge extends TextureProvider2d {
   private NativeImage pixels;
   private TextureManager tm;
   private Identifier id;

   public static boolean left(MouseButtonInfo var0) {
      return var0 != null && var0.button() == 0;
   }

   public Bridge(Supplier<String> var1, NativeImage var2) {
      this.pixels = var2;
   }

   public void setPixels(NativeImage var1) {
      this.pixels.close();
      this.pixels = var1;
   }

   public void upload() {
      this.tm.registerProvider(this.id, this);
   }

   public static void register(TextureManager var0, Identifier var1, Bridge var2) {
      var2.tm = var0;
      var2.id = var1;
      var2.upload();
   }

   public TextureContents prepareState(ResourceManager var1, Identifier var2) {
      NativeImage var3 = new NativeImage(this.pixels.getWidth(), this.pixels.getHeight(), false);
      var3.copyFrom(this.pixels);
      return new TextureContents(var3, (TextureMetadataSection)null);
   }

   public static RenderPipeline quads() {
      return RenderPipelines.debugPrimitive(new RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, (OitStage)null));
   }

   public static void overlay(Gui var0, Component var1, boolean var2) {
      var0.hud.setOverlayMessage(var1, var2);
   }

   public static void setScreen(Minecraft var0, Screen var1) {
      var0.gui.setScreen(var1);
   }

   public static SimpleSoundInstance sound(SoundEvent var0, float var1, float var2) {
      return SimpleSoundInstance.forUI(Holder.direct(var0), var1, var2);
   }
}
