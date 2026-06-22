package com.oneitem.tweak.behavior;

import com.oneitem.entity.PartialCowEntity;
import com.oneitem.init.OneItemModEntities;
import com.oneitem.util.Advancements;
import com.oneitem.util.TweakSpawnTag;
import java.util.Random;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.CowVariant;
import net.minecraft.world.entity.animal.cow.CowVariants;
import net.minecraft.world.item.ItemStack;

public class CowsBehavior implements TweakBehavior {
   private static final int FULL_COW_COUNT = 37;
   private static final double SPAWN_SPREAD = 5.0;
   private static final ResourceKey<CowVariant>[] VARIANTS = new ResourceKey[]{CowVariants.TEMPERATE, CowVariants.WARM, CowVariants.COLD};
   private final Random rng = new Random();

   @Override
   public boolean skipsCascades() {
      return true;
   }

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
      if (player.level() instanceof ServerLevel level) {
         if (!TweakSpawnTag.isMarked(target)) {
            double cx = target.getX();
            double cy = target.getY();
            double cz = target.getZ();
            Advancements.awardTweak(player, "cows_37_185");
            level.playSound(null, target.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_COW_BELL.value(), SoundSource.NEUTRAL, 1.2F, 0.9F);

            for (int i = 0; i < 37; i++) {
               double x = cx + (this.rng.nextDouble() - 0.5) * 2.0 * 5.0;
               double y = cy + this.rng.nextDouble() * 0.3;
               double z = cz + (this.rng.nextDouble() - 0.5) * 2.0 * 5.0;
               Cow cow = (Cow)EntityType.COW.create(level, EntitySpawnReason.MOB_SUMMONED);
               if (cow != null) {
                  Holder<CowVariant> variant = this.pickVariant(level);
                  cow.setComponent(DataComponents.COW_VARIANT, variant);
                  cow.snapTo(x, y, z, this.rng.nextFloat() * 360.0F, 0.0F);
                  TweakSpawnTag.mark(cow);
                  level.addFreshEntity(cow);
                  level.sendParticles(ParticleTypes.POOF, x, y + 0.3, z, 3, 0.2, 0.2, 0.2, 0.02);
               }
            }

            this.spawnPartialCow(level, cx, cy, cz);
         }
      }
   }

   private void spawnPartialCow(ServerLevel level, double cx, double cy, double cz) {
      double x = cx + (this.rng.nextDouble() - 0.5) * 2.0;
      double y = cy + this.rng.nextDouble() * 0.3;
      double z = cz + (this.rng.nextDouble() - 0.5) * 2.0;
      PartialCowEntity partial = (PartialCowEntity)OneItemModEntities.PARTIAL_COW.create(level, EntitySpawnReason.MOB_SUMMONED);
      if (partial != null) {
         partial.setTextureVariant(this.rng.nextInt(3));
         partial.snapTo(x, y, z, this.rng.nextFloat() * 360.0F, 0.0F);
         partial.setCustomName(Component.literal("0.185 of a Cow"));
         partial.setCustomNameVisible(true);
         partial.setPersistenceRequired();
         TweakSpawnTag.mark(partial);
         level.addFreshEntity(partial);
         level.sendParticles(ParticleTypes.ENCHANT, x, y + 1.0, z, 24, 0.4, 0.6, 0.4, 0.4);
         level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.8, z, 8, 0.3, 0.4, 0.3, 0.1);
      }
   }

   private Holder<CowVariant> pickVariant(ServerLevel level) {
      ResourceKey<CowVariant> key = VARIANTS[this.rng.nextInt(VARIANTS.length)];
      return level.registryAccess().lookupOrThrow(Registries.COW_VARIANT).getOrThrow(key);
   }
}
