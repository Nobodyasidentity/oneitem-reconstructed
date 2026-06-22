package com.oneitem.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oneitem.client.access.LivingEntityRenderStateAccessor;
import com.oneitem.client.model.AmethystShardModel;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

@Environment(EnvType.CLIENT)
public class CurseAmethystShardLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
   private static final float SHARD_SCALE = 0.7F;
   private static final int STUCK_SHARDS_PER_CURSE = 5;
   private static final long CURSE_SEED_SALT = 427172197221L;
   private final AmethystShardModel shardModel;

   public CurseAmethystShardLayer(LivingEntityRenderer<?, S, M> parent, Context ctx) {
      super(parent);
      this.shardModel = new AmethystShardModel(ctx.bakeLayer(AmethystShardModel.LAYER_LOCATION));
   }

   public void submit(PoseStack pose, SubmitNodeCollector collector, int packedLight, S state, float yRot, float xRot) {
      LivingEntityRenderStateAccessor accessor = (LivingEntityRenderStateAccessor)state;
      if (accessor.oneitem$isCursedByAmethyst()) {
         long seed = accessor.oneitem$getCrystallizationEntityId() * 1099511628211L ^ 427172197221L;
         StuckShardRenderer.render(pose, collector, packedLight, this.getParentModel(), this.shardModel, seed, 5, 0.7F);
      }
   }
}
