package com.oneitem.client;

import com.oneitem.entity.PartialCowEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.CowRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.cow.Cow;

@Environment(EnvType.CLIENT)
public class PartialCowRenderer extends CowRenderer {
   private static final Identifier[] TEXTURES = new Identifier[]{
      Identifier.fromNamespaceAndPath("oneitem", "textures/entity/cold_cow_018.png"),
      Identifier.fromNamespaceAndPath("oneitem", "textures/entity/temperate_cow_018.png"),
      Identifier.fromNamespaceAndPath("oneitem", "textures/entity/warm_cow_018.png")
   };

   public PartialCowRenderer(Context ctx) {
      super(ctx);
   }

   public CowRenderState createRenderState() {
      return new PartialCowRenderState();
   }

   public void extractRenderState(Cow entity, CowRenderState state, float partialTick) {
      super.extractRenderState(entity, state, partialTick);
      if (entity instanceof PartialCowEntity partial && state instanceof PartialCowRenderState ps) {
         ps.textureVariant = partial.getTextureVariant();
      }
   }

   public Identifier getTextureLocation(CowRenderState state) {
      if (state instanceof PartialCowRenderState ps) {
         int idx = Math.floorMod(ps.textureVariant, TEXTURES.length);
         return TEXTURES[idx];
      } else {
         return super.getTextureLocation(state);
      }
   }
}
