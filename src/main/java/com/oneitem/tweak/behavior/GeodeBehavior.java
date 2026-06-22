package com.oneitem.tweak.behavior;

import com.oneitem.OneItemMod;
import com.oneitem.util.Advancements;
import com.oneitem.util.ServerTickQueue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

public class GeodeBehavior implements TweakBehavior {
   private static final ResourceKey<ConfiguredFeature<?, ?>> VANILLA_GEODE = ResourceKey.create(
      Registries.CONFIGURED_FEATURE, Identifier.parse("minecraft:amethyst_geode")
   );
   private static final float[] TUNE_PITCHES = new float[]{0.84F, 1.0F, 1.122F, 1.335F, 1.682F};

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
   }

   @Override
   public void onKill(ServerPlayer player, ItemStack stack, LivingEntity killed) {
      if (player.level() instanceof ServerLevel level) {
         BlockPos var7 = killed.blockPosition();
         GeodeBehavior.GeodeSize size = this.rollSize(level.getRandom());
         Advancements.awardTweak(player, "geode");
         this.spawnInitialBurst(level, var7, size);
         this.playTune(level, var7, size);
         if (size == GeodeBehavior.GeodeSize.HUGE) {
            ServerTickQueue.schedule(8, () -> {
               this.placeVanillaGeode(level, var7);
               this.finale(level, var7, size);
            });
         } else {
            switch (size) {
               case SMALL:
                  this.buildSmall(level, var7);
                  break;
               case MEDIUM:
                  this.buildMedium(level, var7);
                  break;
               case LARGE:
                  this.buildLarge(level, var7);
                  break;
               default:
                  this.buildSmall(level, var7);
            }
         }
      }
   }

   private GeodeBehavior.GeodeSize rollSize(RandomSource rs) {
      int roll = rs.nextInt(100);
      if (roll < 40) {
         return GeodeBehavior.GeodeSize.SMALL;
      } else if (roll < 70) {
         return GeodeBehavior.GeodeSize.MEDIUM;
      } else {
         return roll < 90 ? GeodeBehavior.GeodeSize.LARGE : GeodeBehavior.GeodeSize.HUGE;
      }
   }

   private void buildSmall(ServerLevel level, BlockPos center) {
      ServerTickQueue.schedule(2, () -> {
         this.placeShell(level, center, 2, 1, Blocks.SMOOTH_BASALT.defaultBlockState());
         this.pulse(level, center, 0.7F);
      });
      ServerTickQueue.schedule(6, () -> {
         this.placeShell(level, center, 1, 0, Blocks.CALCITE.defaultBlockState());
         this.pulse(level, center, 0.95F);
      });
      ServerTickQueue.schedule(10, () -> {
         this.placeSolidCore(level, center);
         this.pulse(level, center, 1.3F);
      });
      ServerTickQueue.schedule(14, () -> {
         this.sproutExterior(level, center, 3, 8);
         this.finale(level, center, GeodeBehavior.GeodeSize.SMALL);
      });
   }

   private void buildMedium(ServerLevel level, BlockPos center) {
      ServerTickQueue.schedule(2, () -> {
         this.placeShell(level, center, 3, 2, Blocks.SMOOTH_BASALT.defaultBlockState());
         this.pulse(level, center, 0.7F);
      });
      ServerTickQueue.schedule(6, () -> {
         this.placeShell(level, center, 2, 1, Blocks.CALCITE.defaultBlockState());
         this.pulse(level, center, 0.95F);
      });
      ServerTickQueue.schedule(10, () -> {
         this.placeShell(level, center, 1, 0, Blocks.BUDDING_AMETHYST.defaultBlockState());
         level.setBlockAndUpdate(center, Blocks.AMETHYST_BLOCK.defaultBlockState());
         this.pulse(level, center, 1.3F);
      });
      ServerTickQueue.schedule(14, () -> {
         this.sproutExterior(level, center, 4, 14);
         this.finale(level, center, GeodeBehavior.GeodeSize.MEDIUM);
      });
   }

   private void buildLarge(ServerLevel level, BlockPos center) {
      ServerTickQueue.schedule(2, () -> {
         this.placeShell(level, center, 5, 4, Blocks.SMOOTH_BASALT.defaultBlockState());
         this.pulse(level, center, 0.7F);
      });
      ServerTickQueue.schedule(6, () -> {
         this.placeShell(level, center, 4, 3, Blocks.CALCITE.defaultBlockState());
         this.pulse(level, center, 0.95F);
      });
      ServerTickQueue.schedule(10, () -> {
         this.placeShell(level, center, 3, 2, Blocks.BUDDING_AMETHYST.defaultBlockState());
         this.pulse(level, center, 1.3F);
      });
      ServerTickQueue.schedule(13, () -> this.hollowOut(level, center, 2));
      ServerTickQueue.schedule(16, () -> {
         this.sproutInterior(level, center, 2, 8);
         this.sproutExterior(level, center, 6, 18);
         this.finale(level, center, GeodeBehavior.GeodeSize.LARGE);
      });
   }

   private void placeVanillaGeode(ServerLevel level, BlockPos center) {
      try {
         Reference<ConfiguredFeature<?, ?>> ref = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(VANILLA_GEODE);
         boolean placed = ((ConfiguredFeature)ref.value()).place(level, level.getChunkSource().getGenerator(), level.getRandom(), center);
         if (!placed) {
            OneItemMod.LOGGER.info("Vanilla amethyst geode refused to place; falling back to LARGE build");
            this.buildLarge(level, center);
         }
      } catch (Exception e) {
         OneItemMod.LOGGER.error("Failed to place vanilla amethyst geode", e);
         this.buildLarge(level, center);
      }
   }

   private void placeShell(ServerLevel level, BlockPos center, int outerR, int innerR, BlockState state) {
      int outerR2 = outerR * outerR;
      int innerR2 = innerR * innerR;

      for (int dx = -outerR; dx <= outerR; dx++) {
         for (int dy = -outerR; dy <= outerR; dy++) {
            for (int dz = -outerR; dz <= outerR; dz++) {
               int dist2 = dx * dx + dy * dy + dz * dz;
               if (dist2 <= outerR2 && dist2 > innerR2) {
                  BlockPos p = center.offset(dx, dy, dz);
                  BlockState existing = level.getBlockState(p);
                  if (existing.canBeReplaced() || existing.isAir()) {
                     level.setBlockAndUpdate(p, state);
                  }
               }
            }
         }
      }
   }

   private void placeSolidCore(ServerLevel level, BlockPos center) {
      level.setBlockAndUpdate(center, Blocks.AMETHYST_BLOCK.defaultBlockState());

      for (Direction dir : Direction.values()) {
         BlockPos p = center.relative(dir);
         BlockState existing = level.getBlockState(p);
         if (existing.is(Blocks.CALCITE) || existing.isAir() || existing.canBeReplaced()) {
            level.setBlockAndUpdate(p, Blocks.BUDDING_AMETHYST.defaultBlockState());
         }
      }
   }

   private void hollowOut(ServerLevel level, BlockPos center, int cavityR) {
      int r2 = cavityR * cavityR;
      BlockState air = Blocks.AIR.defaultBlockState();

      for (int dx = -cavityR; dx <= cavityR; dx++) {
         for (int dy = -cavityR; dy <= cavityR; dy++) {
            for (int dz = -cavityR; dz <= cavityR; dz++) {
               int dist2 = dx * dx + dy * dy + dz * dz;
               if (dist2 <= r2) {
                  level.setBlockAndUpdate(center.offset(dx, dy, dz), air);
               }
            }
         }
      }
   }

   private void sproutExterior(ServerLevel level, BlockPos center, int searchRadius, int targetCount) {
      List<BlockPos> candidates = new ArrayList<>();
      int radius2 = searchRadius * searchRadius;

      for (int dx = -searchRadius; dx <= searchRadius; dx++) {
         for (int dy = -searchRadius; dy <= searchRadius; dy++) {
            for (int dz = -searchRadius; dz <= searchRadius; dz++) {
               int dist2 = dx * dx + dy * dy + dz * dz;
               if (dist2 <= radius2) {
                  BlockPos p = center.offset(dx, dy, dz);
                  if (level.getBlockState(p).isAir() && this.hasGeodeNeighbor(level, p)) {
                     candidates.add(p);
                  }
               }
            }
         }
      }

      this.shuffleInPlace(candidates, level.getRandom());
      int spawn = Math.min(targetCount, candidates.size());

      for (int i = 0; i < spawn; i++) {
         this.placeClusterAt(level, candidates.get(i));
      }
   }

   private void sproutInterior(ServerLevel level, BlockPos center, int cavityR, int targetCount) {
      List<BlockPos> candidates = new ArrayList<>();
      int r2 = cavityR * cavityR;

      for (int dx = -cavityR; dx <= cavityR; dx++) {
         for (int dy = -cavityR; dy <= cavityR; dy++) {
            for (int dz = -cavityR; dz <= cavityR; dz++) {
               int dist2 = dx * dx + dy * dy + dz * dz;
               if (dist2 <= r2) {
                  BlockPos p = center.offset(dx, dy, dz);
                  if (level.getBlockState(p).isAir() && this.hasGeodeNeighbor(level, p)) {
                     candidates.add(p);
                  }
               }
            }
         }
      }

      this.shuffleInPlace(candidates, level.getRandom());
      int spawn = Math.min(targetCount, candidates.size());

      for (int i = 0; i < spawn; i++) {
         this.placeClusterAt(level, candidates.get(i));
      }
   }

   private boolean hasGeodeNeighbor(ServerLevel level, BlockPos p) {
      for (Direction d : Direction.values()) {
         BlockState n = level.getBlockState(p.relative(d));
         if (n.is(Blocks.BUDDING_AMETHYST) || n.is(Blocks.AMETHYST_BLOCK) || n.is(Blocks.CALCITE) || n.is(Blocks.SMOOTH_BASALT)) {
            return true;
         }
      }

      return false;
   }

   private void placeClusterAt(ServerLevel level, BlockPos p) {
      Direction attach = this.findAttachDirection(level, p);
      if (attach != null) {
         BlockState cluster = (BlockState)((BlockState)Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(BlockStateProperties.FACING, attach.getOpposite()))
            .setValue(BlockStateProperties.WATERLOGGED, false);
         level.setBlockAndUpdate(p, cluster);
      }
   }

   private Direction findAttachDirection(ServerLevel level, BlockPos clusterPos) {
      for (Direction dir : Direction.values()) {
         BlockState neighbor = level.getBlockState(clusterPos.relative(dir));
         if (neighbor.is(Blocks.AMETHYST_BLOCK) || neighbor.is(Blocks.BUDDING_AMETHYST) || neighbor.is(Blocks.CALCITE) || neighbor.is(Blocks.SMOOTH_BASALT)) {
            return dir;
         }
      }

      return null;
   }

   private <T> void shuffleInPlace(List<T> list, RandomSource random) {
      for (int i = list.size() - 1; i > 0; i--) {
         int j = random.nextInt(i + 1);
         Collections.swap(list, i, j);
      }
   }

   private void spawnInitialBurst(ServerLevel level, BlockPos center, GeodeBehavior.GeodeSize size) {
      double cx = center.getX() + 0.5;
      double cy = center.getY() + 0.5;
      double cz = center.getZ() + 0.5;
      int scale = this.sizeScale(size);
      level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 30 + scale * 10, 0.5, 0.5, 0.5, 0.1);
      level.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 25 + scale * 8, 0.3, 0.4, 0.3, 0.4);
      level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 12 + scale * 4, 0.3, 0.3, 0.3, 0.05);
      level.playSound(null, center, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8F + scale * 0.1F, 1.0F);
      if (size == GeodeBehavior.GeodeSize.HUGE) {
         level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
      }
   }

   private void pulse(ServerLevel level, BlockPos center, float pitch) {
      double cx = center.getX() + 0.5;
      double cy = center.getY() + 0.5;
      double cz = center.getZ() + 0.5;
      level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 25, 1.2, 1.2, 1.2, 0.05);
      level.sendParticles(ParticleTypes.ENCHANT, cx, cy + 1.0, cz, 20, 1.2, 0.6, 1.2, 0.3);
      level.playSound(null, center, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, pitch);
   }

   private void finale(ServerLevel level, BlockPos center, GeodeBehavior.GeodeSize size) {
      int scale = this.sizeScale(size);
      double cx = center.getX() + 0.5;
      double cy = center.getY() + 1.5;
      double cz = center.getZ() + 0.5;
      level.sendParticles(ParticleTypes.FIREWORK, cx, cy, cz, 40 + scale * 20, 1.5, 1.0, 1.5, 0.3);
      level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 50 + scale * 25, 1.5, 1.0, 1.5, 0.15);
      level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 25 + scale * 10, 1.2, 1.0, 1.2, 0.1);
      level.playSound(null, center, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1.0F + scale * 0.1F, 0.8F);
      level.playSound(null, center, (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0F, 0.7F);
      if (size == GeodeBehavior.GeodeSize.HUGE) {
         level.playSound(null, center, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.6F, 1.4F);
      }
   }

   private void playTune(ServerLevel level, BlockPos center, GeodeBehavior.GeodeSize size) {
      int scale = this.sizeScale(size);

      for (int i = 0; i < TUNE_PITCHES.length; i++) {
         float pitch = TUNE_PITCHES[i];
         int delay = 2 + i * 3;
         ServerTickQueue.schedule(delay, () -> {
            level.playSound(null, center, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8F + scale * 0.08F, pitch);
            level.playSound(null, center, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F + scale * 0.08F, pitch);
         });
      }
   }

   private int sizeScale(GeodeBehavior.GeodeSize size) {
      return switch (size) {
         case SMALL -> 0;
         case MEDIUM -> 1;
         case LARGE -> 2;
         case HUGE -> 3;
      };
   }

   private enum GeodeSize {
      SMALL,
      MEDIUM,
      LARGE,
      HUGE;
   }
}
