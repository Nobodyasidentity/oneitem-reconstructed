package com.oneitem.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class CameraShake {
   private static long startTimeMs;
   private static int durationMs;
   private static float intensity;
   private static boolean active;

   private CameraShake() {
   }

   public static void trigger(float intensity, int durationMs) {
      if (active) {
         long elapsed = System.currentTimeMillis() - startTimeMs;
         float remainingDecay = elapsed >= CameraShake.durationMs ? 0.0F : (float)Math.pow(1.0 - (double)elapsed / CameraShake.durationMs, 2.0);
         float currentAmp = CameraShake.intensity * remainingDecay;
         if (intensity <= currentAmp) {
            return;
         }
      }

      CameraShake.intensity = intensity;
      CameraShake.durationMs = Math.max(50, durationMs);
      startTimeMs = System.currentTimeMillis();
      active = true;
   }

   public static float[] currentOffsets() {
      if (!active) {
         return null;
      } else {
         long elapsed = System.currentTimeMillis() - startTimeMs;
         if (elapsed >= durationMs) {
            active = false;
            return null;
         } else {
            double tSec = elapsed / 1000.0;
            double progress = (double)elapsed / durationMs;
            double decay = (1.0 - progress) * (1.0 - progress);
            double amp = intensity * decay;
            return new float[]{
               (float)(Math.sin(tSec * 31.0) * amp), (float)(Math.sin(tSec * 24.5 + 1.7) * amp * 0.55), (float)(Math.sin(tSec * 37.0 + 3.1) * amp * 0.85)
            };
         }
      }
   }
}
