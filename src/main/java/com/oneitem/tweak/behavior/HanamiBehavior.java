package com.oneitem.tweak.behavior;

import com.oneitem.OneItemMod;
import com.oneitem.util.Advancements;
import com.oneitem.util.ServerTickQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.Vec3;

public class HanamiBehavior implements TweakBehavior {
   private static final ResourceKey<ConfiguredFeature<?, ?>> CHERRY_FEATURE = TreeFeatures.CHERRY;
   private static final int ANTICIPATION_TICKS = 10;
   private static final float[] TUNE_PITCHES = new float[]{1.0F, 1.26F, 1.498F, 1.682F, 2.0F};
   private static final int[] TUNE_DELAYS_TICKS = new int[]{0, 2, 4, 6, 10};

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
      if (target instanceof LivingEntity living) {
         if (target != player) {
            if (player.level() instanceof ServerLevel level) {
               BlockPos var9 = this.findGround(level, target.blockPosition());
               Vec3 effectCenter = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
               float bbHeight = target.getBbHeight();
               living.hurtServer(level, level.damageSources().playerAttack(player), Float.MAX_VALUE);
               Advancements.awardTweak(player, "hanami");
               this.spawnAnticipation(level, effectCenter, bbHeight);
               ServerTickQueue.schedule(10, () -> {
                  this.spawnTransformationBurst(level, effectCenter, bbHeight);
                  this.placeCherryTree(level, var9);
                  this.playTune(level, var9);
               });
               ServerTickQueue.schedule(18, () -> this.spawnFallingLeaves(level, var9));
               ServerTickQueue.schedule(28, () -> this.spawnFallingLeaves(level, var9));
            }
         }
      }
   }

   private void spawnAnticipation(ServerLevel level, Vec3 center, float bbHeight) {
      double height = Math.max(1.0, bbHeight);

      for (int ring = 0; ring < 3; ring++) {
         double ringRadius = 0.6 + ring * 0.3;

         for (int i = 0; i < 14; i++) {
            double angle = i / 14.0 * Math.PI * 2.0 + ring * 0.4;
            double rx = Math.cos(angle) * ringRadius;
            double rz = Math.sin(angle) * ringRadius;
            double ry = ring * 0.35;
            level.sendParticles(ParticleTypes.ENCHANT, center.x + rx, center.y + ry - height * 0.3, center.z + rz, 1, 0.0, 0.0, 0.0, 0.0);
            if ((i & 1) == 0) {
               level.sendParticles(ParticleTypes.CHERRY_LEAVES, center.x + rx, center.y + ry, center.z + rz, 1, 0.05, 0.05, 0.05, 0.0);
            }
         }
      }

      level.playSound(null, BlockPos.containing(center), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.6F, 1.6F);
      level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.5F, 1.8F);
   }

   private void spawnTransformationBurst(ServerLevel level, Vec3 center, float bbHeight) {
      level.sendParticles(ParticleTypes.CHERRY_LEAVES, center.x, center.y, center.z, 120, 0.7, 0.8, 0.7, 0.08);
      level.sendParticles(ParticleTypes.HAPPY_VILLAGER, center.x, center.y, center.z, 30, 0.5, 0.6, 0.5, 0.1);
      level.sendParticles(ParticleTypes.ENCHANT, center.x, center.y + 0.5, center.z, 40, 0.4, 0.6, 0.4, 0.5);
      level.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.3, center.z, 20, 0.3, 0.5, 0.3, 0.05);
      level.sendParticles(ParticleTypes.HEART, center.x, center.y + bbHeight * 0.5, center.z, 4, 0.2, 0.3, 0.2, 0.0);
      level.playSound(null, BlockPos.containing(center), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
      level.playSound(null, BlockPos.containing(center), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
   }

   private void playTune(ServerLevel level, BlockPos pos) {
      for (int i = 0; i < TUNE_PITCHES.length; i++) {
         float pitch = TUNE_PITCHES[i];
         boolean isLast = i == TUNE_PITCHES.length - 1;
         ServerTickQueue.schedule(TUNE_DELAYS_TICKS[i], () -> {
            level.playSound(null, pos, (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.9F, pitch);
            level.playSound(null, pos, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.5F, pitch);
            if (isLast) {
               level.playSound(null, pos, (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0F, pitch * 0.5F);
               level.sendParticles(ParticleTypes.FIREWORK, pos.getX() + 0.5, pos.getY() + 4, pos.getZ() + 0.5, 30, 0.6, 0.4, 0.6, 0.1);
            }
         });
      }
   }

   private void spawnFallingLeaves(ServerLevel level, BlockPos base) {
      for (int i = 0; i < 40; i++) {
         double dx = (level.getRandom().nextDouble() - 0.5) * 6.0;
         double dz = (level.getRandom().nextDouble() - 0.5) * 6.0;
         double dy = 3.0 + level.getRandom().nextDouble() * 4.0;
         level.sendParticles(ParticleTypes.CHERRY_LEAVES, base.getX() + 0.5 + dx, base.getY() + dy, base.getZ() + 0.5 + dz, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   private BlockPos findGround(ServerLevel level, BlockPos start) {
      MutableBlockPos cursor = start.mutable();

      for (int i = 0; i < 6; i++) {
         if (!level.getBlockState(cursor.below()).isAir()) {
            return cursor.immutable();
         }

         cursor.move(0, -1, 0);
      }

      return start;
   }

   private void placeCherryTree(ServerLevel level, BlockPos base) {
      Reference<ConfiguredFeature<?, ?>> ref;
      try {
         ref = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(CHERRY_FEATURE);
      } catch (Exception e) {
         OneItemMod.LOGGER.error("Hanami: failed to look up cherry tree feature, falling back to manual placement", e);
         this.fallbackTree(level, base);
         return;
      }

      ConfiguredFeature<?, ?> feature = (ConfiguredFeature<?, ?>)ref.value();
      boolean placed = feature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), base);
      if (!placed) {
         this.fallbackTree(level, base);
      }
   }

   private void fallbackTree(ServerLevel level, BlockPos base) {
      for (int dy = 0; dy < 5; dy++) {
         level.setBlockAndUpdate(base.above(dy), Blocks.CHERRY_LOG.defaultBlockState());
      }

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            for (int dy = 3; dy <= 5; dy++) {
               if (dx != 0 || dz != 0 || dy >= 5) {
                  BlockPos p = base.offset(dx, dy, dz);
                  if (level.getBlockState(p).isAir() && Math.abs(dx) + Math.abs(dz) <= 3) {
                     level.setBlockAndUpdate(p, Blocks.CHERRY_LEAVES.defaultBlockState());
                  }
               }
            }
         }
      }
   }
}
