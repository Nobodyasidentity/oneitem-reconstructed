package com.oneitem.tweak.behavior;

import com.mojang.serialization.Codec;
import com.oneitem.network.CrystallizationStatePayload;
import com.oneitem.util.Advancements;
import com.oneitem.util.ServerTickQueue;
import java.util.Random;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class CrystallizationBehavior implements TweakBehavior {
   public static final AttachmentType<Integer> STAGE = AttachmentRegistry.create(
      Identifier.fromNamespaceAndPath("oneitem", "crystallization_stage"), builder -> builder.persistent(Codec.INT).initializer(() -> 0)
   );
   public static final AttachmentType<Long> NEXT_PROGRESS_AT = AttachmentRegistry.createPersistent(
      Identifier.fromNamespaceAndPath("oneitem", "crystallization_progress_at"), Codec.LONG
   );
   private static final int TICKS_BETWEEN_STAGES = 30;
   private static final int PROGRESSION_TICK_INTERVAL = 5;
   private static final float SHARD_DAMAGE = 3.0F;
   private static final int MAX_SLOWNESS_AMP = 4;
   private final Random rng = new Random();

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
      if (target instanceof LivingEntity living) {
         if (!(target instanceof Player)) {
            if (player.level() instanceof ServerLevel level) {
               Advancements.awardTweak(player, "crystallization");
               int var7 = (Integer)living.getAttachedOrElse(STAGE, 0);
               this.advanceStage(level, living, var7 + 1);
               if (var7 == 0) {
                  this.scheduleProgressionTick(level, living);
               }
            }
         }
      }
   }

   @Override
   public void onKill(ServerPlayer player, ItemStack stack, LivingEntity killed) {
      if (killed.hasAttached(STAGE)) {
         if (killed.level() instanceof ServerLevel level) {
            this.shatterAndDrop(level, killed);
            this.clearAttachments(level, killed);
         }
      }
   }

   public static void resumeProgression(ServerLevel level, LivingEntity living) {
      new CrystallizationBehavior().scheduleProgressionTick(level, living);
   }

   public static void broadcastStage(ServerLevel level, LivingEntity entity, int stage) {
      CrystallizationStatePayload payload = new CrystallizationStatePayload(entity.getId(), stage);

      for (ServerPlayer viewer : PlayerLookup.tracking(entity)) {
         ServerPlayNetworking.send(viewer, payload);
      }
   }

   private void scheduleProgressionTick(ServerLevel level, LivingEntity living) {
      ServerTickQueue.schedule(5, () -> this.tickProgression(level, living));
   }

   private void tickProgression(ServerLevel level, LivingEntity living) {
      if (!living.isRemoved() && living.isAlive()) {
         int stage = (Integer)living.getAttachedOrElse(STAGE, 0);
         if (stage > 0) {
            MobEffectInstance slow = new MobEffectInstance(MobEffects.SLOWNESS, 20, slownessAmpForStage(stage), false, false, true);
            living.addEffect(slow);
            long progressAt = (Long)living.getAttachedOrElse(NEXT_PROGRESS_AT, 0L);
            if (level.getGameTime() >= progressAt) {
               this.advanceStage(level, living, stage + 1);
            }

            this.scheduleProgressionTick(level, living);
         }
      } else {
         this.clearAttachments(level, living);
      }
   }

   private void advanceStage(ServerLevel level, LivingEntity living, int newStage) {
      living.setAttached(STAGE, newStage);
      living.setAttached(NEXT_PROGRESS_AT, level.getGameTime() + 30L);
      broadcastStage(level, living, newStage);
      this.applyStageEffects(level, living, newStage);
      this.spawnShardPuff(level, living, shardsAddedAtStage(newStage));
      this.dealShardDamage(level, living);
   }

   private void dealShardDamage(ServerLevel level, LivingEntity living) {
      DamageSource src = level.damageSources().generic();
      living.invulnerableTime = 0;
      living.hurtTime = 0;
      boolean dealt = living.hurtServer(level, src, 3.0F);
      if (dealt) {
         double cx = living.getX();
         double cy = living.getY() + living.getBbHeight() * 0.5;
         double cz = living.getZ();
         level.sendParticles(ParticleTypes.CRIT, cx, cy, cz, 14, 0.4, 0.4, 0.4, 0.35);
         level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 8, 0.3, 0.3, 0.3, 0.05);
      }
   }

   private void applyStageEffects(ServerLevel level, LivingEntity living, int stage) {
      MobEffectInstance slow = new MobEffectInstance(MobEffects.SLOWNESS, 70, slownessAmpForStage(stage), false, false, true);
      living.addEffect(slow);
      double cx = living.getX();
      double cy = living.getY() + living.getBbHeight() * 0.5;
      double cz = living.getZ();
      float pitch = Math.min(0.55F + stage * 0.15F, 1.8F);
      level.playSound(null, living.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.0F, pitch);
      level.playSound(null, living.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 0.8F, pitch * 0.8F);
      int scale = Math.min(stage, 6);
      level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 10 + scale * 5, 0.4, 0.5, 0.4, 0.05);
      level.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 8 + scale * 3, 0.3, 0.4, 0.3, 0.3);
      level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 4 + scale * 2, 0.3, 0.3, 0.3, 0.03);
   }

   private static int shardsAddedAtStage(int stage) {
      return switch (stage) {
         case 1 -> 4;
         case 2 -> 5;
         case 3 -> 7;
         case 4 -> 10;
         default -> 3;
      };
   }

   private static int slownessAmpForStage(int stage) {
      return Math.min(Math.max(stage - 1, 0), 4);
   }

   private void spawnShardPuff(ServerLevel level, LivingEntity host, int count) {
      double cx = host.getX();
      double cy = host.getY() + host.getBbHeight() * 0.5;
      double cz = host.getZ();
      double r = Math.max(host.getBbWidth(), host.getBbHeight()) * 0.5;
      level.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 4 + count * 2, r, r * 0.8, r, 0.3);
      level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 6 + count, r * 0.8, r * 0.7, r * 0.8, 0.05);
   }

   private void shatterAndDrop(ServerLevel level, LivingEntity killed) {
      double cx = killed.getX();
      double cy = killed.getY() + killed.getBbHeight() * 0.5;
      double cz = killed.getZ();
      level.playSound(null, killed.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.4F, 0.8F);
      level.playSound(null, killed.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.2F, 1.0F);
      level.playSound(null, killed.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.0F, 1.4F);
      level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 60, 0.9, 0.9, 0.9, 0.2);
      level.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 40, 0.7, 0.7, 0.7, 0.4);
      level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 25, 0.7, 0.7, 0.7, 0.15);
      level.sendParticles(ParticleTypes.FIREWORK, cx, cy, cz, 20, 0.6, 0.6, 0.6, 0.25);
      ItemStack drop = new ItemStack(Items.AMETHYST_SHARD, 2 + this.rng.nextInt(3));
      ItemEntity dropEntity = new ItemEntity(level, cx, cy, cz, drop);
      level.addFreshEntity(dropEntity);
   }

   private void clearAttachments(ServerLevel level, LivingEntity entity) {
      entity.removeAttached(STAGE);
      entity.removeAttached(NEXT_PROGRESS_AT);
      broadcastStage(level, entity, 0);
   }
}
