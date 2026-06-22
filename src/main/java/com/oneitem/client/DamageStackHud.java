package com.oneitem.client;

import com.oneitem.init.OneItemModComponents;
import com.oneitem.init.OneItemModItems;
import com.oneitem.tweak.AppliedTweaks;
import com.oneitem.tweak.DamageStackState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

@Environment(EnvType.CLIENT)
public final class DamageStackHud {
   private static final Identifier ID = Identifier.fromNamespaceAndPath("oneitem", "damage_stack_overlay");
   private static final Identifier TWEAK_ID = Identifier.fromNamespaceAndPath("oneitem", "damage_stack");
   private static final int ACCENT_COLOR = -30652;
   private static final int LABEL_COLOR = -1;
   private static final int FADE_TIME_MS = 600;

   private DamageStackHud() {
   }

   public static void register() {
      HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, ID, (extractor, deltaTracker) -> {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null) {
            ItemStack stack = activeStack(player);
            if (stack != null) {
               DamageStackState state = (DamageStackState)stack.getOrDefault(OneItemModComponents.DAMAGE_STACK_STATE, DamageStackState.EMPTY);
               if (state.stacks() > 0) {
                  long now = System.currentTimeMillis();
                  long elapsed = now - state.lastKillTimeMs();
                  if (elapsed <= 20000L) {
                     long remaining = 20000L - elapsed;
                     float fade = remaining < 600L ? Math.max(0.0F, (float)remaining / 600.0F) : 1.0F;
                     int alpha = Math.max(0, Math.min(255, (int)(fade * 255.0F)));
                     int label = alpha << 24 | 16777215;
                     int accent = alpha << 24 | 16746564;
                     int bonusPercent = Math.round(state.stacks() * 0.05F * 100.0F);
                     MutableComponent line = Component.literal("Damage Stack ").setStyle(Style.EMPTY.withColor(TextColor.fromRgb(16777215)));
                     MutableComponent stackPart = Component.literal("x" + state.stacks()).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(-30652)));
                     MutableComponent bonusPart = Component.literal(" (+" + bonusPercent + "%)").setStyle(Style.EMPTY.withColor(TextColor.fromRgb(16764057)));
                     Component full = line.append(stackPart).append(bonusPart);
                     int screenWidth = extractor.guiWidth();
                     int screenHeight = extractor.guiHeight();
                     int textWidth = mc.font.width(full);
                     int x = (screenWidth - textWidth) / 2;
                     int y = screenHeight - 60;
                     extractor.fill(x - 3, y - 2, x + textWidth + 3, y + 9 + 2, alpha / 2 << 24);
                     extractor.text(mc.font, full, x, y, label);
                     int underline = alpha << 24 | accent & 16777215;
                     extractor.fill(x, y + 9 + 1, x + textWidth, y + 9 + 2, underline);
                  }
               }
            }
         }
      });
   }

   private static ItemStack activeStack(LocalPlayer player) {
      ItemStack main = player.getMainHandItem();
      if (isInfusedWithDamageStack(main)) {
         return main;
      }

      ItemStack off = player.getOffhandItem();
      return isInfusedWithDamageStack(off) ? off : null;
   }

   private static boolean isInfusedWithDamageStack(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      }

      if (!stack.is(OneItemModItems.ONE_SWORD)) {
         return false;
      }

      AppliedTweaks tweaks = (AppliedTweaks)stack.getOrDefault(OneItemModComponents.APPLIED_TWEAKS, AppliedTweaks.EMPTY);
      return tweaks.has(TWEAK_ID);
   }
}
