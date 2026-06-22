package com.oneitem.entity;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AmethystShardEntity extends Entity {
   private static final String TAG_HOST = "HostUUID";
   private static final String TAG_LOCAL_X = "LocalX";
   private static final String TAG_LOCAL_Y = "LocalY";
   private static final String TAG_LOCAL_Z = "LocalZ";
   private static final String TAG_LOCAL_YAW = "LocalYaw";
   private static final String TAG_LOCAL_PITCH = "LocalPitch";
   private static final String TAG_TTL = "TTL";
   private static final String TAG_PROJECTILE = "Projectile";
   private static final String TAG_SHOOTER = "Shooter";
   private static final String TAG_PROJECTILE_DAMAGE = "ProjectileDamage";
   private static final int MAX_TTL = 6000;
   private static final int LOST_HOST_GRACE_TICKS = 20;
   private static final int PROJECTILE_TTL = 100;
   private static final double PROJECTILE_DRAG = 0.99;
   private static final double PROJECTILE_GRAVITY = 0.04;
   private static final double PROJECTILE_HIT_RADIUS = 0.5;
   private UUID hostUuid;
   private float localX;
   private float localY;
   private float localZ;
   private float localYaw;
   private float localPitch;
   private boolean projectile = false;
   private UUID shooterUuid;
   private float projectileDamage = 0.0F;
   private int ttl = 6000;

   public AmethystShardEntity(EntityType<? extends AmethystShardEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   public void attachToHost(LivingEntity host, float bodyX, float bodyY, float bodyZ, float bodyYaw, float bodyPitch) {
      this.hostUuid = host.getUUID();
      this.localX = bodyX;
      this.localY = bodyY;
      this.localZ = bodyZ;
      this.localYaw = bodyYaw;
      this.localPitch = bodyPitch;
      this.projectile = false;
   }

   public void launchAsProjectile(Vec3 direction, float speed, Entity shooter, float damage) {
      this.projectile = true;
      this.hostUuid = null;
      this.shooterUuid = shooter != null ? shooter.getUUID() : null;
      this.projectileDamage = damage;
      this.ttl = 100;
      Vec3 vel = direction.normalize().scale(speed);
      this.setDeltaMovement(vel);
      this.updateRotationFromVelocity(vel);
   }

   public void tick() {
      super.tick();
      Vec3 vel = this.getDeltaMovement();
      if (vel.lengthSqr() > 1.0E-6) {
         Vec3 nextPos = this.position().add(vel);
         this.setPos(nextPos.x, nextPos.y, nextPos.z);
         Vec3 nextVel = vel.scale(0.99).add(0.0, -0.04, 0.0);
         this.setDeltaMovement(nextVel);
         this.updateRotationFromVelocity(nextVel);
      }

      if (!this.level().isClientSide()) {
         if (this.level() instanceof ServerLevel sl) {
            this.ttl--;
            if (this.ttl <= 0) {
               this.discard();
            } else {
               if (this.projectile) {
                  this.tickProjectileServer(sl);
               } else {
                  this.tickHostFollow(sl);
               }
            }
         }
      }
   }

   private void tickProjectileServer(ServerLevel sl) {
      Vec3 prevPos = new Vec3(this.xo, this.yo, this.zo);
      Vec3 currentPos = this.position();
      sl.sendParticles(ParticleTypes.ENCHANT, currentPos.x, currentPos.y, currentPos.z, 1, 0.05, 0.05, 0.05, 0.0);
      AABB pathBB = new AABB(prevPos, currentPos).inflate(0.5);
      List<LivingEntity> nearby = sl.getEntitiesOfClass(LivingEntity.class, pathBB, e -> e.isAlive() && e.getId() != this.getId());
      LivingEntity hitEntity = null;
      double bestDistSq = Double.MAX_VALUE;

      for (LivingEntity candidate : nearby) {
         double d = candidate.getBoundingBox().getCenter().distanceToSqr(prevPos);
         if (d < bestDistSq) {
            bestDistSq = d;
            hitEntity = candidate;
         }
      }

      if (hitEntity != null) {
         this.onHitEntity(sl, hitEntity);
      } else {
         BlockHitResult blockHit = sl.clip(new ClipContext(prevPos, currentPos, Block.COLLIDER, Fluid.NONE, this));
         if (blockHit.getType() != Type.MISS) {
            this.onHitBlock(sl, blockHit);
         }
      }
   }

   private void tickHostFollow(ServerLevel sl) {
      if (this.hostUuid != null) {
         Entity host = sl.getEntity(this.hostUuid);
         if (host == null) {
            if (this.ttl > 20) {
               this.ttl = 20;
            }
         } else if (host.isAlive() && host instanceof LivingEntity living) {
            this.ttl = 6000;
            float bodyYaw = living.yBodyRot;
            double Y = Math.toRadians(bodyYaw);
            double cosY = Math.cos(Y);
            double sinY = Math.sin(Y);
            double worldOffX = -this.localX * cosY - this.localZ * sinY;
            double worldOffZ = -this.localX * sinY + this.localZ * cosY;
            double targetX = living.getX() + worldOffX;
            double targetY = living.getY() + living.getBbHeight() * 0.5 + this.localY;
            double targetZ = living.getZ() + worldOffZ;
            this.setPos(targetX, targetY, targetZ);
            this.setYRot(this.localYaw + bodyYaw);
            this.setXRot(this.localPitch);
         } else {
            this.discard();
         }
      }
   }

   private void onHitEntity(ServerLevel sl, LivingEntity target) {
      if (this.projectileDamage > 0.0F) {
         ServerPlayer shooter = null;
         if (this.shooterUuid != null && sl.getEntity(this.shooterUuid) instanceof ServerPlayer p) {
            shooter = p;
         }

         DamageSource source = shooter != null ? sl.damageSources().playerAttack(shooter) : sl.damageSources().generic();
         target.invulnerableTime = 0;
         target.hurtTime = 0;
         target.hurtServer(sl, source, this.projectileDamage);
      }

      Vec3 p = this.position();
      sl.sendParticles(ParticleTypes.WITCH, p.x, p.y, p.z, 10, 0.2, 0.2, 0.2, 0.05);
      sl.sendParticles(ParticleTypes.ENCHANT, p.x, p.y, p.z, 6, 0.15, 0.15, 0.15, 0.25);
      sl.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.5F, 1.3F);
      this.discard();
   }

   private void onHitBlock(ServerLevel sl, BlockHitResult hit) {
      Vec3 p = hit.getLocation();
      sl.sendParticles(ParticleTypes.WITCH, p.x, p.y, p.z, 5, 0.1, 0.1, 0.1, 0.02);
      sl.sendParticles(ParticleTypes.ENCHANT, p.x, p.y, p.z, 3, 0.05, 0.05, 0.05, 0.15);
      sl.playSound(null, BlockPos.containing(p), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.3F, 1.2F);
      this.discard();
   }

   private void updateRotationFromVelocity(Vec3 vel) {
      double lenSq = vel.lengthSqr();
      if (!(lenSq < 1.0E-4)) {
         double len = Math.sqrt(lenSq);
         float yaw = (float)Math.toDegrees(Math.atan2(-vel.x, vel.z));
         float pitch = (float)(-Math.toDegrees(Math.asin(vel.y / len)));
         this.setYRot(yaw);
         this.setXRot(pitch);
      }
   }

   protected void defineSynchedData(Builder builder) {
   }

   protected void readAdditionalSaveData(ValueInput input) {
      this.hostUuid = (UUID)input.read("HostUUID", UUIDUtil.CODEC).orElse(null);
      this.localX = input.getFloatOr("LocalX", 0.0F);
      this.localY = input.getFloatOr("LocalY", 0.0F);
      this.localZ = input.getFloatOr("LocalZ", 0.0F);
      this.localYaw = input.getFloatOr("LocalYaw", 0.0F);
      this.localPitch = input.getFloatOr("LocalPitch", 0.0F);
      this.ttl = input.getIntOr("TTL", 6000);
      this.projectile = input.getBooleanOr("Projectile", false);
      this.shooterUuid = (UUID)input.read("Shooter", UUIDUtil.CODEC).orElse(null);
      this.projectileDamage = input.getFloatOr("ProjectileDamage", 0.0F);
   }

   protected void addAdditionalSaveData(ValueOutput output) {
      if (this.hostUuid != null) {
         output.store("HostUUID", UUIDUtil.CODEC, this.hostUuid);
      }

      output.putFloat("LocalX", this.localX);
      output.putFloat("LocalY", this.localY);
      output.putFloat("LocalZ", this.localZ);
      output.putFloat("LocalYaw", this.localYaw);
      output.putFloat("LocalPitch", this.localPitch);
      output.putInt("TTL", this.ttl);
      output.putBoolean("Projectile", this.projectile);
      if (this.shooterUuid != null) {
         output.store("Shooter", UUIDUtil.CODEC, this.shooterUuid);
      }

      output.putFloat("ProjectileDamage", this.projectileDamage);
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
      return false;
   }
}
