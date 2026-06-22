package com.oneitem.tweak.behavior;

import com.oneitem.util.Advancements;
import com.oneitem.util.CascadeFlags;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ResonanceBehavior implements TweakBehavior {
   private static final Identifier SELF_ID = Identifier.fromNamespaceAndPath("oneitem", "resonance");
   private static final double CHAIN_RADIUS = 12.0;
   private static final float INITIAL_DAMAGE = 4.0F;
   private static final float DAMAGE_DECAY = 0.85F;
   private static final float DAMAGE_THRESHOLD = 0.5F;
   private static final int MAX_TENDRILS_PER_HIT = 4;
   private static final float INITIAL_ZERO_CHANCE = 0.05F;
   private static final float CHAIN_ZERO_CHANCE = 0.2F;
   private static final int TICKS_PER_BOUNCE = 4;
   private static final int PARTICLES_PER_HOP = 14;
   private final Random rng = new Random();

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
      if (player.level() instanceof ServerLevel level) {
         if (target instanceof LivingEntity origin) {
            Set<UUID> visited = new HashSet<>();
            visited.add(player.getUUID());
            visited.add(origin.getUUID());
            Advancements.awardTweak(player, "resonance");
            level.playSound(null, origin.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.8F, 0.8F);
            level.sendParticles(ParticleTypes.SONIC_BOOM, origin.getX(), origin.getY() + origin.getBbHeight() * 0.5, origin.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            this.spawnFreshTendrils(level, player, stack, origin.position(), 4.0F, visited, true);
         }
      }
   }

   private void spawnFreshTendrils(ServerLevel level, ServerPlayer player, ItemStack stack, Vec3 from, float damage, Set<UUID> visited, boolean initial) {
      if (!(damage < 0.5F)) {
         int rolled = this.rollTendrilCount(initial);
         if (rolled != 0) {
            List<LivingEntity> candidates = this.findNearby(level, from, visited);
            if (!candidates.isEmpty()) {
               Collections.shuffle(candidates, this.rng);
               int spawned = Math.min(rolled, candidates.size());

               for (int i = 0; i < spawned; i++) {
                  LivingEntity next = candidates.get(i);
                  if (visited.add(next.getUUID())) {
                     int delay = 4 + i;
                     TweakBehaviors.scheduleForPlayer(player, delay, () -> this.performBounce(level, player, stack, from, next, damage, visited));
                  }
               }
            }
         }
      }
   }

   private List<LivingEntity> findNearby(ServerLevel level, Vec3 from, Set<UUID> visited) {
      AABB area = AABB.ofSize(from, 24.0, 24.0, 24.0);
      List<LivingEntity> candidates = level.getEntitiesOfClass(
         LivingEntity.class, area, e -> e.isAlive() && !visited.contains(e.getUUID()) && e.distanceToSqr(from) <= 144.0
      );
      return new ArrayList<>(candidates);
   }

   private void performBounce(ServerLevel level, ServerPlayer player, ItemStack stack, Vec3 from, LivingEntity target, float damage, Set<UUID> visited) {
      if (!target.isRemoved()) {
         Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
         this.spawnSculkTrail(level, from, to);
         if (target.isAlive()) {
            DamageSource source = level.damageSources().sonicBoom(player);
            target.hurtTime = 0;
            CascadeFlags.enterSplash();

            try {
               target.hurtServer(level, source, damage);
               TweakBehaviors.fireOnAttackToOthers(player, stack, target, SELF_ID);
            } finally {
               CascadeFlags.exitSplash();
            }
         }

         level.playSound(null, target.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.4F, 1.6F);
         level.sendParticles(ParticleTypes.SONIC_BOOM, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
         this.spawnFreshTendrils(level, player, stack, target.position(), damage * 0.85F, visited, false);
      }
   }

   private int rollTendrilCount(boolean initial) {
      float zeroChance = initial ? 0.05F : 0.2F;
      return this.rng.nextFloat() < zeroChance ? 0 : 1 + this.rng.nextInt(4);
   }

   private void spawnSculkTrail(ServerLevel level, Vec3 from, Vec3 to) {
      Vec3 delta = to.subtract(from);
      Vec3 perp = new Vec3(-delta.z, 0.0, delta.x);
      double perpLen = perp.length();
      if (perpLen > 1.0E-4) {
         perp = perp.scale(1.0 / perpLen);
      }

      double arc = (this.rng.nextDouble() - 0.5) * 0.8;

      for (int i = 0; i <= 14; i++) {
         double t = i / 14.0;
         double sineArc = Math.sin(t * Math.PI) * arc;
         double x = from.x + delta.x * t + perp.x * sineArc;
         double y = from.y + delta.y * t + perp.y * sineArc;
         double z = from.z + delta.z * t + perp.z * sineArc;
         level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, x, y, z, 1, 0.05, 0.05, 0.05, 0.0);
         if ((i & 1) == 0) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, x, y, z, 1, 0.02, 0.02, 0.02, 0.0);
         }
      }
   }
}
