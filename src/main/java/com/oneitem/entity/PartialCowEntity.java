package com.oneitem.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.level.Level;

public class PartialCowEntity extends Cow {
   private static final EntityDataAccessor<Byte> DATA_TEXTURE_VARIANT = SynchedEntityData.defineId(PartialCowEntity.class, EntityDataSerializers.BYTE);

   public PartialCowEntity(EntityType<? extends PartialCowEntity> type, Level level) {
      super(type, level);
   }

   protected void defineSynchedData(Builder builder) {
      super.defineSynchedData(builder);
      builder.define(DATA_TEXTURE_VARIANT, (byte)0);
   }

   public void setTextureVariant(int variant) {
      this.entityData.set(DATA_TEXTURE_VARIANT, (byte)(variant & 127));
   }

   public int getTextureVariant() {
      return (Byte)this.entityData.get(DATA_TEXTURE_VARIANT) & 0xFF;
   }
}
