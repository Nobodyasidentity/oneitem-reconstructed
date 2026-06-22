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
public class CrystallizationShardLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
   private static final float SHARD_SCALE = 0.7F;
   private static final int SHARDS_PER_STAGE = 4;
   private static final int MAX_SHARDS = 300;
   private final AmethystShardModel shardModel;

   public CrystallizationShardLayer(LivingEntityRenderer<?, S, M> parent, Context ctx) {
      super(parent);
      this.shardModel = new AmethystShardModel(ctx.bakeLayer(AmethystShardModel.LAYER_LOCATION));
   }

   public void submit(PoseStack pose, SubmitNodeCollector collector, int packedLight, S state, float yRot, float xRot) {
      LivingEntityRenderStateAccessor accessor = (LivingEntityRenderStateAccessor)state;
      int stage = accessor.oneitem$getCrystallizationStage();
      if (stage > 0) {
         int count = Math.min(stage * 4, 300);
         long seed = accessor.oneitem$getCrystallizationEntityId() * 1099511628211L;
         StuckShardRenderer.render(pose, collector, packedLight, this.getParentModel(), this.shardModel, seed, count, 0.7F);
      }
   }
}
