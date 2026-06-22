package com.oneitem.init;

import com.oneitem.tweak.AppliedTweaks;
import com.oneitem.tweak.DamageStackState;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public class OneItemModComponents {
   public static DataComponentType<AppliedTweaks> APPLIED_TWEAKS;
   public static DataComponentType<DamageStackState> DAMAGE_STACK_STATE;

   public static void load() {
      APPLIED_TWEAKS = (DataComponentType<AppliedTweaks>)Registry.register(
         BuiltInRegistries.DATA_COMPONENT_TYPE,
         Identifier.fromNamespaceAndPath("oneitem", "applied_tweaks"),
         DataComponentType.<AppliedTweaks>builder().persistent(AppliedTweaks.CODEC).networkSynchronized(AppliedTweaks.STREAM_CODEC).cacheEncoding().build()
      );
      DAMAGE_STACK_STATE = (DataComponentType<DamageStackState>)Registry.register(
         BuiltInRegistries.DATA_COMPONENT_TYPE,
         Identifier.fromNamespaceAndPath("oneitem", "damage_stack_state"),
         DataComponentType.<DamageStackState>builder().persistent(DamageStackState.CODEC).networkSynchronized(DamageStackState.STREAM_CODEC).cacheEncoding().build()
      );
   }
}
