package com.oneitem.tweak.behavior;

import com.mojang.math.Transformation;
import com.mojang.serialization.Codec;
import com.oneitem.network.CameraShakePayload;
import com.oneitem.util.Advancements;
import com.oneitem.util.CascadeFlags;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class AsteroidBehavior implements TweakBehavior {
   private static final Identifier SELF_ID = Identifier.fromNamespaceAndPath("oneitem", "asteroid");
   private static final Identifier IMPACT_ADVANCEMENT = Identifier.fromNamespaceAndPath("oneitem", "tweaks/asteroid");
   private static final double WITNESS_RADIUS = 500.0;
   public static final AttachmentType<Boolean> ASTEROID_DISPLAY_MARKER = AttachmentRegistry.createPersistent(
      Identifier.fromNamespaceAndPath("oneitem", "asteroid_display"), Codec.BOOL
   );
   private static final double FALL_HEIGHT = 80.0;
   private static final int FALL_TICKS = 50;
   private static final float ASTEROID_SCALE = 5.0F;
   private static final float EXPLOSION_RADIUS = 14.0F;
   private static final int CRATER_RADIUS = 16;
   private static final int FALL_TUNNEL_RADIUS = 6;
   private static final int UNDERGROUND_DEPTH_THRESHOLD = 3;
   private static final double SHAKE_RADIUS = 120.0;
   private static final float SHAKE_BASE_INTENSITY = 0.9F;
   private static final int SHAKE_DURATION_MS = 2000;
   private final Random rng = new Random();

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
      if (player.level() instanceof ServerLevel level) {
         BlockPos impactPos = target.blockPosition();
         double impactX = impactPos.getX() + 0.5;
         double impactZ = impactPos.getZ() + 0.5;
         int originalSurfaceY = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, impactPos.getX(), impactPos.getZ());
         double topY = Math.max(originalSurfaceY, impactPos.getY()) + 80.0;
         BlockDisplay display = this.createAsteroidDisplay(level, impactX, topY, impactZ);
         level.playSound(null, impactPos, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.WEATHER, 4.0F, 0.4F);
         level.playSound(null, impactPos, SoundEvents.WITHER_SPAWN, SoundSource.WEATHER, 1.6F, 0.5F);
         this.animateFall(level, player, stack, display, impactPos, impactX, impactZ, topY, originalSurfaceY, 0);
      }
   }

   private BlockDisplay createAsteroidDisplay(ServerLevel level, double x, double y, double z) {
      BlockDisplay display = new BlockDisplay(EntityType.BLOCK_DISPLAY, level);
      display.snapTo(x, y, z);
      display.setBlockState(Blocks.AMETHYST_BLOCK.defaultBlockState());
      display.setBrightnessOverride(Brightness.FULL_BRIGHT);
      display.setTransformationInterpolationDuration(2);
      this.applyDisplayTransform(display, 0.0F);
      level.addFreshEntity(display);
      display.setAttached(ASTEROID_DISPLAY_MARKER, Boolean.TRUE);
      return display;
   }

   private void applyDisplayTransform(BlockDisplay display, float spinPhase) {
      Quaternionf rot = new Quaternionf().rotateY(spinPhase * 1.7F).rotateX(spinPhase * 1.1F).rotateZ(spinPhase * 0.4F);
      Matrix4f matrix = new Matrix4f();
      matrix.rotate(rot);
      matrix.scale(5.0F);
      matrix.translate(-0.5F, -0.5F, -0.5F);
      display.setTransformationInterpolationDelay(0);
      display.setTransformation(new Transformation(matrix));
   }

   private void animateFall(
      ServerLevel level,
      ServerPlayer player,
      ItemStack stack,
      BlockDisplay display,
      BlockPos impactPos,
      double impactX,
      double impactZ,
      double topY,
      int originalSurfaceY,
      int tick
   ) {
      if (!display.isRemoved()) {
         if (tick >= 50) {
            display.discard();
            this.impact(level, player, stack, impactPos, originalSurfaceY);
         } else {
            double bottomY = impactPos.getY() + 0.5;
            float t = tick / 50.0F;
            float eased = t * t;
            double currentY = topY + (bottomY - topY) * eased;
            display.snapTo(impactX, currentY, impactZ);
            this.applyDisplayTransform(display, tick * 0.18F);
            double prevY = tick == 0 ? topY : topY + (bottomY - topY) * (tick - 1) / 50.0 * (tick - 1) / 50.0;
            double pathLen = prevY - currentY;
            int steps = Math.max(1, (int)Math.ceil(pathLen / 6.0));

            for (int s = 1; s <= steps; s++) {
               double frac = (double)s / steps;
               double y = prevY + (currentY - prevY) * frac;
               this.carveFallTunnel(level, impactX, y, impactZ);
            }

            this.spawnFallTrail(level, impactX, currentY, impactZ, t);
            if (tick % 4 == 0) {
               float volume = 1.0F + t * 3.0F;
               float pitch = 0.4F + t * 0.6F;
               level.playSound(null, BlockPos.containing(impactX, currentY, impactZ), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.WEATHER, volume, pitch);
            }

            TweakBehaviors.scheduleForPlayer(
               player, 1, () -> this.animateFall(level, player, stack, display, impactPos, impactX, impactZ, topY, originalSurfaceY, tick + 1)
            );
         }
      }
   }

   private void spawnFallTrail(ServerLevel level, double x, double y, double z, float t) {
      int densityScale = 1 + (int)(t * 4.0F);
      double spread = 2.5;
      level.sendParticles(ParticleTypes.FLAME, x, y, z, 18 * densityScale, spread, spread, spread, 0.05);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 1.0, z, 12 * densityScale, spread, spread * 0.6, spread, 0.04);
      level.sendParticles(ParticleTypes.LAVA, x, y, z, 4 * densityScale, spread * 0.6, spread * 0.6, spread * 0.6, 0.0);
      level.sendParticles(ParticleTypes.CRIT, x, y, z, 6 * densityScale, spread, spread, spread, 0.3);
      level.sendParticles(ParticleTypes.END_ROD, x, y + 1.5, z, 3 * densityScale, spread * 0.4, spread * 0.4, spread * 0.4, 0.05);
   }

   private void impact(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos impactPos, int originalSurfaceY) {
      double cx = impactPos.getX() + 0.5;
      double cy = impactPos.getY() + 0.5;
      double cz = impactPos.getZ() + 0.5;
      List<LivingEntity> blastVictims = level.getEntitiesOfClass(
         LivingEntity.class,
         new AABB(cx - 14.0, cy - 14.0, cz - 14.0, cx + 14.0, cy + 14.0, cz + 14.0),
         e -> e != player && e.isAlive() && e.position().distanceToSqr(cx, cy, cz) <= 196.0
      );
      int[][] preSurface = this.captureSurfaceHeights(level, impactPos);
      CascadeFlags.enterSplash();

      try {
         level.explode(player, cx, cy, cz, 14.0F, ExplosionInteraction.NONE);
      } finally {
         CascadeFlags.exitSplash();
      }

      if (impactPos.getY() < originalSurfaceY - 3) {
         this.buildUndergroundCrater(level, impactPos);
      } else {
         this.buildCrater(level, impactPos, preSurface);
      }

      this.spawnImpactBurst(level, cx, cy, cz);
      this.playImpactSounds(level, impactPos);
      this.broadcastCameraShake(level, cx, cy, cz);
      Advancements.awardNearby(level, cx, cy, cz, 500.0, IMPACT_ADVANCEMENT);
      if (!blastVictims.isEmpty()) {
         TweakBehaviors.scheduleForPlayer(player, 1, () -> {
            for (LivingEntity victim : blastVictims) {
               if (!victim.isAlive() || victim.isRemoved()) {
                  TweakBehaviors.fireOnAttackToOthers(player, stack, victim, SELF_ID);
               }
            }
         });
      }
   }

   private int[][] captureSurfaceHeights(ServerLevel level, BlockPos center) {
      int r = 16;
      int size = 2 * r + 1;
      int[][] out = new int[size][size];

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            int wx = center.getX() + dx;
            int wz = center.getZ() + dz;
            out[dx + r][dz + r] = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, wx, wz);
         }
      }

      return out;
   }

   private void buildCrater(ServerLevel level, BlockPos center, int[][] preSurface) {
      BlockState air = Blocks.AIR.defaultBlockState();
      BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
      BlockState budding = Blocks.BUDDING_AMETHYST.defaultBlockState();
      BlockState calcite = Blocks.CALCITE.defaultBlockState();
      BlockState basalt = Blocks.SMOOTH_BASALT.defaultBlockState();
      BlockState clusterUp = (BlockState)((BlockState)Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP))
         .setValue(BlockStateProperties.WATERLOGGED, false);
      int r = 16;
      int worldMinY = level.getMinY();

      for (int dx = -16; dx <= 16; dx++) {
         for (int dz = -16; dz <= 16; dz++) {
            int horizDist2 = dx * dx + dz * dz;
            if (horizDist2 <= 256) {
               double horizDist = Math.sqrt(horizDist2);
               double t = horizDist / 16.0;
               double bowlDepth = 16.0 * (1.0 - t * t);
               int surfaceY = preSurface[dx + 16][dz + 16];
               int bowlFloorY = Math.max(worldMinY + 4, surfaceY - (int)Math.round(bowlDepth));
               int worldX = center.getX() + dx;
               int worldZ = center.getZ() + dz;

               for (int y = bowlFloorY + 1; y <= surfaceY; y++) {
                  level.setBlockAndUpdate(new BlockPos(worldX, y, worldZ), air);
               }

               BlockState[] layers = new BlockState[]{
                  this.rng.nextFloat() < 0.15F ? budding : amethyst,
                  this.rng.nextFloat() < 0.05F ? budding : (this.rng.nextFloat() < 0.75F ? amethyst : calcite),
                  this.rng.nextFloat() < 0.55F ? calcite : amethyst,
                  this.rng.nextFloat() < 0.7F ? basalt : calcite
               };

               for (int i = 0; i < layers.length; i++) {
                  int y = bowlFloorY - i;
                  if (y < worldMinY) {
                     break;
                  }

                  level.setBlockAndUpdate(new BlockPos(worldX, y, worldZ), layers[i]);
               }

               if (t < 0.85 && this.rng.nextFloat() < 0.08F) {
                  BlockPos clusterPos = new BlockPos(worldX, bowlFloorY + 1, worldZ);
                  if (level.getBlockState(clusterPos).isAir()) {
                     level.setBlockAndUpdate(clusterPos, clusterUp);
                  }
               }
            }
         }
      }

      int rimMax = 19;

      for (int dx = -rimMax; dx <= rimMax; dx++) {
         for (int dz = -rimMax; dz <= rimMax; dz++) {
            int horizDist2 = dx * dx + dz * dz;
            if (horizDist2 >= 256 && horizDist2 <= rimMax * rimMax) {
               double horizDist = Math.sqrt(horizDist2);
               double rimT = (horizDist - 16.0) / (rimMax - 16);
               double rimHeightD = (1.0 - rimT) * 2.5;
               int rimHeight = (int)Math.floor(rimHeightD + this.rng.nextFloat() * 0.7);
               if (rimHeight > 0 && !(this.rng.nextFloat() < 0.25F)) {
                  int worldX = center.getX() + dx;
                  int worldZ = center.getZ() + dz;
                  int surfaceHere = Math.abs(dx) <= 16 && Math.abs(dz) <= 16
                     ? preSurface[dx + 16][dz + 16]
                     : level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, worldX, worldZ);

                  for (int h = 1; h <= rimHeight; h++) {
                     int y = surfaceHere + h;
                     BlockPos p = new BlockPos(worldX, y, worldZ);
                     if (level.getBlockState(p).isAir()) {
                        float roll = this.rng.nextFloat();
                        BlockState state;
                        if (roll < 0.03F) {
                           state = budding;
                        } else if (roll < 0.1F) {
                           state = amethyst;
                        } else if (roll < 0.3F) {
                           state = calcite;
                        } else {
                           state = basalt;
                        }

                        level.setBlockAndUpdate(p, state);
                     }
                  }
               }
            }
         }
      }
   }

   private void carveFallTunnel(ServerLevel level, double x, double y, double z) {
      BlockState air = Blocks.AIR.defaultBlockState();
      int cx = (int)Math.floor(x);
      int cy = (int)Math.floor(y);
      int cz = (int)Math.floor(z);
      int worldMinY = level.getMinY();
      int r = 6;
      int r2 = r * r;

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               if (dx * dx + dy * dy + dz * dz <= r2) {
                  int wy = cy + dy;
                  if (wy >= worldMinY + 4) {
                     BlockPos p = new BlockPos(cx + dx, wy, cz + dz);
                     BlockState existing = level.getBlockState(p);
                     if (!existing.isAir() && !(existing.getDestroySpeed(level, p) < 0.0F)) {
                        level.setBlockAndUpdate(p, air);
                     }
                  }
               }
            }
         }
      }
   }

   private void buildUndergroundCrater(ServerLevel level, BlockPos center) {
      BlockState air = Blocks.AIR.defaultBlockState();
      BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
      BlockState budding = Blocks.BUDDING_AMETHYST.defaultBlockState();
      BlockState calcite = Blocks.CALCITE.defaultBlockState();
      BlockState basalt = Blocks.SMOOTH_BASALT.defaultBlockState();
      BlockState clusterUp = (BlockState)((BlockState)Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP))
         .setValue(BlockStateProperties.WATERLOGGED, false);
      int r = 16;
      int worldMinY = level.getMinY();
      int ceilingY = center.getY();

      for (int dx = -16; dx <= 16; dx++) {
         for (int dz = -16; dz <= 16; dz++) {
            int horizDist2 = dx * dx + dz * dz;
            if (horizDist2 <= 256) {
               double horizDist = Math.sqrt(horizDist2);
               double tShape = horizDist / 16.0;
               double bowlDepth = 16.0 * (1.0 - tShape * tShape);
               int bowlFloorY = Math.max(worldMinY + 4, ceilingY - (int)Math.round(bowlDepth));
               int worldX = center.getX() + dx;
               int worldZ = center.getZ() + dz;

               for (int y = bowlFloorY + 1; y <= ceilingY; y++) {
                  BlockPos p = new BlockPos(worldX, y, worldZ);
                  if (!(level.getBlockState(p).getDestroySpeed(level, p) < 0.0F)) {
                     level.setBlockAndUpdate(p, air);
                  }
               }

               BlockState[] layers = new BlockState[]{
                  this.rng.nextFloat() < 0.15F ? budding : amethyst,
                  this.rng.nextFloat() < 0.05F ? budding : (this.rng.nextFloat() < 0.75F ? amethyst : calcite),
                  this.rng.nextFloat() < 0.55F ? calcite : amethyst,
                  this.rng.nextFloat() < 0.7F ? basalt : calcite
               };

               for (int i = 0; i < layers.length; i++) {
                  int y = bowlFloorY - i;
                  if (y < worldMinY) {
                     break;
                  }

                  level.setBlockAndUpdate(new BlockPos(worldX, y, worldZ), layers[i]);
               }

               if (tShape < 0.85 && this.rng.nextFloat() < 0.08F) {
                  BlockPos clusterPos = new BlockPos(worldX, bowlFloorY + 1, worldZ);
                  if (level.getBlockState(clusterPos).isAir()) {
                     level.setBlockAndUpdate(clusterPos, clusterUp);
                  }
               }
            }
         }
      }
   }

   private void spawnImpactBurst(ServerLevel level, double cx, double cy, double cz) {
      level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 4, 2.0, 1.0, 2.0, 0.0);
      level.sendParticles(ParticleTypes.FLAME, cx, cy + 1.0, cz, 200, 3.0, 2.0, 3.0, 0.2);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, cx, cy + 1.0, cz, 120, 3.0, 2.0, 3.0, 0.05);
      level.sendParticles(ParticleTypes.LAVA, cx, cy, cz, 40, 1.5, 1.5, 1.5, 0.0);
      level.sendParticles(ParticleTypes.WITCH, cx, cy + 1.0, cz, 80, 3.0, 2.0, 3.0, 0.2);
      level.sendParticles(ParticleTypes.END_ROD, cx, cy + 1.0, cz, 60, 2.5, 2.0, 2.5, 0.15);

      for (int i = 0; i < 48; i++) {
         double angle = i / 48.0 * Math.PI * 2.0;
         double rx = Math.cos(angle) * 15.0;
         double rz = Math.sin(angle) * 15.0;
         level.sendParticles(ParticleTypes.CLOUD, cx + rx, cy + 0.5, cz + rz, 3, 0.2, 0.2, 0.2, 0.0);
         level.sendParticles(ParticleTypes.POOF, cx + rx, cy + 0.2, cz + rz, 2, 0.2, 0.2, 0.2, 0.05);
      }
   }

   private void playImpactSounds(ServerLevel level, BlockPos pos) {
      level.playSound(null, pos, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 6.0F, 0.4F);
      level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 4.0F, 0.6F);
      level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 3.0F, 0.5F);
      level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 2.5F, 0.6F);
      level.playSound(null, pos, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.5F, 0.7F);
   }

   private void broadcastCameraShake(ServerLevel level, double cx, double cy, double cz) {
      double maxDistSq = 14400.0;

      for (ServerPlayer player : level.players()) {
         double distSq = player.distanceToSqr(cx, cy, cz);
         if (!(distSq > maxDistSq)) {
            float distFactor = 1.0F - (float)Math.sqrt(distSq) / 120.0F;
            float intensity = 0.9F * distFactor;
            if (!(intensity < 0.05F)) {
               ServerPlayNetworking.send(player, new CameraShakePayload(intensity, 2000));
            }
         }
      }
   }
}
