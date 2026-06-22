package com.oneitem.init;

import com.oneitem.block.GreenDoorBlock;
import com.oneitem.block.SuggestionInfuserBlock;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class OneItemModBlocks {
   public static Block SUGGESTION_INFUSER;
   public static Block GREEN_DOOR;

   public static void load() {
      SUGGESTION_INFUSER = register("suggestion_infuser", SuggestionInfuserBlock::new);
      GREEN_DOOR = register("green_door", GreenDoorBlock::new);
   }

   private static Block register(String name, Function<Properties, Block> supplier) {
      return Blocks.register(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("oneitem", name)), supplier, Properties.of());
   }
}
