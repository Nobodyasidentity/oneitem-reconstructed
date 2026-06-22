package com.oneitem.effect;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public class CurseOfAmethystEffect extends MobEffect {
   private static final int COLOR = 9331632;
   private static final int SLOWNESS_AMP = 1;
   private static final int SLOWNESS_TICKS = 40;
   private static final int SLOWNESS_REFRESH_INTERVAL = 20;

   public CurseOfAmethystEffect() {
      super(MobEffectCategory.HARMFUL, 9331632);
   }

   public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
      entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, false, true));
      return true;
   }

   public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
      return duration % 20 == 0;
   }

   public void onEffectStarted(MobEffectInstance instance, LivingEntity entity) {
      if (entity.level() instanceof ServerLevel level) {
         entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, false, true));
         playOnsetEffects(level, entity);
         broadcastEffectAdd(entity, instance);
      }
   }

   public void onEffectRemoved(MobEffectInstance instance, LivingEntity entity) {
      if (entity.level() instanceof ServerLevel level) {
         playFadeEffects(level, entity);
         broadcastEffectRemove(entity, instance);
      }
   }

   public static void broadcastEffectAdd(LivingEntity entity, MobEffectInstance instance) {
      if (entity.level() instanceof ServerLevel) {
         ClientboundUpdateMobEffectPacket packet = new ClientboundUpdateMobEffectPacket(entity.getId(), instance, false);

         for (ServerPlayer viewer : PlayerLookup.tracking(entity)) {
            viewer.connection.send(packet);
         }
      }
   }

   private static void broadcastEffectRemove(LivingEntity entity, MobEffectInstance instance) {
      if (entity.level() instanceof ServerLevel) {
         ClientboundRemoveMobEffectPacket packet = new ClientboundRemoveMobEffectPacket(entity.getId(), instance.getEffect());

         for (ServerPlayer viewer : PlayerLookup.tracking(entity)) {
            viewer.connection.send(packet);
         }
      }
   }

   private static void playOnsetEffects(ServerLevel level, LivingEntity victim) {
      double cx = victim.getX();
      double cy = victim.getY() + victim.getBbHeight() * 0.5;
      double cz = victim.getZ();
      level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 60, 0.6, 0.8, 0.6, 0.15);
      level.sendParticles(ParticleTypes.SCULK_SOUL, cx, cy, cz, 20, 0.5, 0.7, 0.5, 0.1);
      level.sendParticles(ParticleTypes.PORTAL, cx, cy, cz, 40, 0.6, 0.8, 0.6, 0.6);
      level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 15, 0.4, 0.5, 0.4, 0.04);
      level.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 25, 0.5, 0.7, 0.5, 0.5);
      level.playSound(null, victim.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.3F, 0.6F);
      level.playSound(null, victim.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.4F, 0.5F);
      level.playSound(null, victim.blockPosition(), SoundEvents.WITCH_AMBIENT, SoundSource.HOSTILE, 0.7F, 0.7F);
      level.playSound(null, victim.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 0.4F, 0.9F);
      level.playSound(null, victim.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.0F, 0.6F);
   }

   private static void playFadeEffects(ServerLevel level, LivingEntity victim) {
      double cx = victim.getX();
      double cy = victim.getY() + victim.getBbHeight() * 0.5;
      double cz = victim.getZ();
      level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 18, 0.5, 0.6, 0.5, 0.04);
      level.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 25, 0.5, 0.6, 0.5, 0.4);
      level.sendParticles(ParticleTypes.POOF, cx, cy, cz, 12, 0.5, 0.6, 0.5, 0.02);
      level.playSound(null, victim.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 1.4F);
      level.playSound(null, victim.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.NEUTRAL, 0.6F, 1.6F);
   }
}
