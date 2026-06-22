package com.oneitem.mixin.client;

import com.oneitem.client.CameraShake;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(Camera.class)
public abstract class CameraMixin {
   @Shadow
   protected abstract void move(float var1, float var2, float var3);

   @Inject(method = "update", at = @At("TAIL"))
   private void oneitem$applyShake(DeltaTracker tracker, CallbackInfo ci) {
      float[] offsets = CameraShake.currentOffsets();
      if (offsets != null) {
         this.move(offsets[0], offsets[1], offsets[2]);
      }
   }
}
