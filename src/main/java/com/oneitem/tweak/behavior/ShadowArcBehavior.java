package com.oneitem.tweak.behavior;

import com.oneitem.util.Advancements;
import com.oneitem.util.CascadeFlags;
import com.oneitem.util.ServerTickQueue;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class ShadowArcBehavior implements TweakBehavior {
   private static final Identifier SELF_ID = Identifier.fromNamespaceAndPath("oneitem", "shadow_arc");
   private static final float ARC_DAMAGE = 50.0F;
   private static final double CONE_RANGE = 14.0;
   private static final double CONE_COS_ANGLE = 0.4;
   private static final double ARC_VISUAL_RADIUS = 5.0;
   private static final double PROJECTILE_SPEED = 1.2;
   private static final int PROJECTILE_MAX_TICKS = 36;
   private static final double PROJECTILE_HIT_RADIUS = 1.0;
   private static final double PROJECTILE_EXPLOSION_RADIUS = 4.0;
   private static final DustParticleOptions PURPLE_DUST = new DustParticleOptions(6689211, 1.4F);
   private static final DustParticleOptions BLACK_DUST = new DustParticleOptions(1703974, 1.6F);
   private static final DustParticleOptions MAGENTA_DUST = new DustParticleOptions(11150045, 1.2F);
   private final Random rng = new Random();

   @Override
   public boolean usesRightClick() {
      return true;
   }

   @Override
   public void tickWhileHeld(ServerLevel level, ServerPlayer player, ItemStack stack) {
      if (level.getGameTime() % 3L == 0L) {
         this.spawnAura(level, player);
      }
   }

   @Override
   public void onUseStart(ServerLevel level, ServerPlayer player, ItemStack stack) {
      Advancements.awardTweak(player, "shadow_arc");
      this.launchProjectile(level, player, stack);
   }

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
      if (player.level() instanceof ServerLevel level) {
         Advancements.awardTweak(player, "shadow_arc");
         Vec3 var10 = player.position().add(0.0, player.getBbHeight() * 0.55, 0.0);
         Vec3 look = player.getLookAngle();
         List<LivingEntity> victims = this.findInCone(level, player, var10, look);
         this.applyArcDamage(level, player, stack, target, victims);
         this.spawnArcVisual(level, var10, look);
         this.playArcSounds(level, player.blockPosition());

         for (LivingEntity victim : victims) {
            ServerTickQueue.schedule(4, () -> {
               if (!victim.isRemoved()) {
                  double vx = victim.getX();
                  double vy = victim.getY() + victim.getBbHeight() * 0.5;
                  double vz = victim.getZ();
                  level.sendParticles(BLACK_DUST, vx, vy, vz, 20, 0.4, 0.4, 0.4, 0.0);
                  level.sendParticles(ParticleTypes.SQUID_INK, vx, vy, vz, 6, 0.3, 0.3, 0.3, 0.05);
               }
            });
         }
      }
   }

   private void launchProjectile(ServerLevel level, ServerPlayer player, ItemStack stack) {
      Vec3 origin = player.getEyePosition().add(0.0, -0.2, 0.0);
      Vec3 velocity = player.getLookAngle().scale(1.2);
      level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.9F, 1.4F);
      level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 0.7F);
      level.sendParticles(BLACK_DUST, origin.x, origin.y, origin.z, 25, 0.4, 0.4, 0.4, 0.0);
      level.sendParticles(PURPLE_DUST, origin.x, origin.y, origin.z, 18, 0.4, 0.4, 0.4, 0.0);
      this.advanceProjectile(level, player, stack, origin, velocity, 0);
   }

   private void advanceProjectile(ServerLevel level, ServerPlayer player, ItemStack stack, Vec3 pos, Vec3 vel, int tick) {
      if (tick >= 36) {
         this.fizzleProjectile(level, pos);
      } else {
         Vec3 next = pos.add(vel);
         BlockHitResult blockHit = level.clip(new ClipContext(pos, next, Block.COLLIDER, Fluid.NONE, player));
         AABB segment = new AABB(pos, next).inflate(1.0);
         List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, segment, e -> e != player && e.isAlive());
         LivingEntity hitEntity = null;
         double bestDist = Double.MAX_VALUE;

         for (LivingEntity candidate : nearby) {
            double d = candidate.getBoundingBox().getCenter().distanceToSqr(pos);
            if (d < bestDist) {
               bestDist = d;
               hitEntity = candidate;
            }
         }

         this.spawnProjectileTrail(level, pos);
         if (hitEntity != null) {
            Vec3 impact = hitEntity.position().add(0.0, hitEntity.getBbHeight() * 0.5, 0.0);
            this.detonateProjectile(level, player, stack, impact);
         } else if (blockHit.getType() != Type.MISS) {
            this.detonateProjectile(level, player, stack, blockHit.getLocation());
         } else {
            TweakBehaviors.scheduleForPlayer(player, 1, () -> this.advanceProjectile(level, player, stack, next, vel, tick + 1));
         }
      }
   }

   private void spawnProjectileTrail(ServerLevel level, Vec3 pos) {
      level.sendParticles(BLACK_DUST, pos.x, pos.y, pos.z, 10, 0.25, 0.25, 0.25, 0.0);
      level.sendParticles(PURPLE_DUST, pos.x, pos.y, pos.z, 6, 0.25, 0.25, 0.25, 0.0);
      level.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y, pos.z, 4, 0.2, 0.2, 0.2, 0.05);
      level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 3, 0.15, 0.15, 0.15, 0.02);
      level.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y, pos.z, 4, 0.3, 0.3, 0.3, 0.4);
   }

   private void detonateProjectile(ServerLevel level, ServerPlayer player, ItemStack stack, Vec3 impact) {
      AABB aoe = AABB.ofSize(impact, 8.0, 8.0, 8.0);
      List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, aoe, e -> {
         if (e == player) {
            return false;
         } else {
            return !e.isAlive() ? false : e.position().distanceToSqr(impact) <= 16.0;
         }
      });
      DamageSource source = level.damageSources().playerAttack(player);
      CascadeFlags.enterSplash();

      try {
         for (LivingEntity victim : victims) {
            victim.hurtTime = 0;
            victim.hurtServer(level, source, 50.0F);
            TweakBehaviors.fireOnAttackToOthers(player, stack, victim, SELF_ID);
         }
      } finally {
         CascadeFlags.exitSplash();
      }

      level.sendParticles(BLACK_DUST, impact.x, impact.y, impact.z, 100, 1.8, 1.8, 1.8, 0.0);
      level.sendParticles(PURPLE_DUST, impact.x, impact.y, impact.z, 60, 1.5, 1.5, 1.5, 0.0);
      level.sendParticles(MAGENTA_DUST, impact.x, impact.y, impact.z, 30, 1.2, 1.2, 1.2, 0.0);
      level.sendParticles(ParticleTypes.WITCH, impact.x, impact.y, impact.z, 40, 1.0, 1.0, 1.0, 0.2);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, impact.x, impact.y, impact.z, 25, 1.0, 1.0, 1.0, 0.05);
      level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, impact.x, impact.y, impact.z, 20, 1.0, 1.0, 1.0, 0.1);
      level.sendParticles(ParticleTypes.PORTAL, impact.x, impact.y, impact.z, 50, 1.2, 1.2, 1.2, 0.8);
      BlockPos var13 = BlockPos.containing(impact);
      level.playSound(null, var13, SoundEvents.WITHER_BREAK_BLOCK, SoundSource.PLAYERS, 0.9F, 0.7F);
      level.playSound(null, var13, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.7F, 1.2F);
      level.playSound(null, var13, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.6F, 1.6F);
   }

   private void fizzleProjectile(ServerLevel level, Vec3 pos) {
      level.sendParticles(BLACK_DUST, pos.x, pos.y, pos.z, 30, 0.6, 0.6, 0.6, 0.0);
      level.sendParticles(PURPLE_DUST, pos.x, pos.y, pos.z, 20, 0.6, 0.6, 0.6, 0.0);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, 8, 0.4, 0.4, 0.4, 0.02);
      level.playSound(null, BlockPos.containing(pos), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.4F, 0.6F);
   }

   private List<LivingEntity> findInCone(ServerLevel level, ServerPlayer player, Vec3 origin, Vec3 look) {
      AABB area = AABB.ofSize(origin, 28.0, 28.0, 28.0);
      return level.getEntitiesOfClass(LivingEntity.class, area, e -> {
         if (e == player) {
            return false;
         }

         if (!e.isAlive()) {
            return false;
         }

         Vec3 toEntity = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0).subtract(origin);
         double distSq = toEntity.lengthSqr();
         if (distSq > 196.0) {
            return false;
         }

         if (distSq < 0.01) {
            return true;
         }

         Vec3 normalized = toEntity.scale(1.0 / Math.sqrt(distSq));
         return normalized.dot(look) >= 0.4;
      });
   }

   private void applyArcDamage(ServerLevel level, ServerPlayer player, ItemStack stack, Entity primaryTarget, List<LivingEntity> victims) {
      DamageSource source = level.damageSources().playerAttack(player);
      CascadeFlags.enterSplash();

      try {
         for (LivingEntity victim : victims) {
            victim.hurtTime = 0;
            victim.hurtServer(level, source, 50.0F);
            if (victim != primaryTarget) {
               TweakBehaviors.fireOnAttackToOthers(player, stack, victim, SELF_ID);
            }
         }
      } finally {
         CascadeFlags.exitSplash();
      }
   }

   private void spawnAura(ServerLevel level, ServerPlayer player) {
      long t = level.getGameTime();
      double cx = player.getX();
      double cy = player.getY() + 1.0;
      double cz = player.getZ();

      for (int i = 0; i < 2; i++) {
         double phase = t * 0.15 + i * Math.PI;
         double r = 0.9 + 0.15 * Math.sin(t * 0.07 + i);
         double dx = Math.cos(phase) * r;
         double dz = Math.sin(phase) * r;
         double dy = Math.sin(t * 0.1 + i * 1.7) * 0.4;
         level.sendParticles(PURPLE_DUST, cx + dx, cy + dy, cz + dz, 1, 0.0, 0.0, 0.0, 0.0);
         level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx + dx, cy + dy, cz + dz, 1, 0.0, 0.0, 0.0, 0.0);
      }

      for (int i = 0; i < 2; i++) {
         double phase = -(t * 0.18) + i * Math.PI;
         double r = 0.55;
         double dx = Math.cos(phase) * r;
         double dz = Math.sin(phase) * r;
         double dy = 0.3 + Math.sin(t * 0.13 + i) * 0.3;
         level.sendParticles(BLACK_DUST, cx + dx, cy + dy, cz + dz, 1, 0.0, 0.0, 0.0, 0.0);
         if ((t & 1L) == 0L) {
            level.sendParticles(ParticleTypes.WITCH, cx + dx, cy + dy + 0.4, cz + dz, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }

      if (this.rng.nextFloat() < 0.4F) {
         double dx = (this.rng.nextDouble() - 0.5) * 1.2;
         double dz = (this.rng.nextDouble() - 0.5) * 1.2;
         level.sendParticles(ParticleTypes.SMOKE, cx + dx, cy - 0.6, cz + dz, 1, 0.05, 0.05, 0.05, 0.02);
      }
   }

   private void spawnArcVisual(ServerLevel level, Vec3 origin, Vec3 look) {
      Vec3 right = new Vec3(-look.z, 0.0, look.x);
      double rl = right.length();
      if (rl > 1.0E-4) {
         right = right.scale(1.0 / rl);
      }

      int samples = 48;

      for (int i = 0; i <= 48; i++) {
         double angle = (-Math.PI / 2) + Math.PI * i / 48.0;
         double sideOffset = Math.sin(angle) * 5.0;
         double forwardOffset = Math.cos(angle) * 5.0;
         Vec3 p = origin.add(right.scale(sideOffset)).add(look.scale(forwardOffset));
         level.sendParticles(BLACK_DUST, p.x, p.y, p.z, 2, 0.1, 0.15, 0.1, 0.0);
         level.sendParticles(PURPLE_DUST, p.x, p.y, p.z, 2, 0.1, 0.15, 0.1, 0.0);
         level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.05);
         if ((i & 1) == 0) {
            level.sendParticles(ParticleTypes.PORTAL, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.4);
         }

         if (i % 4 == 0) {
            level.sendParticles(MAGENTA_DUST, p.x, p.y + 0.2, p.z, 1, 0.1, 0.1, 0.1, 0.0);
            level.sendParticles(ParticleTypes.SOUL, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
         }
      }

      level.sendParticles(BLACK_DUST, origin.x, origin.y, origin.z, 30, 0.5, 0.5, 0.5, 0.0);
      level.sendParticles(PURPLE_DUST, origin.x, origin.y, origin.z, 20, 0.5, 0.5, 0.5, 0.0);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, origin.x, origin.y, origin.z, 10, 0.4, 0.4, 0.4, 0.02);
   }

   private void playArcSounds(ServerLevel level, BlockPos pos) {
      level.playSound(null, pos, SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.8F, 0.7F);
      level.playSound(null, pos, SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 0.5F, 1.4F);
      level.playSound(null, pos, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.4F, 1.6F);
      level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 0.5F);
   }
}
