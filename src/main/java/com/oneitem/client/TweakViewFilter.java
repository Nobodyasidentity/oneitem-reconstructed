package com.oneitem.client;

import com.oneitem.tweak.Tweak;
import com.oneitem.tweak.TweakRegistry;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public final class TweakViewFilter {
   private static boolean filtered = false;
   private static final Set<Identifier> visible = new HashSet<>();

   private TweakViewFilter() {
   }

   public static void showAll() {
      filtered = false;
      visible.clear();
   }

   public static void showNone() {
      filtered = true;
      visible.clear();
   }

   public static boolean show(Identifier id) {
      filtered = true;
      return visible.add(id);
   }

   public static boolean hide(Identifier id) {
      if (!filtered) {
         filtered = true;
         visible.clear();

         for (Tweak tweak : TweakRegistry.all()) {
            visible.add(tweak.id());
         }
      }

      return visible.remove(id);
   }

   public static boolean isVisible(Identifier id) {
      return !filtered || visible.contains(id);
   }

   public static int visibleCount() {
      return visible.size();
   }
}
