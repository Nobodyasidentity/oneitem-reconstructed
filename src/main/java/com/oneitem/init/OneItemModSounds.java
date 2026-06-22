package com.oneitem.init;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class OneItemModSounds {
   public static SoundEvent EVIL_LAUGH;

   private OneItemModSounds() {
   }

   public static void load() {
      EVIL_LAUGH = registerSound("evil_laugh");
   }

   private static SoundEvent registerSound(String name) {
      Identifier id = Identifier.fromNamespaceAndPath("oneitem", name);
      return (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
   }
}
