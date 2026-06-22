package com.oneitem.mixin.client;

import com.oneitem.client.MaskedAmethystTextures;
import com.oneitem.client.access.LivingEntityRenderStateAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererCurseMixin {
   @Inject(
      method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Lnet/minecraft/resources/Identifier;",
      at = @At("RETURN"),
      cancellable = true
   )
   private void oneitem$curseSkin(AvatarRenderState state, CallbackInfoReturnable<Identifier> cir) {
      if (((LivingEntityRenderStateAccessor)state).oneitem$isCursedByAmethyst()) {
         Identifier original = (Identifier)cir.getReturnValue();
         if (original != null) {
            cir.setReturnValue(MaskedAmethystTextures.getOrCreate(original));
         }
      }
   }
}
