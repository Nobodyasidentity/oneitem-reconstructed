package com.oneitem.init;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class OneItemModTabs {
   public static ResourceKey<CreativeModeTab> TAB_ONE_ITEM = ResourceKey.create(
      Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath("oneitem", "one_item")
   );

   public static void load() {
      Registry.register(
         BuiltInRegistries.CREATIVE_MODE_TAB,
         TAB_ONE_ITEM,
         FabricCreativeModeTab.builder()
            .title(Component.translatable("item_group.oneitem.one_item"))
            .icon(() -> new ItemStack(OneItemModItems.ONE_SWORD))
            .displayItems((parameters, tabData) -> {
               tabData.accept(OneItemModItems.ONE_SWORD);
               tabData.accept(OneItemModItems.SUGGESTION_INFUSER);
               tabData.accept(Items.GRINDSTONE);
            })
            .build()
      );
   }
}
