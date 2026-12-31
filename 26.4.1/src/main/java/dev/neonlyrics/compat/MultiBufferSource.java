package dev.neonlyrics.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

public interface MultiBufferSource {
   VertexConsumer getBuffer(RenderType var1);

   public interface BufferSource extends MultiBufferSource {
      void endBatch(RenderType var1);
   }
}
