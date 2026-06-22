package com.oneitem.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.oneitem.init.OneItemModComponents;
import com.oneitem.init.OneItemModItems;
import com.oneitem.tweak.AppliedTweaks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class BeamRenderer {
   private static final Identifier BEAM_TWEAK_ID = Identifier.fromNamespaceAndPath("oneitem", "beam");
   private static final float INNER_HALF_WIDTH = 0.07F;
   private static final float OUTER_HALF_WIDTH = 0.2F;
   private static final int INNER_COLOR = -1;
   private static final int OUTER_COLOR = -862335745;
   private static final PoseStack POSE = new PoseStack();

   private BeamRenderer() {
   }

   public static void register() {
      LevelRenderEvents.AFTER_TRANSLUCENT_FEATURES.register(BeamRenderer::onAfterTranslucentFeatures);
   }

   private static void onAfterTranslucentFeatures(LevelRenderContext ctx) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null) {
         CameraRenderState cameraState = ctx.levelState().cameraRenderState;
         if (cameraState != null && cameraState.pos != null) {
            Vec3 camPos = cameraState.pos;
            float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            BufferSource bufferSource = ctx.bufferSource();
            VertexConsumer buffer = bufferSource.getBuffer(RenderTypes.dragonRays());
            boolean anyDrawn = false;

            for (Player player : level.players()) {
               if (isBeaming(player)) {
                  drawBeamFor(buffer, player, partialTick, camPos);
                  anyDrawn = true;
               }
            }

            if (anyDrawn) {
               bufferSource.endBatch(RenderTypes.dragonRays());
            }
         }
      }
   }

   private static boolean isBeaming(Player player) {
      if (!player.isUsingItem()) {
         return false;
      }

      ItemStack stack = player.getUseItem();
      if (!stack.is(OneItemModItems.ONE_SWORD)) {
         return false;
      }

      AppliedTweaks tweaks = (AppliedTweaks)stack.getOrDefault(OneItemModComponents.APPLIED_TWEAKS, AppliedTweaks.EMPTY);
      return tweaks.has(BEAM_TWEAK_ID);
   }

   private static void drawBeamFor(VertexConsumer buffer, Player player, float partialTick, Vec3 camPos) {
      Vec3 start = player.getEyePosition(partialTick).add(0.0, -0.4, 0.0);
      Vec3 look = player.getViewVector(partialTick);
      Vec3 end = start.add(look.scale(50.0));
      BlockHitResult hit = player.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, player));
      if (hit.getType() != Type.MISS) {
         end = hit.getLocation();
      }

      Pose poseEntry = POSE.last();
      renderBeam(poseEntry, buffer, camPos, start, end, 0.2F, -862335745);
      renderBeam(poseEntry, buffer, camPos, start, end, 0.07F, -1);
   }

   private static void renderBeam(Pose poseEntry, VertexConsumer buffer, Vec3 camPos, Vec3 from, Vec3 to, float halfWidth, int color) {
      float ax = (float)(from.x - camPos.x);
      float ay = (float)(from.y - camPos.y);
      float az = (float)(from.z - camPos.z);
      float bx = (float)(to.x - camPos.x);
      float by = (float)(to.y - camPos.y);
      float bz = (float)(to.z - camPos.z);
      Vector3f dir = new Vector3f(bx - ax, by - ay, bz - az);
      float len = dir.length();
      if (!(len < 1.0E-4F)) {
         dir.div(len);
         Vector3f helper = Math.abs(dir.y) < 0.95F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
         Vector3f baseA = new Vector3f();
         dir.cross(helper, baseA).normalize().mul(halfWidth);
         Vector3f baseB = new Vector3f();
         dir.cross(baseA, baseB).normalize().mul(halfWidth);
         float INV_SQRT2 = 0.70710677F;
         Vector3f perp1 = new Vector3f(baseA).add(baseB).mul(0.70710677F);
         Vector3f perp2 = new Vector3f(baseA).sub(baseB).mul(0.70710677F);
         Matrix4f m = poseEntry.pose();
         int a = color >>> 24 & 0xFF;
         int r = color >>> 16 & 0xFF;
         int g = color >>> 8 & 0xFF;
         int b = color & 0xFF;
         quad(
            buffer,
            m,
            ax - perp1.x,
            ay - perp1.y,
            az - perp1.z,
            ax + perp1.x,
            ay + perp1.y,
            az + perp1.z,
            bx + perp1.x,
            by + perp1.y,
            bz + perp1.z,
            bx - perp1.x,
            by - perp1.y,
            bz - perp1.z,
            r,
            g,
            b,
            a
         );
         quad(
            buffer,
            m,
            ax - perp2.x,
            ay - perp2.y,
            az - perp2.z,
            ax + perp2.x,
            ay + perp2.y,
            az + perp2.z,
            bx + perp2.x,
            by + perp2.y,
            bz + perp2.z,
            bx - perp2.x,
            by - perp2.y,
            bz - perp2.z,
            r,
            g,
            b,
            a
         );
      }
   }

   private static void quad(
      VertexConsumer buffer,
      Matrix4f m,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float x4,
      float y4,
      float z4,
      int r,
      int g,
      int b,
      int a
   ) {
      buffer.addVertex(m, x1, y1, z1).setColor(r, g, b, a);
      buffer.addVertex(m, x2, y2, z2).setColor(r, g, b, a);
      buffer.addVertex(m, x3, y3, z3).setColor(r, g, b, a);
      buffer.addVertex(m, x1, y1, z1).setColor(r, g, b, a);
      buffer.addVertex(m, x3, y3, z3).setColor(r, g, b, a);
      buffer.addVertex(m, x4, y4, z4).setColor(r, g, b, a);
   }
}
