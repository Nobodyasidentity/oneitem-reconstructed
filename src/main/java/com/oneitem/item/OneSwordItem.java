package com.oneitem.item;

import com.oneitem.OneItemMod;
import com.oneitem.init.OneItemModComponents;
import com.oneitem.tweak.AppliedTweaks;
import com.oneitem.tweak.Tweak;
import com.oneitem.tweak.TweakRegistry;
import com.oneitem.tweak.behavior.TweakBehavior;
import com.oneitem.tweak.behavior.TweakBehaviors;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public class OneSwordItem extends Item {
   private static final TagKey<Item> REPAIR_ITEMS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("oneitem", "repairs_one_sword"));
   private static final ToolMaterial AMETHYST_DIAMOND = new ToolMaterial(
      ToolMaterial.DIAMOND.incorrectBlocksForDrops(),
      ToolMaterial.DIAMOND.durability(),
      ToolMaterial.DIAMOND.speed(),
      ToolMaterial.DIAMOND.attackDamageBonus(),
      ToolMaterial.DIAMOND.enchantmentValue(),
      REPAIR_ITEMS
   );

   public OneSwordItem(Properties properties) {
      super(AMETHYST_DIAMOND.applySwordProperties(properties.stacksTo(1), 4.0F, -2.4F));
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, context, display, tooltip, flag);
      AppliedTweaks applied = (AppliedTweaks)stack.get(OneItemModComponents.APPLIED_TWEAKS);
      if (applied != null && !applied.tweaks().isEmpty()) {
         for (Identifier id : applied.tweaks()) {
            Tweak tweak = TweakRegistry.get(id).orElse(null);
            MutableComponent line;
            if (tweak != null) {
               line = Component.literal(tweak.displayName()).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(tweak.color())));
            } else {
               line = Component.literal(id.toString()).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(6710886)));
            }

            tooltip.accept(line);
         }
      }
   }

   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!this.anyTweakUsesRightClick(stack)) {
         return InteractionResult.PASS;
      }

      player.startUsingItem(hand);
      if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
         this.forEachUseTweak(stack, b -> b.onUseStart(serverLevel, serverPlayer, stack));
      }

      return InteractionResult.CONSUME;
   }

   public int getUseDuration(ItemStack stack, LivingEntity entity) {
      return 72000;
   }

   public ItemUseAnimation getUseAnimation(ItemStack stack) {
      return ItemUseAnimation.BOW;
   }

   public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseTicks) {
      if (level instanceof ServerLevel serverLevel) {
         if (entity instanceof ServerPlayer serverPlayer) {
            this.forEachUseTweak(stack, b -> b.onUseTick(serverLevel, serverPlayer, stack, remainingUseTicks));
         }
      }
   }

   public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int ticksUsed) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer serverPlayer) {
         this.forEachUseTweak(stack, b -> b.onUseStop(serverLevel, serverPlayer, stack));
      }

      return super.releaseUsing(stack, level, entity, ticksUsed);
   }

   private boolean anyTweakUsesRightClick(ItemStack stack) {
      AppliedTweaks applied = (AppliedTweaks)stack.get(OneItemModComponents.APPLIED_TWEAKS);
      if (applied != null && !applied.tweaks().isEmpty()) {
         for (Identifier id : applied.tweaks()) {
            TweakBehavior b = TweakBehaviors.get(id).orElse(null);
            if (b != null && b.usesRightClick()) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void forEachUseTweak(ItemStack stack, Consumer<TweakBehavior> action) {
      AppliedTweaks applied = (AppliedTweaks)stack.get(OneItemModComponents.APPLIED_TWEAKS);
      if (applied != null && !applied.tweaks().isEmpty()) {
         for (Identifier id : applied.tweaks()) {
            TweakBehavior b = TweakBehaviors.get(id).orElse(null);
            if (b != null && b.usesRightClick()) {
               try {
                  action.accept(b);
               } catch (Throwable t) {
                  OneItemMod.LOGGER.error("Tweak {} threw during use callback", id, t);
               }
            }
         }
      }
   }
}
