package com.oneitem;

import com.oneitem.client.AmethystShardRenderer;
import com.oneitem.client.BeamRenderer;
import com.oneitem.client.CameraShake;
import com.oneitem.client.CrystallizationShardLayer;
import com.oneitem.client.CrystallizationStateClient;
import com.oneitem.client.CurseAmethystOverlayLayer;
import com.oneitem.client.CurseAmethystShardLayer;
import com.oneitem.client.DamageStackHud;
import com.oneitem.client.PartialCowRenderer;
import com.oneitem.client.SgViewCommand;
import com.oneitem.client.model.AmethystShardModel;
import com.oneitem.init.OneItemModEntities;
import com.oneitem.init.OneItemModMenus;
import com.oneitem.menu.SuggestionInfuserScreen;
import com.oneitem.network.CameraShakePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.RegistrationHelper;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

@Environment(EnvType.CLIENT)
public class OneItemModClient implements ClientModInitializer {
   public void onInitializeClient() {
      MenuScreens.register(OneItemModMenus.SUGGESTION_INFUSER, SuggestionInfuserScreen::new);
      DamageStackHud.register();
      BeamRenderer.register();
      CrystallizationStateClient.register();
      SgViewCommand.register();
      EntityRenderers.register(OneItemModEntities.PARTIAL_COW, PartialCowRenderer::new);
      ModelLayerRegistry.registerModelLayer(AmethystShardModel.LAYER_LOCATION, AmethystShardModel::createBodyLayer);
      EntityRenderers.register(OneItemModEntities.AMETHYST_SHARD, AmethystShardRenderer::new);
      LivingEntityRenderLayerRegistrationCallback.EVENT.register(OneItemModClient::registerTweakLayers);
      ClientPlayNetworking.registerGlobalReceiver(
         CameraShakePayload.TYPE, (payload, context) -> context.client().execute(() -> CameraShake.trigger(payload.intensity(), payload.durationMs()))
      );
   }

   private static void registerTweakLayers(
      EntityType<? extends LivingEntity> entityType, LivingEntityRenderer<?, ?, ?> entityRenderer, RegistrationHelper registrationHelper, Context context
   ) {
      LivingEntityRenderer cast = entityRenderer;
      registrationHelper.register(new CrystallizationShardLayer(cast, context));
      registrationHelper.register(new CurseAmethystOverlayLayer(cast));
      registrationHelper.register(new CurseAmethystShardLayer(cast, context));
   }
}
