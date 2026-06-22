package com.oneitem.tweak.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface TweakBehavior {
   default void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
   }

   default boolean skipsCascades() {
      return false;
   }

   default void onKill(ServerPlayer player, ItemStack stack, LivingEntity killed) {
   }

   default void onDamageDealt(ServerPlayer player, ItemStack stack, LivingEntity victim, DamageSource source, float damage) {
   }

   default boolean usesRightClick() {
      return false;
   }

   default void onUseStart(ServerLevel level, ServerPlayer player, ItemStack stack) {
   }

   default void onUseTick(ServerLevel level, ServerPlayer player, ItemStack stack, int remainingUseTicks) {
   }

   default void onUseStop(ServerLevel level, ServerPlayer player, ItemStack stack) {
   }

   default void tickWhileHeld(ServerLevel level, ServerPlayer player, ItemStack stack) {
   }

   default void onBlockHit(ServerPlayer player, ItemStack stack, ServerLevel level, BlockPos pos, Direction face) {
   }
}
