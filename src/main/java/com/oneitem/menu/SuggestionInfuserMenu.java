package com.oneitem.menu;

import com.oneitem.init.OneItemModItems;
import com.oneitem.init.OneItemModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class SuggestionInfuserMenu extends AbstractContainerMenu {
   public static final int INPUT_SLOT_INDEX = 0;
   public static final int INPUT_SLOT_X = 25;
   public static final int INPUT_SLOT_Y = 58;
   private final Container container;

   public SuggestionInfuserMenu(int containerId, Inventory playerInventory) {
      this(containerId, playerInventory, new SimpleContainer(1));
   }

   public SuggestionInfuserMenu(int containerId, Inventory playerInventory, Container container) {
      super(OneItemModMenus.SUGGESTION_INFUSER, containerId);
      this.container = container;
      checkContainerSize(container, 1);
      container.startOpen(playerInventory.player);
      this.addSlot(new SuggestionInfuserMenu.SwordSlot(container, 0, 25, 58));
      this.addStandardInventorySlots(playerInventory, 8, 98);
   }

   public Container container() {
      return this.container;
   }

   public ItemStack quickMoveStack(Player player, int slotIndex) {
      ItemStack result = ItemStack.EMPTY;
      Slot slot = (Slot)this.slots.get(slotIndex);
      if (slot.hasItem()) {
         ItemStack slotStack = slot.getItem();
         result = slotStack.copy();
         if (slotIndex == 0) {
            if (!this.moveItemStackTo(slotStack, 1, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }
         } else {
            if (!slotStack.is(OneItemModItems.ONE_SWORD)) {
               return ItemStack.EMPTY;
            }

            if (!this.moveItemStackTo(slotStack, 0, 1, false)) {
               return ItemStack.EMPTY;
            }
         }

         if (slotStack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
         } else {
            slot.setChanged();
         }
      }

      return result;
   }

   public boolean stillValid(Player player) {
      return this.container.stillValid(player);
   }

   public void removed(Player player) {
      super.removed(player);
      this.container.stopOpen(player);
      ItemStack remaining = this.container.removeItemNoUpdate(0);
      if (!remaining.isEmpty() && !player.getInventory().add(remaining)) {
         player.drop(remaining, false);
      }
   }

   private static class SwordSlot extends Slot {
      public SwordSlot(Container container, int slot, int x, int y) {
         super(container, slot, x, y);
      }

      public boolean mayPlace(ItemStack stack) {
         return stack.is(OneItemModItems.ONE_SWORD);
      }

      public int getMaxStackSize() {
         return 1;
      }
   }
}
