package com.oneitem.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oneitem.client.access.LivingEntityRenderStateAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class CurseAmethystOverlayLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
   private static final int DRAW_ORDER = 10;
   private static final int NO_TINT = -1;
   private final LivingEntityRenderer<?, S, M> parent;

   public CurseAmethystOverlayLayer(LivingEntityRenderer<?, S, M> parent) {
      super(parent);
      this.parent = parent;
   }

   public void submit(PoseStack pose, SubmitNodeCollector collector, int packedLight, S state, float yRot, float xRot) {
      LivingEntityRenderStateAccessor accessor = (LivingEntityRenderStateAccessor)state;
      if (accessor.oneitem$isCursedByAmethyst()) {
         Identifier original = this.parent.getTextureLocation(state);
         if (original != null) {
            Identifier maskedTexture = MaskedAmethystTextures.getOrCreate(original);
            renderColoredCutoutModel(this.getParentModel(), maskedTexture, pose, collector, packedLight, state, -1, 10);
         }
      }
   }
}
