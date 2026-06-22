package com.oneitem.tweak.behavior;

import com.oneitem.util.Advancements;
import com.oneitem.util.CascadeFlags;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class BeamBehavior implements TweakBehavior {
   private static final Identifier SELF_ID = Identifier.fromNamespaceAndPath("oneitem", "beam");
   public static final double MAX_DISTANCE = 50.0;
   public static final double ORIGIN_Y_OFFSET = -0.4;
   private static final float EXPLOSION_RADIUS = 2.0F;
   private static final int EXPLODE_EVERY_TICKS = 2;
   private static final int BEAM_SOUND_EVERY_TICKS = 8;
   private static final Predicate<Entity> RAYCAST_FILTER = e -> e.isAlive() && !e.isSpectator() && e.isPickable();

   @Override
   public boolean usesRightClick() {
      return true;
   }

   @Override
   public void onUseStart(ServerLevel level, ServerPlayer player, ItemStack stack) {
      Advancements.awardTweak(player, "beam");
      level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.6F, 1.4F);
   }

   @Override
   public void onUseTick(ServerLevel level, ServerPlayer player, ItemStack stack, int remainingUseTicks) {
      int ticksUsed = 72000 - remainingUseTicks;
      Vec3 start = player.getEyePosition().add(0.0, -0.4, 0.0);
      Vec3 end = this.computeBeamEnd(player, start);
      this.spawnBeamParticles(level, start, end);
      if (ticksUsed % 2 == 0) {
         List<LivingEntity> blastVictims = this.snapshotInRadius(level, player, end);
         CascadeFlags.enterSplash();

         try {
            level.explode(player, end.x, end.y, end.z, 2.0F, ExplosionInteraction.MOB);
         } finally {
            CascadeFlags.exitSplash();
         }

         this.spawnImpactBurst(level, end);
         if (!blastVictims.isEmpty()) {
            TweakBehaviors.scheduleForPlayer(player, 1, () -> this.fanOutOnKills(player, stack, blastVictims));
         }
      }

      if (ticksUsed % 8 == 0) {
         level.playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.4F, 1.8F);
      }
   }

   @Override
   public void onUseStop(ServerLevel level, ServerPlayer player, ItemStack stack) {
      level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.5F, 1.4F);
   }

   private Vec3 computeBeamEnd(ServerPlayer player, Vec3 start) {
      Vec3 look = player.getLookAngle();
      Vec3 end = start.add(look.scale(50.0));
      BlockHitResult blockHit = player.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, player));
      double maxDistSq = blockHit.getType() == Type.MISS ? 2500.0 : blockHit.getLocation().distanceToSqr(start);
      EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
         player.level(),
         player,
         start,
         blockHit.getType() == Type.MISS ? end : blockHit.getLocation(),
         player.getBoundingBox().expandTowards(look.scale(50.0)).inflate(1.0),
         RAYCAST_FILTER,
         (float)maxDistSq
      );
      if (entityHit != null) {
         return entityHit.getLocation();
      } else {
         return blockHit.getType() != Type.MISS ? blockHit.getLocation() : end;
      }
   }

   private List<LivingEntity> snapshotInRadius(ServerLevel level, ServerPlayer player, Vec3 impact) {
      AABB area = AABB.ofSize(impact, 4.0, 4.0, 4.0);
      return level.getEntitiesOfClass(LivingEntity.class, area, e -> e != player && e.isAlive() && e.position().distanceToSqr(impact) <= 4.0);
   }

   private void fanOutOnKills(ServerPlayer player, ItemStack stack, List<LivingEntity> snapshot) {
      for (LivingEntity victim : snapshot) {
         if (!victim.isAlive() || victim.isRemoved()) {
            TweakBehaviors.fireOnAttackToOthers(player, stack, victim, SELF_ID);
         }
      }
   }

   private void spawnBeamParticles(ServerLevel level, Vec3 start, Vec3 end) {
      Vec3 dir = end.subtract(start);
      double length = dir.length();
      if (!(length < 1.0E-4)) {
         Vec3 muzzle = start.add(dir.scale(0.6 / length));
         level.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 3, 0.1, 0.1, 0.1, 0.02);
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzle.x, muzzle.y, muzzle.z, 2, 0.15, 0.15, 0.15, 0.05);
      }
   }

   private void spawnImpactBurst(ServerLevel level, Vec3 end) {
      level.sendParticles(ParticleTypes.LARGE_SMOKE, end.x, end.y, end.z, 6, 0.3, 0.3, 0.3, 0.02);
      level.sendParticles(ParticleTypes.FLAME, end.x, end.y, end.z, 8, 0.3, 0.3, 0.3, 0.05);
      level.sendParticles(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, 10, 0.4, 0.4, 0.4, 0.2);
   }
}
