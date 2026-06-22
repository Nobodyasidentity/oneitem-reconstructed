package com.oneitem.init;

import com.oneitem.effect.CurseOfAmethystEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;

public final class OneItemModEffects {
   public static Holder<MobEffect> CURSE_OF_AMETHYST;

   private OneItemModEffects() {
   }

   public static void load() {
      CURSE_OF_AMETHYST = registerEffect("curse_of_amethyst_effect", new CurseOfAmethystEffect());
   }

   private static Holder<MobEffect> registerEffect(String name, MobEffect effect) {
      Identifier id = Identifier.fromNamespaceAndPath("oneitem", name);
      return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id, effect);
   }
}
