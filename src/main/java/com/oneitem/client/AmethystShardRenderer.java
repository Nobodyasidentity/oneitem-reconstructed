package com.oneitem.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oneitem.client.model.AmethystShardModel;
import com.oneitem.entity.AmethystShardEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

@Environment(EnvType.CLIENT)
public class AmethystShardRenderer extends EntityRenderer<AmethystShardEntity, AmethystShardRenderState> {
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("oneitem", "textures/entity/amethyst_shard_projectile.png");
   private static final float MODEL_SCALE = 0.5F;
   private final AmethystShardModel model;

   public AmethystShardRenderer(Context ctx) {
      super(ctx);
      this.model = new AmethystShardModel(ctx.bakeLayer(AmethystShardModel.LAYER_LOCATION));
   }

   public AmethystShardRenderState createRenderState() {
      return new AmethystShardRenderState();
   }

   public void extractRenderState(AmethystShardEntity entity, AmethystShardRenderState state, float partialTick) {
      super.extractRenderState(entity, state, partialTick);
      state.yRot = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
      state.xRot = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
      state.lightCoords = LevelRenderer.getLightCoords(entity.level(), entity.blockPosition());
   }

   public void submit(AmethystShardRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
      pose.pushPose();
      pose.translate(0.0, -1.25, 0.0);
      pose.scale(0.5F, 0.5F, 0.5F);
      pose.mulPose(Axis.YP.rotationDegrees(180.0F + state.yRot));
      pose.mulPose(Axis.XP.rotationDegrees(-state.xRot));
      collector.submitModelPart(this.model.root(), pose, RenderTypes.entityCutout(TEXTURE, false), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
      pose.popPose();
   }
}
