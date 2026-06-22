package com.oneitem.init;

import com.oneitem.item.OneSwordItem;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;

public class OneItemModItems {
   public static Item ONE_SWORD;
   public static Item SUGGESTION_INFUSER;
   public static Item GREEN_DOOR;

   public static void load() {
      ONE_SWORD = register("one_sword", OneSwordItem::new);
      SUGGESTION_INFUSER = block(OneItemModBlocks.SUGGESTION_INFUSER, "suggestion_infuser");
      GREEN_DOOR = block(OneItemModBlocks.GREEN_DOOR, "green_door");
   }

   private static <I extends Item> I register(String name, Function<Properties, ? extends I> supplier) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("oneitem", name));
      I item = (I)supplier.apply(new Properties().setId(key));
      return (I)Registry.register(BuiltInRegistries.ITEM, key, item);
   }

   private static Item block(Block block, String name) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("oneitem", name));
      BlockItem item = new BlockItem(block, new Properties().setId(key));
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, item);
   }
}
