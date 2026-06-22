package com.oneitem.tweak.behavior;

import com.oneitem.init.OneItemModBlocks;
import com.oneitem.util.Advancements;
import com.oneitem.util.ServerTickQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public class GreenDoorBehavior implements TweakBehavior {
   private static final DustParticleOptions GREEN_DUST = new DustParticleOptions(5627238, 1.4F);

   @Override
   public void onKill(ServerPlayer player, ItemStack stack, LivingEntity killed) {
      if (player.level() instanceof ServerLevel level) {
         BlockPos var8 = killed.blockPosition();
         BlockPos doorBase = this.findGround(level, var8);
         Direction facing = player.getDirection().getOpposite();
         Advancements.awardTweak(player, "green_door");
         this.spawnPortalSwirl(level, doorBase, facing);
         ServerTickQueue.schedule(10, () -> {
            this.placeDoor(level, doorBase, facing);
            this.spawnArrivalBurst(level, doorBase, facing);
            this.knockKnock(level, doorBase);
            this.animateDoor(level, doorBase);
         });
         ServerTickQueue.schedule(20, () -> this.spawnLingeringSparkles(level, doorBase));
         ServerTickQueue.schedule(40, () -> this.spawnLingeringSparkles(level, doorBase));
      }
   }

   private void spawnPortalSwirl(ServerLevel level, BlockPos base, Direction facing) {
      double cx = base.getX() + 0.5;
      double cy = base.getY();
      double cz = base.getZ() + 0.5;
      double offsetX = facing.getStepX() * 0.5;
      double offsetZ = facing.getStepZ() * 0.5;

      for (int ring = 0; ring < 4; ring++) {
         double ringRadius = 0.8 + ring * 0.15;

         for (int i = 0; i < 18; i++) {
            double angle = i / 18.0 * Math.PI * 2.0 + ring * 0.3;
            double rx = Math.cos(angle) * ringRadius;
            double rz = Math.sin(angle) * ringRadius;
            double ry = ring * 0.5;
            level.sendParticles(GREEN_DUST, cx + offsetX + rx, cy + ry, cz + offsetZ + rz, 1, 0.0, 0.0, 0.0, 0.0);
            if ((i & 1) == 0) {
               level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx + offsetX + rx, cy + ry, cz + offsetZ + rz, 1, 0.05, 0.05, 0.05, 0.0);
            }
         }
      }

      level.playSound(null, base, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.6F, 1.5F);
      level.playSound(null, base, SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.BLOCKS, 0.8F, 1.4F);
   }

   private void spawnArrivalBurst(ServerLevel level, BlockPos base, Direction facing) {
      double cx = base.getX() + 0.5;
      double cy = base.getY() + 1.0;
      double cz = base.getZ() + 0.5;
      level.sendParticles(GREEN_DUST, cx, cy, cz, 80, 0.6, 1.0, 0.6, 0.0);
      level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx, cy, cz, 40, 0.5, 1.0, 0.5, 0.2);
      level.sendParticles(ParticleTypes.COMPOSTER, cx, cy, cz, 25, 0.4, 0.8, 0.4, 0.1);
      level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 20, 0.4, 0.8, 0.4, 0.05);
      level.sendParticles(ParticleTypes.FIREWORK, cx, cy + 1.0, cz, 30, 0.4, 0.4, 0.4, 0.2);
      level.playSound(null, base, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1.2F, 1.0F);
      level.playSound(null, base, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.8F);
   }

   private void knockKnock(ServerLevel level, BlockPos base) {
      for (int i = 0; i < 2; i++) {
         int delay = i * 4;
         ServerTickQueue.schedule(delay, () -> level.playSound(null, base, (SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 1.0F, 0.6F));
      }
   }

   private void animateDoor(ServerLevel level, BlockPos doorBase) {
      ServerTickQueue.schedule(6, () -> this.setDoorOpen(level, doorBase, true));
      ServerTickQueue.schedule(20, () -> this.setDoorOpen(level, doorBase, false));
   }

   private void setDoorOpen(ServerLevel level, BlockPos doorBase, boolean open) {
      BlockState bottom = level.getBlockState(doorBase);
      if (bottom.is(OneItemModBlocks.GREEN_DOOR)) {
         level.setBlockAndUpdate(doorBase, (BlockState)bottom.setValue(BlockStateProperties.OPEN, open));
         BlockState top = level.getBlockState(doorBase.above());
         if (top.is(OneItemModBlocks.GREEN_DOOR)) {
            level.setBlockAndUpdate(doorBase.above(), (BlockState)top.setValue(BlockStateProperties.OPEN, open));
         }

         level.playSound(null, doorBase, open ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 1.2F, open ? 1.1F : 0.9F);
      }
   }

   private void spawnLingeringSparkles(ServerLevel level, BlockPos base) {
      double cx = base.getX() + 0.5;
      double cz = base.getZ() + 0.5;

      for (int i = 0; i < 20; i++) {
         double dy = level.getRandom().nextDouble() * 2.5;
         double dx = (level.getRandom().nextDouble() - 0.5) * 1.2;
         double dz = (level.getRandom().nextDouble() - 0.5) * 1.2;
         level.sendParticles(GREEN_DUST, cx + dx, base.getY() + dy, cz + dz, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   private BlockPos findGround(ServerLevel level, BlockPos start) {
      MutableBlockPos cursor = start.mutable();

      for (int i = 0; i < 6; i++) {
         BlockState below = level.getBlockState(cursor.below());
         if (!below.isAir() && !below.getCollisionShape(level, cursor.below()).isEmpty()) {
            return cursor.immutable();
         }

         cursor.move(0, -1, 0);
      }

      return start;
   }

   private void placeDoor(ServerLevel level, BlockPos base, Direction facing) {
      if (level.getBlockState(base).canBeReplaced() && level.getBlockState(base.above()).canBeReplaced()) {
         BlockState bottom = (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)OneItemModBlocks.GREEN_DOOR
                        .defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, facing))
                     .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER))
                  .setValue(BlockStateProperties.DOOR_HINGE, DoorHingeSide.LEFT))
               .setValue(BlockStateProperties.OPEN, false))
            .setValue(BlockStateProperties.POWERED, false);
         BlockState top = (BlockState)bottom.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
         level.setBlockAndUpdate(base, bottom);
         level.setBlockAndUpdate(base.above(), top);
      }
   }
}
