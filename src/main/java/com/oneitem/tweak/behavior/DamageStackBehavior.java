package com.oneitem.tweak.behavior;

import com.oneitem.init.OneItemModComponents;
import com.oneitem.tweak.DamageStackState;
import com.oneitem.util.Advancements;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemAttributeModifiers.Entry;

public class DamageStackBehavior implements TweakBehavior {
   public static final long RESET_AFTER_MS = 20000L;
   public static final float BONUS_PER_STACK = 0.05F;
   private static final Identifier STACK_BONUS_ID = Identifier.fromNamespaceAndPath("oneitem", "damage_stack_bonus");

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
      if (target instanceof LivingEntity living) {
         DamageStackState state = (DamageStackState)stack.getOrDefault(OneItemModComponents.DAMAGE_STACK_STATE, DamageStackState.EMPTY);
         long now = System.currentTimeMillis();
         if (now - state.lastKillTimeMs() > 20000L) {
            if (state.stacks() != 0) {
               stack.set(OneItemModComponents.DAMAGE_STACK_STATE, DamageStackState.EMPTY);
               this.clearBonusModifier(stack);
            }
         } else if (state.stacks() > 0) {
            if (player.level() instanceof ServerLevel level) {
               this.spawnImpactFeedback(level, living, state.stacks());
            }
         }
      }
   }

   @Override
   public void onKill(ServerPlayer player, ItemStack stack, LivingEntity killed) {
      DamageStackState state = (DamageStackState)stack.getOrDefault(OneItemModComponents.DAMAGE_STACK_STATE, DamageStackState.EMPTY);
      long now = System.currentTimeMillis();
      int nextStacks = now - state.lastKillTimeMs() > 20000L ? 1 : state.stacks() + 1;
      stack.set(OneItemModComponents.DAMAGE_STACK_STATE, new DamageStackState(nextStacks, now));
      this.applyBonusModifier(stack, nextStacks);
      Advancements.awardTweak(player, "damage_stack");
   }

   private void applyBonusModifier(ItemStack stack, int stacks) {
      if (stacks <= 0) {
         this.clearBonusModifier(stack);
      } else {
         ItemAttributeModifiers current = (ItemAttributeModifiers)stack.getOrDefault(
            DataComponents.ATTRIBUTE_MODIFIERS,
            (ItemAttributeModifiers)stack.getItem().components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
         );
         ItemAttributeModifiers withoutBonus = stripStackBonus(current);
         ItemAttributeModifiers updated = withoutBonus.withModifierAdded(
            Attributes.ATTACK_DAMAGE, new AttributeModifier(STACK_BONUS_ID, stacks * 0.05F, Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.MAINHAND
         );
         stack.set(DataComponents.ATTRIBUTE_MODIFIERS, updated);
      }
   }

   private void clearBonusModifier(ItemStack stack) {
      ItemAttributeModifiers current = (ItemAttributeModifiers)stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
      if (current != null) {
         ItemAttributeModifiers withoutBonus = stripStackBonus(current);
         if (withoutBonus.modifiers().size() != current.modifiers().size()) {
            ItemAttributeModifiers defaults = (ItemAttributeModifiers)stack.getItem()
               .components()
               .getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            if (withoutBonus.modifiers().equals(defaults.modifiers())) {
               stack.remove(DataComponents.ATTRIBUTE_MODIFIERS);
            } else {
               stack.set(DataComponents.ATTRIBUTE_MODIFIERS, withoutBonus);
            }
         }
      }
   }

   private static ItemAttributeModifiers stripStackBonus(ItemAttributeModifiers from) {
      List<Entry> filtered = from.modifiers().stream().filter(e -> !STACK_BONUS_ID.equals(e.modifier().id())).toList();
      return filtered.size() == from.modifiers().size() ? from : new ItemAttributeModifiers(filtered);
   }

   private void spawnImpactFeedback(ServerLevel level, LivingEntity target, int stacks) {
      double x = target.getX();
      double y = target.getY() + target.getBbHeight() * 0.5;
      double z = target.getZ();
      int sparkCount = Math.min(40, 6 + stacks * 3);
      level.sendParticles(ParticleTypes.CRIT, x, y + 0.1, z, sparkCount, 0.4, 0.4, 0.4, 0.6);
      level.sendParticles(ParticleTypes.FLAME, x, y, z, Math.min(20, stacks * 2), 0.3, 0.3, 0.3, 0.04);
      level.sendParticles(ParticleTypes.ENCHANTED_HIT, x, y, z, Math.min(12, stacks), 0.3, 0.3, 0.3, 0.2);
      level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.7F, 1.0F + Math.min(0.6F, stacks * 0.03F));
      if (stacks >= 4) {
         level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.5F, 0.9F);
      }
   }
}
