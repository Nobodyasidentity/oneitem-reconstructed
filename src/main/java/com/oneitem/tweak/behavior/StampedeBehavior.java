package com.oneitem.tweak.behavior;

import com.oneitem.util.Advancements;
import com.oneitem.util.CascadeFlags;
import com.oneitem.util.TweakSpawnTag;
import java.util.Random;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.cow.MushroomCow.Variant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class StampedeBehavior implements TweakBehavior {
   private static final int COUNT = 147;
   private static final double SPAWN_SPREAD = 9.0;
   private static final int Y_SCAN_BELOW = 2;
   private static final int Y_SCAN_ABOVE = 6;
   private static final int SPAWN_RETRIES = 8;
   private final Random rng = new Random();

   @Override
   public void onDamageDealt(ServerPlayer player, ItemStack stack, LivingEntity victim, DamageSource source, float damage) {
      if (player.level() instanceof ServerLevel level) {
         if (!CascadeFlags.inSplash()) {
            if (!TweakSpawnTag.isMarked(victim)) {
               Advancements.awardTweak(player, "stampede");
               this.triggerStampede(level, victim);
            }
         }
      }
   }

   @Override
   public void onKill(ServerPlayer player, ItemStack stack, LivingEntity killed) {
      if (player.level() instanceof ServerLevel level) {
         if (!CascadeFlags.inSplash()) {
            if (!TweakSpawnTag.isMarked(killed)) {
               Advancements.awardTweak(player, "stampede");
               this.triggerStampede(level, killed);
            }
         }
      }
   }

   private void triggerStampede(ServerLevel level, LivingEntity victim) {
      double cx = victim.getX();
      double cy = victim.getY();
      double cz = victim.getZ();
      level.sendParticles(ParticleTypes.EXPLOSION, cx, cy + 0.5, cz, 4, 1.5, 0.4, 1.5, 0.0);
      level.playSound(null, victim.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 1.4F);
      int spawned = 0;

      for (int i = 0; i < 147; i++) {
         Vec3 spawn = this.pickOpenSpot(level, cx, cy, cz);
         if (spawn != null) {
            MushroomCow cow = (MushroomCow)EntityType.MOOSHROOM.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (cow == null) {
               return;
            }

            cow.setComponent(DataComponents.MOOSHROOM_VARIANT, Variant.BROWN);
            cow.setBaby(true);
            cow.snapTo(spawn.x, spawn.y, spawn.z, this.rng.nextFloat() * 360.0F, 0.0F);
            TweakSpawnTag.mark(cow);
            level.addFreshEntity(cow);
            spawned++;
            level.sendParticles(ParticleTypes.POOF, spawn.x, spawn.y + 0.3, spawn.z, 4, 0.2, 0.2, 0.2, 0.03);
            if ((spawned & 3) == 0) {
               level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spawn.x, spawn.y + 0.6, spawn.z, 1, 0.1, 0.1, 0.1, 0.0);
            }
         }
      }
   }

   private Vec3 pickOpenSpot(ServerLevel level, double cx, double cy, double cz) {
      int baseY = (int)Math.floor(cy);
      MutableBlockPos cursor = new MutableBlockPos();

      for (int attempt = 0; attempt < 8; attempt++) {
         double x = cx + (this.rng.nextDouble() - 0.5) * 2.0 * 9.0;
         double z = cz + (this.rng.nextDouble() - 0.5) * 2.0 * 9.0;
         int blockX = (int)Math.floor(x);
         int blockZ = (int)Math.floor(z);

         for (int dy = -2; dy <= 6; dy++) {
            cursor.set(blockX, baseY + dy, blockZ);
            if (level.getBlockState(cursor).isAir() && level.getBlockState(cursor.above()).isAir()) {
               return new Vec3(x, baseY + dy + 0.05, z);
            }
         }
      }

      return null;
   }
}
