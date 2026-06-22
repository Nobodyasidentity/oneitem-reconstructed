package com.oneitem.util;

public final class CascadeFlags {
   private static final ThreadLocal<Integer> SPLASH_DEPTH = ThreadLocal.withInitial(() -> 0);

   private CascadeFlags() {
   }

   public static void enterSplash() {
      SPLASH_DEPTH.set(SPLASH_DEPTH.get() + 1);
   }

   public static void exitSplash() {
      int next = SPLASH_DEPTH.get() - 1;
      if (next < 0) {
         next = 0;
      }

      SPLASH_DEPTH.set(next);
   }

   public static boolean inSplash() {
      return SPLASH_DEPTH.get() > 0;
   }
}
