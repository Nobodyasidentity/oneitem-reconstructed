package com.oneitem.util;

import com.oneitem.OneItemMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class Advancements {
   private static final String CRITERION = "unlock";

   private Advancements() {
   }

   public static void award(ServerPlayer player, Identifier advancementId) {
      if (player.level() instanceof ServerLevel level) {
         AdvancementHolder holder = resolve(level, advancementId);
         if (holder != null) {
            player.getAdvancements().award(holder, "unlock");
         }
      }
   }

   public static void awardTweak(ServerPlayer player, String tweakPath) {
      award(player, Identifier.fromNamespaceAndPath("oneitem", "tweaks/" + tweakPath));
   }

   public static void awardNearby(ServerLevel level, double x, double y, double z, double radius, Identifier advancementId) {
      AdvancementHolder holder = resolve(level, advancementId);
      if (holder != null) {
         double r2 = radius * radius;

         for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(x, y, z) <= r2) {
               player.getAdvancements().award(holder, "unlock");
            }
         }
      }
   }

   private static AdvancementHolder resolve(ServerLevel level, Identifier advancementId) {
      AdvancementHolder holder = level.getServer().getAdvancements().get(advancementId);
      if (holder == null) {
         OneItemMod.LOGGER.warn("Missing advancement {} — cannot award", advancementId);
      }

      return holder;
   }
}
