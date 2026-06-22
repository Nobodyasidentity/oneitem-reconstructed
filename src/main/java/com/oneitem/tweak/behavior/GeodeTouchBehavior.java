package com.oneitem.tweak.behavior;

import com.oneitem.util.Advancements;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class GeodeTouchBehavior implements TweakBehavior {
   private final Random rng = new Random();

   @Override
   public void onBlockHit(ServerPlayer player, ItemStack stack, ServerLevel level, BlockPos pos, Direction face) {
      BlockState existing = level.getBlockState(pos);
      if (!existing.isAir()) {
         if (!(existing.getBlock() instanceof EntityBlock)) {
            if (!(existing.getDestroySpeed(level, pos) < 0.0F)) {
               level.setBlockAndUpdate(pos, this.pickGeodeBlock());
               Advancements.awardTweak(player, "geode_touch");
               double cx = pos.getX() + 0.5;
               double cy = pos.getY() + 0.5;
               double cz = pos.getZ() + 0.5;
               level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 12, 0.4, 0.4, 0.4, 0.04);
               level.sendParticles(ParticleTypes.ENCHANT, cx, cy + 0.5, cz, 10, 0.3, 0.4, 0.3, 0.35);
               level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 4, 0.3, 0.3, 0.3, 0.03);
               level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, 0.9F + this.rng.nextFloat() * 0.4F);
               level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.7F, 0.8F + this.rng.nextFloat() * 0.5F);
               if (this.rng.nextFloat() < 0.2F) {
                  BlockPos clusterPos = pos.relative(face);
                  if (level.getBlockState(clusterPos).isAir()) {
                     BlockState cluster = (BlockState)((BlockState)Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(BlockStateProperties.FACING, face))
                        .setValue(BlockStateProperties.WATERLOGGED, false);
                     level.setBlockAndUpdate(clusterPos, cluster);
                  }
               }
            }
         }
      }
   }

   private BlockState pickGeodeBlock() {
      float roll = this.rng.nextFloat();
      if (roll < 0.45F) {
         return Blocks.AMETHYST_BLOCK.defaultBlockState();
      } else if (roll < 0.7F) {
         return Blocks.BUDDING_AMETHYST.defaultBlockState();
      } else {
         return roll < 0.9F ? Blocks.CALCITE.defaultBlockState() : Blocks.SMOOTH_BASALT.defaultBlockState();
      }
   }
}
