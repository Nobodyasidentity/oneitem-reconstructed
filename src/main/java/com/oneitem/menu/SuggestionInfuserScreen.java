package com.oneitem.menu;

import com.oneitem.client.TweakViewFilter;
import com.oneitem.init.OneItemModComponents;
import com.oneitem.network.ApplyTweakPayload;
import com.oneitem.tweak.AppliedTweaks;
import com.oneitem.tweak.Tweak;
import com.oneitem.tweak.TweakRegistry;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class SuggestionInfuserScreen extends AbstractContainerScreen<SuggestionInfuserMenu> {
   private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath("oneitem", "textures/gui/container/suggestion_infuser.png");
   private static final int LIST_X = 61;
   private static final int LIST_Y = 19;
   private static final int LIST_WIDTH = 108;
   private static final int LIST_HEIGHT = 63;
   private static final int ENTRY_HEIGHT = 21;
   private static final int SCROLLBAR_WIDTH = 4;
   private static final int ENTRY_HOVER = 1728053247;
   private static final int SCROLLBAR_TRACK = -14540254;
   private static final int SCROLLBAR_THUMB = -5592406;
   private static final int COMMENTER_COLOR = -4473925;
   private static final long ANIM_DURATION_MS = 2000L;
   private static final int PARTICLE_COUNT = 12;
   private static final float PARTICLE_ORBIT_RADIUS = 24.0F;
   private static final float IMPACT_TRIGGER = 0.92F;
   private static final int RING_BURST_COUNT = 16;
   private static final int DEBRIS_BURST_COUNT = 18;
   private static final float GRAVITY_PX_SEC2 = 110.0F;
   private static final float TRAILS_PER_SEC_PER_PARTICLE = 4.0F;
   private int scrollOffset = 0;
   private final List<SuggestionInfuserScreen.InfusionAnim> activeAnims = new ArrayList<>();
   private final List<SuggestionInfuserScreen.PhysicsParticle> physicsParticles = new ArrayList<>();
   private final Random rng = new Random();
   private long lastFrameTimeMs = 0L;
   private float currentDtSec = 0.0F;

   public SuggestionInfuserScreen(SuggestionInfuserMenu menu, Inventory playerInventory, Component title) {
      super(menu, playerInventory, title, 176, 180);
      this.titleLabelX = 9;
      this.titleLabelY = 5;
      this.inventoryLabelX = 8;
      this.inventoryLabelY = 85;
   }

   private List<Tweak> tweaks() {
      ItemStack stack = ((SuggestionInfuserMenu)this.menu).getSlot(0).getItem();
      if (stack.isEmpty()) {
         return List.of();
      }

      Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
      Set<Identifier> applied = this.appliedTweakIds(stack);
      List<Tweak> filtered = new ArrayList<>();

      for (Tweak t : TweakRegistry.all()) {
         if (t.appliesTo(itemId) && !applied.contains(t.id()) && TweakViewFilter.isVisible(t.id())) {
            filtered.add(t);
         }
      }

      return filtered;
   }

   private Set<Identifier> appliedTweakIds(ItemStack stack) {
      if (stack.isEmpty()) {
         return Set.of();
      }

      AppliedTweaks applied = (AppliedTweaks)stack.getOrDefault(OneItemModComponents.APPLIED_TWEAKS, AppliedTweaks.EMPTY);
      return applied.tweaks().isEmpty() ? Set.of() : Set.copyOf(applied.tweaks());
   }

   private boolean slotEmpty() {
      return ((SuggestionInfuserMenu)this.menu).getSlot(0).getItem().isEmpty();
   }

   private int contentHeight() {
      return this.tweaks().size() * 21;
   }

   private int maxScroll() {
      return Math.max(0, this.contentHeight() - 63);
   }

   protected void containerTick() {
      super.containerTick();
      long now = System.currentTimeMillis();
      long impactAt = 1840L;
      Iterator<SuggestionInfuserScreen.InfusionAnim> it = this.activeAnims.iterator();

      while (it.hasNext()) {
         SuggestionInfuserScreen.InfusionAnim anim = it.next();
         long age = now - anim.startTimeMs;
         if (!anim.impactPlayed && age >= impactAt) {
            this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3F);
            this.playSound(SoundEvents.PLAYER_LEVELUP, 0.5F);
            anim.impactPlayed = true;
         }

         if (!anim.burstSpawned && age >= impactAt) {
            this.spawnImpactBurst(anim.color, now);
            anim.burstSpawned = true;
         }

         if (age >= 2000L) {
            it.remove();
         }
      }
   }

   public void extractBackground(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
      long now = System.currentTimeMillis();
      this.currentDtSec = this.lastFrameTimeMs == 0L ? 0.0F : Math.min(0.1F, (float)(now - this.lastFrameTimeMs) / 1000.0F);
      this.lastFrameTimeMs = now;
      super.extractBackground(extractor, mouseX, mouseY, partialTick);
      int x = (this.width - this.imageWidth) / 2;
      int y = (this.height - this.imageHeight) / 2;
      extractor.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
      if (!this.slotEmpty()) {
         this.drawTweakList(extractor, x + 61, y + 19, mouseX, mouseY);
         this.drawScrollbar(extractor, x + 61 + 108 - 4, y + 19);
      }

      this.drawInfusionAnimations(extractor, x, y, partialTick);
      this.updatePhysicsParticles(this.currentDtSec, now);
      this.drawPhysicsParticles(extractor, now);
   }

   private void drawTweakList(GuiGraphicsExtractor extractor, int lx, int ly, int mouseX, int mouseY) {
      List<Tweak> all = this.tweaks();
      if (all.isEmpty()) {
         extractor.centeredText(this.font, Component.literal("No tweaks"), lx + 54, ly + 31 - 9 / 2, -11184811);
      } else {
         int entryWidth = 102;
         extractor.enableScissor(lx, ly, lx + entryWidth, ly + 63);

         for (int i = 0; i < all.size(); i++) {
            int entryY = ly + i * 21 - this.scrollOffset;
            if (entryY + 21 >= ly && entryY <= ly + 63) {
               Tweak tweak = all.get(i);
               boolean hovered = mouseX >= lx && mouseX < lx + entryWidth && mouseY >= entryY && mouseY < entryY + 21 - 2;
               if (hovered) {
                  extractor.fill(lx, entryY, lx + entryWidth, entryY + 21 - 2, 1728053247);
               }

               Component nameLine = Component.literal(tweak.displayName()).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(tweak.color())));
               extractor.text(this.font, nameLine, lx + 3, entryY + 1, -1);
               extractor.text(this.font, "by " + tweak.commenter(), lx + 3, entryY + 1 + 9, -4473925);
            }
         }

         extractor.disableScissor();
      }
   }

   private void drawScrollbar(GuiGraphicsExtractor extractor, int barX, int barY) {
      extractor.fill(barX, barY, barX + 4, barY + 63, -14540254);
      int max = this.maxScroll();
      int thumbHeight = max <= 0 ? 63 : Math.max(10, 3969 / this.contentHeight());
      int thumbY = max <= 0 ? barY : barY + (63 - thumbHeight) * this.scrollOffset / max;
      extractor.fill(barX, thumbY, barX + 4, thumbY + thumbHeight, -5592406);
   }

   private void drawInfusionAnimations(GuiGraphicsExtractor extractor, int screenLeft, int screenTop, float partialTick) {
      if (!this.activeAnims.isEmpty()) {
         long now = System.currentTimeMillis();
         int cx = screenLeft + 25 + 8;
         int cy = screenTop + 58 + 8;

         for (SuggestionInfuserScreen.InfusionAnim anim : this.activeAnims) {
            float t = (float)(now - anim.startTimeMs) / 2000.0F;
            if (t < 0.0F) {
               t = 0.0F;
            }

            if (t > 1.0F) {
               t = 1.0F;
            }

            this.drawParticleSwirl(extractor, cx, cy, t, anim.color);
         }
      }
   }

   private void drawParticleSwirl(GuiGraphicsExtractor extractor, int cx, int cy, float t, int color) {
      float alpha = 1.0F;
      float radius;
      if (t < 0.5F) {
         radius = 24.0F;
      } else if (t < 0.92F) {
         float closing = (t - 0.5F) / 0.42000002F;
         radius = 24.0F * (1.0F - closing * closing);
      } else {
         radius = 0.0F;
         alpha = 1.0F - (t - 0.92F) / 0.07999998F;
      }

      float baseAngle = (t * 1.5F + t * t * 8.0F) * (float) Math.PI;
      int alphaByte = Math.max(0, Math.min(255, (int)(alpha * 255.0F)));
      int rgb = color & 16777215;
      int particleColor = alphaByte << 24 | rgb;
      if (t >= 0.92F) {
         float flashT = (t - 0.92F) / 0.07999998F;
         float flashRadius = 5.0F + flashT * 22.0F;
         float flashAlpha = (1.0F - flashT) * (1.0F - flashT);
         int outerAlpha = Math.max(0, Math.min(255, (int)(flashAlpha * 200.0F)));
         int coreAlpha = Math.max(0, Math.min(255, (int)(flashAlpha * 240.0F)));
         int outerColor = outerAlpha << 24 | rgb;
         int coreColor = coreAlpha << 24 | 16777215;
         int r = (int)flashRadius;
         int rCore = Math.max(2, (int)(flashRadius * 0.45F));
         extractor.fill(cx - r, cy - r, cx + r + 1, cy + r + 1, outerColor);
         extractor.fill(cx - rCore, cy - rCore, cx + rCore + 1, cy + rCore + 1, coreColor);
      }

      long now = System.currentTimeMillis();
      float trailProb = 4.0F * this.currentDtSec;
      boolean spawnTrails = t < 0.92F && radius > 1.0F;

      for (int i = 0; i < 12; i++) {
         float angle = baseAngle + (float)(i * Math.PI * 2.0 / 12.0);
         int px = cx + (int)(Math.cos(angle) * radius);
         int py = cy + (int)(Math.sin(angle) * radius);
         this.drawParticle(extractor, px, py, particleColor, i);
         if (spawnTrails && this.rng.nextFloat() < trailProb) {
            this.physicsParticles
               .add(
                  new SuggestionInfuserScreen.PhysicsParticle(
                     px,
                     py,
                     (this.rng.nextFloat() - 0.5F) * 6.0F,
                     -6.0F - this.rng.nextFloat() * 4.0F,
                     now,
                     350 + this.rng.nextInt(200),
                     color,
                     this.rng.nextInt(3),
                     false
                  )
               );
         }
      }
   }

   private void drawParticle(GuiGraphicsExtractor extractor, int cx, int cy, int color, int variant) {
      switch (variant % 3) {
         case 0:
            this.drawSparkle(extractor, cx, cy, color);
            break;
         case 1:
            this.drawDiamond(extractor, cx, cy, color);
            break;
         default:
            this.drawStar(extractor, cx, cy, color);
      }
   }

   private void drawSparkle(GuiGraphicsExtractor extractor, int cx, int cy, int color) {
      extractor.fill(cx, cy, cx + 1, cy + 1, color);
      extractor.fill(cx - 2, cy, cx - 1, cy + 1, color);
      extractor.fill(cx + 2, cy, cx + 3, cy + 1, color);
      extractor.fill(cx, cy - 2, cx + 1, cy - 1, color);
      extractor.fill(cx, cy + 2, cx + 1, cy + 3, color);
   }

   private void drawDiamond(GuiGraphicsExtractor extractor, int cx, int cy, int color) {
      extractor.fill(cx, cy, cx + 1, cy + 1, color);
      extractor.fill(cx - 1, cy, cx, cy + 1, color);
      extractor.fill(cx + 1, cy, cx + 2, cy + 1, color);
      extractor.fill(cx, cy - 1, cx + 1, cy, color);
      extractor.fill(cx, cy + 1, cx + 1, cy + 2, color);
   }

   private void drawStar(GuiGraphicsExtractor extractor, int cx, int cy, int color) {
      extractor.fill(cx, cy, cx + 1, cy + 1, color);
      extractor.fill(cx - 1, cy, cx, cy + 1, color);
      extractor.fill(cx + 1, cy, cx + 2, cy + 1, color);
      extractor.fill(cx, cy - 1, cx + 1, cy, color);
      extractor.fill(cx, cy + 1, cx + 1, cy + 2, color);
      extractor.fill(cx - 1, cy - 1, cx, cy, color);
      extractor.fill(cx + 1, cy + 1, cx + 2, cy + 2, color);
      extractor.fill(cx - 1, cy + 1, cx, cy + 2, color);
      extractor.fill(cx + 1, cy - 1, cx + 2, cy, color);
   }

   private void spawnImpactBurst(int color, long now) {
      int x = (this.width - this.imageWidth) / 2;
      int y = (this.height - this.imageHeight) / 2;
      float cx = x + 25 + 8;
      float cy = y + 58 + 8;

      for (int i = 0; i < 16; i++) {
         float angle = (float)(i * Math.PI * 2.0 / 16.0);
         float speed = 90.0F;
         this.physicsParticles
            .add(new SuggestionInfuserScreen.PhysicsParticle(cx, cy, (float)Math.cos(angle) * speed, (float)Math.sin(angle) * speed, now, 450, color, 2, false));
      }

      for (int i = 0; i < 18; i++) {
         float angle = (float)(this.rng.nextDouble() * Math.PI * 2.0);
         float speed = 35.0F + this.rng.nextFloat() * 55.0F;
         float vx = (float)Math.cos(angle) * speed;
         float vy = (float)Math.sin(angle) * speed - 30.0F;
         this.physicsParticles
            .add(new SuggestionInfuserScreen.PhysicsParticle(cx, cy, vx, vy, now, 700 + this.rng.nextInt(400), color, this.rng.nextInt(3), true));
      }
   }

   private void updatePhysicsParticles(float dtSec, long now) {
      if (!this.physicsParticles.isEmpty()) {
         Iterator<SuggestionInfuserScreen.PhysicsParticle> it = this.physicsParticles.iterator();

         while (it.hasNext()) {
            SuggestionInfuserScreen.PhysicsParticle p = it.next();
            if (now - p.startTimeMs >= p.lifetimeMs) {
               it.remove();
            } else {
               p.x = p.x + p.vx * dtSec;
               p.y = p.y + p.vy * dtSec;
               if (p.gravity) {
                  p.vy += 110.0F * dtSec;
               }
            }
         }
      }
   }

   private void drawPhysicsParticles(GuiGraphicsExtractor extractor, long now) {
      if (!this.physicsParticles.isEmpty()) {
         for (SuggestionInfuserScreen.PhysicsParticle p : this.physicsParticles) {
            float age = (float)(now - p.startTimeMs) / p.lifetimeMs;
            if (!(age >= 1.0F)) {
               float alpha = 1.0F - age * age;
               int alphaByte = Math.max(0, Math.min(255, (int)(alpha * 255.0F)));
               int color = alphaByte << 24 | p.color & 16777215;
               this.drawParticle(extractor, (int)p.x, (int)p.y, color, p.variant);
            }
         }
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      int max = this.maxScroll();
      if (max > 0 && scrollY != 0.0) {
         this.scrollOffset = Math.max(0, Math.min(max, this.scrollOffset - (int)(scrollY * 21.0)));
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0) {
         int x = (this.width - this.imageWidth) / 2;
         int y = (this.height - this.imageHeight) / 2;
         int lx = x + 61;
         int ly = y + 19;
         int entryWidth = 102;
         double mx = event.x();
         double my = event.y();
         if (mx >= lx && mx < lx + entryWidth && my >= ly && my < ly + 63) {
            List<Tweak> all = this.tweaks();

            for (int i = 0; i < all.size(); i++) {
               int entryY = ly + i * 21 - this.scrollOffset;
               if (my >= entryY && my < entryY + 21 - 2) {
                  Tweak tweak = all.get(i);
                  this.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.6F);
                  if (((SuggestionInfuserMenu)this.menu).getSlot(0).hasItem()) {
                     this.activeAnims.add(new SuggestionInfuserScreen.InfusionAnim(System.currentTimeMillis(), tweak.color()));
                     this.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F);
                  }

                  ClientPlayNetworking.send(new ApplyTweakPayload(tweak.id()));
                  return true;
               }
            }
         }
      }

      return super.mouseClicked(event, doubleClick);
   }

   private void playSound(SoundEvent sound, float volume) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, volume));
   }

   private static final class InfusionAnim {
      final long startTimeMs;
      final int color;
      boolean impactPlayed;
      boolean burstSpawned;

      InfusionAnim(long startTimeMs, int color) {
         this.startTimeMs = startTimeMs;
         this.color = color;
      }
   }

   private static final class PhysicsParticle {
      float x;
      float y;
      float vx;
      float vy;
      final long startTimeMs;
      final int lifetimeMs;
      final int color;
      final int variant;
      final boolean gravity;

      PhysicsParticle(float x, float y, float vx, float vy, long startTimeMs, int lifetimeMs, int color, int variant, boolean gravity) {
         this.x = x;
         this.y = y;
         this.vx = vx;
         this.vy = vy;
         this.startTimeMs = startTimeMs;
         this.lifetimeMs = lifetimeMs;
         this.color = color;
         this.variant = variant;
         this.gravity = gravity;
      }
   }
}
