package com.oneitem.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;

public class GreenDoorBlock extends DoorBlock {
   public static final MapCodec<GreenDoorBlock> CODEC = simpleCodec(p -> new GreenDoorBlock(BlockSetType.OAK, p));

   public GreenDoorBlock(Properties properties) {
      this(BlockSetType.OAK, properties);
   }

   public GreenDoorBlock(BlockSetType type, Properties properties) {
      super(type, properties.strength(3.0F).noOcclusion());
   }

   public MapCodec<GreenDoorBlock> codec() {
      return CODEC;
   }
}
