package com.oneitem.mixin.client;

import com.oneitem.client.access.LivingEntityRenderStateAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Environment(EnvType.CLIENT)
@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateMixin implements LivingEntityRenderStateAccessor {
   @Unique
   private int oneitem$crystallizationStage = 0;
   @Unique
   private int oneitem$crystallizationEntityId = 0;
   @Unique
   private boolean oneitem$cursedByAmethyst = false;

   @Override
   public int oneitem$getCrystallizationStage() {
      return this.oneitem$crystallizationStage;
   }

   @Override
   public void oneitem$setCrystallizationStage(int stage) {
      this.oneitem$crystallizationStage = stage;
   }

   @Override
   public int oneitem$getCrystallizationEntityId() {
      return this.oneitem$crystallizationEntityId;
   }

   @Override
   public void oneitem$setCrystallizationEntityId(int id) {
      this.oneitem$crystallizationEntityId = id;
   }

   @Override
   public boolean oneitem$isCursedByAmethyst() {
      return this.oneitem$cursedByAmethyst;
   }

   @Override
   public void oneitem$setCursedByAmethyst(boolean cursed) {
      this.oneitem$cursedByAmethyst = cursed;
   }
}
