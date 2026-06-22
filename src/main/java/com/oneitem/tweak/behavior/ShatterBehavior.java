package com.oneitem.tweak.behavior;

import com.oneitem.entity.AmethystShardEntity;
import com.oneitem.init.OneItemModEntities;
import com.oneitem.util.Advancements;
import com.oneitem.util.TweakSpawnTag;
import java.util.List;
import java.util.Random;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;

public class ShatterBehavior implements TweakBehavior {
   private static final int SHARD_COUNT = 28;
   private static final float SHARD_SPEED_MIN = 0.5F;
   private static final float SHARD_SPEED_MAX = 1.3F;
   private static final float SHARD_DAMAGE = 3.0F;
   private static final int REPAIR_START_DELAY = 80;
   private static final int REPAIR_STEP_DELAY = 12;
   private final Random rng = new Random();

   @Override
   public boolean skipsCascades() {
      return true;
   }

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
      if (player.level() instanceof ServerLevel level) {
         if (!isInShatterCycle(stack)) {
            this.spawnShatterShards(level, player, target);
            Advancements.awardTweak(player, "shatter");
            this.setShatterStage(stack, 3);
            this.playShatterEffects(level, target);
            TweakBehaviors.scheduleForPlayer(player, 80, () -> {
               this.setShatterStage(stack, 2);
               this.playRepairStepEffects(level, player, 0.9F);
            });
            TweakBehaviors.scheduleForPlayer(player, 92, () -> {
               this.setShatterStage(stack, 1);
               this.playRepairStepEffects(level, player, 1.2F);
            });
            TweakBehaviors.scheduleForPlayer(player, 104, () -> {
               this.clearShatterStage(stack);
               this.playRepairCompleteEffects(level, player);
            });
         }
      }
   }

   private void setShatterStage(ItemStack stack, int stage) {
      stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(String.valueOf(stage)), List.of()));
   }

   private void clearShatterStage(ItemStack stack) {
      stack.remove(DataComponents.CUSTOM_MODEL_DATA);
   }

   private static boolean isInShatterCycle(ItemStack stack) {
      CustomModelData cmd = (CustomModelData)stack.get(DataComponents.CUSTOM_MODEL_DATA);
      if (cmd == null) {
         return false;
      }

      if (cmd.strings().size() != 1) {
         return false;
      }

      String stage = (String)cmd.strings().get(0);
      return "1".equals(stage) || "2".equals(stage) || "3".equals(stage);
   }

   private void spawnShatterShards(ServerLevel level, ServerPlayer player, Entity target) {
      double cx = target.getX();
      double cy = target.getY() + target.getBbHeight() * 0.5;
      double cz = target.getZ();

      for (int i = 0; i < 28; i++) {
         AmethystShardEntity shard = (AmethystShardEntity)OneItemModEntities.AMETHYST_SHARD.create(level, EntitySpawnReason.MOB_SUMMONED);
         if (shard != null) {
            shard.snapTo(cx, cy, cz, 0.0F, 0.0F);
            double theta = this.rng.nextDouble() * Math.PI * 2.0;
            double horiz = this.rng.nextDouble();
            double dx = Math.cos(theta) * horiz;
            double dz = Math.sin(theta) * horiz;
            double dy = 0.3 + this.rng.nextDouble() * 0.9;
            Vec3 dir = new Vec3(dx, dy, dz).normalize();
            float speed = 0.5F + this.rng.nextFloat() * 0.79999995F;
            shard.launchAsProjectile(dir, speed, player, 3.0F);
            TweakSpawnTag.mark(shard);
            level.addFreshEntity(shard);
         }
      }
   }

   private void playShatterEffects(ServerLevel level, Entity target) {
      double cx = target.getX();
      double cy = target.getY() + target.getBbHeight() * 0.5;
      double cz = target.getZ();
      level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 60, 0.8, 0.6, 0.8, 0.2);
      level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 20, 0.4, 0.4, 0.4, 0.2);
      level.sendParticles(ParticleTypes.CRIT, cx, cy, cz, 25, 0.5, 0.5, 0.5, 0.3);
      level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.6F, 0.7F);
      level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.4F, 0.9F);
      level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
      level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.8F);
   }

   private void playRepairStepEffects(ServerLevel level, ServerPlayer player, float pitch) {
      double px = player.getX();
      double py = player.getY() + player.getBbHeight() * 0.6;
      double pz = player.getZ();
      level.sendParticles(ParticleTypes.ENCHANT, px, py, pz, 12, 0.4, 0.3, 0.4, 0.6);
      level.sendParticles(ParticleTypes.END_ROD, px, py, pz, 4, 0.3, 0.2, 0.3, 0.04);
      level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, pitch);
      level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.5F, pitch * 0.9F);
   }

   private void playRepairCompleteEffects(ServerLevel level, ServerPlayer player) {
      double px = player.getX();
      double py = player.getY() + player.getBbHeight() * 0.6;
      double pz = player.getZ();
      level.sendParticles(ParticleTypes.END_ROD, px, py, pz, 10, 0.4, 0.3, 0.4, 0.04);
      level.sendParticles(ParticleTypes.FIREWORK, px, py, pz, 8, 0.3, 0.3, 0.3, 0.1);
      level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.4F);
      level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.6F);
   }
}
