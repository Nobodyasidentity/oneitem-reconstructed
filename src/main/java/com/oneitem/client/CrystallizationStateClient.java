package com.oneitem.client;

import com.oneitem.network.CrystallizationStatePayload;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;

@Environment(EnvType.CLIENT)
public final class CrystallizationStateClient {
   private static final ConcurrentMap<Integer, Integer> STAGES = new ConcurrentHashMap<>();

   private CrystallizationStateClient() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(CrystallizationStatePayload.TYPE, (payload, context) -> context.client().execute(() -> handle(payload)));
      ClientPlayConnectionEvents.JOIN.register((Join)(handler, sender, client) -> STAGES.clear());
   }

   private static void handle(CrystallizationStatePayload payload) {
      if (payload.stage() <= 0) {
         STAGES.remove(payload.entityId());
      } else {
         STAGES.put(payload.entityId(), payload.stage());
      }
   }

   public static int getStage(int entityId) {
      return STAGES.getOrDefault(entityId, 0);
   }
}
