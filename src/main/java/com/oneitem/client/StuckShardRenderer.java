package com.oneitem.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oneitem.client.access.ModelPartChildrenAccessor;
import com.oneitem.client.model.AmethystShardModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

@Environment(EnvType.CLIENT)
public final class StuckShardRenderer {
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("oneitem", "textures/entity/amethyst_shard_projectile.png");
   private static final float MODEL_Y_ANCHOR_BLOCKS = 1.28125F;
   private static final float PIVOT_BIAS = 0.25F;

   private StuckShardRenderer() {
   }

   public static void render(
      PoseStack pose,
      SubmitNodeCollector collector,
      int packedLight,
      EntityModel<?> parentModel,
      AmethystShardModel shardModel,
      long seed,
      int count,
      float scale
   ) {
      if (count > 0) {
         RandomSource rng = RandomSource.create(seed);
         List<StuckShardRenderer.PartWithChain> candidates = new ArrayList<>();
         collectCubeParts(parentModel.root(), new ArrayList<>(), candidates);
         if (!candidates.isEmpty()) {
            for (int i = 0; i < count; i++) {
               StuckShardRenderer.PartWithChain pwc = candidates.get(rng.nextInt(candidates.size()));
               ModelPart part = pwc.part();
               Cube cube = part.getRandomCube(rng);
               int face = rng.nextInt(6);
               float px;
               float py;
               float pz;
               float nx;
               float ny;
               float nz;
               switch (face) {
                  case 0:
                     px = Mth.lerp(rng.nextFloat(), cube.minX, cube.maxX);
                     py = cube.maxY;
                     pz = Mth.lerp(rng.nextFloat(), cube.minZ, cube.maxZ);
                     nx = 0.0F;
                     ny = 1.0F;
                     nz = 0.0F;
                     break;
                  case 1:
                     px = Mth.lerp(rng.nextFloat(), cube.minX, cube.maxX);
                     py = cube.minY;
                     pz = Mth.lerp(rng.nextFloat(), cube.minZ, cube.maxZ);
                     nx = 0.0F;
                     ny = -1.0F;
                     nz = 0.0F;
                     break;
                  case 2:
                     px = cube.maxX;
                     py = Mth.lerp(rng.nextFloat(), cube.minY, cube.maxY);
                     pz = Mth.lerp(rng.nextFloat(), cube.minZ, cube.maxZ);
                     nx = 1.0F;
                     ny = 0.0F;
                     nz = 0.0F;
                     break;
                  case 3:
                     px = cube.minX;
                     py = Mth.lerp(rng.nextFloat(), cube.minY, cube.maxY);
                     pz = Mth.lerp(rng.nextFloat(), cube.minZ, cube.maxZ);
                     nx = -1.0F;
                     ny = 0.0F;
                     nz = 0.0F;
                     break;
                  case 4:
                     px = Mth.lerp(rng.nextFloat(), cube.minX, cube.maxX);
                     py = Mth.lerp(rng.nextFloat(), cube.minY, cube.maxY);
                     pz = cube.maxZ;
                     nx = 0.0F;
                     ny = 0.0F;
                     nz = 1.0F;
                     break;
                  default:
                     px = Mth.lerp(rng.nextFloat(), cube.minX, cube.maxX);
                     py = Mth.lerp(rng.nextFloat(), cube.minY, cube.maxY);
                     pz = cube.minZ;
                     nx = 0.0F;
                     ny = 0.0F;
                     nz = -1.0F;
               }

               float dpx = -px;
               float dpy = -py;
               float dpz = -pz;
               float dplen = (float)Math.sqrt(dpx * dpx + dpy * dpy + dpz * dpz);
               if (dplen > 0.001F) {
                  dpx /= dplen;
                  dpy /= dplen;
                  dpz /= dplen;
               }

               float bx = nx * 0.75F + dpx * 0.25F;
               float by = ny * 0.75F + dpy * 0.25F;
               float bz = nz * 0.75F + dpz * 0.25F;
               float blen = (float)Math.sqrt(bx * bx + by * by + bz * bz);
               if (blen > 0.001F) {
                  bx /= blen;
                  by /= blen;
                  bz /= blen;
               } else {
                  bx = nx;
                  by = ny;
                  bz = nz;
               }

               float outYaw = (float)Math.toDegrees(Math.atan2(-bx, bz));
               float outPitch = (float)(-Math.toDegrees(Math.asin(by)));
               pose.pushPose();

               for (ModelPart ancestor : pwc.chain()) {
                  ancestor.translateAndRotate(pose);
               }

               part.translateAndRotate(pose);
               pose.translate(px / 16.0F, py / 16.0F, pz / 16.0F);
               pose.mulPose(Axis.YP.rotationDegrees(outYaw));
               pose.mulPose(Axis.XP.rotationDegrees(outPitch));
               pose.mulPose(Axis.XP.rotationDegrees((rng.nextFloat() - 0.5F) * 20.0F));
               pose.mulPose(Axis.YP.rotationDegrees((rng.nextFloat() - 0.5F) * 20.0F));
               pose.mulPose(Axis.ZP.rotationDegrees((rng.nextFloat() - 0.5F) * 30.0F));
               pose.translate(0.0F, -1.28125F * scale, 0.0F);
               pose.scale(scale, scale, scale);
               collector.submitModelPart(shardModel.root(), pose, RenderTypes.entityCutout(TEXTURE, false), packedLight, OverlayTexture.NO_OVERLAY, null);
               pose.popPose();
            }
         }
      }
   }

   private static void collectCubeParts(ModelPart part, List<ModelPart> chain, List<StuckShardRenderer.PartWithChain> out) {
      if (hasCubes(part)) {
         out.add(new StuckShardRenderer.PartWithChain(part, List.copyOf(chain)));
      }

      chain.add(part);

      try {
         Map<String, ModelPart> children = ((ModelPartChildrenAccessor)(Object)part).oneitem$getChildren();

         for (ModelPart child : children.values()) {
            collectCubeParts(child, chain, out);
         }
      } finally {
         chain.remove(chain.size() - 1);
      }
   }

   private static boolean hasCubes(ModelPart part) {
      try {
         part.getRandomCube(RandomSource.create(0L));
         return true;
      } catch (IllegalArgumentException noCubes) {
         return false;
      }
   }

   private record PartWithChain(ModelPart part, List<ModelPart> chain) {
   }
}
