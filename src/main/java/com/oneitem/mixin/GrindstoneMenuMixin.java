package com.oneitem.mixin;

import com.oneitem.init.OneItemModComponents;
import com.oneitem.init.OneItemModItems;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin {
   @Inject(
      method = "computeResult(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
      at = @At("RETURN"),
      cancellable = true
   )
   private void oneitem$stripTweaks(ItemStack input, ItemStack additional, CallbackInfoReturnable<ItemStack> cir) {
      ItemStack result = (ItemStack)cir.getReturnValue();
      if (!result.isEmpty()) {
         if (oneitem$hasTweaks(result)) {
            cir.setReturnValue(oneitem$stripped(result));
         }
      } else {
         ItemStack single = oneitem$singleCandidate(input, additional);
         if (single != null && single.getCount() == 1 && oneitem$hasTweaks(single)) {
            cir.setReturnValue(oneitem$stripped(single));
         }
      }
   }

   @Unique
   private static boolean oneitem$hasTweaks(ItemStack stack) {
      return stack.is(OneItemModItems.ONE_SWORD) && stack.has(OneItemModComponents.APPLIED_TWEAKS);
   }

   @Unique
   private static ItemStack oneitem$stripped(ItemStack stack) {
      ItemStack copy = stack.copy();
      copy.remove(OneItemModComponents.APPLIED_TWEAKS);
      return copy;
   }

   @Unique
   private static ItemStack oneitem$singleCandidate(ItemStack input, ItemStack additional) {
      boolean inEmpty = input.isEmpty();
      boolean addEmpty = additional.isEmpty();
      if (inEmpty == addEmpty) {
         return null;
      } else {
         return inEmpty ? additional : input;
      }
   }
}
