package com.oneitem.mixin.client;

import com.oneitem.client.CrystallizationStateClient;
import com.oneitem.client.access.LivingEntityRenderStateAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererCrystalMixin {
   private static final Identifier CURSE_EFFECT_ID = Identifier.fromNamespaceAndPath("oneitem", "curse_of_amethyst_effect");

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
      at = @At("TAIL")
   )
   private void oneitem$populateTweakState(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
      LivingEntityRenderStateAccessor accessor = (LivingEntityRenderStateAccessor)state;
      int stage = CrystallizationStateClient.getStage(entity.getId());
      accessor.oneitem$setCrystallizationStage(stage);
      accessor.oneitem$setCrystallizationEntityId(entity.getId());
      accessor.oneitem$setCursedByAmethyst(oneitem$isCursedByAmethyst(entity));
   }

   @Unique
   private static boolean oneitem$isCursedByAmethyst(LivingEntity entity) {
      for (MobEffectInstance instance : entity.getActiveEffects()) {
         if (instance.getEffect().is(CURSE_EFFECT_ID)) {
            return true;
         }
      }

      return false;
   }
}
