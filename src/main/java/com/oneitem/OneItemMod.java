package com.oneitem;

import com.oneitem.init.OneItemModBlocks;
import com.oneitem.init.OneItemModComponents;
import com.oneitem.init.OneItemModEffects;
import com.oneitem.init.OneItemModEntities;
import com.oneitem.init.OneItemModItems;
import com.oneitem.init.OneItemModMenus;
import com.oneitem.init.OneItemModSounds;
import com.oneitem.init.OneItemModTabs;
import com.oneitem.menu.SuggestionInfuserMenu;
import com.oneitem.network.ApplyTweakPayload;
import com.oneitem.network.CameraShakePayload;
import com.oneitem.network.CrystallizationStatePayload;
import com.oneitem.tweak.AppliedTweaks;
import com.oneitem.tweak.TweakRegistry;
import com.oneitem.tweak.behavior.AsteroidBehavior;
import com.oneitem.tweak.behavior.CrystallizationBehavior;
import com.oneitem.tweak.behavior.EvilLaughterBehavior;
import com.oneitem.tweak.behavior.TweakBehaviors;
import com.oneitem.util.Advancements;
import com.oneitem.util.ServerTickQueue;
import com.oneitem.util.TweakSpawnTag;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDamage;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents.StartTracking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class OneItemMod implements ModInitializer {
   public static final Logger LOGGER = LogManager.getLogger(OneItemMod.class);
   public static final String MODID = "oneitem";

   public void onInitialize() {
      LOGGER.info("Initializing One Item");
      OneItemModComponents.load();
      OneItemModBlocks.load();
      OneItemModItems.load();
      OneItemModEntities.load();
      OneItemModSounds.load();
      OneItemModEffects.load();
      OneItemModMenus.load();
      OneItemModTabs.load();
      TweakRegistry.bootstrap();
      TweakBehaviors.load();
      ServerTickQueue.register();
      TweakSpawnTag.init();
      PayloadTypeRegistry.serverboundPlay().register(ApplyTweakPayload.TYPE, ApplyTweakPayload.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(CameraShakePayload.TYPE, CameraShakePayload.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(CrystallizationStatePayload.TYPE, CrystallizationStatePayload.STREAM_CODEC);
      ServerPlayNetworking.registerGlobalReceiver(ApplyTweakPayload.TYPE, (payload, context) -> {
         ServerPlayer player = context.player();
         context.server().execute(() -> applyTweak(player, payload.tweakId()));
      });
      AttackBlockCallback.EVENT.register((AttackBlockCallback)(player, level, hand, pos, direction) -> {
         if (level.isClientSide()) {
            return InteractionResult.PASS;
         } else if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
         } else if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
         } else {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(OneItemModItems.ONE_SWORD)) {
               return InteractionResult.PASS;
            }

            AppliedTweaks tweaks = (AppliedTweaks)stack.getOrDefault(OneItemModComponents.APPLIED_TWEAKS, AppliedTweaks.EMPTY);
            if (tweaks.tweaks().isEmpty()) {
               return InteractionResult.PASS;
            }

            for (Identifier id : tweaks.tweaks()) {
               TweakBehaviors.get(id).ifPresent(b -> {
                  try {
                     b.onBlockHit(serverPlayer, stack, serverLevel, pos, direction);
                  } catch (Throwable t) {
                     LOGGER.error("Tweak {} threw during onBlockHit", id, t);
                  }
               });
            }

            return InteractionResult.PASS;
         }
      });
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, target, hitResult) -> {
         if (level.isClientSide()) {
            return InteractionResult.PASS;
         } else if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
         } else {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(OneItemModItems.ONE_SWORD)) {
               return InteractionResult.PASS;
            }

            AppliedTweaks tweaks = (AppliedTweaks)stack.getOrDefault(OneItemModComponents.APPLIED_TWEAKS, AppliedTweaks.EMPTY);
            if (tweaks.tweaks().isEmpty()) {
               return InteractionResult.PASS;
            }

            for (Identifier id : tweaks.tweaks()) {
               TweakBehaviors.get(id).ifPresent(b -> {
                  try {
                     b.onAttack(serverPlayer, stack, target);
                  } catch (Throwable t) {
                     LOGGER.error("Tweak {} threw during onAttack", id, t);
                  }
               });
            }

            return InteractionResult.PASS;
         }
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() instanceof ServerLevel level) {
               for (InteractionHand hand : InteractionHand.values()) {
                  ItemStack stack = player.getItemInHand(hand);
                  if (stack.is(OneItemModItems.ONE_SWORD)) {
                     AppliedTweaks tweaks = (AppliedTweaks)stack.getOrDefault(OneItemModComponents.APPLIED_TWEAKS, AppliedTweaks.EMPTY);
                     if (!tweaks.tweaks().isEmpty()) {
                        for (Identifier id : tweaks.tweaks()) {
                           TweakBehaviors.get(id).ifPresent(b -> {
                              try {
                                 b.tickWhileHeld(level, player, stack);
                              } catch (Throwable t) {
                                 LOGGER.error("Tweak {} threw during tickWhileHeld", id, t);
                              }
                           });
                        }
                     }
                  }
               }
            }
         }
      });
      ServerLivingEntityEvents.AFTER_DAMAGE.register((AfterDamage)(entity, source, baseDamage, dealtDamage, blocked) -> {
         if (!blocked && !(dealtDamage <= 0.0F)) {
            if (source.getEntity() instanceof ServerPlayer player) {
               if (entity != player) {
                  ItemStack stack = player.getMainHandItem();
                  if (stack.is(OneItemModItems.ONE_SWORD)) {
                     AppliedTweaks tweaks = (AppliedTweaks)stack.getOrDefault(OneItemModComponents.APPLIED_TWEAKS, AppliedTweaks.EMPTY);
                     if (!tweaks.tweaks().isEmpty()) {
                        for (Identifier id : tweaks.tweaks()) {
                           TweakBehaviors.get(id).ifPresent(b -> {
                              try {
                                 b.onDamageDealt(player, stack, entity, source, dealtDamage);
                              } catch (Throwable t) {
                                 LOGGER.error("Tweak {} threw during onDamageDealt", id, t);
                              }
                           });
                        }
                     }
                  }
               }
            }
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (source.getEntity() instanceof ServerPlayer player) {
            ItemStack stack = player.getMainHandItem();
            if (stack.is(OneItemModItems.ONE_SWORD)) {
               AppliedTweaks tweaks = (AppliedTweaks)stack.getOrDefault(OneItemModComponents.APPLIED_TWEAKS, AppliedTweaks.EMPTY);
               if (!tweaks.tweaks().isEmpty()) {
                  for (Identifier id : tweaks.tweaks()) {
                     TweakBehaviors.get(id).ifPresent(b -> {
                        try {
                           b.onKill(player, stack, entity);
                        } catch (Throwable t) {
                           LOGGER.error("Tweak {} threw during onKill", id, t);
                        }
                     });
                  }
               }
            }
         }
      });
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (entity instanceof BlockDisplay && entity.hasAttached(AsteroidBehavior.ASTEROID_DISPLAY_MARKER)) {
            entity.discard();
         } else {
            if (entity instanceof LivingEntity living && living.hasAttached(CrystallizationBehavior.STAGE)) {
               CrystallizationBehavior.resumeProgression(level, living);
            }

            if (entity instanceof ItemEntity itemEntity) {
               clearStuckShatterState(itemEntity.getItem());
            }
         }
      });
      EntityTrackingEvents.START_TRACKING.register((StartTracking)(trackedEntity, player) -> {
         if (trackedEntity instanceof LivingEntity living) {
            int stage = (Integer)living.getAttachedOrElse(CrystallizationBehavior.STAGE, 0);
            if (stage > 0) {
               ServerPlayNetworking.send(player, new CrystallizationStatePayload(living.getId(), stage));
            }

            MobEffectInstance curseInstance = living.getEffect(OneItemModEffects.CURSE_OF_AMETHYST);
            if (curseInstance != null) {
               player.connection.send(new ClientboundUpdateMobEffectPacket(living.getId(), curseInstance, false));
            }
         }
      });
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
         ServerPlayer player = handler.player;
         Inventory inv = player.getInventory();
         int cleared = 0;

         for (int i = 0; i < inv.getContainerSize(); i++) {
            if (clearStuckShatterState(inv.getItem(i))) {
               cleared++;
            }
         }

         if (cleared > 0) {
            LOGGER.info("Cleared stuck Shatter texture on {} One Sword(s) in {}'s inventory", cleared, player.getName().getString());
         }
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> EvilLaughterBehavior.onPlayerDisconnect(handler.player.getUUID()));
   }

   private static boolean clearStuckShatterState(ItemStack stack) {
      if (!stack.is(OneItemModItems.ONE_SWORD)) {
         return false;
      }

      if (!stack.has(DataComponents.CUSTOM_MODEL_DATA)) {
         return false;
      }

      stack.remove(DataComponents.CUSTOM_MODEL_DATA);
      return true;
   }

   private static void applyTweak(ServerPlayer player, Identifier tweakId) {
      if (TweakRegistry.contains(tweakId)) {
         if (player.containerMenu instanceof SuggestionInfuserMenu menu) {
            Container container = menu.container();
            ItemStack sword = container.getItem(0);
            if (sword.is(OneItemModItems.ONE_SWORD)) {
               AppliedTweaks current = (AppliedTweaks)sword.getOrDefault(OneItemModComponents.APPLIED_TWEAKS, AppliedTweaks.EMPTY);
               if (!current.has(tweakId)) {
                  sword.set(OneItemModComponents.APPLIED_TWEAKS, current.plus(tweakId));
                  container.setChanged();
                  menu.broadcastChanges();
                  Advancements.award(player, Identifier.fromNamespaceAndPath("oneitem", "root"));
               }
            }
         }
      }
   }
}
