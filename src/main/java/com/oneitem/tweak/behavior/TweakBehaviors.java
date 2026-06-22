package com.oneitem.tweak.behavior;

import com.oneitem.OneItemMod;
import com.oneitem.init.OneItemModComponents;
import com.oneitem.tweak.AppliedTweaks;
import com.oneitem.util.CascadeFlags;
import com.oneitem.util.ServerTickQueue;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public final class TweakBehaviors {
   private static final Map<Identifier, TweakBehavior> BEHAVIORS = new HashMap<>();
   private static final ThreadLocal<Integer> CASCADE_DEPTH = ThreadLocal.withInitial(() -> 0);
   private static final int MAX_CASCADE_DEPTH = 2;

   private TweakBehaviors() {
   }

   public static void load() {
      register("stampede", new StampedeBehavior());
      register("damage_stack", new DamageStackBehavior());
      register("hanami", new HanamiBehavior());
      register("resonance", new ResonanceBehavior());
      register("green_door", new GreenDoorBehavior());
      register("geode", new GeodeBehavior());
      register("beam", new BeamBehavior());
      register("damage_dealer", new DamageDealerBehavior());
      register("shadow_arc", new ShadowArcBehavior());
      register("asteroid", new AsteroidBehavior());
      register("cows_37_185", new CowsBehavior());
      register("geode_touch", new GeodeTouchBehavior());
      register("crystallization", new CrystallizationBehavior());
      register("evil_laughter", new EvilLaughterBehavior());
      register("shatter", new ShatterBehavior());
      register("curse_of_amethyst", new CurseOfAmethystBehavior());
   }

   private static void register(String path, TweakBehavior behavior) {
      BEHAVIORS.put(Identifier.fromNamespaceAndPath("oneitem", path), behavior);
   }

   public static Optional<TweakBehavior> get(Identifier id) {
      return Optional.ofNullable(BEHAVIORS.get(id));
   }

   public static void scheduleForPlayer(ServerPlayer player, int delayTicks, Runnable inner) {
      int capturedDepth = CASCADE_DEPTH.get();
      ServerTickQueue.schedule(delayTicks, () -> {
         if (!player.hasDisconnected()) {
            int prev = CASCADE_DEPTH.get();
            CASCADE_DEPTH.set(capturedDepth);

            try {
               inner.run();
            } finally {
               CASCADE_DEPTH.set(prev);
            }
         }
      });
   }

   public static void fireOnAttackToOthers(ServerPlayer player, ItemStack stack, Entity target, Identifier exceptId) {
      int depth = CASCADE_DEPTH.get();
      if (depth < 2) {
         AppliedTweaks tweaks = (AppliedTweaks)stack.getOrDefault(OneItemModComponents.APPLIED_TWEAKS, AppliedTweaks.EMPTY);
         if (!tweaks.tweaks().isEmpty()) {
            CASCADE_DEPTH.set(depth + 1);
            CascadeFlags.enterSplash();

            try {
               for (Identifier id : tweaks.tweaks()) {
                  if (!id.equals(exceptId)) {
                     TweakBehavior b = BEHAVIORS.get(id);
                     if (b != null && !b.skipsCascades()) {
                        try {
                           b.onAttack(player, stack, target);
                        } catch (Throwable t) {
                           OneItemMod.LOGGER.error("Tweak {} threw during secondary onAttack", id, t);
                        }
                     }
                  }
               }
            } finally {
               CascadeFlags.exitSplash();
               CASCADE_DEPTH.set(depth);
            }
         }
      }
   }
}
